package com.kingodogo.buildscape;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.adapter.GuiProvider;
import com.kingodogo.buildscape.adapter.ParticleFactory;
import com.kingodogo.buildscape.adapter.RenderFactory;
import com.kingodogo.buildscape.adapter.PacketFactory.BuildscapeCustomPayload;
import com.kingodogo.buildscape.menu.ModMenuTypes;
import com.kingodogo.buildscape.network.PacketDirection;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import java.util.function.Function;

public class BuildscapeFabricClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        // Minecraft has not created BlockColors yet during client init; Fabric API applies these once it exists.
        com.kingodogo.buildscape.client.FoliageColors.register(
                net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry::register);
        com.kingodogo.buildscape.client.ModKeyBinds.register(
                net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper::registerKeyMapping);
        // Mod Menu is not on this module's classpath. Its optional config-screen
        // integration must be added together with its API dependency and entrypoint.
        // Raw input and camera hooks live in the client-only entries of
        // buildscape-fabric.mixins.json. Hammer input runs once per mouse press.
        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, level, hand, pos, face) -> {
            if (level.isClientSide() && com.kingodogo.buildscape.client.TreeChopHandler.shouldCancelLeftClick(
                    player, new net.minecraft.world.phys.BlockHitResult(
                            net.minecraft.world.phys.Vec3.atCenterOf(pos), face, pos, false))) {
                Services.PLATFORM.swingPlayerHand(player, hand);
                return net.minecraft.world.InteractionResult.FAIL;
            }
            return net.minecraft.world.InteractionResult.PASS;
        });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(() -> {
                    com.kingodogo.buildscape.client.ClientEvents.onClientDisconnect();
                    com.kingodogo.buildscape.adapter.client.HollowLogRenderer.clearFailedRenderCache();
                    com.kingodogo.buildscape.adapter.client.PillarRenderer.clearFailedRenderCache();
                    com.kingodogo.buildscape.client.particle.HazeBushParticleHandler.clear();
                    com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.clearInputRenderState();
                }));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> {
            com.kingodogo.buildscape.client.ClientEvents.onClientWorldUnload();
            com.kingodogo.buildscape.adapter.client.HollowLogRenderer.clearFailedRenderCache();
            com.kingodogo.buildscape.adapter.client.PillarRenderer.clearFailedRenderCache();
            com.kingodogo.buildscape.client.particle.HazeBushParticleHandler.clear();
            com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.clearInputRenderState();
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) ->
                com.kingodogo.buildscape.event.ItemFrameParticleHandler.onEntityLeave(entity, world));
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register(
                (context, target) -> {
                    if (com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.extractBlockHighlight(
                            context.camera(), target, context.levelState())) {
                        context.levelState().blockOutlineRenderState = null;
                    }
                });
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(context ->
                com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.collectBlockHighlight(
                        context.poseStack(), context.submitNodeCollector(), context.levelState()));
        net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry.register(
                com.kingodogo.buildscape.adapter.fluid.ExperienceFluids.still(),
                com.kingodogo.buildscape.adapter.fluid.ExperienceFluids.flowing(),
                com.kingodogo.buildscape.adapter.client.ExperienceFluidModel.create());
        com.kingodogo.buildscape.adapter.client.SpecialItemRenderers.registerFabric();
        com.kingodogo.buildscape.adapter.client.BiomeBrushTintSource.registerFabric();
        GuiProvider.registerMenuScreens(new GuiProvider.Registrar() {
            @SuppressWarnings("unchecked")
            public void registerWorkbench() {
                MenuScreens.register(
                        (net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) (Object) net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                        ModMenuTypes.BUILDERS_WORKBENCH_MENU, GuiProvider::createWorkbenchScreen);
            }
            @SuppressWarnings("unchecked")
            public void registerPouch() {
                MenuScreens.register(
                        (net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) (Object) net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                        ModMenuTypes.BUILDERS_POUCH_MENU, GuiProvider::createPouchScreen);
            }
        });
        ParticleFactory.registerProviders(new ParticleFactory.Registrar() {
            public <T extends ParticleOptions> void register(ParticleType<T> type, Function<SpriteSet, ParticleProvider<T>> factory) {
                // Replace the age-based confetti provider with the reference's random shapes.
                Function<SpriteSet, ParticleProvider<T>> selected = type.equals(com.kingodogo.buildscape.particle.ModParticles.CONFETTI.get())
                        ? com.kingodogo.buildscape.client.particle.ConfettiParticle::provider : factory;
                ParticleProviderRegistry.getInstance().register(type,
                        (ParticleProviderRegistry.PendingParticleProvider<T>) selected::apply);
            }
            public <T extends ParticleOptions> void registerDirect(ParticleType<T> type, ParticleProvider<T> provider) {
                ParticleProviderRegistry.getInstance().register(type, provider);
            }
        });
        RenderFactory.registerRenderers(new RenderFactory.EntityRegistrar() {
            @SuppressWarnings("unchecked")
            public <T extends net.minecraft.world.entity.Entity> void register(net.minecraft.world.entity.EntityType<? extends T> type, net.minecraft.client.renderer.entity.EntityRendererProvider<T> provider) {
                EntityRenderers.register(
                        (net.minecraft.core.WritableRegistry<net.minecraft.client.renderer.entity.EntityRendererProvider<?>>) (Object) net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                        type, provider);
            }
        });
        RenderFactory.registerBlockEntityRenderers(new RenderFactory.BlockEntityRegistrar() {
            @SuppressWarnings("unchecked")
            public <T extends net.minecraft.world.level.block.entity.BlockEntity, S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void register(net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type, net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
                net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(
                        (net.minecraft.core.WritableRegistry<net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>>) (Object) net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                        type, provider);
            }
        });
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("buildscape", "overlay"), graphics ->
                        com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.renderClientOverlay(
                                graphics, graphics.guiWidth(), graphics.guiHeight()));
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(context ->
                com.kingodogo.buildscape.adapter.client.ClientWorldHooks.collectWorldOverlays(
                        context.poseStack(), context.submitNodeCollector(), context.levelState()));
        com.kingodogo.buildscape.client.ClientEvents.initializeConfigCallback();
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
                .registerReloadListener(Identifier.fromNamespaceAndPath("buildscape", "client_caches"),
                        (net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> {
                            com.kingodogo.buildscape.client.workbench.ClientBlockColorCatalog.invalidate();
                            com.kingodogo.buildscape.particle.FireflyTracker.clear();
                        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_LOAD.register((level, chunk) ->
                com.kingodogo.buildscape.client.AuroraSkyManager.onChunkLoad(chunk));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) ->
                com.kingodogo.buildscape.client.AuroraSkyManager.onChunkUnload(chunk.getPos()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            com.kingodogo.buildscape.client.ClientEvents.onClientTick();
            com.kingodogo.buildscape.client.particle.HazeBushParticleHandler.clientTick();
        });
        for (var descriptor : com.kingodogo.buildscape.network.PacketFactory.getRegisteredDescriptors()) {
            if (descriptor.direction() != PacketDirection.SERVER_TO_CLIENT) continue;
            var type = new CustomPacketPayload.Type<BuildscapeCustomPayload>(Identifier.fromNamespaceAndPath(
                    descriptor.id().getNamespace(), descriptor.id().getPath()));
            ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                    com.kingodogo.buildscape.network.PacketFactory.handleClientbound(
                            descriptor.id(), payload.data(), context.player()));
        }
    }
}
