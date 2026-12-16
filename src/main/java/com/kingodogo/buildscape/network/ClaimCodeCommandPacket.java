package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.rewards.DgaCodeClaimService;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

/**
 * Triggers the client-side Mojang session challenge + claim flow when invoked via {@code /buildscape code <code>}.
 */
public final class ClaimCodeCommandPacket implements CommonPacket {

    public static final CommonId ID = new CommonId("buildscape", "claim_code_command");
    private final String code;

    public ClaimCodeCommandPacket(String code) {
        this.code = code == null ? "" : code.trim();
    }

    public static ClaimCodeCommandPacket decode(FriendlyByteBuf buf) {
        return new ClaimCodeCommandPacket(buf.readUtf(128));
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
        buf.writeUtf(code, 128);
    }

    @Override
    public void handle(Player player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            Services.PLATFORM.sendSystemMessage(mc.player,
                    ComponentHelper.literal("\u00a77[Buildscape] Claiming code \u00a7f" + code + "\u00a77..."));
        }
        DgaCodeClaimService.claimCodeAsync(code).thenAccept(outcome -> {
            if (mc != null) {
                mc.execute(() -> {
                    if (mc.player != null) {
                        String prefix = outcome.success() ? "\u00a7a[Buildscape] " : "\u00a7c[Buildscape] ";
                        Services.PLATFORM.sendSystemMessage(mc.player,
                                ComponentHelper.literal(prefix + outcome.message()));
                    }
                });
            }
        });
    }
}
