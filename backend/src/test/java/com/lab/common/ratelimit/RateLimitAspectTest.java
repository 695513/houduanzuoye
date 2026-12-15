package com.lab.common.ratelimit;

import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.auth.dto.LoginRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateLimitAspectTest {

    static class DummyController {
        @RateLimit(limit = 2, windowSeconds = 60, key = RateLimitKey.IP)
        public Object limited(Object... args) {
            return "ok";
        }
    }

    private final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter();
    private final RateLimitAspect aspect = new RateLimitAspect(limiter);

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    private ProceedingJoinPoint joinPoint(String shortName, Object... args) throws Throwable {
        ProceedingJoinPoint jp = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        when(signature.toShortString()).thenReturn(shortName);
        when(jp.getSignature()).thenReturn(signature);
        when(jp.getArgs()).thenReturn(args);
        when(jp.proceed()).thenReturn("ok");
        return jp;
    }

    private RateLimit rateLimitOf() throws NoSuchMethodException {
        return DummyController.class.getMethod("limited", Object[].class).getAnnotation(RateLimit.class);
    }

    @Test
    @DisplayName("限流切面：同一 IP 前 limit 次放行，超限抛 429 业务码且不执行业务方法")
    void ipDimensionLimit() throws Throwable {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.8");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        ProceedingJoinPoint jp = joinPoint("DummyController.limited()");
        RateLimit rateLimit = rateLimitOf();

        assertSame("ok", aspect.enforce(jp, rateLimit));
        assertSame("ok", aspect.enforce(jp, rateLimit));
        BusinessException ex = assertThrows(BusinessException.class, () -> aspect.enforce(jp, rateLimit));

        assertEquals(ErrorCode.RATE_LIMITED, ex.getErrorCode());
        assertEquals(429, ErrorCode.RATE_LIMITED.getHttpStatus());
        verify(jp, times(2)).proceed();
    }

    @Test
    @DisplayName("限流切面：X-Forwarded-For 存在时按首个转发 IP 计数")
    void forwardedForHeaderUsed() throws Throwable {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");
        request.addHeader("X-Forwarded-For", "203.0.113.9, 10.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        RateLimit rateLimit = loginLimit();
        ProceedingJoinPoint jp = joinPoint("AuthController.login()", new LoginRequest("alice", "pw"));
        // 先消耗掉该桶的 10 个令牌
        for (int i = 0; i < 10; i++) {
            aspect.enforce(jp, rateLimit);
        }
        // 换一个转发 IP 就应重新计数（新桶）
        MockHttpServletRequest another = new MockHttpServletRequest();
        another.addHeader("X-Forwarded-For", "203.0.113.10");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(another));
        assertSame("ok", aspect.enforce(jp, rateLimit));
    }

    @Test
    @DisplayName("限流切面：登录按 IP + 用户名分桶，不同用户名互不影响")
    void loginDimensionPerUsername() throws Throwable {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.8");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        RateLimit rateLimit = loginLimit();
        ProceedingJoinPoint alice = joinPoint("AuthController.login()", new LoginRequest("Alice", "pw"));
        ProceedingJoinPoint bob = joinPoint("AuthController.login()", new LoginRequest("bob", "pw"));

        for (int i = 0; i < 10; i++) {
            aspect.enforce(alice, rateLimit);
        }
        assertThrows(BusinessException.class, () -> aspect.enforce(alice, rateLimit));
        // 用户名大小写归一化后同一个桶
        ProceedingJoinPoint aliceUpper = joinPoint("AuthController.login()", new LoginRequest("ALICE", "pw"));
        assertThrows(BusinessException.class, () -> aspect.enforce(aliceUpper, rateLimit));
        // 另一个用户名还有独立配额
        assertSame("ok", aspect.enforce(bob, rateLimit));
    }

    @Test
    @DisplayName("限流切面：USER 维度在无登录上下文时归到 anonymous 桶")
    void userDimensionAnonymousFallback() throws Throwable {
        ProceedingJoinPoint jp = joinPoint("BorrowController.create()");
        RateLimit rateLimit = userLimit();
        aspect.enforce(jp, rateLimit);
        aspect.enforce(jp, rateLimit);
        assertThrows(BusinessException.class, () -> aspect.enforce(jp, rateLimit));
    }

    private RateLimit loginLimit() throws NoSuchMethodException {
        return LimitHolder.class.getMethod("login", Object[].class).getAnnotation(RateLimit.class);
    }

    private RateLimit userLimit() throws NoSuchMethodException {
        return LimitHolder.class.getMethod("create", Object[].class).getAnnotation(RateLimit.class);
    }

    static class LimitHolder {
        @RateLimit(limit = 10, windowSeconds = 60, key = RateLimitKey.LOGIN)
        public Object login(Object... args) {
            return "ok";
        }

        @RateLimit(limit = 2, windowSeconds = 60, key = RateLimitKey.USER)
        public Object create(Object... args) {
            return "ok";
        }
    }
}
