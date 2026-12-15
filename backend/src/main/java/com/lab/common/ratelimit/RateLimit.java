package com.lab.common.ratelimit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口限流注解：标注在 Controller 方法上，由 {@link RateLimitAspect} 用令牌桶执行。
 * 超限时统一返回 HTTP 429 + 业务码 1006（RATE_LIMITED）。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /** 时间窗口内允许的平均请求数（同时也是桶容量，决定允许的突发量） */
    int limit() default 10;

    /** 时间窗口（秒）：每窗口最多补充 limit 个令牌 */
    int windowSeconds() default 60;

    /** 限流维度 */
    RateLimitKey key() default RateLimitKey.USER;
}
