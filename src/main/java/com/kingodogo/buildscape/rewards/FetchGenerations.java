package com.kingodogo.buildscape.rewards;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Per-UUID tokens that tie an async rewards-API callback to the fetch that started it. A callback whose token is no
 * longer current (the player left, or reconnected and a new fetch started) must ignore its result. While a fetch is
 * in flight, a refresh or retry does not start another one, so repeated refresh requests cannot keep making the
 * running fetch's answer stale.
 */
final class FetchGenerations {

    /** Returned by {@link #beginIfIdle} when a fetch for the UUID is already in flight. */
    static final long NONE = 0L;

    private final AtomicLong counter = new AtomicLong();
    private final Map<UUID, Long> current = new ConcurrentHashMap<>();
    private final Map<UUID, Long> inFlight = new ConcurrentHashMap<>();

    /**
     * Starts a fetch for {@code uuid} unconditionally (a join, so a new connection) and returns its token; any older
     * token for that UUID becomes stale.
     */
    long begin(UUID uuid) {
        long token = counter.incrementAndGet();
        inFlight.put(uuid, token);
        current.put(uuid, token);
        return token;
    }

    /**
     * Starts a fetch for {@code uuid} only when none is in flight (a refresh or a retry) and returns its token, or
     * {@link #NONE} when one is already running; that fetch's answer then stays current.
     */
    long beginIfIdle(UUID uuid) {
        long token = counter.incrementAndGet();
        if (inFlight.putIfAbsent(uuid, token) != null) {
            return NONE;
        }
        current.put(uuid, token);
        return token;
    }

    /** Marks the fetch with {@code token} as finished, so a later refresh may start a new one. */
    void finish(UUID uuid, long token) {
        if (uuid != null) {
            inFlight.remove(uuid, token);
        }
    }

    /** True while {@code token} is the newest fetch for {@code uuid} and the player has not left. */
    boolean isCurrent(UUID uuid, long token) {
        Long latest = uuid == null ? null : current.get(uuid);
        return latest != null && latest == token;
    }

    /** Makes every token for {@code uuid} stale and forgets its in-flight fetch (the player left). */
    void end(UUID uuid) {
        if (uuid != null) {
            current.remove(uuid);
            inFlight.remove(uuid);
        }
    }
}
