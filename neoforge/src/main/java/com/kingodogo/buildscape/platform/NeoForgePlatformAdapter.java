package com.kingodogo.buildscape.platform;

import com.kingodogo.buildscape.adapter.PlatformAdapterBase;
import com.kingodogo.buildscape.registry.NeoForgeRegistryAdapter;
import com.kingodogo.buildscape.util.CommonId;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.feature.stateproviders.*;
import net.minecraft.world.level.levelgen.feature.treedecorators.*;
import net.minecraft.world.level.levelgen.feature.foliageplacers.*;
import net.minecraft.world.level.levelgen.feature.trunkplacers.*;

public final class NeoForgePlatformAdapter extends PlatformAdapterBase implements com.kingodogo.buildscape.world.GameRuleAccess {
    @Override
    public boolean isAxeItem(net.minecraft.world.item.ItemStack stack) {
        return super.isAxeItem(stack) || (stack != null && !stack.isEmpty() && stack.canPerformAction(net.neoforged.neoforge.common.ToolActions.AXE_STRIP));
    }
    @Override public int beforeHammerReplacement(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState replacement) {
        net.minecraft.server.level.ServerLevel level = (net.minecraft.server.level.ServerLevel) Services.PLATFORM.getEntityLevel(player);
        // Our listener skips the event posted below, so locked rewards are refused here.
        if (com.kingodogo.buildscape.event.ModCommonEvents.shouldBlockPlacement(level, pos, replacement, player)) return -1;
        net.minecraft.world.level.block.state.BlockState oldState = level.getBlockState(pos);
        if (net.neoforged.neoforge.common.CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, oldState).isCanceled()) return -1;
        net.neoforged.neoforge.common.util.BlockSnapshot snapshot = net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, pos);
        net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent event = new net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent(snapshot, level.getBlockState(pos.below()), player) {
            @Override public net.minecraft.world.level.block.state.BlockState getState() { return replacement; }
            @Override public net.minecraft.world.level.block.state.BlockState getPlacedBlock() { return replacement; }
        };
        boolean canceled;
        Object previous = SYNTHETIC_HAMMER_EVENT.get();
        SYNTHETIC_HAMMER_EVENT.set(event);
        try {
            canceled = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event).isCanceled();
        } finally {
            if (previous != null) SYNTHETIC_HAMMER_EVENT.set(previous);
            else SYNTHETIC_HAMMER_EVENT.remove();
        }
        if (canceled) {
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(pos, oldState));
            return -1;
        }
        net.minecraft.world.item.ItemStack hammer = player.getMainHandItem();
        if (!(hammer.getItem() instanceof com.kingodogo.buildscape.item.HammerItem item)) return 0;
        net.minecraft.world.item.ItemStack tool = new net.minecraft.world.item.ItemStack(item.getHammerTier().getHarvestToolItem());
        tool.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, hammer.getEnchantments());
        return oldState.getExpDrop(level, level.random, pos,
                net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
                        net.minecraft.world.item.enchantment.Enchantments.FORTUNE, tool),
                net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
                        net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH, tool));
    }

    @Override public void awardHammerExperience(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos, int experience) {
        net.minecraft.server.level.ServerLevel level = (net.minecraft.server.level.ServerLevel) Services.PLATFORM.getEntityLevel(player);
        if (!player.isCreative() && experience > 0 && level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)) {
            net.minecraft.world.entity.ExperienceOrb.award(level, net.minecraft.world.phys.Vec3.atCenterOf(pos), experience);
        }
    }

    @Override public boolean canPlayerBreakBlock(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos) {
        net.minecraft.server.level.ServerLevel level = (net.minecraft.server.level.ServerLevel) Services.PLATFORM.getEntityLevel(player);
        return !net.neoforged.neoforge.common.CommonHooks.fireBlockBreak(level,
                player.gameMode.getGameModeForPlayer(), player, pos, level.getBlockState(pos)).isCanceled();
    }

    /** Set while canRotateBlock fires its protection probe, so Buildscape does not count it as a placement. */
    public static final ThreadLocal<Boolean> ROTATION_PROBE = ThreadLocal.withInitial(() -> false);
    // Matched by identity, so placements a listener makes during the hammer's event still count.
    private static final ThreadLocal<Object> SYNTHETIC_HAMMER_EVENT = new ThreadLocal<>();

    public static boolean isProbingRotation() { return ROTATION_PROBE.get(); }

    public static boolean isSyntheticHammerEvent(Object event) {
        return event != null && SYNTHETIC_HAMMER_EVENT.get() == event;
    }

    @Override public boolean canRotateBlock(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos) {
        net.minecraft.server.level.ServerLevel level = (net.minecraft.server.level.ServerLevel) Services.PLATFORM.getEntityLevel(player);
        boolean canceled;
        Boolean previous = ROTATION_PROBE.get();
        ROTATION_PROBE.set(true);
        try {
            canceled = net.neoforged.neoforge.event.EventHooks.onBlockPlace(player,
                    net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, pos), net.minecraft.core.Direction.UP);
        } finally {
            if (Boolean.TRUE.equals(previous)) ROTATION_PROBE.set(Boolean.TRUE);
            else ROTATION_PROBE.remove();
        }
        if (canceled) player.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(pos, level.getBlockState(pos)));
        return !canceled;
    }


    @Override public String getModVersion() { return net.neoforged.fml.ModList.get().getModContainerById("buildscape").map(mod -> mod.getModInfo().getVersion().toString()).orElse(""); }
    @Override public String getPlatformName() { return "NeoForge 1.20.6"; }
    @Override public boolean isModLoaded(String id) { return net.neoforged.fml.ModList.get().isLoaded(id); }
    @Override public boolean isClient() { return net.neoforged.fml.loading.FMLEnvironment.dist.isClient(); }
    @Override public java.nio.file.Path getGameDir() { return net.neoforged.fml.loading.FMLPaths.GAMEDIR.get(); }
    @Override public java.nio.file.Path getConfigDir() { return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get(); }
    @Override protected void registerFlowerPotPlants() {
        var pot = (net.minecraft.world.level.block.FlowerPotBlock) net.minecraft.world.level.block.Blocks.FLOWER_POT;
        var blocks = ((NeoForgeRegistryAdapter) Services.REGISTRY).getModBlocks();
        blocks.forEach((path, block) -> {
            if (path.startsWith("potted_")) {
                var plant = blocks.get(path.substring("potted_".length()));
                if (plant != null) pot.addPlant(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(plant), () -> block);
            }
        });
    }
    @Override public <V> void register(Registry<V> registry, CommonId id, V value) {
        ((NeoForgeRegistryAdapter) Services.REGISTRY).enqueue(registry, id, value);
    }
    @Override public void wrapRegistryAction(Runnable action) {
        // NeoForge owns registry thawing and intrusive holders. Preserve its maps unchanged,
        // including when construction nests inside an enclosing registry action.
        action.run();
    }
    @Override public net.minecraft.world.level.material.Fluid getBucketFluid(net.minecraft.world.item.Item item) {
        if (item instanceof net.minecraft.world.item.BucketItem bucket) {
            for (var f : net.minecraft.world.item.BucketItem.class.getDeclaredFields()) {
                if (net.minecraft.world.level.material.Fluid.class.isAssignableFrom(f.getType())) {
                    try { f.setAccessible(true); return (net.minecraft.world.level.material.Fluid) f.get(bucket); }
                    catch (Throwable ignored) {}
                }
            }
        }
        return net.minecraft.world.level.material.Fluids.EMPTY;
    }
    @Override public net.minecraft.world.entity.EquipmentSlot getEquipmentSlot(net.minecraft.world.item.ItemStack stack) {
        var slot = stack.getEquipmentSlot();
        if (slot != null) return slot;
        if (stack.getItem() instanceof net.minecraft.world.item.Equipable equipable) return equipable.getEquipmentSlot();
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem
                && blockItem.getBlock() instanceof net.minecraft.world.item.Equipable equipable) return equipable.getEquipmentSlot();
        return stack.is(net.minecraft.world.item.Items.SHIELD)
                ? net.minecraft.world.entity.EquipmentSlot.OFFHAND : net.minecraft.world.entity.EquipmentSlot.MAINHAND;
    }
    @Override public net.minecraft.nbt.CompoundTag getEntityData(net.minecraft.world.entity.Entity entity) { return entity.getPersistentData(); }
    @Override public net.minecraft.nbt.CompoundTag getBlockEntityData(net.minecraft.world.level.block.entity.BlockEntity entity) { return entity.getPersistentData(); }
    @Override public <T extends net.minecraft.world.inventory.AbstractContainerMenu> net.minecraft.world.inventory.MenuType<T>
    createMenuType(com.kingodogo.buildscape.menu.MenuTypeBridge.MenuFactory<T> factory) {
        return net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((id, inventory, buffer) -> factory.create(id, inventory));
    }
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityType<T>
    createBlockEntityType(BlockEntityFactory<T> factory, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> valid) {
        var blocks = ((NeoForgeRegistryAdapter) Services.REGISTRY).getModBlocks().values().stream()
                .filter(block -> valid.test(block.defaultBlockState())).toArray(net.minecraft.world.level.block.Block[]::new);
        return net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(factory::create, blocks).build(null);
    }
    @Override public <T extends BlockStateProvider> BlockStateProviderType<T> createBlockStateProviderType(MapCodec<T> codec) { return new BlockStateProviderType<>(codec); }
    @Override public <T extends TreeDecorator> TreeDecoratorType<T> createTreeDecoratorType(MapCodec<T> codec) { return new TreeDecoratorType<>(codec); }
    @Override public <T extends FoliagePlacer> FoliagePlacerType<T> createFoliagePlacerType(MapCodec<T> codec) { return new FoliagePlacerType<>(codec); }
    @Override public <T extends TrunkPlacer> TrunkPlacerType<T> createTrunkPlacerType(MapCodec<T> codec) { return new TrunkPlacerType<>(codec); }
    @Override protected com.mojang.blaze3d.platform.NativeImage getSpriteImage(net.minecraft.client.renderer.texture.SpriteContents contents) {
        return com.kingodogo.buildscape.platform.client.NeoForgeClientAccess.spriteImage(contents);
    }
    @Override public void registerParticleProviders() {
        if (isClient()) com.kingodogo.buildscape.BuildscapeNeoForgeClient.registerParticleProviders();
    }
    @Override public void registerMenuScreens() {
        if (isClient()) {
            com.kingodogo.buildscape.BuildscapeNeoForgeClient.registerMenuScreens();
        }
    }
    @Override public void registerRenderers() {
        if (isClient()) com.kingodogo.buildscape.adapter.client.RenderFactory.registerRenderers();
    }
    @Override public net.minecraft.world.level.Level currentServerRuleLevel() {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread() ? server.overworld() : null;
    }
    @Override public Object registerBooleanRule(com.kingodogo.buildscape.world.ModGameRules.Definition definition) {
        return GameRules.register(definition.name(), GameRules.Category.valueOf(definition.category()),
                GameRules.BooleanValue.create(definition.defaultValue(), (server, value) -> {
                    if (server != null) com.kingodogo.buildscape.world.ModGameRules.syncIfChanged(server.overworld());
                }));
    }
}
