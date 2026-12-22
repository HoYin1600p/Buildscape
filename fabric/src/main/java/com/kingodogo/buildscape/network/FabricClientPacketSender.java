package com.kingodogo.buildscape.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Client-only; never load this class on a dedicated server. */
final class FabricClientPacketSender {
    private FabricClientPacketSender() {}

    static void send(ResourceLocation channel, FriendlyByteBuf buffer) {
        if (Minecraft.getInstance().getConnection() != null) ClientPlayNetworking.send(channel, buffer);
    }
}
