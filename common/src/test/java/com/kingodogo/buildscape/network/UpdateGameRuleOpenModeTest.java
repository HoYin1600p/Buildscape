package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.TestBootstrap;
import com.kingodogo.buildscape.adapter.PlatformAdapterBase;
import com.kingodogo.buildscape.config.ConfigSetting;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.platform.IPlatformAdapter;
import com.kingodogo.buildscape.world.ModGameRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UpdateGameRuleOpenModeTest {
    @Test
    void openModeAllowsLevelZeroPlayersToEditWorldRules() {
        assertTrue(ConfigSetting.WORLD_RULES.canEdit(PillarParticleConfig.EditPermissionMode.OPEN, 0));
        assertFalse(ConfigSetting.WORLD_RULES.canEdit(PillarParticleConfig.EditPermissionMode.STANDARD, 0));
        assertFalse(ConfigSetting.WORLD_RULES.canEdit(PillarParticleConfig.EditPermissionMode.STANDARD, 2));
        assertFalse(ConfigSetting.WORLD_RULES.canEdit(PillarParticleConfig.EditPermissionMode.STRICT, 2));
        assertTrue(ConfigSetting.WORLD_RULES.canEdit(PillarParticleConfig.EditPermissionMode.STRICT, 4));
    }

    @Test
    void applyBooleanRuleAndSyncDelegatesUpdateAndBroadcastsSnapshot() {
        Object previousFastLeafDecay = ModGameRules.FAST_LEAF_DECAY;
        Object fastLeafDecayKey = previousFastLeafDecay != null ? previousFastLeafDecay : new Object();
        ModGameRules.FAST_LEAF_DECAY = fastLeafDecayKey;
        try {
            Map<Object, Boolean> rules = new HashMap<>();
            List<CommonPacket> sent = new ArrayList<>();
            IPlatformAdapter platform = (IPlatformAdapter) Proxy.newProxyInstance(
                    UpdateGameRuleOpenModeTest.class.getClassLoader(),
                    new Class<?>[]{IPlatformAdapter.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "hasPermission" -> false;
                        case "updateGameRule" -> {
                            if ("fastLeafDecay".equals(args[1])) {
                                rules.put(fastLeafDecayKey, (Boolean) args[2]);
                            }
                            yield null;
                        }
                        case "getGameRuleBoolean" -> rules.getOrDefault(args[1], (Boolean) args[2]);
                        case "getEntityLevel" -> null;
                        default -> defaultValue(method.getReturnType());
                    });

            assertTrue(ConfigSetting.WORLD_RULES.canEdit(PillarParticleConfig.EditPermissionMode.OPEN, 0));
            UpdateGameRulePacket.applyBooleanRuleAndSync(null, "fastLeafDecay", true, platform, sent::add);

            assertEquals(Boolean.TRUE, rules.get(fastLeafDecayKey));
            assertEquals(1, sent.size());
            assertInstanceOf(SyncGameRulesPacket.class, sent.get(0));
            assertTrue(((SyncGameRulesPacket) sent.get(0)).fastLeafDecay);
        } finally {
            ModGameRules.FAST_LEAF_DECAY = previousFastLeafDecay;
        }
    }

    @Test
    @Tag("needs-vanilla-minecraft")
    void platformUpdateGameRuleDoesNotRecheckOperatorPermission() throws Exception {
        TestBootstrap.initialize();
        Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
        theUnsafe.setAccessible(true);
        Unsafe unsafe = (Unsafe) theUnsafe.get(null);

        // The allocated level has no server, so updateGameRule returns right after looking it up.
        ServerPlayer player = (ServerPlayer) unsafe.allocateInstance(ServerPlayer.class);
        Field level = Entity.class.getDeclaredField("level");
        level.setAccessible(true);
        level.set(player, unsafe.allocateInstance(ServerLevel.class));

        assertDoesNotThrow(() -> new NoPermissionRecheckAdapter().updateGameRule(player, "fastLeafDecay", true));
    }

    /** Fails on a permission query; the other overrides only satisfy the abstract loader methods. */
    private static final class NoPermissionRecheckAdapter extends PlatformAdapterBase {
        @Override public boolean hasPermission(Player player, int permissionLevel) {
            throw new AssertionError("updateGameRule must not re-check OP permission");
        }
        @Override public Path getGameDir() { return Path.of("."); }
        @Override public String getModVersion() { return ""; }
        @Override public String getPlatformName() { return "test"; }
        @Override public boolean isModLoaded(String modId) { return false; }
        @Override public boolean isClient() { return false; }
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive() || type == void.class) return null;
        if (type == boolean.class) return false;
        if (type == char.class) return '\0';
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0f;
        if (type == double.class) return 0d;
        return 0;
    }
}
