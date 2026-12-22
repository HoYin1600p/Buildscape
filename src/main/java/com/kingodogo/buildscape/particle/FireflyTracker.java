package com.kingodogo.buildscape.particle;

import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
public final class FireflyTracker {
    public static final int MAX_IN_RANGE = 500;
    public static final double RANGE_SQUARED = 100.0D;
    // The particle engine can evict a particle without calling remove(); live ones update every tick.
    private static final long STALE_NANOS = 30_000_000_000L;
    private static final Map<Object, Entry> ACTIVE = new ConcurrentHashMap<>();
    // A long pause makes live particles look stale too, so dropped entries wait here for another update.
    private static final Map<Object, Entry> DROPPED = Collections.synchronizedMap(new WeakHashMap<>());

    private FireflyTracker() {}

    public static boolean canSpawn(Object level, double x, double y, double z) {
        int count = 0;
        long now = System.nanoTime();
        for (Iterator<Map.Entry<Object, Entry>> entries = ACTIVE.entrySet().iterator(); entries.hasNext(); ) {
            Map.Entry<Object, Entry> tracked = entries.next();
            Entry entry = tracked.getValue();
            if (now - entry.updated > STALE_NANOS) {
                DROPPED.put(tracked.getKey(), entry);
                entries.remove();
            } else if (entry.level == level && count < MAX_IN_RANGE) {
                double dx = entry.x - x, dy = entry.y - y, dz = entry.z - z;
                if (dx * dx + dy * dy + dz * dz <= RANGE_SQUARED) count++;
            }
        }
        return count < MAX_IN_RANGE;
    }

    public static void register(Object token, Object level, double x, double y, double z) {
        ACTIVE.put(token, new Entry(level, x, y, z));
    }

    public static void update(Object token, double x, double y, double z) {
        Entry entry = ACTIVE.get(token);
        if (entry == null) {
            entry = DROPPED.remove(token);
            if (entry == null) return;
            ACTIVE.put(token, entry);
        }
        entry.x = x; entry.y = y; entry.z = z; entry.updated = System.nanoTime();
    }

    public static void remove(Object token) { ACTIVE.remove(token); DROPPED.remove(token); }

    public static void clear() { ACTIVE.clear(); DROPPED.clear(); }

    private static final class Entry {
        private final Object level;
        private volatile double x, y, z;
        private volatile long updated = System.nanoTime();
        private Entry(Object level, double x, double y, double z) {
            this.level = level; this.x = x; this.y = y; this.z = z;
        }
    }
}
