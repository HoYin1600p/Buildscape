package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.command.BuildscapeCommands;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class NeoForgeGameplayEvents {
    private NeoForgeGameplayEvents() {}

    public static void register() {
        AdvancementEvents.configure(new LoaderAdvancementAccess());
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerEvent.BreakSpeed event) -> event.setNewSpeed(
                com.kingodogo.buildscape.block.LeafMiningSpeed.adjust(event.getEntity(), event.getState(), event.getNewSpeed())));

        bus.addListener(LoaderWandererTrades::register);
        bus.addListener((net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                var id = event.getAdvancement().id();
                AdvancementEvents.onAdvancementEarned(player,
                        new com.kingodogo.buildscape.util.CommonId(id.getNamespace(), id.getPath()));
            }
        });
        bus.addListener((RegisterCommandsEvent event) -> BuildscapeCommands.register(event.getDispatcher()));
        bus.addListener(NeoForgeGameplayEvents::rightClickBlock);
        bus.addListener(NeoForgeGameplayEvents::rightClickItem);
        bus.addListener(NeoForgeGameplayEvents::entityInteract);
        bus.addListener(NeoForgeGameplayEvents::entityInteractSpecific);
        bus.addListener((PlayerInteractEvent.LeftClickBlock event) -> {
            InteractionResult result = ModCommonEvents.onLeftClickBlock(event.getEntity(), event.getLevel(), event.getPos());
            if (result != InteractionResult.PASS) {
                event.setCanceled(true);
            }
        });
        bus.addListener((BlockEvent.EntityPlaceEvent event) -> {
            if (com.kingodogo.buildscape.platform.NeoForgePlatformAdapter.ROTATION_PROBE.get()) return;
            if (event.getLevel() instanceof Level level) {
                Player placer = event.getEntity() instanceof Player player ? player : null;
                // Cancel instead of removing the block: the loader then restores the replaced blocks and
                // the exact held stack (count and data), so a locked reward costs the player nothing.
                if (ModCommonEvents.shouldBlockPlacement(level, event.getPos(), event.getPlacedBlock(), placer)) {
                    event.setCanceled(true);
                    return;
                }
                ModCommonEvents.onBlockPlaced(level, event.getPos(), event.getPlacedBlock(), placer);
            }
        });
        bus.addListener((LivingDeathEvent event) -> ModCommonEvents.onLivingDeath(event.getEntity(), event.getSource()));
        bus.addListener((PlayerEvent.ItemCraftedEvent event) ->
                ModCommonEvents.onItemCrafted(event.getEntity(), event.getCrafting(), event.getInventory()));
        bus.addListener((LivingEntityUseItemEvent.Finish event) -> ModCommonEvents.onItemUseFinish(event.getEntity(), event.getItem()));
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) ModCommonEvents.onPlayerJoin(player);
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) ModCommonEvents.onPlayerLeave(player);
        });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) ModCommonEvents.onPlayerChangedDimension(player);
        });
        bus.addListener((PlayerEvent.Clone event) -> ModCommonEvents.onPlayerClone(event.getOriginal(), event.getEntity()));
        bus.addListener((PlayerWakeUpEvent event) -> StrawBedHandler.onPlayerWakeUp(event.getEntity()));
        bus.addListener((PlayerSetSpawnEvent event) -> {
            if (StrawBedHandler.shouldCancelSpawn(event.getEntity(), event.getNewSpawn())) event.setCanceled(true);
        });
        bus.addListener((EntityMobGriefingEvent event) -> {
            var entity = event.getEntity();
            if (entity == null) return;
            if (ModCommonEvents.isMobGriefingDisabled(entity, Services.PLATFORM.getEntityLevel(entity))) {
                event.setCanGrief(false);
            }
        });
        bus.addListener((net.neoforged.neoforge.event.entity.player.BonemealEvent event) -> {
            if (event.isCanceled()) return;
            if (event.getLevel().getBlockState(event.getPos()).is(net.minecraft.world.level.block.Blocks.PODZOL)
                    && event.getLevel().isEmptyBlock(event.getPos().above())) {
                if (!event.getLevel().isClientSide()) {
                    event.getLevel().setBlock(event.getPos().above(),
                            Services.PLATFORM.getBlock(new com.kingodogo.buildscape.util.CommonId(
                                    "buildscape", "white_haze_bush")).defaultBlockState(), 3);
                    // A cancelled event skips the vanilla consumption, dispensers included.
                    var player = event.getPlayer();
                    if (player == null || !player.getAbilities().instabuild) event.getStack().shrink(1);
                }
                event.setSuccessful(true);
            }
        });
        bus.addListener(NeoForgeGameplayEvents::anvilUpdate);
        bus.addListener((EntityJoinLevelEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity item
                    && FrostRoseDropHandler.shouldCancelItemSpawn(item)) {
                event.setCanceled(true);
                return;
            }
            ItemFrameParticleHandler.onEntityJoin(event.getEntity(), event.getLevel());
        });
        bus.addListener((EntityLeaveLevelEvent event) -> ItemFrameParticleHandler.onEntityLeave(event.getEntity(), event.getLevel()));
        bus.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                ModCommonEvents.onLevelUnload(level);
                com.kingodogo.buildscape.block.EyeblossomTransitionHandler.onWorldUnload(level);
            }
        });
        bus.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) com.kingodogo.buildscape.block.EyeblossomTransitionHandler.onWorldTick(level);
        });
        bus.addListener((net.neoforged.neoforge.event.level.ChunkEvent.Load event) -> {
            if (event.getLevel() instanceof ServerLevel level
                    && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
                com.kingodogo.buildscape.block.EyeblossomTransitionHandler.onChunkLoad(level, chunk);
            }
        });
        bus.addListener((net.neoforged.neoforge.event.level.ChunkEvent.Unload event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                com.kingodogo.buildscape.block.EyeblossomTransitionHandler.onChunkUnload(level, event.getChunk().getPos());
            }
        });
        bus.addListener((ServerStartedEvent event) -> ModCommonEvents.onServerStarted(event.getServer()));
        bus.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent event) -> ModCommonEvents.onServerStopping());
        bus.addListener((ServerTickEvent.Post event) -> { ModCommonEvents.onServerTick(event.getServer()); com.kingodogo.buildscape.world.ModGameRules.syncIfChanged(event.getServer().overworld()); });
    }

    private static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        InteractionResult result = ModCommonEvents.onRightClickBlock(event.getEntity(), event.getLevel(), event.getHand(), event.getPos(), event.getFace());
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private static void rightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity().isSpectator()) return;
        var held = event.getEntity().getItemInHand(event.getHand());
        boolean confetti = held.getItem() instanceof com.kingodogo.buildscape.item.ConfettiItem;
        if (confetti && event.getEntity().getCooldowns().isOnCooldown(held.getItem())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
            return;
        }
        var cooldownStack = confetti ? held.copy() : null;
        InteractionResult result = ModCommonEvents.onRightClickItem(event.getEntity(), event.getLevel(), event.getHand());
        if (confetti && result == InteractionResult.SUCCESS && !event.getLevel().isClientSide()) {
            event.getEntity().getCooldowns().addCooldown(cooldownStack.getItem(), 10);
        }
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private static void entityInteract(PlayerInteractEvent.EntityInteract event) {
        InteractionResult result = GoldenDandelionHandler.onEntityInteract(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
        if (result == InteractionResult.PASS) result = ModCommonEvents.onEntityInteract(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private static void entityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        // Only intercept ArmorStand here; other entities proceed through EntityInteract.
        if (!(event.getTarget() instanceof net.minecraft.world.entity.decoration.ArmorStand)) return;
        InteractionResult result = GoldenDandelionHandler.onEntityInteract(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
        if (result == InteractionResult.PASS) {
            result = ModCommonEvents.onEntityInteract(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
        }
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private static void anvilUpdate(AnvilUpdateEvent event) {
        var result = FestiveGlintAnvilHandler.processAnvil(event.getLeft(), event.getRight(), event.getName());
        if (result != null) {
            event.setOutput(result.output);
            event.setCost(result.cost);
            event.setMaterialCost(result.materialCost);
        }
    }
}
