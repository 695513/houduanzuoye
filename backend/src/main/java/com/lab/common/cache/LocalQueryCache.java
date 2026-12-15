package com.lab.common.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * 单机 TTL 查询缓存，覆盖缓存三件套：
 * <ul>
 *   <li><b>缓存穿透</b>：loader 返回 null 时也缓存「空值」（短 TTL），避免不存在的 id 反复打 DB；</li>
 *   <li><b>缓存击穿</b>：同一个 key 只允许一个线程回源（single-flight），其余线程等待同一结果；</li>
 *   <li><b>缓存雪崩</b>：TTL 带 ±10% 随机抖动，避免大批 key 同时过期。</li>
 * </ul>
 * 写入方通过 {@link #evictAll()} 主动失效（设备相关的写操作由 MyBatis 拦截器自动触发）。
 * 生产环境多实例部署时可替换为 Redis（见 docs/并发安全设计.md）。
 */
@Slf4j
@Component
public class LocalQueryCache {

    private static final Object NULL_SENTINEL = new Object();
    private static final int MAX_ENTRIES = 4096;
    /** 空值缓存的 TTL 上限，防止数据刚插入仍被空值挡住太久 */
    private static final long NULL_TTL_SECONDS = 5;

    private final ConcurrentHashMap<String, Entry> store = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CompletableFuture<Object>> inFlight = new ConcurrentHashMap<>();
    private final AtomicLong generation = new AtomicLong();

    public <T> T get(String key, long ttlSeconds, Supplier<T> loader) {
        long currentGeneration = generation.get();
        Entry entry = store.get(key);
        if (entry != null) {
            if (entry.expireAtNanos() > System.nanoTime()) {
                return unwrap(entry.value());
            }
            store.remove(key, entry);
        }

        CompletableFuture<Object> mine = new CompletableFuture<>();
        CompletableFuture<Object> existing = inFlight.putIfAbsent(key, mine);
        if (existing != null) {
            try {
                return unwrap(existing.join());
            } catch (CompletionException e) {
                if (e.getCause() instanceof RuntimeException re) {
                    throw re;
                }
                if (e.getCause() instanceof Error er) {
                    throw er;
                }
                throw new IllegalStateException(e.getCause());
            }
        }

        try {
            T loaded = loader.get();
            Object wrapped = loaded == null ? NULL_SENTINEL : loaded;
            long effectiveTtl = loaded == null ? Math.min(NULL_TTL_SECONDS, ttlSeconds) : ttlSeconds;
            long jitterNanos = (long) (effectiveTtl * 1_000_000_000L
                    * (0.9 + ThreadLocalRandom.current().nextDouble() * 0.2));
            // 回源期间如果缓存被整体失效（写操作已发生），就不要写回，避免把旧数据又塞进缓存
            if (generation.get() == currentGeneration) {
                if (store.size() >= MAX_ENTRIES) {
                    store.clear();
                }
                store.put(key, new Entry(wrapped, System.nanoTime() + jitterNanos));
            }
            mine.complete(wrapped);
            return loaded;
        } catch (RuntimeException | Error e) {
            mine.completeExceptionally(e);
            throw e;
        } finally {
            inFlight.remove(key, mine);
        }
    }

    public void evictAll() {
        generation.incrementAndGet();
        store.clear();
    }

    /** 测试用：查询当前缓存条目数 */
    int size() {
        return store.size();
    }

    @SuppressWarnings("unchecked")
    private <T> T unwrap(Object value) {
        return value == NULL_SENTINEL ? null : (T) value;
    }

    private record Entry(Object value, long expireAtNanos) {
    }
}
