package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.config.BuildscapeClientConfig;
import com.kingodogo.buildscape.config.ConfigSetting;
import com.kingodogo.buildscape.platform.IPlatformAdapter;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.util.ComponentHelper;
import com.kingodogo.buildscape.world.ModGameRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.function.Consumer;

public class UpdateGameRulePacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "update_game_rule");

    private final String ruleName;
    private final boolean value;
    private final boolean isInt;
    private final int intValue;

    public UpdateGameRulePacket(String ruleName, boolean value) {
        this.ruleName = ruleName;
        this.value = value;
        this.isInt = false;
        this.intValue = 0;
    }

    public UpdateGameRulePacket(String ruleName, int intValue) {
        this.ruleName = ruleName;
        this.value = false;
        this.isInt = true;
        this.intValue = intValue;
    }

    public UpdateGameRulePacket(FriendlyByteBuf buffer) {
        this.ruleName = NetworkPacketLimits.readUtf(buffer, NetworkPacketLimits.MAX_RULE_NAME_LENGTH, "game rule name");
        this.value = buffer.readBoolean();
        this.isInt = buffer.isReadable() && buffer.readBoolean();
        this.intValue = (this.isInt && buffer.isReadable()) ? buffer.readVarInt() : 0;
    }

    public static UpdateGameRulePacket decode(FriendlyByteBuf buffer) {
        return new UpdateGameRulePacket(buffer);
    }

    @Override
    public CommonId getId() {
        return ID;
    }

    @Override
    public PacketDirection getDirection() {
        return PacketDirection.CLIENT_TO_SERVER;
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        NetworkPacketLimits.writeUtf(buffer, ruleName, NetworkPacketLimits.MAX_RULE_NAME_LENGTH, "game rule name");
        buffer.writeBoolean(value);
        buffer.writeBoolean(isInt);
        if (isInt) {
            buffer.writeVarInt(intValue);
        }
    }

    @Override
    public void handle(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)
                || !EditGuard.require(serverPlayer, ConfigSetting.WORLD_RULES)) {
            return;
        }
        if (!EditGuard.withinEditRate(serverPlayer)) {
            PacketFactory.sendToPlayer(serverPlayer, ModGameRules.snapshot(Services.PLATFORM.getEntityLevel(serverPlayer)));
            return;
        }
        if (isInt) {
            boolean saved;
            if ("pipeNetworkLimit".equals(ruleName)) {
                int clamped = Math.max(16, Math.min(1024, intValue));
                ModGameRules.setPipeNetworkLimit(clamped);
                saved = BuildscapeClientConfig.get().setMaxPipeNetworkSize(clamped);
            } else if ("homemakerCooldownMinutes".equals(ruleName)) {
                int clamped = Math.max(0, Math.min(240, intValue));
                ModGameRules.setHomemakerCooldownMinutes(clamped);
                saved = BuildscapeClientConfig.get().setHomemakerCooldownMinutes(clamped);
            } else if ("homemakerDespawnDelayMinutes".equals(ruleName)) {
                int clamped = Math.max(1, Math.min(60, intValue));
                ModGameRules.setHomemakerDespawnDelayMinutes(clamped);
                saved = BuildscapeClientConfig.get().setHomemakerDespawnDelayMinutes(clamped);
            } else {
                return;
            }
            PacketFactory.sendToAll(ModGameRules.snapshot(Services.PLATFORM.getEntityLevel(serverPlayer)));
            if (!saved) {
                Services.PLATFORM.sendActionBarMessage(serverPlayer,
                        ComponentHelper.literal("BuildScape: Changes are active but could not be saved: "
                                + BuildscapeClientConfig.get().getSaveFailureReason()));
            }
            return;
        }
        applyBooleanRuleAndSync(serverPlayer, this.ruleName, this.value, Services.PLATFORM, PacketFactory::sendToAll);
    }

    static void applyBooleanRuleAndSync(
            ServerPlayer serverPlayer,
            String ruleName,
            boolean value,
            IPlatformAdapter platform,
            Consumer<CommonPacket> broadcaster) {
        platform.updateGameRule(serverPlayer, ruleName, value);
        broadcaster.accept(ModGameRules.snapshot(platform.getEntityLevel(serverPlayer), platform));
    }

    public String getRuleName() {
        return ruleName;
    }

    public boolean getValue() {
        return value;
    }
}
