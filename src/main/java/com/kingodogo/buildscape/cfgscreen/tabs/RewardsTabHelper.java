package com.kingodogo.buildscape.cfgscreen.tabs;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.rewards.RewardClaimService;
import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.rewards.RewardDefinition;
import com.kingodogo.buildscape.rewards.RewardRegistry;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Renders and handles input for the Rewards / Codes tab of {@link BuildScapeConfigScreen}.
 */
public final class RewardsTabHelper {

    public static final int REDEMPTION_CARD_H = 30;
    public static final int REWARD_ROW_H = 28;
    public static final int SECTION_GAP = 6;
    private static final int CLAIM_BTN_W = 58;
    private static final int REFRESH_BTN_W = 36;
    private static final long AUTO_REFRESH_COOLDOWN_MS = 2_000L;

    private static final Map<String, ItemStack> DISPLAY_STACK_CACHE = new HashMap<>();
    private static int cachedCatalogVersion = -1;

    private static final String DEFAULT_STATUS_MESSAGE = "";
    private static final int DEFAULT_STATUS_COLOR = 0xFFA0A8B8;
    private static final long STATUS_DISPLAY_MS = 5_000L;
    private static final long STATUS_FADE_MS = 600L;

    private static volatile boolean claiming = false;
    private static volatile boolean refreshing = false;
    private static volatile String statusMessage = DEFAULT_STATUS_MESSAGE;
    private static volatile int statusColor = DEFAULT_STATUS_COLOR;
    private static volatile long statusClearAtMs = 0L;
    private static long lastAutoRefreshMs = 0L;

    private static void setTransientStatus(String message, int color) {
        statusMessage = message == null ? "" : message;
        statusColor = color;
        statusClearAtMs = System.currentTimeMillis() + STATUS_DISPLAY_MS;
    }

    private static float updateAndCheckStatusExpiry(float alpha) {
        float statusAlpha = alpha;
        if (statusClearAtMs > 0L) {
            long now = System.currentTimeMillis();
            if (now >= statusClearAtMs) {
                statusMessage = DEFAULT_STATUS_MESSAGE;
                statusColor = DEFAULT_STATUS_COLOR;
                statusClearAtMs = 0L;
            } else {
                long remaining = statusClearAtMs - now;
                if (remaining < STATUS_FADE_MS) {
                    statusAlpha *= Math.max(0.05f, (float) remaining / (float) STATUS_FADE_MS);
                }
            }
        }
        return statusAlpha;
    }

    private static int computeInputWidth(int inputX, int claimX, boolean hasStatus) {
        if (!hasStatus) {
            return Math.max(60, claimX - 4 - inputX);
        }
        return Math.max(72, Math.min(130, (int) ((claimX - 4 - inputX) * 0.44f)));
    }

    private RewardsTabHelper() {}

    public static void onTabOpened() {
        long now = System.currentTimeMillis();
        if (!refreshing && !claiming && (now - lastAutoRefreshMs > AUTO_REFRESH_COOLDOWN_MS)) {
            lastAutoRefreshMs = now;
            triggerRefresh(true);
        }
    }

    public static int calculateContentHeight(int gap) {
        List<RewardDefinition> rewards = RewardRegistry.getVisibleRewards(PlayerUnlockManager.clientHasDevAccess());
        return REDEMPTION_CARD_H + SECTION_GAP + rewards.size() * (REWARD_ROW_H + gap) + 6;
    }

