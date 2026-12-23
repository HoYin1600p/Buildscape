package com.kingodogo.buildscape;

import com.kingodogo.buildscape.event.ForgeGameplayEvents;
import com.kingodogo.buildscape.event.LoaderDispenserSetup;
import com.kingodogo.buildscape.network.ForgePacketFactory;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader;
import com.kingodogo.buildscape.registry.ForgeRegistryAdapter;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(BuildscapeCommon.MOD_ID)
public final class BuildscapeForge {
    private static final net.minecraftforge.registries.DeferredRegister<net.minecraftforge.fluids.FluidType> FLUID_TYPES =
            net.minecraftforge.registries.DeferredRegister.create(
                    net.minecraftforge.registries.ForgeRegistries.Keys.FLUID_TYPES, BuildscapeCommon.MOD_ID);
    private static final net.minecraftforge.registries.RegistryObject<net.minecraftforge.fluids.FluidType> EXPERIENCE_FLUID_TYPE =
            FLUID_TYPES.register("experience", () -> new net.minecraftforge.fluids.FluidType(
                    net.minecraftforge.fluids.FluidType.Properties.create()
                            .descriptionId("block.buildscape.experience_liquid")
                            .lightLevel(com.kingodogo.buildscape.fluid.ExperienceFluidProperties.LIGHT_LEVEL)
                            .density(com.kingodogo.buildscape.fluid.ExperienceFluidProperties.DENSITY)
                            .viscosity(com.kingodogo.buildscape.fluid.ExperienceFluidProperties.VISCOSITY)
                            .canSwim(true)
                            .canExtinguish(true)
                            .supportsBoating(true)
                            .fallDistanceModifier(0.0F)
                            .canHydrate(true)
                            .sound(net.minecraftforge.common.SoundActions.BUCKET_FILL, net.minecraft.sounds.SoundEvents.BUCKET_FILL)
                            .sound(net.minecraftforge.common.SoundActions.BUCKET_EMPTY, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY)
                            .sound(net.minecraftforge.common.SoundActions.FLUID_VAPORIZE, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH)) {
                // Forge only calls this on the client, so the extension class never loads on a dedicated server.
                @Override
                public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions> consumer) {
                    consumer.accept(new net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions() {
                        @Override public net.minecraft.resources.ResourceLocation getStillTexture() {
                            return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BuildscapeCommon.MOD_ID, "fluid/experience_still");
                        }
                        @Override public net.minecraft.resources.ResourceLocation getFlowingTexture() {
                            return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BuildscapeCommon.MOD_ID, "fluid/experience_flow");
                        }
                    });
                }
            });

    public BuildscapeForge(FMLJavaModLoadingContext context) {
        var modBus = context.getModEventBus();
        FLUID_TYPES.register(modBus);
        com.kingodogo.buildscape.adapter.ExperienceFluids.installFactories(
                () -> new com.kingodogo.buildscape.adapter.ExperienceFluids.Source() {
                    @Override public boolean canConvertToSource(net.minecraft.world.level.material.FluidState state,
                            net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) { return false; }
                    @Override public net.minecraftforge.fluids.FluidType getFluidType() {
                        return EXPERIENCE_FLUID_TYPE.get();
                    }
                },
                () -> new com.kingodogo.buildscape.adapter.ExperienceFluids.Flowing() {
                    @Override public boolean canConvertToSource(net.minecraft.world.level.material.FluidState state,
                            net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) { return false; }
                    @Override public net.minecraftforge.fluids.FluidType getFluidType() {
                        return EXPERIENCE_FLUID_TYPE.get();
                    }
                });
        Services.PLATFORM.wrapRegistryAction(BuildscapeCommon::prepareRegistration);
        modBus.addListener(((ForgeRegistryAdapter) Services.REGISTRY)::onRegister);
        ((ForgePacketFactory) Services.PACKET_FACTORY).installChannel();
        modBus.addListener(BuildscapeForge::commonSetup);
        modBus.addListener(BuildscapeForge::registerAttributes);
        MinecraftForge.EVENT_BUS.addListener(BuildscapeForge::addReloadListeners);
        MinecraftForge.EVENT_BUS.addListener(BuildscapeForge::serverAboutToStart);
        MinecraftForge.EVENT_BUS.addListener(BuildscapeForge::serverStarted);
        MinecraftForge.EVENT_BUS.addListener(BuildscapeForge::serverStopped);
        ForgeGameplayEvents.register();
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
            BuildscapeForgeClient.register(modBus);
        }
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TagsUpdatedEvent event) ->
                com.kingodogo.buildscape.config.PillarParticleConfig.clearClientMatchCache());
        com.kingodogo.buildscape.config.PillarParticleConfig.addConfigReloadCallback(remote -> {
            var server = com.kingodogo.buildscape.adapter.PacketFactory.getServer();
            if (!remote && server != null && server.isRunning()) server.execute(() ->
                    com.kingodogo.buildscape.network.PacketFactory.sendToAll(new com.kingodogo.buildscape.network.SyncConfigPacket(
                            com.kingodogo.buildscape.config.PillarParticleConfig.getServerConfig())));
        });
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(BuildscapeForge::init);
    }

    public static void init() {
        BuildscapeCommon.init();
        LoaderDispenserSetup.register();
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        Services.PLATFORM.registerEntityAttributes(event::put);
    }

    private static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(Services.PLATFORM.createRecipeReloadListener(
                BuildScapeRecipeLoader.forReload(event.getServerResources().getRecipeManager())));
    }

    private static void serverAboutToStart(ServerAboutToStartEvent event) {
        com.kingodogo.buildscape.adapter.PacketFactory.setServer(event.getServer());
    }

    private static void serverStarted(ServerStartedEvent event) {
        com.kingodogo.buildscape.adapter.PacketFactory.setServer(event.getServer());
        BuildscapeCommon.setServerFullyInitialized(true);
    }

    private static void serverStopped(ServerStoppedEvent event) {
        BuildScapeRecipeLoader.INSTANCE.setCurrentRecipeManager(null);
        com.kingodogo.buildscape.adapter.PacketFactory.setServer(null);
        BuildscapeCommon.setServerFullyInitialized(false);
    }
}
