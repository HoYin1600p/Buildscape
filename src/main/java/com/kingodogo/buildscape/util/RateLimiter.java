package com.kingodogo.buildscape.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-key token bucket: each key may use up to {@code burst} permits at once and earns one permit back every
 * {@code refillIntervalMs}. Pure logic with an explicit clock so it can be tested without a running game.
 * Use {@code burst = 1} for a plain cooldown.
 */
public final class RateLimiter<K> {

    private static final int MAX_KEYS = 4096;

    private final int burst;
    private final long refillIntervalMs;
    private final Map<K, Bucket> buckets = new ConcurrentHashMap<>();

    private static final class Bucket {
        double tokens;
        long lastMs;
    }

    public RateLimiter(int burst, long refillIntervalMs) {
        if (burst < 1) throw new IllegalArgumentException("burst must be at least 1");
        if (refillIntervalMs < 1) throw new IllegalArgumentException("refillIntervalMs must be at least 1");
        this.burst = burst;
        this.refillIntervalMs = refillIntervalMs;
    }

    /** Uses one permit for {@code key} at time {@code nowMs}; false (and nothing used) when none is available. */
    public boolean tryAcquire(K key, long nowMs) {
        if (key == null) return false;
        if (buckets.size() >= MAX_KEYS && !buckets.containsKey(key)) prune(nowMs);
        Bucket bucket = buckets.computeIfAbsent(key, k -> {
            Bucket fresh = new Bucket();
            fresh.tokens = burst;
            fresh.lastMs = nowMs;
            return fresh;
        });
        synchronized (bucket) {
            long elapsed = Math.max(0L, nowMs - bucket.lastMs);
            bucket.tokens = Math.min(burst, bucket.tokens + (double) elapsed / refillIntervalMs);
            bucket.lastMs = Math.max(bucket.lastMs, nowMs);
            if (bucket.tokens < 1.0) return false;
            bucket.tokens -= 1.0;
            return true;
        }
    }

    public boolean tryAcquire(K key) {
        return tryAcquire(key, System.currentTimeMillis());
    }

    public void forget(K key) {
        if (key != null) buckets.remove(key);
    }

    public void clear() {
        buckets.clear();
    }

    /** Drops buckets that have fully refilled; they behave exactly like a new key. */
    private void prune(long nowMs) {
        buckets.entrySet().removeIf(entry -> {
            Bucket bucket = entry.getValue();
            synchronized (bucket) {
                return bucket.tokens + (double) Math.max(0L, nowMs - bucket.lastMs) / refillIntervalMs >= burst;
            }
        });
        if (buckets.size() >= MAX_KEYS) buckets.clear();
    }
}
