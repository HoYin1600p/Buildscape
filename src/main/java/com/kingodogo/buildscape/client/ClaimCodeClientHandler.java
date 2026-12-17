package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.rewards.RewardClaimService;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.client.Minecraft;

/**
 * Client-only half of {\u00a7code ClaimCodeCommandPacket}. Kept out of the common packet class so dedicated servers
 * never have to load or verify {\u00a7code net.minecraft.client} types.
 */
public final class ClaimCodeClientHandler {

    private ClaimCodeClientHandler() {}

    public static void handle(String code) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            Services.PLATFORM.sendSystemMessage(mc.player,
                    ComponentHelper.literal("\u00a77[Buildscape] Claiming code \u00a7f" + code + "\u00a77..."));
        }
        RewardClaimService.claimCodeAsync(code).thenAccept(outcome -> {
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
