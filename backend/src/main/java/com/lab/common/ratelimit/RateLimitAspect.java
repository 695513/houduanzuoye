package com.lab.common.ratelimit;

import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.auth.dto.LoginRequest;
import com.lab.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 限流切面：拦截标注了 {@link RateLimit} 的 Controller 方法，超限直接抛 429（RATE_LIMITED）。
 * 在方法执行前扣令牌，失败请求同样计数，防止暴力试探。
 */
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final TokenBucketRateLimiter rateLimiter;

    @Around("@annotation(rateLimit)")
    public Object enforce(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        String bucketKey = joinPoint.getSignature().toShortString() + ":" + resolveSubject(joinPoint.getArgs(), rateLimit.key());
        if (!rateLimiter.tryAcquire(bucketKey, rateLimit.limit(), rateLimit.windowSeconds())) {
            throw new BusinessException(ErrorCode.RATE_LIMITED, "请求过于频繁，请稍后再试");
        }
        return joinPoint.proceed();
    }

    private String resolveSubject(Object[] args, RateLimitKey keyType) {
        return switch (keyType) {
            case USER -> "user:" + currentUserIdSafe();
            case IP -> "ip:" + clientIp();
            case LOGIN -> "login:" + clientIp() + ":" + loginUsername(args);
            case GLOBAL -> "global";
        };
    }

    private String currentUserIdSafe() {
        try {
            return String.valueOf(SecurityUtils.currentUserId());
        } catch (Exception e) {
            return "anonymous";
        }
    }

    private String clientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return "unknown";
            }
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            String remote = request.getRemoteAddr();
            return remote == null ? "unknown" : remote;
        } catch (Exception e) {
            return "unknown";
        }
    }

    private String loginUsername(Object[] args) {
        if (args != null && args.length > 0 && args[0] instanceof LoginRequest login && login.username() != null) {
            return login.username().trim().toLowerCase();
        }
        return "unknown";
    }
}
