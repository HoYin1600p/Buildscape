package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.util.CommonId;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import java.util.function.Function;

/** Forge transport; descriptors and decoders remain owned by the shared packet catalog. */
public final class ForgePacketFactory implements IPacketFactory {
    private record Registered(PacketDescriptor descriptor, Function<FriendlyByteBuf, ? extends CommonPacket> decoder) {}
    private final Map<CommonId, Registered> packets = new LinkedHashMap<>();
    private final Map<CommonId, Class<? extends CommonPacket>> types = new LinkedHashMap<>();
    private SimpleChannel channel;

    @Override
    public <T extends CommonPacket> void registerPacket(CommonId id, PacketDirection direction, Function<FriendlyByteBuf, T> decoder) {
        if (channel != null || packets.putIfAbsent(id, new Registered(new PacketDescriptor(id, direction), decoder)) != null) {
            throw new IllegalStateException("Duplicate or late packet registration: " + id);
        }
    }

    @Override public Collection<PacketDescriptor> getRegisteredDescriptors() {
        return packets.values().stream().map(Registered::descriptor).toList();
    }

    public void installChannel() {
        if (channel != null) throw new IllegalStateException("Forge channel already installed");
        types.putAll(com.kingodogo.buildscape.network.ModPackets.packetTypes());
        if (!types.keySet().equals(packets.keySet())) throw new IllegalStateException("Forge packet types differ from shared descriptors");
        String protocol = Integer.toString(ModPackets.PROTOCOL_VERSION);
        channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(BuildscapeCommon.MOD_ID, "main"),
                () -> protocol, protocol::equals, protocol::equals);
        int discriminator = 1;
        for (PacketDescriptor descriptor : PacketFactory.getRegisteredDescriptors()) {
            bind(discriminator++, descriptor, types.get(descriptor.id()));
        }
    }

    private <T extends CommonPacket> void bind(int discriminator, PacketDescriptor descriptor, Class<T> type) {
        var direction = descriptor.direction() == PacketDirection.CLIENT_TO_SERVER
                ? NetworkDirection.PLAY_TO_SERVER : NetworkDirection.PLAY_TO_CLIENT;
        channel.messageBuilder(type, discriminator, direction)
                .encoder(CommonPacket::write)
                .decoder(buffer -> type.cast(decode(descriptor.id(), buffer)))
                .consumerMainThread((packet, context) -> {
                    var ctx = context.get();
                    if (descriptor.direction() == PacketDirection.CLIENT_TO_SERVER) {
                        if (ctx.getSender() != null) packet.handle(ctx.getSender());
                    } else if (FMLEnvironment.dist == Dist.CLIENT) {
                        com.kingodogo.buildscape.adapter.client.ClientPackets.handleOnClientThread(packet, null);
                    }
                    ctx.setPacketHandled(true);
                }).add();
    }

    private CommonPacket decode(CommonId id, FriendlyByteBuf buffer) {
        Registered registered = packets.get(id);
        if (registered == null) throw new IllegalArgumentException("Unknown packet: " + id);
        CommonPacket packet = registered.decoder().apply(buffer);
        if (!id.equals(packet.getId()) || packet.getDirection() != registered.descriptor().direction()
                || buffer.isReadable()) throw new IllegalArgumentException("Invalid packet payload: " + id);
        return packet;
    }

    private void requireDirection(CommonId id, PacketDirection direction) {
        Registered registered = packets.get(id);
        if (registered == null || registered.descriptor().direction() != direction) {
            throw new IllegalArgumentException("Invalid packet direction: " + id);
        }
    }

    @Override public void handleServerbound(CommonId id, FriendlyByteBuf buffer, ServerPlayer player) {
        requireDirection(id, PacketDirection.CLIENT_TO_SERVER);
        if (player == null) throw new IllegalArgumentException("Missing packet sender");
        CommonPacket packet = decode(id, buffer);
        player.getServer().execute(() -> packet.handle(player));
    }
    @Override public void handleClientbound(CommonId id, FriendlyByteBuf buffer, Player player) {
        requireDirection(id, PacketDirection.SERVER_TO_CLIENT);
        CommonPacket packet = decode(id, buffer);
        if (FMLEnvironment.dist == Dist.CLIENT) com.kingodogo.buildscape.adapter.client.ClientPackets.handleOnClientThread(packet, player);
    }
    @Override public void handleServerbound(CommonId id, byte[] data, ServerPlayer player) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        try { handleServerbound(id, buffer, player); } finally { buffer.release(); }
    }
    @Override public void handleClientbound(CommonId id, byte[] data, Player player) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        try { handleClientbound(id, buffer, player); } finally { buffer.release(); }
    }
    @Override public void sendToServer(CommonPacket packet) {
        requireDirection(packet.getId(), PacketDirection.CLIENT_TO_SERVER);
        var platform = com.kingodogo.buildscape.platform.Services.PLATFORM;
        if (!platform.isClient() || platform.getClientPlayer() == null) return;
        channel.send(PacketDistributor.SERVER.noArg(), packet);
    }
    @Override public void sendToPlayer(ServerPlayer player, CommonPacket packet) {
        requireDirection(packet.getId(), PacketDirection.SERVER_TO_CLIENT);
        if (player != null) channel.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
    @Override public void sendToAll(CommonPacket packet) {
        requireDirection(packet.getId(), PacketDirection.SERVER_TO_CLIENT);
        if (net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer() != null) {
            channel.send(PacketDistributor.ALL.noArg(), packet);
        }
    }
    @Override public void sendToTracking(Level level, BlockPos pos, CommonPacket packet) {
        if (level instanceof ServerLevel serverLevel) {
            for (ServerPlayer player : serverLevel.players()) {
                if (player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64D * 64D) {
                    sendToPlayer(player, packet);
                }
            }
        }
    }
}
