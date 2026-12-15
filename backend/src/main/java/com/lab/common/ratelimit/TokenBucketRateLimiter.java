package com.lab.common.ratelimit;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 单机令牌桶限流器：
 * <ul>
 *   <li>每个 key 一个桶，容量 = limit，按 limit / windowSeconds 的速度匀速补充令牌；</li>
 *   <li>允许一定突发（最多一次消费掉整个桶），持续超速才会被拒；</li>
 *   <li>桶数量过多时清理长期空闲的桶，避免内存被随机 key 打爆。</li>
 * </ul>
 * 生产环境多实例部署时，把 {@link #tryAcquire(String, int, int)} 换成 Redis + Lua 脚本即可，
 * 注解与切面无需改动（详见 docs/并发安全设计.md）。
 */
@Slf4j
@Component
public class TokenBucketRateLimiter {

    private static final int CLEANUP_THRESHOLD = 4096;

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    public boolean tryAcquire(String key, int limit, int windowSeconds) {
        return tryAcquireAt(key, limit, windowSeconds, System.nanoTime());
    }

    /** 可注入时间点的版本，便于单元测试不 sleep 直接验证令牌补充 */
    boolean tryAcquireAt(String key, int limit, int windowSeconds, long nowNanos) {
        if (limit <= 0 || windowSeconds <= 0) {
            return true;
        }
        Bucket bucket = buckets.computeIfAbsent(key, k -> new Bucket(limit, nowNanos));
        synchronized (bucket) {
            long elapsed = nowNanos - bucket.lastRefillNanos;
            if (elapsed > 0) {
                double ratePerNano = (double) limit / (windowSeconds * 1_000_000_000L);
                bucket.tokens = Math.min(limit, bucket.tokens + elapsed * ratePerNano);
                bucket.lastRefillNanos = nowNanos;
            }
            if (bucket.tokens < 1.0) {
                return false;
            }
            bucket.tokens -= 1.0;
        }
        if (buckets.size() > CLEANUP_THRESHOLD) {
            cleanupIdle(nowNanos, windowSeconds);
        }
        return true;
    }

    private void cleanupIdle(long nowNanos, int windowSeconds) {
        long idleNanos = Math.max(60L, windowSeconds * 2L) * 1_000_000_000L;
        buckets.entrySet().removeIf(e -> {
            Bucket b = e.getValue();
            synchronized (b) {
                return nowNanos - b.lastRefillNanos > idleNanos;
            }
        });
    }

    /** 测试用：清空所有桶 */
    void reset() {
        buckets.clear();
    }

    private static final class Bucket {
        private double tokens;
        private long lastRefillNanos;

        private Bucket(int capacity, long nowNanos) {
            this.tokens = capacity;
            this.lastRefillNanos = nowNanos;
        }
    }
}
