package com.kingodogo.buildscape.rewards;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Per-UUID tokens that tie an async rewards-API callback to the fetch that started it. Each fetch takes a new token;
 * a callback whose token is no longer current (the player left, or a newer fetch started, for example after a
 * reconnect) must ignore its result.
 */
final class FetchGenerations {

    private final AtomicLong counter = new AtomicLong();
    private final Map<UUID, Long> current = new ConcurrentHashMap<>();

    /** Starts a fetch for {@code uuid} and returns its token; any older token for that UUID becomes stale. */
    long begin(UUID uuid) {
        long token = counter.incrementAndGet();
        current.put(uuid, token);
        return token;
    }

    /** True while {@code token} is the newest fetch for {@code uuid} and the player has not left. */
    boolean isCurrent(UUID uuid, long token) {
        Long latest = uuid == null ? null : current.get(uuid);
        return latest != null && latest == token;
    }

    /** Makes every token for {@code uuid} stale (the player left). */
    void end(UUID uuid) {
        if (uuid != null) {
            current.remove(uuid);
        }
    }
}
