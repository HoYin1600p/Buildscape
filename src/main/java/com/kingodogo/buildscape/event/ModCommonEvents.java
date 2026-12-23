package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.cosmetic.sign.SignFrameInteractionHandler;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.SyncConfigPacket;
import com.kingodogo.buildscape.network.SyncHomemakerCooldownPacket;
import com.kingodogo.buildscape.network.SyncPillarIdsPacket;
import com.kingodogo.buildscape.network.TreeChopJobManager;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.world.ModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
public final class ModCommonEvents {

    private static final PillarMaintenanceSchedule PILLAR_MAINTENANCE = new PillarMaintenanceSchedule();

    private ModCommonEvents() {}

    /**
     * Server-side placement guard for locked rewards. Returns true when {@code player} (null for non-player
     * placers) may not place {@code state}; the loader hook must then cancel the placement before the item
     * is used up (Forge/NeoForge cancel EntityPlaceEvent, Fabric fails BlockItem.place). For a player this
     * also strips DEV-only items, shows the action-bar notice and resyncs the inventory so a client that
     * predicted the placement sees its stack again.
     */
    public static boolean shouldBlockPlacement(Level level, BlockPos pos, BlockState state, @Nullable Player player) {
        return SafeEventHooks.call("shouldBlockPlacement",
                () -> shouldBlockPlacementUnchecked(level, pos, state, player), false);
    }

