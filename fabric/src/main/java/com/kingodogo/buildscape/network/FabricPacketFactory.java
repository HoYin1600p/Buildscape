package com.kingodogo.buildscape.network;

import io.netty.buffer.Unpooled;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Sends through Fabric's payloads: local connections pass the payload object through without re-decoding it. */
public final class FabricPacketFactory extends com.kingodogo.buildscape.adapter.PacketFactory {

    @Override
    public void sendToPlayer(ServerPlayer player, CommonPacket packet) {
        if (player == null || player.connection == null) return;
        try {
            ServerPlayNetworking.send(player, channel(packet), encodeBuffer(packet));
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("Failed to send packet to player: {}", packet.getId(), t);
        }
    }

    @Override
    public void sendToServer(CommonPacket packet) {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) return;
        try {
            FabricClientPacketSender.send(channel(packet), encodeBuffer(packet));
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("Failed to send packet to server: {}", packet.getId(), t);
        }
    }

    private static ResourceLocation channel(CommonPacket packet) {
        return new ResourceLocation(packet.getId().getNamespace(), packet.getId().getPath());
    }

    private static FriendlyByteBuf encodeBuffer(CommonPacket packet) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        packet.write(buffer);
        return buffer;
    }
}
