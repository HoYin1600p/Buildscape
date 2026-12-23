package com.kingodogo.buildscape;

import net.neoforged.fml.common.Mod;

@Mod("buildscape")
public class BuildscapeNeoForge {
    private static final net.neoforged.neoforge.registries.DeferredRegister<net.neoforged.neoforge.fluids.FluidType> FLUID_TYPES =
            net.neoforged.neoforge.registries.DeferredRegister.create(
                    net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES, BuildscapeCommon.MOD_ID);
    private static final net.neoforged.neoforge.registries.DeferredHolder<net.neoforged.neoforge.fluids.FluidType,
            net.neoforged.neoforge.fluids.FluidType> EXPERIENCE_FLUID_TYPE =
            FLUID_TYPES.register("experience", () -> new net.neoforged.neoforge.fluids.FluidType(
                    net.neoforged.neoforge.fluids.FluidType.Properties.create()
                            .descriptionId("block.buildscape.experience_liquid")
                            .lightLevel(com.kingodogo.buildscape.fluid.ExperienceFluidProperties.LIGHT_LEVEL)
                            .density(com.kingodogo.buildscape.fluid.ExperienceFluidProperties.DENSITY)
                            .viscosity(com.kingodogo.buildscape.fluid.ExperienceFluidProperties.VISCOSITY)
                            .canSwim(true)
                            .canExtinguish(true)
                            .supportsBoating(true)
                            .fallDistanceModifier(0.0F)
                            .canHydrate(true)
                            .sound(net.neoforged.neoforge.common.SoundActions.BUCKET_FILL, net.minecraft.sounds.SoundEvents.BUCKET_FILL)
                            .sound(net.neoforged.neoforge.common.SoundActions.BUCKET_EMPTY, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY)
                            .sound(net.neoforged.neoforge.common.SoundActions.FLUID_VAPORIZE, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH)) {
                // NeoForge only calls this on the client, so the extension class never loads on a dedicated server.
                @Override
                public void initializeClient(java.util.function.Consumer<net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions> consumer) {
                    consumer.accept(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
                        @Override public net.minecraft.resources.ResourceLocation getStillTexture() {
                            return new net.minecraft.resources.ResourceLocation(BuildscapeCommon.MOD_ID, "fluid/experience_still");
                        }
                        @Override public net.minecraft.resources.ResourceLocation getFlowingTexture() {
                            return new net.minecraft.resources.ResourceLocation(BuildscapeCommon.MOD_ID, "fluid/experience_flow");
                        }
                    });
                }
            });

    public BuildscapeNeoForge(net.neoforged.bus.api.IEventBus modEventBus, net.neoforged.fml.ModContainer modContainer) {
        FLUID_TYPES.register(modEventBus);
        com.kingodogo.buildscape.adapter.ExperienceFluids.installFactories(
                () -> new com.kingodogo.buildscape.adapter.ExperienceFluids.Source() {
                    @Override public boolean canConvertToSource(net.minecraft.world.level.material.FluidState state,
                            net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) { return false; }
                    @Override public net.neoforged.neoforge.fluids.FluidType getFluidType() {
                        return EXPERIENCE_FLUID_TYPE.get();
                    }
                },
                () -> new com.kingodogo.buildscape.adapter.ExperienceFluids.Flowing() {
                    @Override public boolean canConvertToSource(net.minecraft.world.level.material.FluidState state,
                            net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) { return false; }
                    @Override public net.neoforged.neoforge.fluids.FluidType getFluidType() {
                        return EXPERIENCE_FLUID_TYPE.get();
                    }
                });
        com.kingodogo.buildscape.BuildscapeCommon.prepareRegistration();
        modEventBus.addListener(((com.kingodogo.buildscape.registry.NeoForgeRegistryAdapter)
                com.kingodogo.buildscape.platform.Services.REGISTRY)::onRegister);
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) -> event.enqueueWork(BuildscapeNeoForge::init));
        registerPayloadHandlers(modEventBus);
        registerServerRecipeReloading();
        modEventBus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) ->
                com.kingodogo.buildscape.platform.Services.PLATFORM.registerEntityAttributes(event::put));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerAboutToStartEvent event) ->
                com.kingodogo.buildscape.adapter.PacketFactory.setServer(event.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent event) -> {
            com.kingodogo.buildscape.adapter.PacketFactory.setServer(event.getServer());
            BuildscapeCommon.setServerFullyInitialized(true);
        });
        com.kingodogo.buildscape.event.NeoForgeGameplayEvents.register();
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) BuildscapeNeoForgeClient.register(modEventBus, modContainer);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TagsUpdatedEvent event) ->
                com.kingodogo.buildscape.config.PillarParticleConfig.clearClientMatchCache());
        com.kingodogo.buildscape.config.PillarParticleConfig.addConfigReloadCallback(remote -> {
            var server = com.kingodogo.buildscape.adapter.PacketFactory.getServer();
            if (!remote && server != null && server.isRunning()) server.execute(() ->
                    com.kingodogo.buildscape.network.PacketFactory.sendToAll(new com.kingodogo.buildscape.network.SyncConfigPacket(
                            com.kingodogo.buildscape.config.PillarParticleConfig.getServerConfig())));
        });
    }
    private void registerServerRecipeReloading() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.AddReloadListenerEvent event) -> {
            event.addListener(com.kingodogo.buildscape.platform.Services.PLATFORM.createRecipeReloadListener(
                    com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader.forReload(
                            event.getServerResources().getRecipeManager())));
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> {
            com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader.INSTANCE
                    .setCurrentRecipeManager(null);
            com.kingodogo.buildscape.adapter.PacketFactory.setServer(null);
            BuildscapeCommon.setServerFullyInitialized(false);
        });
    }

    private void registerPayloadHandlers(net.neoforged.bus.api.IEventBus modEventBus) {
        modEventBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) -> {
            net.neoforged.neoforge.network.registration.PayloadRegistrar registrar = event.registrar(com.kingodogo.buildscape.network.ModPackets.PROTOCOL_NAME);
            for (com.kingodogo.buildscape.network.IPacketFactory.PacketDescriptor desc : com.kingodogo.buildscape.network.PacketFactory.getRegisteredDescriptors()) {
                net.minecraft.resources.ResourceLocation loc = new net.minecraft.resources.ResourceLocation(desc.id().getNamespace(), desc.id().getPath());
                net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<com.kingodogo.buildscape.adapter.PacketFactory.BuildscapeCustomPayload> type =
                        new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(loc);
                net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf, com.kingodogo.buildscape.adapter.PacketFactory.BuildscapeCustomPayload> codec =
                        com.kingodogo.buildscape.adapter.PacketFactory.BuildscapeCustomPayload.codec(type);

                if (desc.direction() == com.kingodogo.buildscape.network.PacketDirection.CLIENT_TO_SERVER) {
                    registrar.playToServer(type, codec, (payload, context) -> {
                        context.enqueueWork(() -> {
                            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                                com.kingodogo.buildscape.network.PacketFactory.handleServerbound(desc.id(), payload.data(), player);
                            }
                        });
                    });
                } else {
                    registrar.playToClient(type, codec, (payload, context) -> {
                        context.enqueueWork(() -> {
                            com.kingodogo.buildscape.network.PacketFactory.handleClientbound(desc.id(), payload.data(), context.player());
                        });
                    });
                }
            }
        });
    }

    public static void init() {
        BuildscapeCommon.init();
        com.kingodogo.buildscape.event.LoaderDispenserSetup.register();
    }
}