    public static void renderRows(BuildScapeConfigScreen screen, Object graphics, Font font,
                                  int x, int startY, int w, int gap,
                                  int clipY, int clipH, int mouseX, int mouseY, float alpha) {
        int curY = startY;

        // Top Code Redemption Card
        if (curY + REDEMPTION_CARD_H >= clipY && curY <= clipY + clipH) {
            drawBeveledComponent(graphics, x, curY, w, REDEMPTION_CARD_H, COLOR_PANEL_BG, alpha);

            float statusAlpha = updateAndCheckStatusExpiry(alpha);
            String curStatus = statusMessage;
            boolean hasStatus = curStatus != null && !curStatus.isEmpty();

            int inputX = x + 6;
            int inputY = curY + 6;
            int inputH = 18;
            int refreshX = x + w - 6 - REFRESH_BTN_W;
            int claimX = refreshX - 4 - CLAIM_BTN_W;
            int inputW = computeInputWidth(inputX, claimX, hasStatus);

            // Code input box
            drawBeveledComponent(graphics, inputX, inputY, inputW, inputH, COLOR_INNER_DARK, alpha);
            if (screen.rewardCodeFocused) {
                int accent = applyAlpha(COLOR_ACCENT, alpha);
                Services.PLATFORM.fill(graphics, inputX, inputY, inputX + inputW, inputY + 1, accent);
                Services.PLATFORM.fill(graphics, inputX, inputY + inputH - 1, inputX + inputW, inputY + inputH, accent);
                Services.PLATFORM.fill(graphics, inputX, inputY, inputX + 1, inputY + inputH, accent);
                Services.PLATFORM.fill(graphics, inputX + inputW - 1, inputY, inputX + inputW, inputY + inputH, accent);
            }

            String rawInput = screen.rewardCodeInput == null ? "" : screen.rewardCodeInput;
            if (rawInput.isEmpty() && !screen.rewardCodeFocused) {
                drawText(graphics, font, BuildScapeConfigScreen.trimTextToWidth(font, "Enter Insider Reward code...", inputW - 10, false),
                        inputX + 5, inputY + 5, applyAlpha(COLOR_TEXT_MUTED, alpha));
            } else {
                String visible = BuildScapeConfigScreen.trimTextToWidth(font, rawInput, inputW - 12, true);
                if (screen.rewardCodeSelected && !visible.isEmpty()) {
                    int selW = Math.min(inputW - 8, font.width(visible) + 2);
                    Services.PLATFORM.fill(graphics, inputX + 4, inputY + 3, inputX + 4 + selW, inputY + inputH - 3,
                            applyAlpha(0xFF2D5B88, alpha));
                }
                drawText(graphics, font, visible, inputX + 5, inputY + 5, applyAlpha(COLOR_TEXT_WHITE, alpha));
                if (screen.rewardCodeFocused && !screen.rewardCodeSelected && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                    int cursorX = Math.min(inputX + inputW - 5, inputX + 5 + font.width(visible));
                    Services.PLATFORM.fill(graphics, cursorX, inputY + 4, cursorX + 1, inputY + inputH - 4,
                            applyAlpha(COLOR_ACCENT_GLOW, alpha));
                }
            }

            // Claim button
            boolean hoverClaim = !claiming
                    && mouseX >= claimX && mouseX <= claimX + CLAIM_BTN_W
                    && mouseY >= inputY && mouseY <= inputY + inputH;
            int claimBg = claiming ? COLOR_INNER_DARK : (hoverClaim ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG);
            drawBeveledButton(graphics, claimX, inputY, CLAIM_BTN_W, inputH, claimBg, hoverClaim, false, alpha);
            String claimLabel = claiming ? "Claiming..." : "Claim";
            int claimTextCol = claiming ? COLOR_TEXT_MUTED : (hoverClaim ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER);
            drawCenteredText(graphics, font, claimLabel, claimX + CLAIM_BTN_W / 2, inputY + 5, applyAlpha(claimTextCol, alpha));

            // Refresh / Sync button
            boolean hoverRefresh = !refreshing
                    && mouseX >= refreshX && mouseX <= refreshX + REFRESH_BTN_W
                    && mouseY >= inputY && mouseY <= inputY + inputH;
            int refreshBg = refreshing ? COLOR_INNER_DARK : (hoverRefresh ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG);
            drawBeveledButton(graphics, refreshX, inputY, REFRESH_BTN_W, inputH, refreshBg, hoverRefresh, false, alpha);
            int refreshTextCol = refreshing ? COLOR_TEXT_MUTED : (hoverRefresh ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER);
            drawCenteredText(graphics, font, refreshing ? "..." : "Sync", refreshX + REFRESH_BTN_W / 2, inputY + 5,
                    applyAlpha(refreshTextCol, alpha));
            if (hoverRefresh) {
                screen.deferredTooltip = Collections.singletonList(ComponentHelper.literal("Refresh Buildscape Insider Rewards"));
                screen.deferredTooltipX = screen.rawMouseX + 12;
                screen.deferredTooltipY = screen.rawMouseY;
            }

            // Inline status text on the same line next to the input box
            if (hasStatus) {
                int statusX = inputX + inputW + 6;
                int statusMaxW = claimX - 6 - statusX;
                if (statusMaxW >= 20) {
                    String msg = BuildScapeConfigScreen.trimTextToWidth(font, curStatus, statusMaxW, false);
                    drawText(graphics, font, msg, statusX, inputY + 5, applyAlpha(statusColor, statusAlpha));
                }
            }
        }

        curY += REDEMPTION_CARD_H + SECTION_GAP;

        // Reward list
        boolean isDev = PlayerUnlockManager.clientHasDevAccess();
        List<RewardDefinition> rewards = RewardRegistry.getVisibleRewards(isDev);

        for (RewardDefinition def : rewards) {
            if (curY + REWARD_ROW_H >= clipY && curY <= clipY + clipH) {
                boolean unlocked = PlayerUnlockManager.clientCanAccess(def);
                boolean hoverRow = mouseX >= x && mouseX <= x + w && mouseY >= curY && mouseY <= curY + REWARD_ROW_H;

                drawBeveledComponent(graphics, x, curY, w, REWARD_ROW_H,
                        hoverRow ? COLOR_BTN_BG : COLOR_PANEL_BG, alpha);

                ItemStack iconStack = getCachedStack(def);
                if (!iconStack.isEmpty()) {
                    Services.PLATFORM.renderScaledGuiItem(graphics, iconStack, x + 6, curY + 6, screen.getGuiUiScale());
                }

                String badgeText;
                int badgeBg;
                int badgeTextCol;
                if (def.devOnly() && unlocked) {
                    badgeText = "DEV";
                    badgeBg = 0xFF2D1B4E;
                    badgeTextCol = 0xFFD48CFF;
                } else if (unlocked) {
                    badgeText = "UNLOCKED";
                    badgeBg = 0xFF173822;
                    badgeTextCol = 0xFF55FF88;
                } else {
                    badgeText = "LOCKED";
                    badgeBg = COLOR_BTN_BG;
                    badgeTextCol = COLOR_TEXT_MUTED;
                }

                int badgeW = Math.max(46, font.width(badgeText) + 12);
                int badgeX = x + w - badgeW - 8;
                int badgeY = curY + (REWARD_ROW_H - 14) / 2;
                drawBeveledButton(graphics, badgeX, badgeY, badgeW, 14, badgeBg, false, unlocked, alpha);
                drawCenteredText(graphics, font, badgeText, badgeX + badgeW / 2, badgeY + 3, applyAlpha(badgeTextCol, alpha));

                int textMaxW = Math.max(20, badgeX - (x + 30) - 6);
                drawText(graphics, font, BuildScapeConfigScreen.trimTextToWidth(font, def.displayName(), textMaxW, false),
                        x + 28, curY + 5, applyAlpha(unlocked ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
                drawText(graphics, font, BuildScapeConfigScreen.trimTextToWidth(font, def.description(), textMaxW, false),
                        x + 28, curY + 16, applyAlpha(COLOR_TEXT_MUTED, alpha));
            }
            curY += REWARD_ROW_H + gap;
        }
    }

    public static boolean handleClick(BuildScapeConfigScreen screen, double mouseX, double mouseY,
                                      int x, int startY, int w, int clipY, int clipH) {
        if (mouseY < clipY || mouseY > clipY + clipH) {
            screen.rewardCodeFocused = false;
            screen.rewardCodeSelected = false;
            return false;
        }

        updateAndCheckStatusExpiry(1.0f);
        boolean hasStatus = statusMessage != null && !statusMessage.isEmpty();

        int inputX = x + 6;
        int inputY = startY + 6;
        int inputH = 18;
        int refreshX = x + w - 6 - REFRESH_BTN_W;
        int claimX = refreshX - 4 - CLAIM_BTN_W;
        int inputW = computeInputWidth(inputX, claimX, hasStatus);

        if (mouseX >= inputX && mouseX <= inputX + inputW && mouseY >= inputY && mouseY <= inputY + inputH) {
            com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(screen);
            screen.rewardCodeFocused = true;
            return true;
        }

        if (mouseX >= claimX && mouseX <= claimX + CLAIM_BTN_W && mouseY >= inputY && mouseY <= inputY + inputH) {
            com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(screen);
            screen.rewardCodeFocused = true;
            submitClaim(screen);
            return true;
        }

        if (mouseX >= refreshX && mouseX <= refreshX + REFRESH_BTN_W && mouseY >= inputY && mouseY <= inputY + inputH) {
            com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(screen);
            screen.rewardCodeFocused = true;
            triggerRefresh(false);
            return true;
        }

        if (mouseX >= x && mouseX <= x + w && mouseY >= startY && mouseY <= startY + REDEMPTION_CARD_H) {
            com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(screen);
            screen.rewardCodeFocused = true;
            return true;
        }

        screen.rewardCodeFocused = false;
        screen.rewardCodeSelected = false;
        return false;
    }

    public static void submitClaim(BuildScapeConfigScreen screen) {
        if (claiming) return;
        String code = screen.rewardCodeInput == null ? "" : screen.rewardCodeInput.trim();
        if (code.isEmpty()) {
            setTransientStatus("Enter an Insider Reward code first.", 0xFFFF6B6B);
            return;
        }

        claiming = true;
        statusClearAtMs = 0L;
        statusMessage = "Verifying session & claiming code...";
        statusColor = COLOR_ACCENT_GLOW;

        try {
            RewardClaimService.claimCodeAsync(code).whenComplete((outcome, error) -> {
                Minecraft mc = Minecraft.getInstance();
                Runnable apply = () -> {
                    claiming = false;
                    if (error != null) {
                        BuildscapeCommon.LOGGER.warn("Insider Reward claim failed", error);
                        setTransientStatus("Could not claim the code. Please try again.", 0xFFFF6B6B);
                    } else if (outcome.success()) {
                        setTransientStatus(outcome.message(), 0xFF55FF88);
                        screen.rewardCodeInput = "";
                        screen.rewardCodeSelected = false;
                    } else {
                        setTransientStatus(outcome.message(), 0xFFFF6B6B);
                    }
                };
                if (mc != null) {
                    mc.execute(apply);
                } else {
                    apply.run();
                }
            });
        } catch (Throwable error) {
            claiming = false;
            BuildscapeCommon.LOGGER.warn("Insider Reward claim failed", error);
            setTransientStatus("Could not claim the code. Please try again.", 0xFFFF6B6B);
        }
    }

    public static void triggerRefresh(boolean silent) {
        if (refreshing) return;
        refreshing = true;
        if (!silent) {
            statusClearAtMs = 0L;
            statusMessage = "Syncing unlocked rewards...";
            statusColor = COLOR_ACCENT_GLOW;
        }

        try {
            RewardClaimService.refreshUnlocksAsync().whenComplete((outcome, error) -> {
                Minecraft mc = Minecraft.getInstance();
                Runnable apply = () -> {
                    refreshing = false;
                    if (error != null) {
                        BuildscapeCommon.LOGGER.warn("Insider Reward sync failed", error);
                        if (!silent) setTransientStatus("Could not sync rewards. Please try again.", 0xFFFF6B6B);
                    } else if (!silent || outcome.success()) {
                        setTransientStatus(outcome.message(), outcome.success() ? 0xFF55FF88 : DEFAULT_STATUS_COLOR);
                    }
                };
                if (mc != null) {
                    mc.execute(apply);
                } else {
                    apply.run();
                }
            });
        } catch (Throwable error) {
            refreshing = false;
            BuildscapeCommon.LOGGER.warn("Insider Reward sync failed", error);
            if (!silent) setTransientStatus("Could not sync rewards. Please try again.", 0xFFFF6B6B);
        }
    }

    private static ItemStack getCachedStack(RewardDefinition def) {
        int version = RewardRegistry.getCatalogVersion();
        if (version != cachedCatalogVersion) {
            DISPLAY_STACK_CACHE.clear();
            cachedCatalogVersion = version;
        }
        // Empty results stay uncached: before a world loads, newer versions cannot build the stack yet.
        ItemStack stack = DISPLAY_STACK_CACHE.computeIfAbsent(def.itemId(), ignored -> {
            ItemStack created = RewardRegistry.createDisplayStack(def);
            return created.isEmpty() ? null : created;
        });
        return stack != null ? stack : ItemStack.EMPTY;
    }
}