    private static boolean shouldBlockPlacementUnchecked(Level level, BlockPos pos, BlockState state, @Nullable Player player) {
        if (level == null || state == null || level.isClientSide()
                || com.kingodogo.buildscape.rewards.RewardRegistry.getByBlock(state.getBlock()) == null
                || com.kingodogo.buildscape.rewards.PlayerUnlockManager.canPlaceDevBlock(player, state.getBlock())) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            // The decision is made: each follow-up runs in its own guard, so a failure there can never
            // turn this blocked placement into an allowed one.
            // Strip first so its "DEV-only item" notice is not throttled away by the generic message.
            if (com.kingodogo.buildscape.rewards.RewardRegistry.isDevOnlyBlock(state.getBlock())) {
                SafeEventHooks.run("lockedPlacementStrip", () -> stripUnauthorizedDevItems(serverPlayer));
            }
            if (serverPlayer.connection != null) {
                SafeEventHooks.run("lockedPlacementNotice",
                        () -> sendLockedRewardActionBar(serverPlayer, new ItemStack(state.getBlock())));
                if (serverPlayer.containerMenu != null) {
                    SafeEventHooks.run("lockedPlacementResync", () -> serverPlayer.containerMenu.sendAllDataToRemote());
                }
            }
        }
        return true;
    }

    /**
     * Placement side effects. Loader hooks that can cancel call {@link #shouldBlockPlacement} first; any
     * locked reward that still reaches here (no cancellable hook) is removed without a refund.
     */
    public static void onBlockPlaced(Level level, BlockPos pos, BlockState state, @Nullable Player player) {
        SafeEventHooks.run("onBlockPlaced", () -> onBlockPlacedUnchecked(level, pos, state, player));
    }

    private static void onBlockPlacedUnchecked(Level level, BlockPos pos, BlockState state, @Nullable Player player) {
        if (shouldBlockPlacementUnchecked(level, pos, state, player)) {
            level.removeBlock(pos, false);
            return;
        }

        MudToClayHandler.onBlockPlace(level, pos, state);

        if (player != null) {
            WanderingHomemakerSpawningHandler.onBlockPlaced(level, pos, state, player);

            if (player instanceof ServerPlayer serverPlayer) {
                AdvancementMilestoneLogic.onBlockPlaced(serverPlayer, level, pos, state);
            }
        }
    }

    public static InteractionResult onRightClickBlock(Player player, Level level, InteractionHand hand, BlockPos pos) {
        return onRightClickBlock(player, level, hand, pos, null);
    }

    public static InteractionResult onRightClickBlock(Player player, Level level, InteractionHand hand, BlockPos pos, net.minecraft.core.Direction face) {
        return SafeEventHooks.call("onRightClickBlock", () -> onRightClickBlockUnchecked(player, level, hand, pos, face), InteractionResult.PASS);
    }

    private static final com.kingodogo.buildscape.util.CommonId GEYSER_IMMUNE_TAG =
            new com.kingodogo.buildscape.util.CommonId("minecraft", "not_affected_by_geysers");
    private static final com.kingodogo.buildscape.util.CommonId POTENT_SULFUR_BS_ID =
            new com.kingodogo.buildscape.util.CommonId("buildscape", "potent_sulfur");
    private static volatile Block cachedPotentSulfurBs;
    private static volatile boolean potentSulfurLookupDone;

    private static InteractionResult onRightClickBlockUnchecked(Player player, Level level, InteractionHand hand, BlockPos pos, net.minecraft.core.Direction face) {
        if (player == null || level == null || pos == null || player.isSpectator()) return InteractionResult.PASS;
        // A held locked reward must not block using chests, doors, buttons etc.; onBlockPlaced removes
        // the block if a locked reward actually gets placed. DEV-only items are still taken away here.
        if (!level.isClientSide()) {
            ItemStack held = player.getItemInHand(hand);
            if (com.kingodogo.buildscape.rewards.RewardRegistry.isDevOnlyItem(held)
                    && !com.kingodogo.buildscape.rewards.PlayerUnlockManager.canHoldOrPlaceDevItem(player, held)) {
                if (player instanceof ServerPlayer serverPlayer) {
                    stripUnauthorizedDevItems(serverPlayer);
                } else {
                    player.setItemInHand(hand, ItemStack.EMPTY);
                }
                return InteractionResult.FAIL;
            }
        }
        if (!player.getAbilities().mayBuild || !level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }
        InteractionResult cakeResult = com.kingodogo.buildscape.block.StackedCakeBlock.tryStackVanillaCake(
                level, pos, level.getBlockState(pos), player, hand);
        if (cakeResult != InteractionResult.PASS) return cakeResult;
        ItemStack potHeld = player.getItemInHand(hand);
        if (level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.FLOWER_POT)
                && !player.isSecondaryUseActive()
                && potHeld.getItem() instanceof com.kingodogo.buildscape.item.HazeBushItem item
                && com.kingodogo.buildscape.item.HazeBushItem.isDrained(potHeld)
                && item.getBlock() instanceof com.kingodogo.buildscape.block.HazeBushBlock bush) {
            Block pot = com.kingodogo.buildscape.block.ModBlocks.get(
                    com.kingodogo.buildscape.block.ModBlocks.POTTED_COLORED_HAZE_BUSHES.get(bush.getColor()));
            if (!level.isClientSide()) {
                level.setBlock(pos, pot.defaultBlockState().setValue(com.kingodogo.buildscape.block.HazeBushBlock.HAS_HAZE, false), 3);
                player.awardStat(net.minecraft.stats.Stats.POT_FLOWER);
                if (!player.getAbilities().instabuild) potHeld.shrink(1);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }
        InteractionResult bonemeal = BackportBonemealHandler.use(player, level, hand, pos, face);
        if (bonemeal != InteractionResult.PASS) return bonemeal;
        BlockState state = level.getBlockState(pos);
        ItemStack held = player.getItemInHand(hand);
        // Sneaking with an item skips the block's own interaction, so dyeing and clearing are handled here.
        boolean dyes = Services.PLATFORM.getDyeColor(held) != null;
        if (state.getBlock() instanceof com.kingodogo.buildscape.block.SmokeVentBlock vent
                && (dyes || held.is(net.minecraft.world.item.Items.WATER_BUCKET) && player.isShiftKeyDown())) {
            InteractionResult result = vent.onInteract(level, pos, state, player, hand,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),
                            face == null ? net.minecraft.core.Direction.UP : face, pos, false));
            if (dyes && result == InteractionResult.SUCCESS && player instanceof ServerPlayer serverPlayer) {
                AdvancementEvents.incrementStat(serverPlayer, "smoke_vents_dyed", 1);
                AdvancementEvents.grant(serverPlayer, "colorful_smoke");
            }
            return result;
        }
        InteractionResult signResult = SignFrameInteractionHandler.handleRightClick(player, level, hand, pos);
        if (signResult != InteractionResult.PASS) {
            return signResult;
        }
        InteractionResult copperResult = Services.PLATFORM.handleCopperRightClick(level, pos, state, held, player, hand);
        if (copperResult != InteractionResult.PASS) {
            return copperResult;
        }
        if (state.getBlock() instanceof VineBlock && held.is(net.minecraft.world.item.Items.SHEARS)) {
            if (state.hasProperty(com.kingodogo.buildscape.block.ModBlockProperties.SHEARED)
                    && !state.getValue(com.kingodogo.buildscape.block.ModBlockProperties.SHEARED)) {
                if (!level.isClientSide()) {
                    level.setBlockAndUpdate(pos, state.setValue(com.kingodogo.buildscape.block.ModBlockProperties.SHEARED, true));
                    level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1.0F, 1.0F);
                    Services.PLATFORM.hurtAndBreak(held, 1, player, hand);
                }
                Services.PLATFORM.swingPlayerHand(player, hand);
                return Services.PLATFORM.sidedSuccess(level.isClientSide());
            }
        }
        // 1.18.2 mud backport: require an actual drinkable water bottle, never splash/lingering/buckets.
        // 1.19.2 shares this cluster but has vanilla mud, so its dirt is left to vanilla.
        if (Services.isVersionCluster("minecraft1182")
                && (state.is(net.minecraft.world.level.block.Blocks.DIRT)
                        || state.is(net.minecraft.world.level.block.Blocks.COARSE_DIRT)
                        || state.is(net.minecraft.world.level.block.Blocks.ROOTED_DIRT))
                && held.is(net.minecraft.world.item.Items.POTION)
                && Services.PLATFORM.isWaterPotion(held)
                && !hasVanillaMud()) {
            Block mudBlock = Services.PLATFORM.getBlock(new com.kingodogo.buildscape.util.CommonId("buildscape", "mud"));
            if (mudBlock != null && mudBlock != net.minecraft.world.level.block.Blocks.AIR) {
                if (!level.isClientSide()) {
                    level.setBlock(pos, mudBlock.defaultBlockState(), 3);
                    level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                        ItemStack bottle = new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
                        if (held.isEmpty()) {
                            player.setItemInHand(hand, bottle);
                        } else if (!player.getInventory().add(bottle)) {
                            Services.PLATFORM.dropPlayerItem(player, bottle, false);
                        }
                    }
                }
                Services.PLATFORM.swingPlayerHand(player, hand);
                return Services.PLATFORM.sidedSuccess(level.isClientSide());
            }
        }
        return LogStrippingLogic.handleAxeStrip(player, level, hand, pos);
    }

    private static boolean hasVanillaMud() {
        Block mud = Services.PLATFORM.getBlock(new com.kingodogo.buildscape.util.CommonId("minecraft", "mud"));
        if (mud == null || mud == net.minecraft.world.level.block.Blocks.AIR) return false;
        // 1.18.2 aliases minecraft:mud to buildscape:mud, so check what the lookup actually returned.
        var id = Services.PLATFORM.getBlockId(mud);
        return id != null && "minecraft".equals(id.getNamespace()) && "mud".equals(id.getPath());
    }

    public static InteractionResult onLeftClickBlock(Player player, Level level, BlockPos pos) {
        return SafeEventHooks.call("onLeftClickBlock", () -> onLeftClickBlockUnchecked(player, level, pos), InteractionResult.PASS);
    }

    private static InteractionResult onLeftClickBlockUnchecked(Player player, Level level, BlockPos pos) {
        if (player == null || level == null || pos == null || player.isSpectator()
                || !player.getAbilities().mayBuild || !level.mayInteract(player, pos)
                || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) {
            return InteractionResult.PASS;
        }
        if (com.kingodogo.buildscape.block.HollowLogBlock.tryRemoveArmorStandOnLeftClick(level, pos, player)) {
            return InteractionResult.SUCCESS;
        }
        if (com.kingodogo.buildscape.block.OverlaySupport.tryBreakOverlayAbove(level, pos, player)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.getItem() instanceof com.kingodogo.buildscape.item.SawItem saw && player.isShiftKeyDown()) {
            saw.handleLeftClickBlock(held, level, pos, player);
            return InteractionResult.SUCCESS;
        }
        if (held.getItem() instanceof com.kingodogo.buildscape.item.BiomeBrushItem brush) {
            if (!level.isClientSide()) {
                if (held.getDamageValue() >= held.getMaxDamage() && !player.getAbilities().instabuild) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0f, 0.8f);
                    return InteractionResult.SUCCESS;
                }
                if (player.isShiftKeyDown()) {
                    brush.clearCapturedBiome(held, player);
                } else {
                    brush.setPos2(held, pos, player);
                }
            }
            return InteractionResult.SUCCESS;
        }

        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block instanceof com.kingodogo.buildscape.block.PetalBlock
                || block instanceof com.kingodogo.buildscape.block.CloverBlock
                || block instanceof com.kingodogo.buildscape.block.RoseVinesBlock) {
            SoundType soundType = state.getSoundType();
            if (soundType instanceof com.kingodogo.buildscape.block.CustomSoundType customSound) {
                level.playSound(
                        null,
                        pos,
                        soundType.getHitSound(),
                        SoundSource.BLOCKS,
                        customSound.getHitVolume(),
                        customSound.getHitPitch());
            }
        }
        return InteractionResult.PASS;
    }

    public static void onLivingDeath(LivingEntity entity, DamageSource source) {
        FrostRoseDropHandler.onLivingDeath(entity, source);
    }

    public static void onLivingUpdate(LivingEntity entity) {
        ChainMobHandler.onLivingUpdate(entity);
        Level level = Services.PLATFORM.getEntityLevel(entity);
        BlockPos entityPos = entity.blockPosition();
        net.minecraft.world.level.material.FluidState feetFluid = level.getFluidState(entityPos);
        if (com.kingodogo.buildscape.fluid.ModFluids.isExperience(feetFluid.getType())
                && entity.getY() < entityPos.getY() + feetFluid.getHeight(level, entityPos)) {
            entity.resetFallDistance();
            if (!(entity instanceof Player flyingPlayer && flyingPlayer.getAbilities().flying)) {
                entity.setDeltaMovement(boostExperienceSwimmingCapped(entity.getDeltaMovement()));
            }
        }

        if (entity.isPassenger() || Services.PLATFORM.isEntityTypeInTag(entity, GEYSER_IMMUNE_TAG)
                || entity instanceof Player player && player.getAbilities().flying) return;
        if (!potentSulfurLookupDone) {
            Block candidate = Services.PLATFORM.getBlock(POTENT_SULFUR_BS_ID);
            if (candidate != null && candidate != net.minecraft.world.level.block.Blocks.AIR) {
                com.kingodogo.buildscape.util.CommonId candidateId = Services.PLATFORM.getBlockId(candidate);
                cachedPotentSulfurBs = candidateId != null
                        && com.kingodogo.buildscape.BuildscapeCommon.MOD_ID.equals(candidateId.getNamespace())
                        ? candidate : null;
            } else {
                cachedPotentSulfurBs = null;
            }
            potentSulfurLookupDone = true;
        }
        // Only the backported block: vanilla geysers already push entities themselves.
        Block sulfurBs = cachedPotentSulfurBs;
        if (sulfurBs == null || sulfurBs == net.minecraft.world.level.block.Blocks.AIR) {
            return;
        }
        BlockPos.MutableBlockPos testPos = entity.blockPosition().mutable();
        for (int i = 0; i < 24; i++) {
            BlockState state = level.getBlockState(testPos);
            Block block = state.getBlock();
            if (block == sulfurBs) {
                net.minecraft.world.level.block.state.properties.Property<?> geyserState =
                        state.getBlock().getStateDefinition().getProperty("state");
                boolean erupting = geyserState != null && state.hasProperty(geyserState)
                        && state.getValue(geyserState) instanceof net.minecraft.util.StringRepresentable value
                        && (value.getSerializedName().equals("erupting") || value.getSerializedName().equals("continuous"));
                if (erupting) {
                    BlockPos.MutableBlockPos waterTop = testPos.above().mutable();
                    while (level.getFluidState(waterTop).isSourceOfType(net.minecraft.world.level.material.Fluids.WATER)) {
                        waterTop.move(net.minecraft.core.Direction.UP);
                    }
                    int waterBlocks = Math.max(1, waterTop.getY() - testPos.getY() - 1);
                    var velocity = entity.getDeltaMovement();
                    if (velocity.y < 0.3D + waterBlocks * 0.1D) {
                        entity.resetFallDistance();
                        entity.setDeltaMovement(velocity.add(0.0D, 0.2D, 0.0D));
                        Services.PLATFORM.markGeyserVelocityChanged(entity);
                    }
                }
                break;
            }
            if (!state.isAir() && !state.is(net.minecraft.world.level.block.Blocks.WATER)
                    && !state.getCollisionShape(level, testPos).isEmpty()) break;
            testPos.move(net.minecraft.core.Direction.DOWN);
        }
    }

    static net.minecraft.world.phys.Vec3 boostExperienceSwimming(net.minecraft.world.phys.Vec3 velocity) {
        return velocity.multiply(1.175D, 1.06D, 1.175D);
    }

    private static final double MAX_HORIZONTAL_SPEED = 0.40D;
    private static final double MAX_VERTICAL_SPEED = 0.40D;

    // The boost outpaces water drag, so uncapped it compounds every tick. Faster incoming motion is kept, not amplified.
    static net.minecraft.world.phys.Vec3 boostExperienceSwimmingCapped(net.minecraft.world.phys.Vec3 velocity) {
        net.minecraft.world.phys.Vec3 boosted = boostExperienceSwimming(velocity);
        double before = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        double after = Math.sqrt(boosted.x * boosted.x + boosted.z * boosted.z);
        double limit = Math.max(before, MAX_HORIZONTAL_SPEED);
        double scale = after > limit ? limit / after : 1.0D;
        double verticalLimit = Math.max(Math.abs(velocity.y), MAX_VERTICAL_SPEED);
        double y = Math.max(-verticalLimit, Math.min(verticalLimit, boosted.y));
        return new net.minecraft.world.phys.Vec3(boosted.x * scale, y, boosted.z * scale);
    }

    public static void onItemCrafted(Player player, ItemStack stack) {
        if (player instanceof ServerPlayer serverPlayer) {
            AdvancementMilestoneLogic.onItemCrafted(serverPlayer, stack);
        }
    }

    public static void onItemCrafted(Player player, ItemStack stack, net.minecraft.world.Container ingredients) {
        onItemCrafted(player, stack, ingredients, stack.getCount());
    }

    public static void onItemCrafted(Player player, ItemStack stack, net.minecraft.world.Container ingredients, int count) {
        if (player instanceof ServerPlayer serverPlayer) {
            AdvancementMilestoneLogic.onItemCrafted(serverPlayer, stack, count);
        }
        prepareCraftedItem(player, stack, ingredients);
    }

    public static void prepareCraftedItem(Player player, ItemStack stack, net.minecraft.world.Container ingredients) {
        if (Services.PLATFORM.getEntityLevel(player).isClientSide()
                || !stack.is(net.minecraft.world.item.Items.SUSPICIOUS_STEW)) return;
        net.minecraft.world.item.Item frostRose = Services.PLATFORM.getItem(
                new com.kingodogo.buildscape.util.CommonId("buildscape", "frost_rose"));
        if (frostRose == null) return;
        for (int slot = 0; slot < ingredients.getContainerSize(); slot++) {
            if (ingredients.getItem(slot).is(frostRose)) {
                Services.PLATFORM.updateCustomData(stack, data -> data.putInt("FrostRoseStew", 1));
                return;
            }
        }
    }

    public static InteractionResult onRightClickItem(Player player, Level level, InteractionHand hand) {
        return SafeEventHooks.call("onRightClickItem", () -> onRightClickItemUnchecked(player, level, hand), InteractionResult.PASS);
    }

    private static InteractionResult onRightClickItemUnchecked(Player player, Level level, InteractionHand hand) {
        if (player == null || level == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof com.kingodogo.buildscape.item.ConfettiItem) {
            if (!level.isClientSide()) {
                var look = player.getViewVector(1.0F);
                var start = player.getEyePosition().add(look.scale(.9D));
                var data = Services.PLATFORM.getCustomData(held, false);
                int burst = data == null ? 1 : Math.max(1, Math.min(5, Services.PLATFORM.getTagInt(data, "BurstLevel", 1)));
                if (held.getItem() instanceof com.kingodogo.buildscape.item.CustomizableConfettiItem) {
                    int[] colors = com.kingodogo.buildscape.item.CustomizableConfettiItem.getColors(held);
                    PacketFactory.sendToTracking(level, player.blockPosition(), new com.kingodogo.buildscape.network.ConfettiBurstPacket(
                            start.x, start.y, start.z, (float) look.x, (float) look.y, (float) look.z, burst, level.getRandom().nextLong(), true, colors));
                } else {
                    PacketFactory.sendToTracking(level, player.blockPosition(), new com.kingodogo.buildscape.network.ConfettiBurstPacket(
                            start.x, start.y, start.z, (float) look.x, (float) look.y, (float) look.z, burst, level.getRandom().nextLong()));
                }
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST,
                        SoundSource.PLAYERS, .8F, 1.4F);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_TWINKLE,
                        SoundSource.PLAYERS, .6F, 1.6F);
                if (player instanceof ServerPlayer serverPlayer) AdvancementEvents.onConfettiUsed(serverPlayer);
                if (!player.getAbilities().instabuild) held.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    public static void onItemUseFinish(LivingEntity entity, ItemStack stack) {
        SafeEventHooks.run("onItemUseFinish", () -> onItemUseFinishUnchecked(entity, stack));
    }

    private static void onItemUseFinishUnchecked(LivingEntity entity, ItemStack stack) {
        if (entity instanceof Player player && !Services.PLATFORM.getEntityLevel(player).isClientSide()
                && stack.is(net.minecraft.world.item.Items.SUSPICIOUS_STEW)) {
            CompoundTag data = Services.PLATFORM.getCustomData(stack, false);
            if (data != null && Services.PLATFORM.getTagInt(data, "FrostRoseStew", 0) == 1) {
                CompoundTag playerData = Services.PLATFORM.getEntityData(player);
                playerData.putInt("FrostRoseStewDamageTicks", 120);
            }
        }
    }

    private static final java.util.Set<java.util.UUID> JOINED_PLAYERS = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

    public static void onPlayerTick(Player player) {
        if (player == null) return;
        HollowLogCrawlHandler.tickPlayer(player);

        Level level = Services.PLATFORM.getEntityLevel(player);
        if (level.isClientSide()) return;

        if (player instanceof ServerPlayer serverPlayer) {
            stripUnauthorizedDevItems(serverPlayer);
        }

        WanderingHomemakerSpawningLogic.tickAutoRespawn(player);

        CompoundTag playerData = Services.PLATFORM.getEntityData(player);
        int damageTicks = Services.PLATFORM.getTagInt(playerData, "FrostRoseStewDamageTicks", 0);
        if (damageTicks > 0) {
            if (damageTicks % 20 == 0 && player.isAlive()) {
                Services.PLATFORM.hurtFreezeDamage(player, 1.0F);
                player.setTicksFrozen(Math.min(player.getTicksFrozen() + 140, 300));
            }
            damageTicks--;
            if (damageTicks > 0) {
                playerData.putInt("FrostRoseStewDamageTicks", damageTicks);
            } else {
                playerData.remove("FrostRoseStewDamageTicks");
            }
        }
    }

    private static final java.util.Map<java.util.UUID, Long> LAST_LOCKED_REWARD_MSG_MS = new java.util.concurrent.ConcurrentHashMap<>();

    public static void sendLockedRewardActionBar(ServerPlayer player, ItemStack stack) {
        if (player == null) return;
        long now = System.currentTimeMillis();
        Long prev = LAST_LOCKED_REWARD_MSG_MS.get(player.getUUID());
        if (prev != null && now - prev < 1500L) {
            return;
        }
        LAST_LOCKED_REWARD_MSG_MS.put(player.getUUID(), now);
        boolean devOnly = stack != null && !stack.isEmpty() && com.kingodogo.buildscape.rewards.RewardRegistry.isDevOnlyItem(stack);
        String msg = devOnly
                ? "\u00a7cDEV-only item: not unlocked."
                : "\u00a7cLocked reward: unlock in Buildscape Config -> Rewards.";
        Services.PLATFORM.sendActionBarMessage(player, com.kingodogo.buildscape.util.ComponentHelper.literal(msg));
    }

    private static void stripUnauthorizedDevItems(ServerPlayer player) {
        if (player == null) return;
        // Hold DEV-only items without deleting them until the API has returned a verified answer;
        // a disk-cached entry may predate a grant made while the API is unreachable.
        var serverState = com.kingodogo.buildscape.rewards.PlayerUnlockManager.getServerState(player.getUUID());
        if (serverState == null || !serverState.isApiVerified()) {
            return;
        }
        // Keep a stripped stack so the action bar says "DEV-only item" rather than "Locked reward".
        ItemStack strippedDev = ItemStack.EMPTY;
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            com.kingodogo.buildscape.rewards.RewardDefinition def = !stack.isEmpty()
                    ? com.kingodogo.buildscape.rewards.RewardRegistry.getByItemStack(stack) : null;
            if (def != null && def.devOnly() && !com.kingodogo.buildscape.rewards.PlayerUnlockManager.canHoldOrPlaceDevItem(player, stack)) {
                inv.setItem(i, ItemStack.EMPTY);
                strippedDev = stack;
            }
        }
        if (player.containerMenu != null) {
            ItemStack carried = player.containerMenu.getCarried();
            com.kingodogo.buildscape.rewards.RewardDefinition def = !carried.isEmpty()
                    ? com.kingodogo.buildscape.rewards.RewardRegistry.getByItemStack(carried) : null;
            if (def != null && def.devOnly() && !com.kingodogo.buildscape.rewards.PlayerUnlockManager.canHoldOrPlaceDevItem(player, carried)) {
                player.containerMenu.setCarried(ItemStack.EMPTY);
                strippedDev = carried;
            }
        }
        if (!strippedDev.isEmpty()) {
            inv.setChanged();
            sendLockedRewardActionBar(player, strippedDev);
        }
    }

    public static void onPlayerJoin(ServerPlayer player) {
        if (player == null) return;
        JOINED_PLAYERS.add(player.getUUID());
        // Fabric has no channel-version handshake; the client answers this with its own protocol version.
        SafeEventHooks.run("protocolHello", () -> com.kingodogo.buildscape.network.PacketFactory.sendToPlayer(player,
                new com.kingodogo.buildscape.network.ProtocolHelloPacket(com.kingodogo.buildscape.network.ModPackets.PROTOCOL_VERSION)));
        com.kingodogo.buildscape.rewards.PlayerUnlockManager.refreshServerPlayerAsync(player);
        AdvancementEvents.checkFullCubeAdvancement(player);
        MinecraftServer server = Services.PLATFORM.getServer(player);
        if (server != null) {
            PillarIdManager.setCurrentServer(server);
        }
        PillarIdManager manager = PillarIdManager.get();
        if (!manager.hasLoaded() && !manager.isLoadInProgress()) {
            if (server != null) {
                manager.load(server);
            } else {
                manager.load();
            }
        }

        PacketFactory.sendToPlayer(player, new SyncConfigPacket(PillarParticleConfig.getServerConfig(), player));

        if (server != null && server.isRunning()) {
            // Snapshot here on the server thread; the packet may be encoded where no rule level is visible.
            PacketFactory.sendToPlayer(player, ModGameRules.snapshot(server.overworld()));

            SyncPillarIdsPacket.sendToPlayer(player, manager.getAllPillarDataForSync());

            CompoundTag tag = Services.PLATFORM.getEntityData(player);
            long cooldown = Services.PLATFORM.getTagLong(tag, "WanderingHomemakerCooldownRealTime", 0L);
            PacketFactory.sendToPlayer(player, new SyncHomemakerCooldownPacket(cooldown));
        }
    }

    public static boolean isMobGriefingDisabled(Entity entity, Level level) {
        if (entity == null || level == null) return false;
        if (Services.PLATFORM.isEnderman(entity)) {
            return ModGameRules.isEndermanGriefingDisabled();
        } else if (entity instanceof net.minecraft.world.entity.monster.Creeper) {
            return ModGameRules.isCreeperGriefingDisabled();
        } else if (entity instanceof net.minecraft.world.entity.monster.Ghast
                || Services.PLATFORM.isLargeFireball(entity)) {
            return ModGameRules.isGhastGriefingDisabled();
        }
        return false;
    }


    public static void onServerStarted(MinecraftServer server) {
        if (server == null) {
            return;
        }

        // Reset cached data from the previous world.
        PillarIdManager.resetWorldCache();
        PILLAR_MAINTENANCE.reset();
        com.kingodogo.buildscape.BuildscapeCommon.setServerFullyInitialized(false);

        // Preserve explicit server registration from dev/multiversion.
        PillarIdManager.setCurrentServer(server);

        // Load pillar data for the active world.
        PillarIdManager.get().load(server);
    }


    public static void onServerTick(MinecraftServer server) {
        BackportBonemealHandler.onServerTick();
        FrostRoseDropHandler.onServerTick(server);
        MudToClayHandler.onServerTick(server);
        TreeChopJobManager.onServerTick(server);

        if (server == null || !server.isRunning()) return;
        com.kingodogo.buildscape.network.EditGuard.onServerTick(server);
        PillarIdManager manager = PillarIdManager.get();
        if (!manager.hasLoaded()) {
            if (!manager.isLoadInProgress()) manager.load(server);
            return;
        }
        com.kingodogo.buildscape.BuildscapeCommon.setServerFullyInitialized(true);
        PILLAR_MAINTENANCE.tick(() -> manager.savePeriodic(false), () -> manager.savePeriodic(true),
                manager::flushRequestedSave, server.getPlayerList().getPlayerCount() > 0,
                PillarIdManager::checkAndRunScheduledRecovery, () -> {
                    if (manager.needsWorldRecovery()) manager.scheduleRecoveryFromWorld(server, false);
                });
    }

    public static void onServerStopping() {
        BackportBonemealHandler.onServerStopping();
        com.kingodogo.buildscape.item.BiomeBrushItem.clearAllCooldowns();
        FrostRoseDropHandler.onServerStopping();
        MudToClayHandler.onServerStopping();
        TreeChopJobManager.onServerStopping();
        com.kingodogo.buildscape.network.EditGuard.clearPendingResyncs();
        com.kingodogo.buildscape.pipe.transport.HollowPipeTransportManager.onServerStopping();
        com.kingodogo.buildscape.block.CascadeWaterManager.onServerStopping();
        HollowLogCrawlHandler.onServerStopping();
        ItemFrameParticleHandler.clearClientCaches();
        JOINED_PLAYERS.clear();
        LAST_LOCKED_REWARD_MSG_MS.clear();
        PILLAR_MAINTENANCE.reset();
        try {
            PillarIdManager manager = PillarIdManager.get();
            if (manager != null && manager.hasLoaded()) {
                manager.drainPendingSaves(3000L);
                manager.savePeriodic(true);
            }
        } catch (Exception exception) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("Failed to save pillar data during server shutdown", exception);
        }
    }

    public static void onServerStopped() {
        try {
            PillarIdManager manager = PillarIdManager.get();
            if (manager.hasLoaded()) {
                manager.drainPendingSaves(3000L);
                manager.savePeriodic(true);
            }
        } catch (Exception exception) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("Failed to save pillar data after server shutdown", exception);
        } finally {
            BackportBonemealHandler.onServerStopping();
            com.kingodogo.buildscape.item.BiomeBrushItem.clearAllCooldowns();
            LAST_LOCKED_REWARD_MSG_MS.clear();
            com.kingodogo.buildscape.BuildscapeCommon.setServerFullyInitialized(false);
            PILLAR_MAINTENANCE.reset();
            PillarIdManager.fullReset();
            PillarIdManager.setCurrentServer(null);
        }
    }

    public static void onPlayerLeave(ServerPlayer player) {
        if (player == null) return;
        JOINED_PLAYERS.remove(player.getUUID());
        LAST_LOCKED_REWARD_MSG_MS.remove(player.getUUID());
        com.kingodogo.buildscape.rewards.PlayerUnlockManager.onServerPlayerLeave(player.getUUID());
        TreeChopJobManager.onPlayerLoggedOut(player);
        HollowLogCrawlHandler.onPlayerLoggedOut(player.getUUID());
        com.kingodogo.buildscape.network.RequestPillarIdsPacket.onPlayerDisconnect(player.getUUID());
        com.kingodogo.buildscape.item.BiomeBrushItem.clearCooldown(player.getUUID());
    }

    public static void onLevelUnload(net.minecraft.server.level.ServerLevel level) {
        try {
            PillarIdManager manager = PillarIdManager.get();
            if (manager.hasLoaded()) manager.savePeriodic(true);
        } catch (Exception exception) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("Failed to save pillar data during world unload", exception);
        }
        com.kingodogo.buildscape.pipe.transport.HollowPipeTransportManager.onLevelUnload(level);
        com.kingodogo.buildscape.block.CascadeWaterManager.onLevelUnload(level);
        TreeChopJobManager.onLevelUnload(level);
        FrostRoseDropHandler.onLevelUnload(level);
        BackportBonemealHandler.onLevelUnload(level);
        MudToClayHandler.onLevelUnload(level);
    }

    /**
     * A respawn or End exit creates a new player object, which starts without the mod's persistent keys (milestone
     * baselines, homemaker cooldown and square). Carry them over, keeping anything the loader already restored.
     */
    public static void onPlayerClone(Player original, Player clone) {
        if (original == null || clone == null || original == clone) return;
        if (Services.PLATFORM.getEntityLevel(clone).isClientSide()) return;
        SafeEventHooks.run("playerClone", () -> {
            CompoundTag from = Services.PLATFORM.getEntityData(original);
            com.kingodogo.buildscape.data.PersistentData.copyPlayerKeys(
                    Services.PLATFORM.getTagKeys(from), from, Services.PLATFORM.getEntityData(clone));
        });
    }

    public static void onPlayerChangedDimension(ServerPlayer player) {
        long cooldown = Services.PLATFORM.getTagLong(Services.PLATFORM.getEntityData(player),
                "WanderingHomemakerCooldownRealTime", 0L);
        PacketFactory.sendToPlayer(player, new SyncHomemakerCooldownPacket(cooldown));
    }

    public static InteractionResult onEntityInteract(Player player, Level level, InteractionHand hand, Entity target) {
        return SafeEventHooks.call("onEntityInteract", () -> onEntityInteractUnchecked(player, level, hand, target), InteractionResult.PASS);
    }

    // Any click on an armor stand may swap one of its items into the player's hand, so all slots are checked.
    private static boolean holdsLockedRewardFor(Player player, Level level, net.minecraft.world.entity.decoration.ArmorStand stand) {
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            ItemStack stored = stand.getItemBySlot(slot);
            if (stored.isEmpty() || com.kingodogo.buildscape.rewards.RewardRegistry.getByItemStack(stored) == null) continue;
            if (level.isClientSide()) {
                com.kingodogo.buildscape.rewards.PlayerUnlockManager.checkForRemoteUpdatesIfStale();
            }
            if (com.kingodogo.buildscape.rewards.PlayerUnlockManager.refuseLockedRetrieval(player, stored)) return true;
        }
        return false;
    }

    private static InteractionResult onEntityInteractUnchecked(Player player, Level level, InteractionHand hand, Entity target) {
        if (target instanceof net.minecraft.world.entity.decoration.ArmorStand stand
                && holdsLockedRewardFor(player, level, stand)) {
            return InteractionResult.FAIL;
        }
        if (target instanceof net.minecraft.world.entity.decoration.ItemFrame
                || target instanceof com.kingodogo.buildscape.entity.ColoredItemFrameEntity
                || target instanceof net.minecraft.world.entity.decoration.ArmorStand) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty()
                    && com.kingodogo.buildscape.rewards.RewardRegistry.getByItemStack(held) != null) {
                if (level.isClientSide()) {
                    com.kingodogo.buildscape.rewards.PlayerUnlockManager.checkForRemoteUpdatesIfStale();
                }
                if (!com.kingodogo.buildscape.rewards.PlayerUnlockManager.canHoldOrPlaceDevItem(player, held)) {
                    if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                        sendLockedRewardActionBar(sp, held);
                    }
                    return InteractionResult.FAIL;
                }
            }
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (target instanceof com.kingodogo.buildscape.entity.FestiveWanderingHomemakerEntity) {
                AdvancementEvents.grant(serverPlayer, "its_beginning_to_look_a_lot_like_christmas");
            } else if (target instanceof com.kingodogo.buildscape.entity.WanderingHomemakerEntity) {
                AdvancementEvents.grant(serverPlayer, "the_homemaker_cometh");
            }
        }
        InteractionResult frameResult = ItemFrameParticleHandler.onEntityInteract(player, level, hand, target);
        if (frameResult != InteractionResult.PASS) return frameResult;
        return InteractionResult.PASS;
    }
}
