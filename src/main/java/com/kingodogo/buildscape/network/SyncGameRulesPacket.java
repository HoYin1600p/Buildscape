package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.world.ModGameRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

public class SyncGameRulesPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "sync_game_rules");

    public final boolean fastLeafDecay;
    public final boolean disableEndermanGriefing;
    public final boolean disableCreeperGriefing;
    public final boolean disableGhastGriefing;
    public final boolean cakeStacking;
    public final boolean waterBottleStacking;
    public final boolean cushionEntities;
    public final boolean flushOverlays;
    public final boolean flowerStacking;
    public final boolean stackedCakes;
    public final boolean chainClimbing;
    public final int pipeNetworkLimit;
    public final int homemakerCooldownMinutes;
    public final int homemakerDespawnDelayMinutes;

    public SyncGameRulesPacket(boolean fastLeafDecay, boolean disableEndermanGriefing,
                               boolean disableCreeperGriefing, boolean disableGhastGriefing,
                               boolean cakeStacking, boolean waterBottleStacking) {
        this(fastLeafDecay, disableEndermanGriefing, disableCreeperGriefing, disableGhastGriefing,
                cakeStacking, waterBottleStacking, true, true, false);
    }

    public SyncGameRulesPacket(boolean fastLeafDecay, boolean disableEndermanGriefing,
                               boolean disableCreeperGriefing, boolean disableGhastGriefing,
                               boolean cakeStacking, boolean waterBottleStacking,
                               boolean cushionEntities) {
        this(fastLeafDecay, disableEndermanGriefing, disableCreeperGriefing, disableGhastGriefing,
                cakeStacking, waterBottleStacking, cushionEntities, true, false);
    }

    public SyncGameRulesPacket(boolean fastLeafDecay, boolean disableEndermanGriefing,
                               boolean disableCreeperGriefing, boolean disableGhastGriefing,
                               boolean cakeStacking, boolean waterBottleStacking,
                               boolean cushionEntities, boolean flushOverlays) {
        this(fastLeafDecay, disableEndermanGriefing, disableCreeperGriefing, disableGhastGriefing,
                cakeStacking, waterBottleStacking, cushionEntities, flushOverlays, false);
    }

    public SyncGameRulesPacket(boolean fastLeafDecay, boolean disableEndermanGriefing,
                               boolean disableCreeperGriefing, boolean disableGhastGriefing,
                               boolean cakeStacking, boolean waterBottleStacking,
                               boolean cushionEntities, boolean flushOverlays, boolean flowerStacking) {
        this(fastLeafDecay, disableEndermanGriefing, disableCreeperGriefing, disableGhastGriefing,
                cakeStacking, waterBottleStacking, cushionEntities, flushOverlays, flowerStacking,
                true, true, 512, 30, 4);
    }

    public SyncGameRulesPacket(boolean fastLeafDecay, boolean disableEndermanGriefing,
                               boolean disableCreeperGriefing, boolean disableGhastGriefing,
                               boolean cakeStacking, boolean waterBottleStacking,
                               boolean cushionEntities, boolean flushOverlays, boolean flowerStacking,
                               boolean stackedCakes, boolean chainClimbing,
                               int pipeNetworkLimit, int homemakerCooldownMinutes) {
        this(fastLeafDecay, disableEndermanGriefing, disableCreeperGriefing, disableGhastGriefing,
                cakeStacking, waterBottleStacking, cushionEntities, flushOverlays, flowerStacking,
                stackedCakes, chainClimbing, pipeNetworkLimit, homemakerCooldownMinutes, 4);
    }

    public SyncGameRulesPacket(boolean fastLeafDecay, boolean disableEndermanGriefing,
                               boolean disableCreeperGriefing, boolean disableGhastGriefing,
                               boolean cakeStacking, boolean waterBottleStacking,
                               boolean cushionEntities, boolean flushOverlays, boolean flowerStacking,
                               boolean stackedCakes, boolean chainClimbing,
                               int pipeNetworkLimit, int homemakerCooldownMinutes,
                               int homemakerDespawnDelayMinutes) {
        this.fastLeafDecay = fastLeafDecay;
        this.disableEndermanGriefing = disableEndermanGriefing;
        this.disableCreeperGriefing = disableCreeperGriefing;
        this.disableGhastGriefing = disableGhastGriefing;
        this.cakeStacking = cakeStacking;
        this.waterBottleStacking = waterBottleStacking;
        this.cushionEntities = cushionEntities;
        this.flushOverlays = flushOverlays;
        this.flowerStacking = flowerStacking;
        this.stackedCakes = stackedCakes;
        this.chainClimbing = chainClimbing;
        this.pipeNetworkLimit = pipeNetworkLimit;
        this.homemakerCooldownMinutes = homemakerCooldownMinutes;
        this.homemakerDespawnDelayMinutes = homemakerDespawnDelayMinutes;
    }

    public SyncGameRulesPacket(FriendlyByteBuf buffer) {
        this.fastLeafDecay = buffer.readBoolean();
        this.disableEndermanGriefing = buffer.readBoolean();
        this.disableCreeperGriefing = buffer.readBoolean();
        this.disableGhastGriefing = buffer.readBoolean();
        this.cakeStacking = buffer.readBoolean();
        this.waterBottleStacking = buffer.readBoolean();
        this.cushionEntities = buffer.isReadable() ? buffer.readBoolean() : true;
        this.flushOverlays = buffer.isReadable() ? buffer.readBoolean() : true;
        this.flowerStacking = buffer.isReadable() ? buffer.readBoolean() : false;
        this.stackedCakes = buffer.isReadable() ? buffer.readBoolean() : true;
        this.chainClimbing = buffer.isReadable() ? buffer.readBoolean() : true;
        this.pipeNetworkLimit = buffer.isReadable() ? buffer.readVarInt() : 512;
        this.homemakerCooldownMinutes = buffer.isReadable() ? buffer.readVarInt() : 30;
        this.homemakerDespawnDelayMinutes = buffer.isReadable() ? buffer.readVarInt() : 4;
    }

    public static SyncGameRulesPacket decode(FriendlyByteBuf buffer) {
        return new SyncGameRulesPacket(buffer);
    }

    @Override
    public CommonId getId() {
        return ID;
    }

    @Override
    public PacketDirection getDirection() {
        return PacketDirection.SERVER_TO_CLIENT;
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        SyncGameRulesPacket state = ModGameRules.serverSnapshotOr(this);
        buffer.writeBoolean(state.fastLeafDecay);
        buffer.writeBoolean(state.disableEndermanGriefing);
        buffer.writeBoolean(state.disableCreeperGriefing);
        buffer.writeBoolean(state.disableGhastGriefing);
        buffer.writeBoolean(state.cakeStacking);
        buffer.writeBoolean(state.waterBottleStacking);
        buffer.writeBoolean(state.cushionEntities);
        buffer.writeBoolean(state.flushOverlays);
        buffer.writeBoolean(state.flowerStacking);
        buffer.writeBoolean(state.stackedCakes);
        buffer.writeBoolean(state.chainClimbing);
        buffer.writeVarInt(state.pipeNetworkLimit);
        buffer.writeVarInt(state.homemakerCooldownMinutes);
        buffer.writeVarInt(state.homemakerDespawnDelayMinutes);
    }

    @Override
    public void handle(Player player) {
        ModGameRules.clientFastLeafDecay = this.fastLeafDecay;
        ModGameRules.clientDisableEndermanGriefing = this.disableEndermanGriefing;
        ModGameRules.clientDisableCreeperGriefing = this.disableCreeperGriefing;
        ModGameRules.clientDisableGhastGriefing = this.disableGhastGriefing;
        ModGameRules.clientCakeStacking = this.cakeStacking;
        ModGameRules.clientWaterBottleStacking = this.waterBottleStacking;
        ModGameRules.clientCushionEntities = this.cushionEntities;
        ModGameRules.clientFlushOverlays = this.flushOverlays;
        ModGameRules.clientFlowerStacking = this.flowerStacking;
        ModGameRules.clientStackedCakes = this.stackedCakes;
        ModGameRules.clientChainClimbing = this.chainClimbing;
        ModGameRules.clientPipeNetworkLimit = this.pipeNetworkLimit;
        ModGameRules.clientHomemakerCooldownMinutes = this.homemakerCooldownMinutes;
        ModGameRules.clientHomemakerDespawnDelayMinutes = this.homemakerDespawnDelayMinutes;
        com.kingodogo.buildscape.block.CushionBlock.USE_CUSHION_ENTITIES = this.cushionEntities;
    }
}
