package com.kingodogo.buildscape;

import com.kingodogo.buildscape.adapter.PlatformAdapterBase;
import com.kingodogo.buildscape.adapter.PacketFactory.BuildscapeCustomPayload;
import com.kingodogo.buildscape.network.PacketDirection;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.recipe.framework.BuildScapeRecipeLoader;
import com.kingodogo.buildscape.registry.NeoForgeRegistryAdapter;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.RegisterCauldronInteractionEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(BuildscapeCommon.MOD_ID)
public class BuildscapeNeoForge {
    private static final net.neoforged.neoforge.registries.DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENT_TYPES =
            net.neoforged.neoforge.registries.DeferredRegister.create(
                    net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.ATTACHMENT_TYPES, BuildscapeCommon.MOD_ID);
    private static final net.neoforged.neoforge.registries.DeferredHolder<net.neoforged.neoforge.attachment.AttachmentType<?>,
            net.neoforged.neoforge.attachment.AttachmentType<net.minecraft.nbt.CompoundTag>> PERSISTENT_DATA =
            ATTACHMENT_TYPES.register(com.kingodogo.buildscape.data.PersistentData.ATTACHMENT_PATH,
                    () -> net.neoforged.neoforge.attachment.AttachmentType
                            .builder(() -> new net.minecraft.nbt.CompoundTag())
                            .serialize(com.kingodogo.buildscape.data.PersistentData.MAP_CODEC)
                            .build());

