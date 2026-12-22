package com.kingodogo.buildscape.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;

/** Server-safe profile name lookup; must not reference client classes. */
public final class PlayerProfileNames {

    private PlayerProfileNames() {}

    public static String get(Player player) {
        if (player == null) return null;
        try {
            GameProfile profile = player.getGameProfile();
            if (profile != null) {
                try {
                    Method getName = profile.getClass().getMethod("getName");
                    Object res = getName.invoke(profile);
                    if (res instanceof String s && !s.isBlank()) return s;
                } catch (NoSuchMethodException ignored) {
                }
                try {
                    Method name = profile.getClass().getMethod("name");
                    Object res = name.invoke(profile);
                    if (res instanceof String s && !s.isBlank()) return s;
                } catch (NoSuchMethodException ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return player.getName().getString();
    }
}
