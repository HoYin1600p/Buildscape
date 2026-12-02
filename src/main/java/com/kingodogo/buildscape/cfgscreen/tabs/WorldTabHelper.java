package com.kingodogo.buildscape.cfgscreen.tabs;

import com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenRowWidgets;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.config.BuildscapeClientConfig;
import com.kingodogo.buildscape.config.CosmeticsConfig;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.UpdateGameRulePacket;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.world.ModGameRules;
import net.minecraft.client.gui.Font;
import net.minecraft.world.level.Level;

import java.util.UUID;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenHitTests.*;

/**
 * Renders and handles clicks for the World tab of {@link BuildScapeConfigScreen}.
 */
public final class WorldTabHelper {

    private WorldTabHelper() {}

    public static void renderRows(BuildScapeConfigScreen screen, Object graphics, Font font,
                                  int x, int startY, int w, int h, int gap,
                                  int clipY, int clipH, int mouseX, int mouseY, float alpha) {
        UUID playerUuid = screen.getPlayerUuid();
        Level level = screen.getLevel();

        boolean treeBreaker = CosmeticsConfig.get().getCreativeTreeBreaker(playerUuid);
        boolean shulkerPeek = CosmeticsConfig.get().getShulkerPreview(playerUuid);
        boolean cushionEntities = level != null
                ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.CUSHION_ENTITIES, ModGameRules.clientCushionEntities)
                : CosmeticsConfig.get().getCushionEntities(playerUuid);
        boolean flushOverlays = level != null
                ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.FLUSH_OVERLAYS, ModGameRules.clientFlushOverlays)
                : ModGameRules.clientFlushOverlays;
        boolean fastLeaves = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.FAST_LEAF_DECAY, ModGameRules.clientFastLeafDecay) : ModGameRules.clientFastLeafDecay;
        boolean endermanGrief = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.DISABLE_ENDERMAN_GRIEFING, ModGameRules.clientDisableEndermanGriefing) : ModGameRules.clientDisableEndermanGriefing;
        boolean creeperGrief = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.DISABLE_CREEPER_GRIEFING, ModGameRules.clientDisableCreeperGriefing) : ModGameRules.clientDisableCreeperGriefing;
        boolean ghastGrief = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.DISABLE_GHAST_GRIEFING, ModGameRules.clientDisableGhastGriefing) : ModGameRules.clientDisableGhastGriefing;
        boolean cakeStack = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.IS_CAKE_STACK, ModGameRules.clientCakeStacking) : ModGameRules.clientCakeStacking;
        boolean waterStack = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.IS_WATER_BOTTLE_STACK, ModGameRules.clientWaterBottleStacking) : ModGameRules.clientWaterBottleStacking;
        boolean stackedCakes = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.STACKED_CAKES, ModGameRules.clientStackedCakes) : ModGameRules.clientStackedCakes;
        boolean chainClimbing = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.CHAIN_CLIMBING, ModGameRules.clientChainClimbing) : ModGameRules.clientChainClimbing;
        int homemakerCooldown = ModGameRules.getHomemakerCooldownMinutes();
        int homemakerDespawnDelay = ModGameRules.getHomemakerDespawnDelayMinutes();
        int pipeLimit = ModGameRules.getPipeNetworkLimit();

        int curY = startY;

        screen.renderSectionDivider(graphics, font, x, curY, w, "Player Settings", alpha);
        curY += 14;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Creative Tree Breaker", "Break entire trees at once in Creative mode.", treeBreaker, mouseX, mouseY, alpha);
        curY += h + gap;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Shulker Box Preview", "Preview shulker box inventory contents on hover.", shulkerPeek, mouseX, mouseY, alpha);
        curY += h + gap;

        screen.renderSectionDivider(graphics, font, x, curY, w, "World Rules", alpha);
        curY += 14;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Cushion Entities", "Place cushions as seating entities on shaped surfaces.", cushionEntities, mouseX, mouseY, alpha);
        curY += h + gap;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Flush Overlays", "Make snow and moss overlays sit flush on slabs and stairs.", flushOverlays, mouseX, mouseY, alpha);
        curY += h + gap;

        if (com.kingodogo.buildscape.block.FlowerClusterBlock.FEATURE_ENABLED) {
            boolean flowerStacking = level != null
                    ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.FLOWER_STACKING, ModGameRules.clientFlowerStacking)
                    : ModGameRules.clientFlowerStacking;
            screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Flower Stacking", "Stack up to 4 different flowers into block quadrants.", flowerStacking, mouseX, mouseY, alpha);
            curY += h + gap;
        }

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Fast Leaf Decay", "Leaves decay rapidly when tree trunks are broken.", fastLeaves, mouseX, mouseY, alpha);
        curY += h + gap;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Disable Enderman Griefing", "Prevent Endermen from picking up or placing blocks.", endermanGrief, mouseX, mouseY, alpha);
        curY += h + gap;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Disable Creeper Griefing", "Prevent Creepers from destroying blocks when exploding.", creeperGrief, mouseX, mouseY, alpha);
        curY += h + gap;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Disable Ghast Griefing", "Prevent Ghast fireballs from destroying blocks.", ghastGrief, mouseX, mouseY, alpha);
        curY += h + gap;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Cake Stacking", "Allow cakes to stack up to 64 in player inventories.", cakeStack, mouseX, mouseY, alpha);
        curY += h + gap;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Placed Cake Stacking", "Allow cakes to stack up to 3 tiers when placed in the world.", stackedCakes, mouseX, mouseY, alpha);
        curY += h + gap;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Water Bottle Stacking", "Allow water bottles to stack up to 16 in player inventories.", waterStack, mouseX, mouseY, alpha);
        curY += h + gap;

        screen.renderConfigRowToggle(graphics, font, x, curY, w, h, clipY, clipH, "Chain Climbing", "Allow players to climb vertical vanilla and Buildscape chains.", chainClimbing, mouseX, mouseY, alpha);
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowCounter(graphics, font, x, curY, w, h, clipY, clipH,
                "Homemaker Cooldown", "Cooldown in minutes between Wandering Homemaker summons.",
                homemakerCooldown + "m", mouseX, mouseY, alpha);
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowCounter(graphics, font, x, curY, w, h, clipY, clipH,
                "Homemaker Despawn Delay", "Minutes before Wandering Homemaker despawns after all trades are taken.",
                homemakerDespawnDelay + "m", mouseX, mouseY, alpha);
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowCounter(graphics, font, x, curY, w, h, clipY, clipH,
                "Pipe Network Limit", "Maximum connected pipes per fluid network (default 512, max 1024).",
                String.valueOf(pipeLimit), mouseX, mouseY, alpha);
    }

    public static boolean handleClick(BuildScapeConfigScreen screen, double mouseX, double mouseY,
                                      int x, int curY, int w, int h, int gap, int clipY, int clipH) {
        UUID playerUuid = screen.getPlayerUuid();
        Level level = screen.getLevel();
        curY += 14;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            boolean val = !CosmeticsConfig.get().getCreativeTreeBreaker(playerUuid);
            CosmeticsConfig.get().setCreativeTreeBreaker(playerUuid, val);
            return true;
        }
        curY += h + gap;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            boolean val = !CosmeticsConfig.get().getShulkerPreview(playerUuid);
            CosmeticsConfig.get().setShulkerPreview(playerUuid, val);
            return true;
        }
        curY += h + gap;

        curY += 14;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!screen.requireConfigModificationAccess()) return true;
            boolean cur = level != null
                    ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.CUSHION_ENTITIES, ModGameRules.clientCushionEntities)
                    : CosmeticsConfig.get().getCushionEntities(playerUuid);
            boolean val = !cur;
            ModGameRules.clientCushionEntities = val;
            CosmeticsConfig.get().setCushionEntities(playerUuid, val);
            if (level != null) {
                PacketFactory.sendToServer(new UpdateGameRulePacket("cushionEntities", val));
            }
            return true;
        }
        curY += h + gap;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!screen.requireConfigModificationAccess()) return true;
            boolean cur = level != null
                    ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.FLUSH_OVERLAYS, ModGameRules.clientFlushOverlays)
                    : ModGameRules.clientFlushOverlays;
            boolean val = !cur;
            ModGameRules.clientFlushOverlays = val;
            if (level != null) {
                PacketFactory.sendToServer(new UpdateGameRulePacket("flushOverlays", val));
            }
            return true;
        }
        curY += h + gap;

        if (com.kingodogo.buildscape.block.FlowerClusterBlock.FEATURE_ENABLED) {
            if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
                if (!screen.requireConfigModificationAccess()) return true;
                boolean cur = level != null
                        ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.FLOWER_STACKING, ModGameRules.clientFlowerStacking)
                        : ModGameRules.clientFlowerStacking;
                boolean val = !cur;
                ModGameRules.clientFlowerStacking = val;
                if (level != null) {
                    PacketFactory.sendToServer(new UpdateGameRulePacket("flowerStacking", val));
                }
                return true;
            }
            curY += h + gap;
        }

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!screen.requireConfigModificationAccess()) return true;
            boolean cur = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.FAST_LEAF_DECAY, ModGameRules.clientFastLeafDecay) : ModGameRules.clientFastLeafDecay;
            ModGameRules.clientFastLeafDecay = !cur;
            PacketFactory.sendToServer(new UpdateGameRulePacket("fastLeafDecay", !cur));
            return true;
        }
        curY += h + gap;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!screen.requireConfigModificationAccess()) return true;
            boolean cur = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.DISABLE_ENDERMAN_GRIEFING, ModGameRules.clientDisableEndermanGriefing) : ModGameRules.clientDisableEndermanGriefing;
            ModGameRules.clientDisableEndermanGriefing = !cur;
            PacketFactory.sendToServer(new UpdateGameRulePacket("disableEndermanGriefing", !cur));
            return true;
        }
        curY += h + gap;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!screen.requireConfigModificationAccess()) return true;
            boolean cur = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.DISABLE_CREEPER_GRIEFING, ModGameRules.clientDisableCreeperGriefing) : ModGameRules.clientDisableCreeperGriefing;
            ModGameRules.clientDisableCreeperGriefing = !cur;
            PacketFactory.sendToServer(new UpdateGameRulePacket("disableCreeperGriefing", !cur));
            return true;
        }
        curY += h + gap;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!screen.requireConfigModificationAccess()) return true;
            boolean cur = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.DISABLE_GHAST_GRIEFING, ModGameRules.clientDisableGhastGriefing) : ModGameRules.clientDisableGhastGriefing;
            ModGameRules.clientDisableGhastGriefing = !cur;
            PacketFactory.sendToServer(new UpdateGameRulePacket("disableGhastGriefing", !cur));
            return true;
        }
        curY += h + gap;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!screen.requireConfigModificationAccess()) return true;
            boolean cur = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.IS_CAKE_STACK, ModGameRules.clientCakeStacking) : ModGameRules.clientCakeStacking;
            ModGameRules.clientCakeStacking = !cur;
            PacketFactory.sendToServer(new UpdateGameRulePacket("isCakeStack", !cur));
            return true;
        }
        curY += h + gap;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!screen.requireConfigModificationAccess()) return true;
            boolean cur = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.STACKED_CAKES, ModGameRules.clientStackedCakes) : ModGameRules.clientStackedCakes;
            ModGameRules.clientStackedCakes = !cur;
            PacketFactory.sendToServer(new UpdateGameRulePacket("stackedCakes", !cur));
            return true;
        }
        curY += h + gap;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!screen.requireConfigModificationAccess()) return true;
            boolean cur = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.IS_WATER_BOTTLE_STACK, ModGameRules.clientWaterBottleStacking) : ModGameRules.clientWaterBottleStacking;
            ModGameRules.clientWaterBottleStacking = !cur;
            PacketFactory.sendToServer(new UpdateGameRulePacket("isWaterbottleStack", !cur));
            return true;
        }
        curY += h + gap;

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!screen.requireConfigModificationAccess()) return true;
            boolean cur = level != null ? Services.PLATFORM.getGameRuleBoolean(level, ModGameRules.CHAIN_CLIMBING, ModGameRules.clientChainClimbing) : ModGameRules.clientChainClimbing;
            ModGameRules.clientChainClimbing = !cur;
            PacketFactory.sendToServer(new UpdateGameRulePacket("chainClimbing", !cur));
            return true;
        }
        curY += h + gap;

        int cooldownStep = checkCounterClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (cooldownStep != 0) {
            if (!screen.requireConfigModificationAccess()) return true;
            int next = Math.max(0, Math.min(240, ModGameRules.getHomemakerCooldownMinutes() + cooldownStep * 5));
            ModGameRules.setHomemakerCooldownMinutes(next);
            BuildscapeClientConfig.get().setHomemakerCooldownMinutes(next);
            if (level != null) {
                PacketFactory.sendToServer(new UpdateGameRulePacket("homemakerCooldownMinutes", next));
            }
            return true;
        }
        curY += h + gap;

        int despawnStep = checkCounterClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (despawnStep != 0) {
            if (!screen.requireConfigModificationAccess()) return true;
            int next = Math.max(1, Math.min(60, ModGameRules.getHomemakerDespawnDelayMinutes() + despawnStep));
            ModGameRules.setHomemakerDespawnDelayMinutes(next);
            BuildscapeClientConfig.get().setHomemakerDespawnDelayMinutes(next);
            if (level != null) {
                PacketFactory.sendToServer(new UpdateGameRulePacket("homemakerDespawnDelayMinutes", next));
            }
            return true;
        }
        curY += h + gap;

        int pipeStep = checkCounterClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (pipeStep != 0) {
            if (!screen.requireConfigModificationAccess()) return true;
            int next = Math.max(64, Math.min(1024, ModGameRules.getPipeNetworkLimit() + pipeStep * 64));
            ModGameRules.setPipeNetworkLimit(next);
            BuildscapeClientConfig.get().setMaxPipeNetworkSize(next);
            if (level != null) {
                PacketFactory.sendToServer(new UpdateGameRulePacket("pipeNetworkLimit", next));
            }
            return true;
        }
        return false;
    }
}
