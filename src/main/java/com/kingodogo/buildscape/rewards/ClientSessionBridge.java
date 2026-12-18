package com.kingodogo.buildscape.rewards;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.platform.Services;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Reflection-backed bridge for Mojang session authentication and profile inspection across MC 1.18.2–26.4.
 */
public final class ClientSessionBridge {

    private ClientSessionBridge() {}

    private static volatile String lastJoinError = null;

    public static String getLastJoinError() {
        return lastJoinError;
    }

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
        lastJoinError = null;
        if (!Services.PLATFORM.isClient() || serverId == null || serverId.isBlank()) {
            lastJoinError = "Not on client or invalid challenge.";
            return false;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            User user = mc.getUser();
            if (user == null) {
                lastJoinError = "No active Minecraft user session.";
                return false;
            }
            String accessToken = user.getAccessToken();
            if (accessToken == null || accessToken.isBlank() || "0".equals(accessToken)) {
                lastJoinError = "Offline/dev session (no Mojang access token). Log into a valid Minecraft account.";
                BuildscapeCommon.LOGGER.warn("Buildscape Insider Rewards: No valid Mojang access token in current session.");
                return false;
            }

            Object sessionService = resolveSessionService(mc);
            if (sessionService == null) {
                lastJoinError = "Could not resolve MinecraftSessionService.";
                BuildscapeCommon.LOGGER.warn("Buildscape Insider Rewards: Could not resolve MinecraftSessionService.");
                return false;
            }

            UUID profileId = PlayerUnlockManager.parseUuid(Services.PLATFORM.getCurrentUserUuid());
            // Try 1.20.4+ / 26.x signature: joinServer(UUID, String, String)
            Method joinByUuid = findMethod(sessionService.getClass(), "joinServer", UUID.class, String.class, String.class);
            if (joinByUuid != null && profileId != null) {
                joinByUuid.setAccessible(true);
                joinByUuid.invoke(sessionService, profileId, accessToken, serverId);
                return true;
            }

            // Fallback to 1.18.2–1.20.2 signature: joinServer(GameProfile, String, String)
            GameProfile profile = resolveUserGameProfile(user, profileId);
            Method joinByProfile = findMethod(sessionService.getClass(), "joinServer", GameProfile.class, String.class, String.class);
            if (profile != null && joinByProfile != null) {
                joinByProfile.setAccessible(true);
                joinByProfile.invoke(sessionService, profile, accessToken, serverId);
                return true;
            }

            lastJoinError = "No compatible joinServer method found on " + sessionService.getClass().getSimpleName();
        } catch (InvocationTargetException ite) {
            Throwable cause = ite.getCause() != null ? ite.getCause() : ite;
            lastJoinError = "Mojang joinServer failed: " + cause.getClass().getSimpleName()
                    + (cause.getMessage() != null ? " (" + cause.getMessage() + ")" : "");
            BuildscapeCommon.LOGGER.warn("Buildscape Insider Rewards: joinServer failed: {}", cause.toString());
        } catch (Throwable t) {
            lastJoinError = "Mojang joinServer failed: " + t.getClass().getSimpleName()
                    + (t.getMessage() != null ? " (" + t.getMessage() + ")" : "");
            BuildscapeCommon.LOGGER.warn("Buildscape Insider Rewards: joinServer failed: {}", t.toString());
        }
        return false;
    }

    private static Method findMethod(Class<?> type, String name, Class<?>... params) {
        Class<?> cur = type;
        while (cur != null) {
            try {
                return cur.getMethod(name, params);
            } catch (NoSuchMethodException ignored) {
            }
            for (Class<?> iface : cur.getInterfaces()) {
                try {
                    return iface.getMethod(name, params);
                } catch (NoSuchMethodException ignored) {
                }
            }
            cur = cur.getSuperclass();
        }
        return null;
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
        // Compiled lookup first: the reflective names below only exist in Mojang-named runtimes.
        try {
            Object res = Services.PLATFORM.getMinecraftSessionService();
            if (res != null) return res;
        } catch (Throwable ignored) {
        }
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
