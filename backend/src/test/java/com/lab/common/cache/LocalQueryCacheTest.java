package com.lab.common.cache;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocalQueryCacheTest {

    private final LocalQueryCache cache = new LocalQueryCache();

    @Test
    @DisplayName("缓存：命中后不再回源，evictAll 后重新回源")
    void hitAndEvict() {
        AtomicInteger loads = new AtomicInteger();
        var loader = (java.util.function.Supplier<String>) () -> "v" + loads.incrementAndGet();

        assertEquals("v1", cache.get("k1", 60, loader));
        assertEquals("v1", cache.get("k1", 60, loader));
        assertEquals(1, loads.get());

        cache.evictAll();
        assertEquals("v2", cache.get("k1", 60, loader));
        assertEquals(2, loads.get());
    }

    @Test
    @DisplayName("缓存穿透：回源结果为 null 时也缓存空值，短时间内不重复打 DB")
    void cachesNullValue() {
        AtomicInteger loads = new AtomicInteger();
        var loader = (java.util.function.Supplier<String>) () -> {
            loads.incrementAndGet();
            return null;
        };

        assertNull(cache.get("missing", 60, loader));
        assertNull(cache.get("missing", 60, loader));
        assertEquals(1, loads.get());
        assertEquals(1, cache.size());
    }

    @Test
    @DisplayName("缓存：loader 抛异常时不缓存，下次调用会重试")
    void exceptionNotCached() {
        AtomicInteger calls = new AtomicInteger();
        var loader = (java.util.function.Supplier<String>) () -> {
            if (calls.incrementAndGet() == 1) {
                throw new IllegalStateException("db down");
            }
            return "recovered";
        };

        assertThrows(IllegalStateException.class, () -> cache.get("k", 60, loader));
        assertEquals("recovered", cache.get("k", 60, loader));
        assertEquals(2, calls.get());
    }

    @Test
    @DisplayName("缓存击穿：并发回源同一 key 只执行一次 loader（single-flight）")
    void singleFlight() throws Exception {
        AtomicInteger loads = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        var loader = (java.util.function.Supplier<String>) () -> {
            loads.incrementAndGet();
            try {
                Thread.sleep(80);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return "shared";
        };

        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<String>> tasks = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                tasks.add(() -> {
                    start.await();
                    return cache.get("hot", 60, loader);
                });
            }
            List<Future<String>> futures = new ArrayList<>();
            for (Callable<String> task : tasks) {
                futures.add(pool.submit(task));
            }
            start.countDown();
            for (Future<String> future : futures) {
                assertEquals("shared", future.get(5, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, loads.get());
    }

    @Test
    @DisplayName("缓存雪崩防护：TTL 带随机抖动，过期后会重新回源")
    void expiryReloads() {
        AtomicInteger loads = new AtomicInteger();
        var loader = (java.util.function.Supplier<String>) () -> "v" + loads.incrementAndGet();
        // TTL=0：抖动后过期时间仍在“现在”附近（0*抖动=0），下一次必然重新回源
        cache.get("zero", 0, loader);
        String second = cache.get("zero", 0, loader);
        assertEquals("v2", second);
        assertEquals(2, loads.get());
    }
}
