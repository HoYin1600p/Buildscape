package com.kingodogo.buildscape.platform;

import com.kingodogo.buildscape.adapter.PlatformAdapterBase;
import com.kingodogo.buildscape.adapter.PacketFactory;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.world.GameRuleAccess;
import com.kingodogo.buildscape.world.ModGameRules;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

public final class FabricPlatformAdapter extends PlatformAdapterBase implements GameRuleAccess {
    @Override public int beforeHammerReplacement(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState replacement) {
        return canPlayerBreakBlock(player, pos) ? 0 : -1;
    }

    @Override public void afterHammerReplacement(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState oldState, net.minecraft.world.item.ItemStack hammer,
            com.kingodogo.buildscape.item.HammerItem.HammerTier tier) {
        net.minecraft.server.level.ServerLevel level = (net.minecraft.server.level.ServerLevel) Services.PLATFORM.getEntityLevel(player);
        if (player.isCreative() || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)) return;
        net.minecraft.world.item.ItemStack tool = new net.minecraft.world.item.ItemStack(tier.getHarvestToolItem());
        net.minecraft.world.item.enchantment.EnchantmentHelper.setEnchantments(net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(hammer), tool);
        oldState.spawnAfterBreak(level, pos, tool, true);
    }

    @Override public boolean canPlayerBreakBlock(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos) {
        net.minecraft.server.level.ServerLevel level = player.getLevel();
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
        net.minecraft.world.level.block.entity.BlockEntity blockEntity = level.getBlockEntity(pos);
        boolean allowed = net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker()
                .beforeBlockBreak(level, player, pos, state, blockEntity);
        if (!allowed) net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.CANCELED.invoker()
                .onBlockBreakCanceled(level, player, pos, state, blockEntity);
        return allowed;
    }

    /**
     * Rotation arrives as a custom packet, so claim mods never see a use-block event. Only the break-permission
     * check is asked here: running the use-block callback chain would fire every listener's side effects.
     */
    @Override public boolean canRotateBlock(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos) {
        return canPlayerBreakBlock(player, pos);
    }

    @Override public void afterPlayerBlockBreak(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.invoker()
                .afterBlockBreak(player.getLevel(), player, pos, state, blockEntity);
    }

    @Override
    public net.minecraft.world.item.BlockItem createDoublePlantBlockItem(net.minecraft.world.level.block.Block block,
                                                                       net.minecraft.world.item.Item.Properties properties) {
        return new net.minecraft.world.item.BlockItem(block, properties) {
            @Override
            protected boolean placeBlock(net.minecraft.world.item.context.BlockPlaceContext context,
                                         net.minecraft.world.level.block.state.BlockState state) {
                // Forge defers shape updates until setPlacedBy installs the upper half.
                // Keep replaced vegetation from removing the lower half before that happens.
                return context.getLevel().setBlock(context.getClickedPos(), state, 11 | 16);
            }
        };
    }

    @Override public void registerMenuScreens() {
        if (!isClient()) return;
        com.kingodogo.buildscape.adapter.GuiProvider.registerMenuScreens(menuScreenRegistrar());
        registerRenderers();
    }

    public static com.kingodogo.buildscape.adapter.GuiProvider.Registrar menuScreenRegistrar() {
        return new com.kingodogo.buildscape.adapter.GuiProvider.Registrar() {
            public <M extends net.minecraft.world.inventory.AbstractContainerMenu> void register(
                    net.minecraft.world.inventory.MenuType<M> type,
                    com.kingodogo.buildscape.adapter.GuiProvider.ScreenFactory<M> factory) {
                net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry
                        .<M, net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<M>>register(
                                type, (menu, inventory, title) -> factory.create(menu, inventory, title));
            }
        };
    }
    @Override public void registerParticleProviders() {
        if (!isClient()) return;
        com.kingodogo.buildscape.adapter.ParticleFactory.registerProviders(new com.kingodogo.buildscape.adapter.ParticleFactory.Registrar() {
            public <T extends net.minecraft.core.particles.ParticleOptions> void register(net.minecraft.core.particles.ParticleType<T> type,
                    java.util.function.Function<net.minecraft.client.particle.SpriteSet, net.minecraft.client.particle.ParticleProvider<T>> factory) {
                net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance().register(type, sprites -> factory.apply(sprites));
            }
            public <T extends net.minecraft.core.particles.ParticleOptions> void registerDirect(net.minecraft.core.particles.ParticleType<T> type, net.minecraft.client.particle.ParticleProvider<T> provider) {
                net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance().register(type, provider);
            }
        });
    }
    @Override public <T extends net.minecraft.world.inventory.AbstractContainerMenu>
    net.minecraft.world.inventory.MenuType<T> createMenuType(com.kingodogo.buildscape.menu.MenuTypeBridge.MenuFactory<T> factory) {
        // Fabric's screen-handler API widens both the constructor and its supplier type.
        return new net.minecraft.world.inventory.MenuType<>((id, inventory) -> factory.create(id, inventory));
    }

    private static final ThreadLocal<Integer> REGISTRY_DEPTH = ThreadLocal.withInitial(() -> 0);
    private boolean worldGenPrepared;
    private boolean worldGenRegistered;

    public static boolean isRegistryAction() { return REGISTRY_DEPTH.get() > 0; }

    @Override public void wrapRegistryAction(Runnable action) {
        int previousDepth = REGISTRY_DEPTH.get();
        REGISTRY_DEPTH.set(previousDepth + 1);
        try {
            // Fabric owns the vanilla intrusive-holder maps; nested actions retain them.
            action.run();
        } finally {
            if (previousDepth == 0) REGISTRY_DEPTH.remove();
            else REGISTRY_DEPTH.set(previousDepth);
        }
    }

    @Override public <T extends net.minecraft.world.item.crafting.Recipe<?>>
    net.minecraft.world.item.crafting.RecipeSerializer<T> createRecipeSerializer(
            com.kingodogo.buildscape.adapter.RecipeFactory.SerializerLogic<T> delegate) {
        return new net.minecraft.world.item.crafting.RecipeSerializer<T>() {
            @Override public T fromJson(ResourceLocation id, com.google.gson.JsonObject json) {
                return delegate.fromJson(id, json);
            }
            @Override public T fromNetwork(ResourceLocation id, net.minecraft.network.FriendlyByteBuf buffer) {
                return delegate.fromNetwork(id, buffer);
            }
            @Override public void toNetwork(net.minecraft.network.FriendlyByteBuf buffer, T recipe) {
                delegate.toNetwork(buffer, recipe);
            }
        };
    }

    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity>
    net.minecraft.world.level.block.entity.BlockEntityType<T> createBlockEntityTypeForBlocks(
            BlockEntityFactory<T> factory, net.minecraft.world.level.block.Block... blocks) {
        var result = new java.util.concurrent.atomic.AtomicReference<net.minecraft.world.level.block.entity.BlockEntityType<T>>();
        wrapRegistryAction(() -> result.set(net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder
                .<T>create(factory::create, blocks).build()));
        return result.get();
    }

    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity>
    net.minecraft.world.level.block.entity.BlockEntityType<T> createBlockEntityType(BlockEntityFactory<T> factory,
            java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> valid) {
        var blocks = ((com.kingodogo.buildscape.registry.FabricRegistryAdapter)Services.REGISTRY).getModBlocks().values().stream()
                .filter(block -> valid.test(block.defaultBlockState())).toArray(net.minecraft.world.level.block.Block[]::new);
        return createBlockEntityTypeForBlocks(factory, blocks);
    }

    @Override public net.minecraft.world.level.material.Fluid getBucketFluid(net.minecraft.world.item.Item item) {
        return item instanceof net.minecraft.world.item.BucketItem
                ? ((com.kingodogo.buildscape.mixin.fabric.BucketFluidAccessor)item).buildscape$getFluid()
                : net.minecraft.world.level.material.Fluids.EMPTY;
    }

    @Override protected void registerFlowerPotPlants() {
        var pots = com.kingodogo.buildscape.mixin.fabric.FlowerPotPlantsAccessor.buildscape$getPottedByContent();
        var blocks = ((com.kingodogo.buildscape.registry.FabricRegistryAdapter)Services.REGISTRY).getModBlocks();
        wrapRegistryAction(() -> blocks.forEach((path, block) -> {
            if (path.startsWith("potted_") && block instanceof net.minecraft.world.level.block.FlowerPotBlock) {
                var plant = blocks.get(path.substring("potted_".length()));
                if (plant != null) pots.put(plant, block);
            }
        }));
    }

    @Override public void registerWorldGen() {
        if (worldGenPrepared) return;
        wrapRegistryAction(super::registerWorldGen);
        worldGenPrepared = true;
    }

    @Override public void registerCommonLifecycleInteractions() {
        super.registerCommonLifecycleInteractions();
        if (worldGenPrepared && !worldGenRegistered) {
            wrapRegistryAction(() -> com.kingodogo.buildscape.worldgen.LoaderWorldGen.register(
                    (com.kingodogo.buildscape.registry.FabricRegistryAdapter)Services.REGISTRY));
            com.kingodogo.buildscape.worldgen.ModBiomeModifications.register();
            worldGenRegistered = true;
        }
    }

    @Override public net.minecraft.nbt.CompoundTag getEntityData(net.minecraft.world.entity.Entity entity) {
        return ((com.kingodogo.buildscape.data.FabricPersistentData)entity).buildscape$getPersistentData();
    }
    @Override public net.minecraft.nbt.CompoundTag getBlockEntityData(net.minecraft.world.level.block.entity.BlockEntity entity) {
        return ((com.kingodogo.buildscape.data.FabricPersistentData)entity).buildscape$getPersistentData();
    }
    @Override public net.minecraft.world.item.Item createExperienceBucketItem(net.minecraft.world.item.Item.Properties properties) {
        return new com.kingodogo.buildscape.item.FabricExperienceBucketItem(
                () -> com.kingodogo.buildscape.fluid.FabricExperienceFluid.STILL, properties);
    }
    @Override public void registerConfiguredFeature(CommonId id, Object value) {
        var registry = net.minecraft.data.BuiltinRegistries.CONFIGURED_FEATURE;
        var key = new ResourceLocation(id.getNamespace(), id.getPath());
        wrapRegistryAction(() -> {
            if (!registry.containsKey(key)) Registry.register(registry, key,
                    (net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>)value);
        });
    }
    @Override public String getModVersion() { return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("buildscape").map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse(""); }
    @Override public String getPlatformName() { return "Fabric 1.19.2"; }
    @Override public boolean isModLoaded(String modId) { return FabricLoader.getInstance().isModLoaded(modId); }
    @Override public boolean isClient() { return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT; }
    @Override public java.nio.file.Path getGameDir() { return FabricLoader.getInstance().getGameDir(); }
    @Override public java.nio.file.Path getConfigDir() { return FabricLoader.getInstance().getConfigDir(); }

    @Override public Object registerBooleanRule(ModGameRules.Definition definition) {
        return GameRuleRegistry.register(definition.name(), GameRules.Category.valueOf(definition.category()),
                GameRuleFactory.createBooleanRule(definition.defaultValue(),
                        (server, value) -> ModGameRules.syncIfChanged(server.overworld())));
    }
    @Override public Level currentServerRuleLevel() {
        var server = PacketFactory.getServer();
        return server != null && server.isSameThread() ? server.overworld() : null;
    }
    @Override public <V> void register(Registry<V> registry, CommonId id, V value) {
        wrapRegistryAction(() -> Registry.register(registry, new ResourceLocation(id.getNamespace(), id.getPath()), value));
    }
    @Override public void registerParticleType(CommonId id, net.minecraft.core.particles.ParticleType<?> type) {
        register(Registry.PARTICLE_TYPE, id, type);
    }
    @Override public net.minecraft.stats.Stat<?> registerCustomStat(String registryName, CommonId statId) {
        var key = new ResourceLocation(registryName);
        var value = new ResourceLocation(statId.getNamespace(), statId.getPath());
        wrapRegistryAction(() -> {
            if (!Registry.CUSTOM_STAT.containsKey(key)) Registry.register(Registry.CUSTOM_STAT, key, value);
        });
        return net.minecraft.stats.Stats.CUSTOM.get(value, net.minecraft.stats.StatFormatter.DEFAULT);
    }

    private static final java.util.Map<String, String> BLOCK_ALIASES = new java.util.HashMap<>();
    private static final java.util.Map<String, String> ITEM_ALIASES = new java.util.HashMap<>();
    static {
        for (var alias : com.kingodogo.buildscape.registry.VanillaReplacementAliases.ALL) {
            if (alias.block()) BLOCK_ALIASES.put(alias.target(), alias.source());
            if (alias.item()) ITEM_ALIASES.put(alias.target(), alias.source());
        }
    }
    @Override public net.minecraft.world.level.block.Block getBlock(CommonId id) {
        var value = super.getBlock(id);
        if (id == null || !"minecraft".equals(id.getNamespace()) || value != net.minecraft.world.level.block.Blocks.AIR) return value;
        return super.getBlock(CommonId.parse(BLOCK_ALIASES.getOrDefault(id.toString(), "buildscape:" + id.getPath())));
    }
    @Override public net.minecraft.world.item.Item getItem(CommonId id) {
        var value = super.getItem(id);
        if (id == null || !"minecraft".equals(id.getNamespace()) || value != net.minecraft.world.item.Items.AIR) return value;
        return super.getItem(CommonId.parse(ITEM_ALIASES.getOrDefault(id.toString(), "buildscape:" + id.getPath())));
    }
    @Override protected void registerCauldronInteractions() {
        super.registerCauldronInteractions();
        var interactions = com.kingodogo.buildscape.adapter.ExperienceCauldronInteractions.INTERACTIONS;
        var cauldron = getBlock(new CommonId("buildscape", "experience_cauldron"));
        var xpBucket = getItem(new CommonId("buildscape", "experience_bucket"));
        interactions.put(net.minecraft.world.item.Items.BUCKET, (state, level, pos, player, hand, stack) -> {
            if (state.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL) != 3) return net.minecraft.world.InteractionResult.PASS;
            if (!level.isClientSide) {
                player.awardStat(net.minecraft.stats.Stats.USE_CAULDRON);
                level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.CAULDRON.defaultBlockState());
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_FILL, net.minecraft.sounds.SoundSource.BLOCKS, 1F, 1F);
                exchange(player, hand, stack, new net.minecraft.world.item.ItemStack(xpBucket));
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        });
        interactions.put(net.minecraft.world.item.Items.GLASS_BOTTLE, (state, level, pos, player, hand, stack) -> {
            if (!level.isClientSide) {
                player.awardStat(net.minecraft.stats.Stats.USE_CAULDRON);
                int amount = state.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL);
                level.setBlockAndUpdate(pos, amount > 1 ? state.setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, amount - 1)
                        : net.minecraft.world.level.block.Blocks.CAULDRON.defaultBlockState());
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BOTTLE_FILL, net.minecraft.sounds.SoundSource.BLOCKS, 1F, 1F);
                exchange(player, hand, stack, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE));
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        });
        interactions.put(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE, (state, level, pos, player, hand, stack) -> {
            int amount = state.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL);
            // A full cauldron still consumes the click so the bottle is not thrown.
            if (!level.isClientSide && amount < 3) {
                player.awardStat(net.minecraft.stats.Stats.FILL_CAULDRON);
                level.setBlockAndUpdate(pos, state.setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, amount + 1));
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BOTTLE_EMPTY, net.minecraft.sounds.SoundSource.BLOCKS, 1F, 1F);
                exchange(player, hand, stack, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE));
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        });
        interactions.put(xpBucket, (state, level, pos, player, hand, stack) -> {
            if (state.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL) >= 3) return net.minecraft.world.InteractionResult.PASS;
            if (!level.isClientSide) {
                player.awardStat(net.minecraft.stats.Stats.FILL_CAULDRON);
                level.setBlockAndUpdate(pos, cauldron.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, net.minecraft.sounds.SoundSource.BLOCKS, 1F, 1F);
                exchange(player, hand, stack, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BUCKET));
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        });
    }
    private static void exchange(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand,
                                 net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.ItemStack result) {
        if (player.getAbilities().instabuild) return;
        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(hand, result);
        else if (!player.getInventory().add(result)) player.drop(result, false);
    }


}