    public BuildscapeNeoForge(IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
        com.kingodogo.buildscape.data.PersistentData.install(BuildscapeNeoForge::persistentData);
        com.kingodogo.buildscape.data.PersistentDataPeek.install(BuildscapeNeoForge::peekPersistentData);
        BuildscapeCommon.prepareRegistration();
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) ->
                com.kingodogo.buildscape.world.ModGameRules.syncIfChanged(event.getServer().overworld()));
        modBus.addListener(((NeoForgeRegistryAdapter) Services.REGISTRY)::onRegister);
        modBus.addListener(BuildscapeNeoForge::commonSetup);
        modBus.addListener(BuildscapeNeoForge::registerPayloads);
        modBus.addListener(BuildscapeNeoForge::registerAttributes);
        modBus.addListener(BuildscapeNeoForge::registerCauldronInteractions);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForge::addReloadListeners);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForge::serverStarting);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForge::datapackSync);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForge::serverStarted);
        NeoForge.EVENT_BUS.addListener(BuildscapeNeoForge::serverStopped);
        com.kingodogo.buildscape.event.NeoForgeGameplayEvents.register();
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TagsUpdatedEvent event) ->
                com.kingodogo.buildscape.config.PillarParticleConfig.clearClientMatchCache());
        if (FMLEnvironment.getDist().isClient()) BuildscapeNeoForgeClient.register(modBus);
        PlatformAdapterBase.registerServerConfigReloadBroadcast();
    }

    private static net.minecraft.nbt.CompoundTag mergeTags(net.minecraft.nbt.CompoundTag lower,
            net.minecraft.nbt.CompoundTag higher) {
        boolean hasLower = lower != null && !lower.isEmpty();
        boolean hasHigher = higher != null && !higher.isEmpty();
        if (!hasLower && !hasHigher) return null;
        if (!hasLower) return higher.copy();
        if (!hasHigher) return lower.copy();
        net.minecraft.nbt.CompoundTag merged = lower.copy();
        merged.merge(higher.copy());
        return merged;
    }

    /**
     * Returns the attachment holding the mod's persistent data. Saves from older versions kept it in NeoForgeData,
     * ForgeData, or BuildscapeData, so the first time an owner gets its attachment, copy those tags across.
     */
    private static net.minecraft.nbt.CompoundTag persistentData(Object owner) {
        var holder = (net.neoforged.neoforge.attachment.IAttachmentHolder) owner;
        boolean fresh = !holder.hasData(PERSISTENT_DATA.get());
        net.minecraft.nbt.CompoundTag data = holder.getData(PERSISTENT_DATA.get());
        if (fresh) {
            net.minecraft.nbt.CompoundTag legacy = null;
            if (owner instanceof net.minecraft.world.entity.Entity entity) {
                net.minecraft.nbt.CompoundTag neoforgeData =
                        ((com.kingodogo.buildscape.mixin.neoforge.EntityLegacyDataAccessor) entity)
                                .buildscape$getRawPersistentData();
                var legacyHolder = (com.kingodogo.buildscape.platform.NeoForgeLegacyEntityData) entity;
                net.minecraft.nbt.CompoundTag legacyEntityData = legacyHolder.buildscape$getLegacyEntityData();
                legacyHolder.buildscape$clearLegacyEntityData();
                legacy = mergeTags(neoforgeData, legacyEntityData);
            } else if (owner instanceof net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
                net.minecraft.nbt.CompoundTag neoforgeData =
                        ((com.kingodogo.buildscape.mixin.neoforge.BlockEntityLegacyDataAccessor) blockEntity)
                                .buildscape$getRawPersistentData();
                net.minecraft.nbt.CompoundTag forgeData =
                        ((com.kingodogo.buildscape.platform.NeoForgeLegacyBlockEntityData) blockEntity)
                                .buildscape$takeLegacyPersistentData();
                legacy = mergeTags(neoforgeData, forgeData);
            }
            com.kingodogo.buildscape.data.PersistentData.migrateLegacy(data, legacy);
        }
        return data;
    }

    @org.jetbrains.annotations.Nullable
    private static net.minecraft.nbt.CompoundTag peekPersistentData(Object owner) {
        var holder = (net.neoforged.neoforge.attachment.IAttachmentHolder) owner;
        if (holder.hasData(PERSISTENT_DATA.get())) {
            return holder.getData(PERSISTENT_DATA.get());
        }
        net.minecraft.nbt.CompoundTag legacy = null;
        if (owner instanceof net.minecraft.world.entity.Entity entity) {
            net.minecraft.nbt.CompoundTag neoforgeData =
                    ((com.kingodogo.buildscape.mixin.neoforge.EntityLegacyDataAccessor) entity)
                            .buildscape$getRawPersistentData();
            net.minecraft.nbt.CompoundTag legacyEntityData =
                    ((com.kingodogo.buildscape.platform.NeoForgeLegacyEntityData) entity)
                            .buildscape$getLegacyEntityData();
            legacy = mergeTags(neoforgeData, legacyEntityData);
        } else if (owner instanceof net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
            net.minecraft.nbt.CompoundTag neoforgeData =
                    ((com.kingodogo.buildscape.mixin.neoforge.BlockEntityLegacyDataAccessor) blockEntity)
                            .buildscape$getRawPersistentData();
            net.minecraft.nbt.CompoundTag forgeData =
                    ((com.kingodogo.buildscape.platform.NeoForgeLegacyBlockEntityData) blockEntity)
                            .buildscape$peekLegacyPersistentData();
            legacy = mergeTags(neoforgeData, forgeData);
        }
        return legacy != null && !legacy.isEmpty() ? legacy : null;
    }

    public static void init() {
        BuildscapeCommon.init();
        com.kingodogo.buildscape.event.LoaderDispenserSetup.register();
    }
    private static void commonSetup(FMLCommonSetupEvent event) { event.enqueueWork(BuildscapeNeoForge::init); }
    private static void registerAttributes(EntityAttributeCreationEvent event) {
        Services.PLATFORM.registerEntityAttributes(event::put);
    }
    private static void registerCauldronInteractions(RegisterCauldronInteractionEvent.Interaction event) {
        ((PlatformAdapterBase) Services.PLATFORM).registerExperienceCauldronInteractions((item, interaction) ->
                event.register(Identifier.withDefaultNamespace("empty"), item, interaction));
    }
    private static void addReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(BuildscapeCommon.MOD_ID, "dynamic_recipes"),
                Services.PLATFORM.createRecipeReloadListener());
    }
    private static void serverStarting(net.neoforged.neoforge.event.server.ServerStartingEvent event) {
        useRecipeManager(event.getServer());
    }
    private static void datapackSync(net.neoforged.neoforge.event.OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            useRecipeManager(event.getPlayerList().getServer());
        }
    }
    private static void useRecipeManager(net.minecraft.server.MinecraftServer server) {
        var manager = server.getRecipeManager();
        BuildScapeRecipeLoader.bindResourceManager(server.getResourceManager(), manager);
        manager.finalizeRecipeLoading(server.getWorldData().enabledFeatures());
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
    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(com.kingodogo.buildscape.network.ModPackets.PROTOCOL_NAME);
        for (var descriptor : com.kingodogo.buildscape.network.PacketFactory.getRegisteredDescriptors()) {
            var type = new CustomPacketPayload.Type<BuildscapeCustomPayload>(Identifier.fromNamespaceAndPath(
                    descriptor.id().getNamespace(), descriptor.id().getPath()));
            var codec = BuildscapeCustomPayload.codec(type);
            if (descriptor.direction() == PacketDirection.CLIENT_TO_SERVER) {
                registrar.playToServer(type, codec, (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        com.kingodogo.buildscape.network.PacketFactory.handleServerbound(descriptor.id(), payload.data(), player);
                    }
                });
            } else {
                registrar.playToClient(type, codec, (payload, context) ->
                        com.kingodogo.buildscape.network.PacketFactory.handleClientbound(descriptor.id(), payload.data(), context.player()));
            }
        }
    }
}
