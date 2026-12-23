package com.kingodogo.buildscape.platform;

import com.kingodogo.buildscape.adapter.PlatformAdapterBase;
import com.kingodogo.buildscape.registry.ForgeRegistryAdapter;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

public final class ForgePlatformAdapter extends PlatformAdapterBase implements com.kingodogo.buildscape.world.GameRuleAccess {
    @Override
    public boolean isAxeItem(net.minecraft.world.item.ItemStack stack) {
        return super.isAxeItem(stack) || (stack != null && !stack.isEmpty() && stack.canPerformAction(net.minecraftforge.common.ToolActions.AXE_STRIP));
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
        net.minecraft.server.level.ServerLevel level = player.getLevel();
        boolean canceled;
        Boolean previous = ROTATION_PROBE.get();
        ROTATION_PROBE.set(true);
        try {
            canceled = net.minecraftforge.event.ForgeEventFactory.onBlockPlace(player,
                    net.minecraftforge.common.util.BlockSnapshot.create(level.dimension(), level, pos), net.minecraft.core.Direction.UP);
        } finally {
            if (Boolean.TRUE.equals(previous)) ROTATION_PROBE.set(Boolean.TRUE);
            else ROTATION_PROBE.remove();
        }
        // Forge's fake players (dispenser bone meal) have no connection here.
        if (canceled && player.connection != null) player.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(level, pos));
        return !canceled;
    }

    @Override public boolean canPlayerBreakBlock(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos) {
        return net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(player.getLevel(),
                player.gameMode.getGameModeForPlayer(), player, pos) >= 0;
    }

    @Override public int beforeHammerReplacement(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState replacement) {
        net.minecraft.server.level.ServerLevel level = player.getLevel();
        // Our listener skips the event posted below, so locked rewards are refused here.
        if (com.kingodogo.buildscape.event.ModCommonEvents.shouldBlockPlacement(level, pos, replacement, player)) return -1;
        int experience = net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos);
        if (experience < 0) return -1;
        net.minecraftforge.common.util.BlockSnapshot snapshot = net.minecraftforge.common.util.BlockSnapshot.create(level.dimension(), level, pos);
        net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent event = new net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent(snapshot, level.getBlockState(pos.below()), player) {
            @Override public net.minecraft.world.level.block.state.BlockState getState() { return replacement; }
            @Override public net.minecraft.world.level.block.state.BlockState getPlacedBlock() { return replacement; }
        };
        boolean canceled;
        Object previous = SYNTHETIC_HAMMER_EVENT.get();
        SYNTHETIC_HAMMER_EVENT.set(event);
        try {
            canceled = net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
        } finally {
            if (previous != null) SYNTHETIC_HAMMER_EVENT.set(previous);
            else SYNTHETIC_HAMMER_EVENT.remove();
        }
        if (canceled) {
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(level, pos));
            return -1;
        }
        return experience;
    }

    @Override public void awardHammerExperience(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos, int experience) {
        if (!player.isCreative() && experience > 0 && player.getLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)) {
            net.minecraft.world.entity.ExperienceOrb.award(player.getLevel(), net.minecraft.world.phys.Vec3.atCenterOf(pos), experience);
        }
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
                net.minecraft.client.gui.screens.MenuScreens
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
                net.minecraft.client.Minecraft.getInstance().particleEngine.register(type, sprites -> factory.apply(sprites));
            }
            public <T extends net.minecraft.core.particles.ParticleOptions> void registerDirect(net.minecraft.core.particles.ParticleType<T> type, net.minecraft.client.particle.ParticleProvider<T> provider) {
                net.minecraft.client.Minecraft.getInstance().particleEngine.register(type, provider);
            }
        });
    }
    @Override
    public net.minecraft.world.item.Item createMusicDiscItem(String id, net.minecraft.world.item.Item.Properties properties) {
        int analog = switch (id) {
            case "music_disc_celebration" -> 13;
            case "music_disc_snowfall" -> 14;
            default -> 15;
        };
        int lengthTicks = switch (id) {
            case "music_disc_celebration" -> 184 * 20;
            case "music_disc_snowfall" -> 156 * 20;
            default -> 42 * 20;
        };
        ResourceLocation soundId = new ResourceLocation("buildscape", id);
        return new net.minecraft.world.item.RecordItem(analog,
                () -> net.minecraftforge.registries.ForgeRegistries.SOUND_EVENTS.getValue(soundId),
                properties.stacksTo(1), lengthTicks);
    }

    @Override public <T extends net.minecraft.world.inventory.AbstractContainerMenu>
    net.minecraft.world.inventory.MenuType<T> createMenuType(com.kingodogo.buildscape.menu.MenuTypeBridge.MenuFactory<T> factory) {
        return net.minecraftforge.common.extensions.IForgeMenuType.create((id, inventory, buffer) -> factory.create(id, inventory));
    }

    @Override public String getModVersion() { return net.minecraftforge.fml.ModList.get().getModContainerById("buildscape").map(mod -> mod.getModInfo().getVersion().toString()).orElse(""); }
    @Override public String getPlatformName() { return "Forge 1.19.2"; }
    @Override public boolean isModLoaded(String modId) { return ModList.get().isLoaded(modId); }
    @Override public boolean isClient() { return FMLEnvironment.dist.isClient(); }
    @Override public java.nio.file.Path getGameDir() { return FMLPaths.GAMEDIR.get(); }
    @Override public java.nio.file.Path getConfigDir() { return FMLPaths.CONFIGDIR.get(); }
    @Override public CompoundTag getEntityData(Entity entity) { return entity.getPersistentData(); }
    @Override public CompoundTag getBlockEntityData(net.minecraft.world.level.block.entity.BlockEntity entity) {
        return entity.getPersistentData();
    }

    @Override public <T extends net.minecraft.world.item.crafting.Recipe<?>> net.minecraft.world.item.crafting.RecipeSerializer<T>
    createRecipeSerializer(com.kingodogo.buildscape.adapter.RecipeFactory.SerializerLogic<T> delegate) {
        return new ForgeRecipeSerializer<>(delegate);
    }

    private static final class ForgeRecipeSerializer<T extends net.minecraft.world.item.crafting.Recipe<?>>
            implements net.minecraft.world.item.crafting.RecipeSerializer<T> {
        private final com.kingodogo.buildscape.adapter.RecipeFactory.SerializerLogic<T> delegate;
        ForgeRecipeSerializer(com.kingodogo.buildscape.adapter.RecipeFactory.SerializerLogic<T> delegate) { this.delegate = delegate; }
        @Override public T fromJson(ResourceLocation id, com.google.gson.JsonObject json) { return delegate.fromJson(id, json); }
        @Override public T fromNetwork(ResourceLocation id, net.minecraft.network.FriendlyByteBuf buffer) { return delegate.fromNetwork(id, buffer); }
        @Override public void toNetwork(net.minecraft.network.FriendlyByteBuf buffer, T recipe) { delegate.toNetwork(buffer, recipe); }
    }

    @Override public net.minecraft.world.level.Level currentServerRuleLevel() {
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread() ? server.overworld() : null;
    }

    @Override @SuppressWarnings("unchecked")
    public Object registerBooleanRule(com.kingodogo.buildscape.world.ModGameRules.Definition definition) {
        try {
            var create = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(
                    net.minecraft.world.level.GameRules.BooleanValue.class, "m_46252_", boolean.class,
                    java.util.function.BiConsumer.class);
            java.util.function.BiConsumer<net.minecraft.server.MinecraftServer, net.minecraft.world.level.GameRules.BooleanValue> changed =
                    (server, value) -> { if (server != null) com.kingodogo.buildscape.world.ModGameRules.syncIfChanged(server.overworld()); };
            var type = (net.minecraft.world.level.GameRules.Type<net.minecraft.world.level.GameRules.BooleanValue>)
                    create.invoke(null, definition.defaultValue(), changed);
            return net.minecraft.world.level.GameRules.register(definition.name(),
                    net.minecraft.world.level.GameRules.Category.valueOf(definition.category()), type);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot register rule " + definition.name(), exception);
        }
    }

    /**
     * Neutral code names content that 26.2 took from vanilla (minecraft:pink_petals). On 1.18.2 it
     * is still the mod's own content, so a missing minecraft id maps back through the shared alias table.
     */
    private static final java.util.Map<String, String> VANILLA_TO_MOD_BLOCK = new java.util.HashMap<>();
    private static final java.util.Map<String, String> VANILLA_TO_MOD_ITEM = new java.util.HashMap<>();
    static {
        for (var alias : com.kingodogo.buildscape.registry.VanillaReplacementAliases.ALL) {
            if (alias.block()) VANILLA_TO_MOD_BLOCK.put(alias.target(), alias.source());
            if (alias.item()) VANILLA_TO_MOD_ITEM.put(alias.target(), alias.source());
        }
    }

    @Override public net.minecraft.world.level.block.Block getBlock(CommonId id) {
        var block = super.getBlock(id);
        if (id == null || !"minecraft".equals(id.getNamespace()) || block != net.minecraft.world.level.block.Blocks.AIR) return block;
        String mapped = VANILLA_TO_MOD_BLOCK.get(id.toString());
        return super.getBlock(mapped != null ? CommonId.parse(mapped) : new CommonId("buildscape", id.getPath()));
    }
    @Override public net.minecraft.world.item.Item getItem(CommonId id) {
        var item = super.getItem(id);
        if (id == null || !"minecraft".equals(id.getNamespace()) || item != net.minecraft.world.item.Items.AIR) return item;
        String mapped = VANILLA_TO_MOD_ITEM.get(id.toString());
        return super.getItem(mapped != null ? CommonId.parse(mapped) : new CommonId("buildscape", id.getPath()));
    }
    @Override public net.minecraft.world.item.Item createExperienceBucketItem(net.minecraft.world.item.Item.Properties properties) {
        return new com.kingodogo.buildscape.item.ForgeExperienceBucketItem(
                com.kingodogo.buildscape.fluid.ForgeExperienceFluids.EXPERIENCE_STILL, properties);
    }
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity>
    net.minecraft.world.level.block.entity.BlockEntityType<T> createBlockEntityTypeForBlocks(BlockEntityFactory<T> factory,
                                                                                          net.minecraft.world.level.block.Block... blocks) {
        return net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(factory::create, blocks).build(null);
    }
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity>
    net.minecraft.world.level.block.entity.BlockEntityType<T> createBlockEntityType(BlockEntityFactory<T> factory,
            java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> valid) {
        var blocks = ((ForgeRegistryAdapter) Services.REGISTRY).getModBlocks().values().stream()
                .filter(block -> valid.test(block.defaultBlockState())).toArray(net.minecraft.world.level.block.Block[]::new);
        return createBlockEntityTypeForBlocks(factory, blocks);
    }
    @Override public net.minecraft.world.level.material.Fluid getBucketFluid(net.minecraft.world.item.Item item) {
        return item instanceof net.minecraft.world.item.BucketItem bucket ? bucket.getFluid() : net.minecraft.world.level.material.Fluids.EMPTY;
    }

    @Override protected void registerFlowerPotPlants() {
        var pot = (net.minecraft.world.level.block.FlowerPotBlock) net.minecraft.world.level.block.Blocks.FLOWER_POT;
        var blocks = ((ForgeRegistryAdapter) Services.REGISTRY).getModBlocks();
        blocks.forEach((path, block) -> {
            if (path.startsWith("potted_")) {
                String plantPath = path.substring("potted_".length());
                if (blocks.containsKey(plantPath)) pot.addPlant(new ResourceLocation("buildscape", plantPath), () -> block);
            }
        });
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

    @Override public void registerWorldGen() {
        super.registerWorldGen();
        com.kingodogo.buildscape.worldgen.LoaderWorldGen.register((ForgeRegistryAdapter) Services.REGISTRY);
    }
    @Override public void registerConfiguredFeature(CommonId id, Object value) {
        if (!com.kingodogo.buildscape.worldgen.LoaderWorldGen.contains(id)) {
            throw new IllegalStateException("Unscheduled configured feature: " + id);
        }
    }

    @Override
    public <V> void register(Registry<V> registry, CommonId id, V value) {
        ((ForgeRegistryAdapter) Services.REGISTRY).enqueue(registry, id, value);
    }

    @Override
    public void registerParticleType(CommonId id, ParticleType<?> type) {
        register(Registry.PARTICLE_TYPE, id, type);
    }

    @Override
    public net.minecraft.stats.Stat<?> registerCustomStat(String registryName, CommonId statId) {
        // CUSTOM_STAT is a vanilla registry, not an IForgeRegistryEntry registry.
        // Main registers the key in the minecraft namespace; player stats files store that key.
        ResourceLocation value = new ResourceLocation(statId.getNamespace(), statId.getPath());
        ResourceLocation key = new ResourceLocation(registryName);
        wrapRegistryAction(() -> {
            if (!Registry.CUSTOM_STAT.containsKey(key)) Registry.register(Registry.CUSTOM_STAT, key, value);
        });
        return net.minecraft.stats.Stats.CUSTOM.get(value, net.minecraft.stats.StatFormatter.DEFAULT);
    }

    @Override
    public void wrapRegistryAction(Runnable action) {
        // Forge owns intrusive holders and registry thawing. Keep its maps intact,
        // including during nested construction of blocks, items, BEs, entities and fluids.
        action.run();
    }
}
