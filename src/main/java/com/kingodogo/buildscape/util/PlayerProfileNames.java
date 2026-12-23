package com.kingodogo.buildscape.util;

import com.kingodogo.buildscape.BuildscapeCommon;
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
                Method accessor = findNameAccessor(profile.getClass());
                if (accessor != null && accessor.invoke(profile) instanceof String s && !s.isBlank()) return s;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            BuildscapeCommon.LOGGER.debug("Falling back to player display name: {}", e.getMessage());
        }
        return player.getName().getString();
    }

    /** The profile accessor is getName() or name() depending on the authlib version. */
    private static Method findNameAccessor(Class<?> type) {
        for (Method method : type.getMethods()) {
            if (method.getParameterCount() == 0 && method.getReturnType() == String.class
                    && ("getName".equals(method.getName()) || "name".equals(method.getName()))) {
                return method;
            }
        }
        return null;
    }
}
