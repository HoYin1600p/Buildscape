package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.command.BuildscapeCommands;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.TickEvent;

public final class ForgeGameplayEvents {
    private ForgeGameplayEvents() {}

    public static void register() {
        AdvancementEvents.configure(new LoaderAdvancementAccess());
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener(com.kingodogo.buildscape.worldgen.ModBiomeModifications::onBiomeLoading);
        bus.addListener(LoaderWandererTrades::register);
        bus.addListener((net.minecraftforge.event.entity.player.AdvancementEvent event) -> {
            if (event.getPlayer() instanceof ServerPlayer player) {
                var id = event.getAdvancement().getId();
                AdvancementEvents.onAdvancementEarned(player,
                        new com.kingodogo.buildscape.util.CommonId(id.getNamespace(), id.getPath()));
            }
        });
        bus.addListener((RegisterCommandsEvent event) -> BuildscapeCommands.register(event.getDispatcher()));
        bus.addListener(ForgeGameplayEvents::rightClickBlock);
        bus.addListener(ForgeGameplayEvents::rightClickItem);
        bus.addListener(ForgeGameplayEvents::entityInteract);
        bus.addListener(ForgeGameplayEvents::entityInteractSpecific);
        bus.addListener((PlayerInteractEvent.LeftClickBlock event) -> {
            InteractionResult result = ModCommonEvents.onLeftClickBlock(event.getPlayer(), event.getWorld(), event.getPos());
            if (result != InteractionResult.PASS) {
                event.setCanceled(true);
            }
        });
        bus.addListener((BlockEvent.EntityPlaceEvent event) -> {
            if (com.kingodogo.buildscape.platform.ForgePlatformAdapter.isProbingRotation()
                    || com.kingodogo.buildscape.platform.ForgePlatformAdapter.isSyntheticHammerEvent(event)) return;
            if (event.getWorld() instanceof Level level) {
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
        bus.addListener((LivingDeathEvent event) -> livingDeath(event));
        // Lowest priority: catalysts only charge from deaths no other mod cancelled.
        bus.addListener(EventPriority.LOWEST, (LivingDeathEvent event) -> {
            if (!event.isCanceled()) {
                com.kingodogo.buildscape.block.SculkCatalystHandler.onDeath(event.getEntityLiving(), event.getSource());
            }
        });
        bus.addListener(EventPriority.LOWEST, (LivingExperienceDropEvent event) -> {
            if (!event.isCanceled()) {
                event.setDroppedExperience(com.kingodogo.buildscape.block.SculkCatalystHandler.experienceToDrop(
                        event.getEntityLiving(), event.getDroppedExperience()));
            }
        });
        bus.addListener(EventPriority.HIGHEST, (PlayerEvent.BreakSpeed event) -> event.setNewSpeed(
                com.kingodogo.buildscape.block.LeafMiningSpeed.adjust(event.getPlayer(), event.getState(), event.getNewSpeed())));
        bus.addListener(LoaderStewRecipes::crafted);
        bus.addListener((LivingEntityUseItemEvent.Finish event) -> ModCommonEvents.onItemUseFinish(event.getEntityLiving(), event.getItem()));
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getPlayer() instanceof ServerPlayer player) ModCommonEvents.onPlayerJoin(player);
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getPlayer() instanceof ServerPlayer player) ModCommonEvents.onPlayerLeave(player);
        });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getPlayer() instanceof ServerPlayer player) ModCommonEvents.onPlayerChangedDimension(player);
        });
        bus.addListener((PlayerEvent.Clone event) -> ModCommonEvents.onPlayerClone(event.getOriginal(), event.getPlayer()));
        bus.addListener((PlayerWakeUpEvent event) -> StrawBedHandler.onPlayerWakeUp(event.getPlayer()));
        bus.addListener((PlayerSetSpawnEvent event) -> {
            if (StrawBedHandler.shouldCancelSpawn(event.getPlayer(), event.getNewSpawn())) event.setCanceled(true);
        });
        bus.addListener((EntityMobGriefingEvent event) -> {
            var entity = event.getEntity();
            if (entity == null) return;
            if (ModCommonEvents.isMobGriefingDisabled(entity, Services.PLATFORM.getEntityLevel(entity))) {
                event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
            }
        });
        bus.addListener(ForgeGameplayEvents::anvilUpdate);
        bus.addListener((EntityJoinWorldEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity item
                    && FrostRoseDropHandler.shouldCancelItemSpawn(item)) {
                event.setCanceled(true);
                return;
            }
            ItemFrameParticleHandler.onEntityJoin(event.getEntity(), event.getWorld());
        });
        bus.addListener((EntityLeaveWorldEvent event) -> ItemFrameParticleHandler.onEntityLeave(event.getEntity(), event.getWorld()));
        bus.addListener((WorldEvent.Unload event) -> {
            if (event.getWorld() instanceof ServerLevel level) {
                ModCommonEvents.onLevelUnload(level);
                com.kingodogo.buildscape.block.EyeblossomTransitionHandler.onWorldUnload(level);
            }
        });
        bus.addListener((TickEvent.WorldTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && event.world instanceof ServerLevel level) {
                com.kingodogo.buildscape.block.EyeblossomTransitionHandler.onWorldTick(level);
            }
        });
        bus.addListener((net.minecraftforge.event.world.ChunkEvent.Load event) -> {
            if (event.getWorld() instanceof ServerLevel level
                    && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
                com.kingodogo.buildscape.block.EyeblossomTransitionHandler.onChunkLoad(level, chunk);
            }
        });
        bus.addListener((net.minecraftforge.event.world.ChunkEvent.Unload event) -> {
            if (event.getWorld() instanceof ServerLevel level) {
                com.kingodogo.buildscape.block.EyeblossomTransitionHandler.onChunkUnload(level, event.getChunk().getPos());
            }
        });
        bus.addListener((ServerStartedEvent event) -> ModCommonEvents.onServerStarted(event.getServer()));
        bus.addListener((net.minecraftforge.event.server.ServerStoppingEvent event) -> ModCommonEvents.onServerStopping());
        bus.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END) return;
            var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                ModCommonEvents.onServerTick(server);
                com.kingodogo.buildscape.world.ModGameRules.syncIfChanged(server.overworld());
            }
        });
        bus.addListener((BlockEvent.BreakEvent event) -> {
            int experience = SculkExperienceLogic.experience(event.getPlayer(), event.getState(),
                    event.getPlayer().getMainHandItem());
            if (experience >= 0) event.setExpToDrop(experience);
        });
        // Lowest priority: protection mods get to cancel or deny before the bush is placed.
        bus.addListener(EventPriority.LOWEST, (net.minecraftforge.event.entity.player.BonemealEvent event) -> {
            if (event.isCanceled() || event.getResult() != net.minecraftforge.eventbus.api.Event.Result.DEFAULT) return;
            var level = event.getWorld();
            var above = event.getPos().above();
            if (!level.getBlockState(event.getPos()).is(net.minecraft.world.level.block.Blocks.PODZOL)
                    || !level.isInWorldBounds(above) || !level.isLoaded(above) || !level.isEmptyBlock(above)) return;
            var player = event.getPlayer();
            if (player != null && (!level.mayInteract(player, above)
                    || player instanceof ServerPlayer serverPlayer && !Services.PLATFORM.canRotateBlock(serverPlayer, above))) return;
            // Forge's bone meal hook consumes the item on ALLOW, so shrinking here would take two.
            if (level.isClientSide() || level.setBlock(above,
                    Services.PLATFORM.getBlock(new com.kingodogo.buildscape.util.CommonId(
                            "buildscape", "white_haze_bush")).defaultBlockState(), 3)) {
                event.setResult(net.minecraftforge.eventbus.api.Event.Result.ALLOW);
            }
        });
    }

    private static void livingDeath(LivingDeathEvent event) {
        ModCommonEvents.onLivingDeath(event.getEntityLiving(), event.getSource());
    }

    private static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        InteractionResult result = ModCommonEvents.onRightClickBlock(event.getPlayer(), event.getWorld(), event.getHand(), event.getPos(), event.getFace());
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private static void rightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getPlayer().isSpectator()) return;
        var held = event.getPlayer().getItemInHand(event.getHand());
        boolean confetti = held.getItem() instanceof com.kingodogo.buildscape.item.ConfettiItem;
        if (confetti && event.getPlayer().getCooldowns().isOnCooldown(held.getItem())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
            return;
        }
        var cooldownStack = confetti ? held.copy() : null;
        InteractionResult result = ModCommonEvents.onRightClickItem(event.getPlayer(), event.getWorld(), event.getHand());
        if (confetti && result == InteractionResult.SUCCESS && !event.getWorld().isClientSide()) {
            event.getPlayer().getCooldowns().addCooldown(cooldownStack.getItem(), 10);
        }
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private static void entityInteract(PlayerInteractEvent.EntityInteract event) {
        InteractionResult result = GoldenDandelionHandler.onEntityInteract(event.getPlayer(), event.getWorld(), event.getHand(), event.getTarget());
        if (result == InteractionResult.PASS) result = ModCommonEvents.onEntityInteract(event.getPlayer(), event.getWorld(), event.getHand(), event.getTarget());
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private static void entityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        // Only intercept ArmorStand here; other entities proceed through EntityInteract.
        if (!(event.getTarget() instanceof net.minecraft.world.entity.decoration.ArmorStand)) return;
        InteractionResult result = ModCommonEvents.onEntityInteract(event.getPlayer(), event.getWorld(), event.getHand(), event.getTarget());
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
