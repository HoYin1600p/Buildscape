package com.kingodogo.buildscape;

import com.kingodogo.buildscape.adapter.client.GuiProvider;
import com.kingodogo.buildscape.platform.Services;
import net.minecraftforge.eventbus.api.IEventBus;

/** Client-only event bindings; never loaded by the dedicated server. */
@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
public final class BuildscapeForgeClient {
    private static final java.util.Map<net.minecraft.client.gui.screens.Screen,
            java.util.List<net.minecraft.client.gui.components.AbstractWidget>> pendingWidgets = new java.util.IdentityHashMap<>();
    private BuildscapeForgeClient() {}

    public static void register(IEventBus bus) {
        com.kingodogo.buildscape.adapter.client.SpecialItemRenderers.registerToIdMapper();
        com.kingodogo.buildscape.adapter.client.BiomeBrushTintSource.registerToIdMapper();
        net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(
                net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> GuiProvider.createConfigScreen(parent)));
        // Forge has no standalone-model event here, so the frame is loaded through its own blockstate definition.
        com.kingodogo.buildscape.adapter.client.ClientMixins.installExtraModelLookup(rl -> {
            String path = rl.getPath().startsWith("block/") ? rl.getPath().substring("block/".length()) : rl.getPath();
            return net.minecraft.client.Minecraft.getInstance().getModelManager().getModel(new net.minecraft.client.resources.model.ModelResourceLocation(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(rl.getNamespace(), path), ""));
        });
        bus.addListener((net.minecraftforge.client.event.ModelEvent.RegisterModelStateDefinitions event) ->
                event.register(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BuildscapeCommon.MOD_ID, "stringlight_frame"),
                        new net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block,
                                net.minecraft.world.level.block.state.BlockState>(net.minecraft.world.level.block.Blocks.AIR)
                                .create(net.minecraft.world.level.block.Block::defaultBlockState,
                                        net.minecraft.world.level.block.state.BlockState::new)));
        com.kingodogo.buildscape.adapter.client.ClientMixins.installWidgetRegistrar(
                (screen, widget) -> pendingWidgets.computeIfAbsent(screen, key -> new java.util.ArrayList<>()).add(widget));
        com.kingodogo.buildscape.adapter.client.DryFoliageColor.installHumidityAccess(
                biome -> biome.getModifiedClimateSettings().downfall());
        bus.addListener((net.minecraftforge.client.event.RegisterKeyMappingsEvent event) ->
                com.kingodogo.buildscape.client.ModKeyBinds.register(event::register));
        bus.addListener((net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent event) ->
                event.register(com.kingodogo.buildscape.client.tooltip.ShulkerBoxTooltipData.class,
                        com.kingodogo.buildscape.adapter.client.ShulkerTooltipComponent::new));
        bus.addListener((net.minecraftforge.client.event.ModelEvent.ModifyBakingResult event) ->
                event.getResults().blockStateModels().replaceAll((id, model) -> {
                    String path = id.id().getPath();
                    if (BuildscapeCommon.MOD_ID.equals(id.id().getNamespace()) && path.contains("_leaf_hedge"))
                        return new com.kingodogo.buildscape.client.TintedLeafHedgeModel(model);
                    return model;
                }));
        bus.addListener((net.minecraftforge.client.event.RegisterColorHandlersEvent.ColorResolvers event) ->
                event.register(com.kingodogo.buildscape.adapter.client.DryFoliageColor.DRY_FOLIAGE_RESOLVER));
        bus.addListener((net.minecraftforge.client.event.RegisterColorHandlersEvent.Block event) ->
                com.kingodogo.buildscape.adapter.client.FoliageColors.registerBlocks(event.getBlockColors()));
        bus.addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) ->
                Services.PLATFORM.wrapRegistryAction(() ->
                    com.kingodogo.buildscape.adapter.client.RenderFactory.withRegistrar(
                        new com.kingodogo.buildscape.adapter.client.RenderFactory.Registrar() {
                            public <T extends net.minecraft.world.level.block.entity.BlockEntity> void registerBlockEntity(
                                    net.minecraft.world.level.block.entity.BlockEntityType<T> type,
                                    net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T> provider) {
                                event.registerBlockEntityRenderer(type, provider);
                            }
                            public <T extends net.minecraft.world.entity.Entity> void registerEntity(
                                    net.minecraft.world.entity.EntityType<T> type,
                                    net.minecraft.client.renderer.entity.EntityRendererProvider<T> provider) {
                                event.registerEntityRenderer(type, provider);
                            }
                        }, Services.PLATFORM::registerRenderers)));
        bus.addListener(BuildscapeForgeClient::registerPoplarBoatRenderer);
        bus.addListener((net.minecraftforge.client.event.RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> {
                    com.kingodogo.buildscape.client.workbench.ClientBlockColorCatalog.invalidate();
                    com.kingodogo.buildscape.particle.FireflyTracker.clear();
                    com.kingodogo.buildscape.adapter.client.DryFoliageColor.init();
                }));
        bus.addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions event) ->
                Services.PLATFORM.registerLayerDefinitions((layer, supplier) -> event.registerLayerDefinition(
                        (net.minecraft.client.model.geom.ModelLayerLocation) layer,
                        () -> (net.minecraft.client.model.geom.builders.LayerDefinition) supplier.get())));
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) ->
                event.enqueueWork(() -> {
                    com.kingodogo.buildscape.client.ClientEvents.initializeConfigCallback();
                    net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(
                            com.kingodogo.buildscape.adapter.ExperienceFluids.still(), net.minecraft.client.renderer.RenderType.translucent());
                    net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(
                            com.kingodogo.buildscape.adapter.ExperienceFluids.flowing(), net.minecraft.client.renderer.RenderType.translucent());
                    for (var block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
                        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
                        if (!BuildscapeCommon.MOD_ID.equals(id.getNamespace())) continue;
                        // main's full 1.18.2 list: 1.21.1 keeps content 26.2 retired (eyeblossoms, 1.21.5 plants, ...).
                        var renderType = com.kingodogo.buildscape.adapter.client.BuildscapeRenderLayers.getRenderType(id.getPath());
                        if (renderType != null) net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(block, renderType); // null = solid
                    }
                }));
        var gameBus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        gameBus.addListener((net.minecraftforge.event.entity.player.ItemTooltipEvent event) ->
                com.kingodogo.buildscape.event.TagTooltipHandler.handleItemTooltip(event.getItemStack(), event.getToolTip()));
        // Mixin init hooks queue widgets before Forge publishes this event.
        // addListener attaches renderables, narration entries and input listeners together.
        gameBus.addListener((net.minecraftforge.client.event.ScreenEvent.Init.Post event) -> {
            var widgets = pendingWidgets.remove(event.getScreen());
            if (widgets != null) widgets.forEach(event::addListener);
        });
        gameBus.addListener((net.minecraftforge.client.event.ScreenEvent.MouseScrolled.Pre event) -> {
            if (event.getScreen() instanceof net.minecraft.client.gui.screens.advancements.AdvancementsScreen screen) {
                net.minecraft.client.gui.screens.advancements.AdvancementTab selectedTab = null;
                try {
                    var f = net.minecraft.client.gui.screens.advancements.AdvancementsScreen.class.getDeclaredField("selectedTab");
                    f.setAccessible(true);
                    selectedTab = (net.minecraft.client.gui.screens.advancements.AdvancementTab) f.get(screen);
                } catch (Throwable ignored) {}
                if (selectedTab != null) {
                    com.kingodogo.buildscape.client.ClientAdvancementEvents.pan(selectedTab,
                            event.getDeltaX(), event.getDeltaY());
                    event.setCanceled(true);
                }
            }
        });
        gameBus.addListener((net.minecraftforge.client.event.ViewportEvent.ComputeFogColor event) -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.level != null && com.kingodogo.buildscape.adapter.ExperienceFluids.still().isSame(
                    mc.level.getFluidState(event.getCamera().getBlockPosition()).getType())) {
                event.setRed(0.3F);
                event.setGreen(0.9F);
                event.setBlue(0.1F);
            }
        });
        gameBus.addListener((net.minecraftforge.client.event.ViewportEvent.RenderFog event) -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.level != null && com.kingodogo.buildscape.adapter.ExperienceFluids.still().isSame(
                    mc.level.getFluidState(event.getCamera().getBlockPosition()).getType())) {
                event.setNearPlaneDistance(0.5F);
                event.setFarPlaneDistance(12.0F);
                event.setCanceled(true);
            }
        });
        gameBus.addListener((net.minecraftforge.client.event.AddFramePassEvent event) -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.level == null || mc.player == null) return;
            var pass = event.createPass(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    BuildscapeCommon.MOD_ID, "level_overlays"));
            var bundle = event.getBundle();
            bundle.main = pass.readsAndWrites(bundle.main);
            var mainTarget = bundle.main;
            pass.executes(() -> {
                var target = mainTarget.get();
                if (target != null) target.bindWrite(false);
                var buffers = mc.renderBuffers().bufferSource();
                com.kingodogo.buildscape.client.ClientEvents.renderLevel(
                        new com.mojang.blaze3d.vertex.PoseStack(), mc.gameRenderer.getMainCamera(), buffers);
                buffers.endBatch();
            });
        });
        gameBus.addListener((net.minecraftforge.client.event.RenderHighlightEvent.Block event) -> {
            if (com.kingodogo.buildscape.client.ClientEvents.renderBlockHighlight(event.getPoseStack(),
                    event.getCamera(), event.getMultiBufferSource(), event.getTarget())) event.setCanceled(true);
        });
        bus.addListener((net.minecraftforge.client.event.AddGuiOverlayLayersEvent event) ->
                event.getLayeredDraw().add(
                        net.minecraftforge.client.gui.overlay.ForgeLayeredDraw.POST_SLEEP_STACK,
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BuildscapeCommon.MOD_ID, "overlays"),
                        (graphics, deltaTracker) -> {
            com.kingodogo.buildscape.adapter.client.ClientAccess.withGuiGraphics(graphics, () -> {
                com.kingodogo.buildscape.client.ClientEvents.renderOverlay(graphics.pose(), graphics.guiWidth(), graphics.guiHeight());
                com.kingodogo.buildscape.client.PillarOverlayHandler.renderOverlay(graphics.pose());
                com.kingodogo.buildscape.client.SawOverlayHandler.renderOverlay(graphics);
                com.kingodogo.buildscape.client.WrenchClientHandler.renderOverlay(graphics);
                var mc = net.minecraft.client.Minecraft.getInstance();
                String text = com.kingodogo.buildscape.client.TreeChopHandler.getOverlayText(mc.player, mc.hitResult);
                if (text != null && !text.isEmpty()) graphics.drawCenteredString(mc.font, text,
                        graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 30, 0xFFFFFF);
            });
        }));
        gameBus.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent.Post event) -> {
            com.kingodogo.buildscape.client.ClientEvents.onClientTick();
            com.kingodogo.buildscape.adapter.client.HazeBushParticleHandler.clientTick();
            com.kingodogo.buildscape.adapter.client.GeyserParticleHandler.onClientTick();
        });
        gameBus.addListener((net.minecraftforge.client.event.InputEvent.Key event) ->
                com.kingodogo.buildscape.client.ClientEvents.onKeyInput(event.getKey(), event.getAction()));
        gameBus.addListener((net.minecraftforge.client.event.InputEvent.MouseButton.Post event) -> {
            if (event.getButton() == 1 && event.getAction() == 1) com.kingodogo.buildscape.client.ClientEvents.onRightClick();
        });
        gameBus.addListener((net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered event) -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (event.isAttack()) com.kingodogo.buildscape.client.BiomeBrushClientHandler.onAttack(mc.player, mc.hitResult);
            if (event.isAttack() && mc.screen == null && com.kingodogo.buildscape.client.TreeChopHandler.shouldCancelLeftClick(mc.player, mc.hitResult)) {
                event.setCanceled(true);
                event.setSwingHand(true);
            }
        });
        gameBus.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) -> {
            com.kingodogo.buildscape.client.ClientEvents.onClientDisconnect();
            com.kingodogo.buildscape.adapter.client.HazeBushParticleHandler.clear();
        });
        gameBus.addListener((net.minecraftforge.event.level.LevelEvent.Unload event) -> {
            if (event.getLevel().isClientSide()) {
                com.kingodogo.buildscape.client.ClientEvents.onClientWorldUnload();
                com.kingodogo.buildscape.adapter.client.HazeBushParticleHandler.clear();
            }
        });
        gameBus.addListener((net.minecraftforge.event.level.ChunkEvent.Load event) -> {
            if (event.getLevel().isClientSide() && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
                com.kingodogo.buildscape.adapter.client.HazeBushParticleHandler.onChunkLoad(chunk);
                com.kingodogo.buildscape.client.AuroraSkyManager.onChunkLoad(chunk);
            }
        });
        gameBus.addListener((net.minecraftforge.event.level.ChunkEvent.Unload event) -> {
            if (event.getLevel().isClientSide() && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
                com.kingodogo.buildscape.adapter.client.HazeBushParticleHandler.onChunkUnload(chunk);
                com.kingodogo.buildscape.client.AuroraSkyManager.onChunkUnload(chunk.getPos());
            }
        });
    }

    /** Forge adds the model/texture-pair hook; common compiles against vanilla. */
    @SuppressWarnings("unchecked")
    private static void registerPoplarBoatRenderer(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        Services.PLATFORM.wrapRegistryAction(() -> event.registerEntityRenderer(
                (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.vehicle.Boat>) Services.PLATFORM.getPoplarBoatEntityType(),
                context -> new net.minecraft.client.renderer.entity.BoatRenderer(context, com.kingodogo.buildscape.adapter.client.RenderFactory.POPLAR_BOAT_LAYER)));
    }

}

