package com.kingodogo.buildscape.block;

/**
 * Pure-Java count resolution for glass jar NBT payloads. Kept free of Minecraft
 * superclasses so headless client/cache-key tests can call it without registry bootstrap.
 */
public final class GlassJarCountHelper {

    private GlassJarCountHelper() {
    }

    /**
     * The jar count, 1 to 64. RealCount only extends the saved count, so it applies only while it still matches the
     * {@code count} or legacy byte {@code Count} tag; otherwise it is stale (data merge) and {@code savedCount} wins.
     */
    public static int resolveRealCount(int savedCount, int realCount, Integer count, Integer legacyCount) {
        boolean current = realCount > 0 && (count != null
                ? count == Math.min(realCount, 99) || count == realCount
                : legacyCount != null && (byte) realCount == legacyCount.byteValue());
        return Math.max(1, Math.min(64, current ? realCount : savedCount));
    }
}
