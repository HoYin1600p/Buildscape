package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.network.ClaimCodeCommandPacket;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.rewards.RewardClaimService;
import com.kingodogo.buildscape.util.ComponentHelper;
import com.kingodogo.buildscape.util.RateLimiter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Client-only half of {\u00a7code ClaimCodeCommandPacket}. Kept out of the common packet class so dedicated servers
 * never have to load or verify {\u00a7code net.minecraft.client} types.
 */
public final class ClaimCodeClientHandler {

    /** A server can send this packet to every client, so a prompt is shown at most once per this interval. */
    private static final RateLimiter<String> PROMPT_LIMIT = new RateLimiter<>(1, 5_000L);
    private static final AtomicBoolean PROMPT_OPEN = new AtomicBoolean();

    private ClaimCodeClientHandler() {}

    /**
     * A claim starts a Mojang session join with this player's token, so a server-sent code is never claimed on its
     * own: the player must confirm it, only one prompt is open at a time, and further requests within a few
     * seconds are dropped.
     */
    public static void handle(String code) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        mc.execute(() -> {
            String shown = code == null ? "" : code.trim();
            if (shown.isEmpty() || mc.player == null) return;
            if (shown.length() > ClaimCodeCommandPacket.MAX_CODE_LENGTH) {
                Services.PLATFORM.sendSystemMessage(mc.player,
                        ComponentHelper.literal("§c[Buildscape] That code is too long to claim."));
                return;
            }
            if (!PROMPT_LIMIT.tryAcquire("claim") || !PROMPT_OPEN.compareAndSet(false, true)) {
                Services.PLATFORM.sendSystemMessage(mc.player,
                        ComponentHelper.literal("§c[Buildscape] A code claim is already pending; try again in a few seconds."));
                return;
            }
            Services.PLATFORM.openScreen(new ConfirmScreen(accepted -> {
                PROMPT_OPEN.set(false);
                Services.PLATFORM.openScreen(null);
                if (accepted) claim(mc, shown);
            }, ComponentHelper.literal("Claim reward code?"),
                    ComponentHelper.literal("The server asks you to claim the code \"" + shown
                            + "\" with your Minecraft account. Only confirm a code you asked for.")) {
                /** Also runs when something else replaces the prompt (disconnect, another screen), so it cannot stay stuck. */
                @Override
                public void removed() {
                    PROMPT_OPEN.set(false);
                    super.removed();
                }
            });
            // Another mod may have cancelled the screen change; then removed() never runs.
            if (!Services.PLATFORM.isScreenOpen()) PROMPT_OPEN.set(false);
        });
    }

    private static void claim(Minecraft mc, String code) {
        if (mc != null && mc.player != null) {
            Services.PLATFORM.sendSystemMessage(mc.player,
                    ComponentHelper.literal("\u00a77[Buildscape] Claiming code \u00a7f" + code + "\u00a77..."));
        }
        RewardClaimService.claimCodeAsync(code).whenComplete((outcome, error) -> {
            if (error != null) {
                BuildscapeCommon.LOGGER.warn("Insider Reward claim failed", error);
            }
            if (mc != null) {
                mc.execute(() -> {
                    if (mc.player != null) {
                        String message = error != null
                                ? "\u00a7c[Buildscape] Could not claim the code. Please try again."
                                : (outcome.success() ? "\u00a7a[Buildscape] " : "\u00a7c[Buildscape] ") + outcome.message();
                        Services.PLATFORM.sendSystemMessage(mc.player, ComponentHelper.literal(message));
                    }
                });
            }
        });
    }
}
