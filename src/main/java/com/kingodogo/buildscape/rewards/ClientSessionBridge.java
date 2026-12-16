package com.kingodogo.buildscape.rewards;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.platform.Services;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Reflection-backed bridge for Mojang session authentication and profile inspection across MC 1.18.2–26.4.
 */
public final class ClientSessionBridge {

    private ClientSessionBridge() {}

    public static String getCurrentUserName() {
        if (!Services.PLATFORM.isClient()) return null;
        try {
            User user = Minecraft.getInstance().getUser();
            return user != null ? user.getName() : null;
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean joinSessionServer(String serverId) {
        if (!Services.PLATFORM.isClient() || serverId == null || serverId.isBlank()) {
            return false;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            User user = mc.getUser();
            if (user == null) {
                return false;
            }
            String accessToken = user.getAccessToken();
            if (accessToken == null || accessToken.isBlank() || "0".equals(accessToken)) {
                BuildscapeCommon.LOGGER.warn("DGA Codes: No valid Mojang access token in current session.");
                return false;
            }

            Object sessionService = resolveSessionService(mc);
            if (sessionService == null) {
                BuildscapeCommon.LOGGER.warn("DGA Codes: Could not resolve MinecraftSessionService.");
                return false;
            }

            UUID profileId = PlayerUnlockManager.parseUuid(Services.PLATFORM.getCurrentUserUuid());
            // Try 1.20.4+ signature: joinServer(UUID, String, String)
            try {
                Method joinByUuid = sessionService.getClass().getMethod("joinServer", UUID.class, String.class, String.class);
                if (profileId != null) {
                    joinByUuid.invoke(sessionService, profileId, accessToken, serverId);
                    return true;
                }
            } catch (NoSuchMethodException ignored) {
            }

            // Fallback to 1.18.2–1.20.2 signature: joinServer(GameProfile, String, String)
            GameProfile profile = resolveUserGameProfile(user, profileId);
            if (profile != null) {
                Method joinByProfile = sessionService.getClass().getMethod("joinServer", GameProfile.class, String.class, String.class);
                joinByProfile.invoke(sessionService, profile, accessToken, serverId);
                return true;
            }
        } catch (Throwable t) {
            BuildscapeCommon.LOGGER.warn("DGA Codes: joinServer failed: {}", t.getMessage());
        }
        return false;
    }

    public static String getPlayerProfileName(Player player) {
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

    private static Object resolveSessionService(Minecraft mc) {
        try {
            Method m = mc.getClass().getMethod("getMinecraftSessionService");
            Object res = m.invoke(mc);
            if (res != null) return res;
        } catch (Throwable ignored) {
        }
        try {
            Method servicesMethod = mc.getClass().getMethod("services");
            Object servicesObj = servicesMethod.invoke(mc);
            if (servicesObj != null) {
                Method sessionMethod = servicesObj.getClass().getMethod("sessionService");
                Object res = sessionMethod.invoke(servicesObj);
                if (res != null) return res;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static GameProfile resolveUserGameProfile(User user, UUID profileId) {
        try {
            Method m = user.getClass().getMethod("getGameProfile");
            Object res = m.invoke(user);
            if (res instanceof GameProfile gp) return gp;
        } catch (Throwable ignored) {
        }
        if (profileId != null && user.getName() != null) {
            return new GameProfile(profileId, user.getName());
        }
        return null;
    }
}
