package com.kingodogo.buildscape;

import com.kingodogo.buildscape.adapter.GuiProvider;
import com.kingodogo.buildscape.adapter.ParticleFactory;
import com.kingodogo.buildscape.adapter.RenderFactory;
import com.kingodogo.buildscape.menu.ModMenuTypes;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.common.NeoForge;
import java.util.function.Function;

final class BuildscapeNeoForgeClient {
    private BuildscapeNeoForgeClient() {}
    static void register(IEventBus bus) {
        net.neoforged.fml.ModLoadingContext.get().registerExtensionPoint(
                net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                () -> (container, parent) -> com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.createConfigScreen(parent));
        bus.addListener(BuildscapeNeoForgeClient::keys);
        bus.addListener((net.neoforged.neoforge.client.event.AddClientReloadListenersEvent event) ->
                event.addListener(net.minecraft.resources.Identifier.fromNamespaceAndPath("buildscape", "client_caches"),
                        (net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> {
                            com.kingodogo.buildscape.client.workbench.ClientBlockColorCatalog.invalidate();
                            com.kingodogo.buildscape.particle.FireflyTracker.clear();
                        }));
        bus.addListener(BuildscapeNeoForgeClient::fluidModels);
        bus.addListener(BuildscapeNeoForgeClient::fluidExtensions);
        bus.addListener(BuildscapeNeoForgeClient::setup);
        bus.addListener(BuildscapeNeoForgeClient::screens);
        bus.addListener(BuildscapeNeoForgeClient::particles);
        bus.addListener(BuildscapeNeoForgeClient::renderers);
        bus.addListener(BuildscapeNeoForgeClient::specialModels);
        bus.addListener(BuildscapeNeoForgeClient::guiLayers);
        bus.addListener(BuildscapeNeoForgeClient::blockColors);
        bus.addListener(BuildscapeNeoForgeClient::itemTintSources);
        bus.addListener(BuildscapeNeoForgeClient::itemColors);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForgeClient::tick);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForgeClient::worldOverlays);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForgeClient::keyInput);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForgeClient::mouseInput);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForgeClient::interaction);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForgeClient::highlight);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForgeClient::disconnect);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForgeClient::unload);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent.class, event -> {
            com.kingodogo.buildscape.event.TagTooltipHandler.handleItemTooltip(event.getItemStack(), event.getToolTip());
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.level.ChunkEvent.Load.class, event -> {
            if (event.getLevel().isClientSide() && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
                com.kingodogo.buildscape.client.AuroraSkyManager.onChunkLoad(chunk);
            }
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.level.ChunkEvent.Unload.class, event -> {
            if (event.getLevel().isClientSide() && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
                com.kingodogo.buildscape.client.AuroraSkyManager.onChunkUnload(chunk.getPos());
            }
        });
    }
    private static void blockColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources event) {
        com.kingodogo.buildscape.client.FoliageColors.register(event.getBlockColors());
    }
    private static void itemTintSources(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.ItemTintSources event) {
        com.kingodogo.buildscape.adapter.client.BiomeBrushTintSource.register(event::register);
    }
    private static void itemColors(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult event) {
        event.getBakingResult().itemStackModels().replaceAll(
                com.kingodogo.buildscape.client.FoliageColors::tintItem);
    }
    private static void keys(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) {
        com.kingodogo.buildscape.client.ModKeyBinds.register(event::register);
    }
    private static void keyInput(net.neoforged.neoforge.client.event.InputEvent.Key event) {
        com.kingodogo.buildscape.client.ClientEvents.onKeyInput(event.getKey(), event.getAction());
    }
    private static void mouseInput(net.neoforged.neoforge.client.event.InputEvent.MouseButton.Post event) {
        if (event.getButton() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT && event.getAction() == 1) com.kingodogo.buildscape.client.ClientEvents.onRightClick();
    }
    private static void interaction(net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (event.isAttack()) com.kingodogo.buildscape.client.BiomeBrushClientHandler.onAttack(mc.player, mc.hitResult);
        if (event.isAttack() && !com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.isScreenOpen()
                && com.kingodogo.buildscape.client.TreeChopHandler.shouldCancelLeftClick(mc.player, mc.hitResult)) {
            event.setCanceled(true);
            event.setSwingHand(true);
        }
    }
    private static void highlight(net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent event) {
        if (com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.extractBlockHighlight(
                event.getCamera(), event.getHitResult(), event.getLevelRenderState())) event.setCanceled(true);
    }
    private static void disconnect(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        com.kingodogo.buildscape.client.ClientEvents.onClientDisconnect();
        com.kingodogo.buildscape.adapter.client.HollowLogRenderer.clearFailedRenderCache();
        com.kingodogo.buildscape.adapter.client.PillarRenderer.clearFailedRenderCache();
        com.kingodogo.buildscape.client.particle.HazeBushParticleHandler.clear();
        com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.clearInputRenderState();
    }
    private static void unload(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            com.kingodogo.buildscape.client.ClientEvents.onClientWorldUnload();
            com.kingodogo.buildscape.adapter.client.HollowLogRenderer.clearFailedRenderCache();
            com.kingodogo.buildscape.adapter.client.PillarRenderer.clearFailedRenderCache();
            com.kingodogo.buildscape.client.particle.HazeBushParticleHandler.clear();
            com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.clearInputRenderState();
        }
    }
    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(com.kingodogo.buildscape.client.ClientEvents::initializeConfigCallback);
    }
    private static void fluidModels(net.neoforged.neoforge.client.event.RegisterFluidModelsEvent event) {
        event.register(com.kingodogo.buildscape.adapter.client.ExperienceFluidModel.create(),
                com.kingodogo.buildscape.adapter.fluid.ExperienceFluids.still(),
                com.kingodogo.buildscape.adapter.fluid.ExperienceFluids.flowing());
    }
    private static void fluidExtensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override public void modifyFogColor(net.minecraft.client.Camera camera, float partialTick,
                    net.minecraft.client.multiplayer.ClientLevel level, int renderDistance, float darken,
                    org.joml.Vector4f color) {
                com.kingodogo.buildscape.adapter.client.ExperienceFluidFog.color(color);
            }
            @Override public void modifyFogRender(net.minecraft.client.Camera camera,
                    net.minecraft.client.renderer.fog.environment.FogEnvironment environment,
                    float renderDistance, float partialTick, net.minecraft.client.renderer.fog.FogData fog) {
                com.kingodogo.buildscape.adapter.client.ExperienceFluidFog.distances(fog);
            }
        }, com.kingodogo.buildscape.fluid.NeoForgeExperienceFluids.type());
    }
    private static void tick(ClientTickEvent.Post event) {
        com.kingodogo.buildscape.client.ClientEvents.onClientTick();
        com.kingodogo.buildscape.client.particle.HazeBushParticleHandler.clientTick();
    }
    private static void screens(RegisterMenuScreensEvent event) {
        GuiProvider.registerMenuScreens(new GuiProvider.Registrar() {
            public void registerWorkbench() { event.register(ModMenuTypes.BUILDERS_WORKBENCH_MENU, GuiProvider::createWorkbenchScreen); }
            public void registerPouch() { event.register(ModMenuTypes.BUILDERS_POUCH_MENU, GuiProvider::createPouchScreen); }
        });
    }
    private static void particles(RegisterParticleProvidersEvent event) {
        ParticleFactory.registerProviders(new ParticleFactory.Registrar() {
            public <T extends ParticleOptions> void register(ParticleType<T> type, Function<SpriteSet, ParticleProvider<T>> factory) {
                // Replace the age-based confetti provider with the reference's random shapes.
                Function<SpriteSet, ParticleProvider<T>> selected = type.equals(com.kingodogo.buildscape.particle.ModParticles.CONFETTI.get())
                        ? com.kingodogo.buildscape.client.particle.ConfettiParticle::provider : factory;
                event.registerSpriteSet(type, selected::apply);
            }
            public <T extends ParticleOptions> void registerDirect(ParticleType<T> type, ParticleProvider<T> provider) {
                event.registerSpecial(type, provider);
            }
        });
    }
    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        RenderFactory.registerRenderers(event::registerEntityRenderer);
        RenderFactory.registerBlockEntityRenderers(event::registerBlockEntityRenderer);
    }
    private static void specialModels(net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent event) {
        com.kingodogo.buildscape.adapter.client.SpecialItemRenderers.register(event::register);
    }
    private static void guiLayers(net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) {
        event.registerAboveAll(net.minecraft.resources.Identifier.fromNamespaceAndPath("buildscape", "overlay"),
                (graphics, delta) -> com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderClientOverlay(
                        graphics, graphics.guiWidth(), graphics.guiHeight()));
    }
    private static void worldOverlays(net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent event) {
        com.kingodogo.buildscape.adapter.client.ClientWorldHooks.collectWorldOverlays(
                event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState());
        com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.collectBlockHighlight(
                event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState());
    }
}
