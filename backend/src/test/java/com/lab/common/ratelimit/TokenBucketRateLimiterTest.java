package com.lab.common.ratelimit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenBucketRateLimiterTest {

    private final TokenBucketRateLimiter limiter = new TokenBucketRateLimiter();

    @Test
    @DisplayName("令牌桶：初始可一次消费 limit 个令牌，之后拒绝")
    void burstUpToLimitThenReject() {
        long now = 1_000_000_000L;
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.tryAcquireAt("k", 5, 60, now));
        }
        assertFalse(limiter.tryAcquireAt("k", 5, 60, now));
    }

    @Test
    @DisplayName("令牌桶：窗口过去后按速率补充令牌")
    void refillAtWindow() {
        long now = 1_000_000_000L;
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.tryAcquireAt("k", 5, 60, now));
        }
        assertFalse(limiter.tryAcquireAt("k", 5, 60, now));
        // 60 秒后补满 5 个令牌，可以再次突发消费完
        long afterWindow = now + 60L * 1_000_000_000L;
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.tryAcquireAt("k", 5, 60, afterWindow));
        }
        assertFalse(limiter.tryAcquireAt("k", 5, 60, afterWindow));
        // 只过了 1 秒（速率 5/60 ≈ 0.083 个/秒），还没攒够 1 个令牌
        assertFalse(limiter.tryAcquireAt("k", 5, 60, afterWindow + 1_000_000_000L));
    }

    @Test
    @DisplayName("令牌桶：不同 key 互不影响")
    void differentKeysIsolated() {
        long now = 1_000_000_000L;
        for (int i = 0; i < 3; i++) {
            assertTrue(limiter.tryAcquireAt("a", 3, 60, now));
        }
        assertFalse(limiter.tryAcquireAt("a", 3, 60, now));
        assertTrue(limiter.tryAcquireAt("b", 3, 60, now));
    }

    @Test
    @DisplayName("令牌桶：limit/window 非法时直接放行（避免配置错误误伤业务）")
    void invalidConfigPassesThrough() {
        assertTrue(limiter.tryAcquireAt("k", 0, 60, 1L));
        assertTrue(limiter.tryAcquireAt("k", 5, 0, 1L));
    }

    @Test
    @DisplayName("令牌桶：reset 清空所有桶")
    void resetClears() {
        long now = 1_000_000_000L;
        assertTrue(limiter.tryAcquireAt("k", 1, 60, now));
        assertFalse(limiter.tryAcquireAt("k", 1, 60, now));
        limiter.reset();
        assertTrue(limiter.tryAcquireAt("k", 1, 60, now));
    }
}
