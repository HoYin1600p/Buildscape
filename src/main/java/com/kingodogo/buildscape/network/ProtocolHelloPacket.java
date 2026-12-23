package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

/**
 * Server-to-client half of the BuildScape version handshake. Forge and NeoForge refuse a mismatched
 * client in the channel handshake; Fabric registers payload ids without a version, so the server tells
 * the client which {@link ModPackets#PROTOCOL_VERSION} it speaks. The client warns the player and
 * answers with {@link ProtocolReplyPacket}, which lets the server refuse the connection.
 */
public class ProtocolHelloPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "protocol_hello");

    private final int serverVersion;

    public ProtocolHelloPacket(int serverVersion) {
        this.serverVersion = serverVersion;
    }

    public static ProtocolHelloPacket decode(FriendlyByteBuf buf) {
        return new ProtocolHelloPacket(buf.readVarInt());
    }

    @Override
    public CommonId getId() {
        return ID;
    }

    @Override
    public PacketDirection getDirection() {
        return PacketDirection.SERVER_TO_CLIENT;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(serverVersion);
    }

    @Override
    public void handle(Player player) {
        if (player == null) return;
        // A proxy can move the client to another backend without a logout, and that backend numbers its pillar
        // syncs from its own counter. This hello arrives ahead of its sync.
        SyncPillarIdsPacket.clearClientState();
        com.kingodogo.buildscape.config.PillarIdManager.resetClientCache();
        if (!ModPackets.isCompatible(serverVersion)) {
            Services.PLATFORM.sendSystemMessage(player, Services.PLATFORM.literal(ModPackets.mismatchMessage("server", serverVersion)));
        }
        PacketFactory.sendToServer(new ProtocolReplyPacket(ModPackets.PROTOCOL_VERSION));
    }

    public int getServerVersion() {
        return serverVersion;
    }
}
