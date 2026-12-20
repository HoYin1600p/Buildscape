package com.kingodogo.buildscape.rewards;

/**
 * The last rewards-API stateVersion this client knows. Writes hold one lock, so the if-unknown write cannot replace
 * a version another thread recorded in the meantime; reads stay lock-free through the volatile field.
 */
final class StateVersionTracker {

    private final Object lock = new Object();
    private volatile String known;

    /** The recorded version, or null when none is known. */
    String get() {
        return known;
    }

    /** Records {@code version} (ignored when blank). */
    void note(String version) {
        if (version == null || version.isBlank()) return;
        synchronized (lock) {
            known = version.trim();
        }
    }

    /** Records {@code version} only when none is known yet, so an older answer never replaces a newer one. */
    void noteIfUnknown(String version) {
        if (version == null || version.isBlank()) return;
        synchronized (lock) {
            if (known == null) {
                known = version.trim();
            }
        }
    }
}
