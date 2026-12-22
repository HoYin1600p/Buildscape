package com.kingodogo.buildscape;

import com.kingodogo.buildscape.adapter.PlatformAdapterBase;
import com.kingodogo.buildscape.adapter.PacketFactory.BuildscapeCustomPayload;
import com.kingodogo.buildscape.network.PacketDirection;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

public class BuildscapeFabric implements ModInitializer {
    @Override public void onInitialize() { init(); }
    private static final com.kingodogo.buildscape.registry.StartupOnce STARTUP = new com.kingodogo.buildscape.registry.StartupOnce();

    public static void init() {
        STARTUP.run(() -> {
            net.fabricmc.fabric.api.attachment.v1.AttachmentType<net.minecraft.nbt.CompoundTag> persistentData =
                    net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.<net.minecraft.nbt.CompoundTag>builder()
                            .initializer(net.minecraft.nbt.CompoundTag::new)
                            .persistent(com.kingodogo.buildscape.data.PersistentData.CODEC)
                            .buildAndRegister(Identifier.fromNamespaceAndPath(
                                    BuildscapeCommon.MOD_ID, com.kingodogo.buildscape.data.PersistentData.ATTACHMENT_PATH));
            com.kingodogo.buildscape.data.PersistentData.install(owner -> {
                var target = (net.fabricmc.fabric.api.attachment.v1.AttachmentTarget) owner;
                boolean fresh = !target.hasAttached(persistentData);
                net.minecraft.nbt.CompoundTag data = target.getAttachedOrCreate(persistentData);
                // Saves from 1.21.x and older kept this data under ForgeData: copy it across once.
                if (fresh && owner instanceof com.kingodogo.buildscape.data.LegacyPersistentData legacy) {
                    com.kingodogo.buildscape.data.PersistentData.migrateLegacy(data, legacy.buildscape$takeLegacyPersistentData());
                }
                return data;
            });
            com.kingodogo.buildscape.data.PersistentDataPeek.install(owner -> {
                var target = (net.fabricmc.fabric.api.attachment.v1.AttachmentTarget) owner;
                if (target.hasAttached(persistentData)) {
                    return target.getAttached(persistentData);
                }
                if (owner instanceof com.kingodogo.buildscape.data.LegacyPersistentData legacy) {
                    net.minecraft.nbt.CompoundTag legacyData = legacy.buildscape$peekLegacyPersistentData();
                    if (legacyData != null && !legacyData.isEmpty()) {
                        return legacyData;
                    }
                }
                return null;
            });
            BuildscapeCommon.init();
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server ->
                    com.kingodogo.buildscape.world.ModGameRules.syncIfChanged(server.overworld()));
            com.kingodogo.buildscape.config.PillarParticleConfig.addConfigReloadCallback(remote -> {
                var server = com.kingodogo.buildscape.adapter.PacketFactory.getServer();
                if (!remote && server != null && server.isRunning()) server.execute(() ->
                        com.kingodogo.buildscape.network.PacketFactory.sendToAll(new com.kingodogo.buildscape.network.SyncConfigPacket(
                                com.kingodogo.buildscape.config.PillarParticleConfig.getServerConfig())));
            });
            com.kingodogo.buildscape.event.LoaderDispenserSetup.register();
            com.kingodogo.buildscape.worldgen.ModBiomeModifications.register();
            Services.PLATFORM.registerEntityAttributes(FabricDefaultAttributeRegistry::register);
            ((PlatformAdapterBase) Services.PLATFORM).registerExperienceCauldronInteractions(
                    net.minecraft.core.cauldron.BuildscapeCauldronRegistration::register);
            ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
                    Identifier.fromNamespaceAndPath(BuildscapeCommon.MOD_ID, "dynamic_recipes"),
                    new net.minecraft.server.packs.resources.PreparableReloadListener() {
                        @Override
                        public java.util.concurrent.CompletableFuture<Void> reload(SharedState state,
                                java.util.concurrent.Executor prepareExecutor, PreparationBarrier barrier,
                                java.util.concurrent.Executor applyExecutor) {
                            var delegate = Services.PLATFORM.createRecipeReloadListener(BuildScapeRecipeLoader.forReload(
                                    state.get(net.fabricmc.fabric.api.resource.v1.DataResourceLoader.RECIPE_MANAGER_KEY)));
                            return delegate.reload(state, prepareExecutor, barrier, applyExecutor);
                        }
                    });
            ResourceLoader.get(PackType.SERVER_DATA).addListenerOrdering(
                    net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys.Server.RECIPES,
                    Identifier.fromNamespaceAndPath(BuildscapeCommon.MOD_ID, "dynamic_recipes"));
            ServerLifecycleEvents.SERVER_STARTING.register(server -> {
                BuildScapeRecipeLoader.INSTANCE.setCurrentRecipeManager(server.getRecipeManager());
                com.kingodogo.buildscape.adapter.PacketFactory.setServer(server);
            });
            ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
                BuildScapeRecipeLoader.INSTANCE.setCurrentRecipeManager(null);
                com.kingodogo.buildscape.adapter.PacketFactory.setServer(null);
                BuildscapeCommon.setServerFullyInitialized(false);
            });
            // A respawn or End exit creates a new player; carry the mod persistent keys over.
            net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) ->
                    com.kingodogo.buildscape.event.ModCommonEvents.onPlayerClone(oldPlayer, newPlayer));
            ServerLifecycleEvents.SERVER_STARTED.register(server -> BuildscapeCommon.setServerFullyInitialized(true));
            registerNetworking();
            com.kingodogo.buildscape.event.FabricGameplayEvents.register();
        });
    }

    private static void registerNetworking() {
        for (var descriptor : com.kingodogo.buildscape.network.PacketFactory.getRegisteredDescriptors()) {
            var type = new CustomPacketPayload.Type<BuildscapeCustomPayload>(Identifier.fromNamespaceAndPath(
                    descriptor.id().getNamespace(), descriptor.id().getPath()));
            var codec = BuildscapeCustomPayload.codec(type);
            if (descriptor.direction() == PacketDirection.CLIENT_TO_SERVER) {
                PayloadTypeRegistry.serverboundPlay().register(type, codec);
                ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                        com.kingodogo.buildscape.network.PacketFactory.handleServerbound(
                                descriptor.id(), payload.data(), context.player()));
            } else {
                PayloadTypeRegistry.clientboundPlay().register(type, codec);
            }
        }
    }
}
