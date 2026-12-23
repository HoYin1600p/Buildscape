package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.client.ClaimCodeClientHandler;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

/**
 * Triggers the client-side Mojang session challenge + claim flow when invoked via {@code /buildscape code <code>}.
 */
public final class ClaimCodeCommandPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "claim_code_command");
    /** Longest accepted code; the command and the client both check it. */
    public static final int MAX_CODE_LENGTH = 128;
    private final String code;

    public ClaimCodeCommandPacket(String code) {
        this.code = code == null ? "" : code.trim();
    }

    public static ClaimCodeCommandPacket decode(FriendlyByteBuf buf) {
        return new ClaimCodeCommandPacket(buf.readUtf(MAX_CODE_LENGTH));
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
        buf.writeUtf(code, MAX_CODE_LENGTH);
    }

    @Override
    public void handle(Player player) {
        // Client-only types live in ClaimCodeClientHandler so dedicated servers never load them here.
        ClaimCodeClientHandler.handle(code);
    }
}
