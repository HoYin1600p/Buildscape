package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Client-to-server half of the BuildScape version handshake (see {@link ProtocolHelloPacket}). A client
 * that reports a different protocol version is disconnected with a message naming both versions.
 */
public class ProtocolReplyPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "protocol_reply");

    private final int clientVersion;

    public ProtocolReplyPacket(int clientVersion) {
        this.clientVersion = clientVersion;
    }

    public static ProtocolReplyPacket decode(FriendlyByteBuf buf) {
        return new ProtocolReplyPacket(buf.readVarInt());
    }

    @Override
    public CommonId getId() {
        return ID;
    }

    @Override
    public PacketDirection getDirection() {
        return PacketDirection.CLIENT_TO_SERVER;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(clientVersion);
    }

    @Override
    public void handle(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || serverPlayer.connection == null) return;
        if (ModPackets.isCompatible(clientVersion)) return;
        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn(
                "Refusing {}: BuildScape protocol {} does not match this server's {}",
                Services.PLATFORM.getPlayerProfileName(serverPlayer), clientVersion, ModPackets.PROTOCOL_VERSION);
        serverPlayer.connection.disconnect(Services.PLATFORM.literal(ModPackets.mismatchMessage("client", clientVersion)));
    }

    public int getClientVersion() {
        return clientVersion;
    }
}
