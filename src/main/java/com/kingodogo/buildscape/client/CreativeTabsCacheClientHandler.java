package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.Minecraft;

/**
 * Client-only half of {@code PlayerUnlockManager.invalidateCreativeTabsCache()}. Kept out of the common class so
 * dedicated servers never have to load or verify {@code net.minecraft.client} types.
 */
public final class CreativeTabsCacheClientHandler {

    private CreativeTabsCacheClientHandler() {}

    public static void invalidate() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        mc.execute(() -> {
            try {
                // Compiled path first: CACHED_PARAMETERS has an obfuscated name in intermediary/SRG runtimes.
                if (Services.PLATFORM.invalidateCreativeTabsCache()) return;
            } catch (Throwable t) {
                BuildscapeCommon.LOGGER.debug("Buildscape: creative tab refresh failed", t);
            }
            try {
                Class<?> tabsClass = Class.forName("net.minecraft.world.item.CreativeModeTabs");
                java.lang.reflect.Field f = tabsClass.getDeclaredField("CACHED_PARAMETERS");
                f.setAccessible(true);
                f.set(null, null);
            } catch (Throwable t) {
                BuildscapeCommon.LOGGER.debug("Buildscape: reflective creative tab cache reset unavailable", t);
            }
        });
    }
}
