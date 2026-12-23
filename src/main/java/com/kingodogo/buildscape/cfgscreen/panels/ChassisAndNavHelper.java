package com.kingodogo.buildscape.cfgscreen.panels;

import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.client.gui.Font;

import java.util.Collections;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Renders the outer chassis frame, top crest badge, connected side panel frame, and sidenav for {@link BuildScapeConfigScreen}.
 */
public final class ChassisAndNavHelper {

    private ChassisAndNavHelper() {}

    public static void drawMasterChassisFrame(Object poseStackOrGraphics, int frameX, int frameY, int frameW, int frameH,
                                              int headerX, int headerY, int headerW, int headerH,
                                              int navX, int navY, int navW, int navH,
                                              int contentX, int contentY, int contentW, int contentH, float alpha) {
        drawVaultHuntersFrame(poseStackOrGraphics, frameX, frameY, frameW, frameH, COLOR_PANEL_BG, true, alpha);
        drawBeveledComponent(poseStackOrGraphics, headerX, headerY, headerW, headerH, COLOR_HEADER_BG, alpha);
        drawBeveledComponent(poseStackOrGraphics, navX, navY, navW, navH, COLOR_INNER_DARK, alpha);
        drawBeveledComponent(poseStackOrGraphics, contentX, contentY, contentW, contentH, COLOR_INNER_DARK, alpha);
    }

    public static void renderSidenav(BuildScapeConfigScreen screen, Object poseStackOrGraphics, Font font,
                                     int x, int y, int w, int h, int mouseX, int mouseY, float alpha) {
        String hoveredTooltip = null;
        if (enableGuiScissor(poseStackOrGraphics, x + 2, y + 2, Math.max(1, w - 4), Math.max(1, h - 4))) {
            try {
                hoveredTooltip = renderSidenavContent(screen, poseStackOrGraphics, font, x, y, w, h, mouseX, mouseY, alpha);
            } finally {
                disableGuiScissor(poseStackOrGraphics);
            }
        }

        if (hoveredTooltip != null) {
            screen.deferredTooltip = Collections.singletonList(ComponentHelper.literal(hoveredTooltip));
            screen.deferredTooltipX = screen.rawMouseX + 12;
            screen.deferredTooltipY = screen.rawMouseY;
        }
    }

    /** Draws the clipped nav entries and returns the tooltip of a hovered collapsed entry, if any. */
    private static String renderSidenavContent(BuildScapeConfigScreen screen, Object poseStackOrGraphics, Font font,
                                               int x, int y, int w, int h, int mouseX, int mouseY, float alpha) {
        int tabH = 26;
        int tabGap = 3;
        int startY = y + 4;
        String hoveredTooltip = null;

        long now = System.currentTimeMillis();
        long indElapsed = now - screen.navIndicatorStartTime;
        int indDuration = screen.getNavIndicatorAnimMs();
        if (indElapsed < indDuration) {
            float t = (float) indElapsed / indDuration;
            float ease = easeOutSine(t);
            screen.currentIndicatorY = screen.prevNavIndicatorY + (screen.targetNavIndicatorY - screen.prevNavIndicatorY) * ease;
        } else {
            screen.currentIndicatorY = screen.targetNavIndicatorY;
        }

        for (int i = 0; i < screen.navItems.size(); i++) {
            int tabY = startY + i * (tabH + tabGap);
            int tabW = w - 6;
            int tabX = x + 3;
            boolean hover = mouseX >= tabX && mouseX <= tabX + tabW && mouseY >= tabY && mouseY <= tabY + tabH;
            int bg = hover ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG;
            drawBeveledButton(poseStackOrGraphics, tabX, tabY, tabW, tabH, bg, hover, false, alpha);
        }

        int indW = w - 6;
        int indX = x + 3;
        int indY = (int) Math.round(screen.currentIndicatorY);
        drawBeveledButton(poseStackOrGraphics, indX, indY, indW, tabH, COLOR_BTN_BG_ACTIVE, false, true, alpha);
        Services.PLATFORM.fill(poseStackOrGraphics, indX, indY, indX + 2, indY + tabH, applyAlpha(COLOR_ACCENT, alpha));
        Services.PLATFORM.fill(poseStackOrGraphics, indX + 2, indY, indX + indW, indY + 1, applyAlpha(COLOR_ACCENT_GLOW, alpha));

        for (int i = 0; i < screen.navItems.size(); i++) {
            NavItem item = screen.navItems.get(i);
            int tabY = startY + i * (tabH + tabGap);
            int tabW = w - 6;
            int tabX = x + 3;

            boolean hover = mouseX >= tabX && mouseX <= tabX + tabW && mouseY >= tabY && mouseY <= tabY + tabH;

            float dist = Math.abs(tabY - screen.currentIndicatorY) / (float) (tabH + tabGap);
            float selectWeight = Math.max(0.0f, 1.0f - dist * 1.5f);

            int iconCollapsedX = tabX + (tabW - 16) / 2;
            int iconExpandedX = tabX + 5;
            int iconX = (int) Math.round(iconCollapsedX + (iconExpandedX - iconCollapsedX) * screen.navAnimProgress);

            int baseIconCol = hover ? COLOR_TEXT_SILVER : COLOR_TEXT_MUTED;
            int iconCol = lerpColor(baseIconCol, COLOR_TEXT_WHITE, selectWeight);
            Services.PLATFORM.blitTinted(poseStackOrGraphics, uiIcon("nav_" + item.id), iconX,
                    tabY + (tabH - 16) / 2, 16, 16, 16, 16, applyAlpha(iconCol, alpha));

            if (screen.navAnimProgress > 0.15f) {
                float textAlpha = alpha * Math.min(1.0f, (screen.navAnimProgress - 0.15f) / 0.85f);
                int baseTextCol = hover ? COLOR_TEXT_SILVER : COLOR_TEXT_MUTED;
                int textCol = lerpColor(baseTextCol, COLOR_TEXT_WHITE, selectWeight);
                drawText(poseStackOrGraphics, font, item.title, tabX + 25, tabY + 9, applyAlpha(textCol, textAlpha));
            } else if (hover) {
                hoveredTooltip = item.title;
            }
        }

        int toggleH = 16;
        int toggleW = w - 6;
        int toggleX = x + 3;
        int toggleY = y + h - toggleH - 3;
        boolean hoverToggle = mouseX >= toggleX && mouseX <= toggleX + toggleW && mouseY >= toggleY && mouseY <= toggleY + toggleH;

        drawBeveledButton(poseStackOrGraphics, toggleX, toggleY, toggleW, toggleH, hoverToggle ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverToggle, false, alpha);

        if (screen.navAnimProgress > 0.4f) {
            float toggleAlpha = alpha * Math.min(1.0f, (screen.navAnimProgress - 0.4f) / 0.6f);
            drawCenteredText(poseStackOrGraphics, font, "◀ Collapse", toggleX + toggleW / 2, toggleY + 4, applyAlpha(hoverToggle ? COLOR_TEXT_WHITE : COLOR_TEXT_MUTED, toggleAlpha));
        } else {
            float toggleAlpha = alpha * Math.min(1.0f, (1.0f - screen.navAnimProgress / 0.4f));
            drawCenteredText(poseStackOrGraphics, font, "▶", toggleX + toggleW / 2, toggleY + 4, applyAlpha(hoverToggle ? COLOR_TEXT_WHITE : COLOR_TEXT_MUTED, toggleAlpha));
        }

        return hoveredTooltip;
    }

    public static void drawVaultHuntersFrame(Object poseStackOrGraphics, int x, int y, int w, int h, int bgRgb, float alpha) {
        drawVaultHuntersFrame(poseStackOrGraphics, x, y, w, h, bgRgb, false, alpha);
    }

    public static void drawVaultHuntersFrame(Object poseStackOrGraphics, int x, int y, int w, int h,
                                             int bgRgb, boolean hasCrestNotch, float alpha) {
        Services.PLATFORM.fill(poseStackOrGraphics, x, y, x + w, y + h, applyAlpha(COLOR_CHASSIS_BODY, alpha));

        int black = applyAlpha(COLOR_FRAME_BLACK, alpha);
        int shadow = applyAlpha(COLOR_BORDER_SHADOW, alpha);
        int band = applyAlpha(COLOR_CHASSIS_BAND, alpha);
        int bevelShadow = applyAlpha(COLOR_BEVEL_SHADOW, alpha);
        int bevelHighlight = applyAlpha(COLOR_BEVEL_HIGHLIGHT, alpha);

        int crestW = 152;
        int crestX = x + (w - crestW) / 2;

        if (hasCrestNotch) {
            Services.PLATFORM.fill(poseStackOrGraphics, x, y, crestX + 1, y + 1, black);
            Services.PLATFORM.fill(poseStackOrGraphics, crestX + crestW - 1, y, x + w, y + 1, black);
        } else {
            Services.PLATFORM.fill(poseStackOrGraphics, x, y, x + w, y + 1, black);
        }
        Services.PLATFORM.fill(poseStackOrGraphics, x, y + h - 1, x + w, y + h, black);
        Services.PLATFORM.fill(poseStackOrGraphics, x, y, x + 1, y + h, black);
        Services.PLATFORM.fill(poseStackOrGraphics, x + w - 1, y, x + w, y + h, black);

        if (hasCrestNotch) {
            int leftSegW = crestX - (x + 1);
            if (leftSegW > 0) {
                float tLeftEnd = (float) (crestX - x) / (float) Math.max(1, w - 3);
                int cCornerLeft = lerpColor(COLOR_BORDER_GRADIENT_START, COLOR_BORDER_GRADIENT_END, tLeftEnd);
                drawHorizontalGradientLine(poseStackOrGraphics, x + 1, y + 1, leftSegW, COLOR_BORDER_GRADIENT_START, cCornerLeft, alpha);
            }

            int rightStart = crestX + crestW;
            int rightSegW = (x + w - 2) - rightStart + 1;
            if (rightSegW > 0) {
                float tRightStart = (float) (rightStart - x) / (float) Math.max(1, w - 3);
                int cCornerRight = lerpColor(COLOR_BORDER_GRADIENT_START, COLOR_BORDER_GRADIENT_END, tRightStart);
                drawHorizontalGradientLine(poseStackOrGraphics, rightStart, y + 1, rightSegW, cCornerRight, COLOR_BORDER_GRADIENT_END, alpha);
            }
        } else {
            drawHorizontalGradientLine(poseStackOrGraphics, x + 1, y + 1, w - 2, COLOR_BORDER_GRADIENT_START, COLOR_BORDER_GRADIENT_END, alpha);
        }

        drawVerticalGradientLine(poseStackOrGraphics, x + 1, y + 1, h - 2, COLOR_BORDER_GRADIENT_START, COLOR_BORDER_SHADOW, alpha);
        Services.PLATFORM.fill(poseStackOrGraphics, x + 1, y + h - 2, x + w - 1, y + h - 1, shadow);
        Services.PLATFORM.fill(poseStackOrGraphics, x + w - 2, y + 1, x + w - 1, y + h - 1, shadow);

        for (int o = 2; o <= 3; o++) {
            if (hasCrestNotch) {
                if (crestX > x + o) Services.PLATFORM.fill(poseStackOrGraphics, x + o, y + o, crestX, y + o + 1, band);
                if (x + w - o > crestX + crestW) Services.PLATFORM.fill(poseStackOrGraphics, crestX + crestW, y + o, x + w - o, y + o + 1, band);
            } else {
                Services.PLATFORM.fill(poseStackOrGraphics, x + o, y + o, x + w - o, y + o + 1, band);
            }
            Services.PLATFORM.fill(poseStackOrGraphics, x + o, y + h - o - 1, x + w - o, y + h - o, band);
            Services.PLATFORM.fill(poseStackOrGraphics, x + o, y + o, x + o + 1, y + h - o, band);
            Services.PLATFORM.fill(poseStackOrGraphics, x + w - o - 1, y + o, x + w - o, y + h - o, band);
        }

        int o5 = 5;
        if (hasCrestNotch) {
            if (crestX > x + o5) Services.PLATFORM.fill(poseStackOrGraphics, x + o5, y + o5, crestX, y + o5 + 1, bevelShadow);
            if (x + w - o5 > crestX + crestW) Services.PLATFORM.fill(poseStackOrGraphics, crestX + crestW, y + o5, x + w - o5, y + o5 + 1, bevelShadow);
        } else {
            Services.PLATFORM.fill(poseStackOrGraphics, x + o5, y + o5, x + w - o5, y + o5 + 1, bevelShadow);
        }
        Services.PLATFORM.fill(poseStackOrGraphics, x + o5, y + o5, x + o5 + 1, y + h - o5, bevelShadow);
        Services.PLATFORM.fill(poseStackOrGraphics, x + o5, y + h - o5 - 1, x + w - o5, y + h - o5, bevelHighlight);
        Services.PLATFORM.fill(poseStackOrGraphics, x + w - o5 - 1, y + o5, x + w - o5, y + h - o5, bevelHighlight);

        int softGroove = applyAlpha(COLOR_BEVEL_SHADOW, alpha);
        drawBorder(poseStackOrGraphics, x + 8, y + 8, w - 16, h - 16, softGroove);
    }

    public static void drawConnectedSidePanelFrame(Object poseStackOrGraphics, int x, int y, int w, int h, int bgRgb, float alpha) {
        Services.PLATFORM.fill(poseStackOrGraphics, x, y, x + w, y + h, applyAlpha(COLOR_CHASSIS_BODY, alpha));

        int black = applyAlpha(COLOR_FRAME_BLACK, alpha);
        int shadow = applyAlpha(COLOR_BORDER_SHADOW, alpha);
        int band = applyAlpha(COLOR_CHASSIS_BAND, alpha);
        int bevelShadow = applyAlpha(COLOR_BEVEL_SHADOW, alpha);
        int bevelHighlight = applyAlpha(COLOR_BEVEL_HIGHLIGHT, alpha);

        Services.PLATFORM.fill(poseStackOrGraphics, x, y, x + w, y + 1, black);
        Services.PLATFORM.fill(poseStackOrGraphics, x, y + h - 1, x + w, y + h, black);
        Services.PLATFORM.fill(poseStackOrGraphics, x + w - 1, y, x + w, y + h, black);
        Services.PLATFORM.fill(poseStackOrGraphics, x, y, x + 1, y + h, black);

        drawHorizontalGradientLine(poseStackOrGraphics, x, y + 1, w - 1, COLOR_BORDER_GRADIENT_START, COLOR_BORDER_GRADIENT_END, alpha);
        Services.PLATFORM.fill(poseStackOrGraphics, x, y + h - 2, x + w - 1, y + h - 1, shadow);
        Services.PLATFORM.fill(poseStackOrGraphics, x + w - 2, y + 1, x + w - 1, y + h - 1, shadow);

        for (int o = 2; o <= 3; o++) {
            Services.PLATFORM.fill(poseStackOrGraphics, x, y + o, x + w - o, y + o + 1, band);
            Services.PLATFORM.fill(poseStackOrGraphics, x, y + h - o - 1, x + w - o, y + h - o, band);
            Services.PLATFORM.fill(poseStackOrGraphics, x + w - o - 1, y + o, x + w - o, y + h - o, band);
        }

        int o5 = 5;
        Services.PLATFORM.fill(poseStackOrGraphics, x, y + o5, x + w - o5, y + o5 + 1, bevelShadow);
        Services.PLATFORM.fill(poseStackOrGraphics, x, y + h - o5 - 1, x + w - o5, y + h - o5, bevelHighlight);
        Services.PLATFORM.fill(poseStackOrGraphics, x + w - o5 - 1, y + o5, x + w - o5, y + h - o5, bevelHighlight);

        if (w > 20 && h > 20) {
            int softGroove = applyAlpha(COLOR_BEVEL_SHADOW, alpha);
            Services.PLATFORM.fill(poseStackOrGraphics, x, y + 8, x + w - 8, y + 9, softGroove);
            Services.PLATFORM.fill(poseStackOrGraphics, x, y + h - 9, x + w - 8, y + h - 8, softGroove);
            Services.PLATFORM.fill(poseStackOrGraphics, x + w - 9, y + 8, x + w - 8, y + h - 8, softGroove);
        }
    }

    public static void drawTopCrestBadge(Object poseStackOrGraphics, Font font, int frameX, int frameY, int frameW, float alpha) {
        int crestW = 152;
        int crestH = 46;
        int crestX = frameX + (frameW - crestW) / 2;
        int crestY = frameY - 24;

        int black = applyAlpha(COLOR_FRAME_BLACK, alpha);
        int shadow = applyAlpha(COLOR_BORDER_SHADOW, alpha);
        int bShadow = applyAlpha(COLOR_BEVEL_SHADOW, alpha);
        int bHighlight = applyAlpha(COLOR_BEVEL_HIGHLIGHT, alpha);

        Services.PLATFORM.fill(poseStackOrGraphics, crestX, crestY, crestX + crestW, crestY + crestH, applyAlpha(COLOR_CHASSIS_BODY, alpha));
        drawBorder(poseStackOrGraphics, crestX, crestY, crestW, crestH, black);

        drawHorizontalGradientLine(poseStackOrGraphics, crestX + 1, crestY + 1, crestW - 2, COLOR_BORDER_GRADIENT_START, COLOR_BORDER_GRADIENT_END, alpha);
        drawVerticalGradientLine(poseStackOrGraphics, crestX + 1, crestY + 1, crestH - 2, COLOR_BORDER_GRADIENT_START, COLOR_BORDER_SHADOW, alpha);
        Services.PLATFORM.fill(poseStackOrGraphics, crestX + 1, crestY + crestH - 2, crestX + crestW - 1, crestY + crestH - 1, shadow);
        Services.PLATFORM.fill(poseStackOrGraphics, crestX + crestW - 2, crestY + 1, crestX + crestW - 1, crestY + crestH - 1, shadow);

        int plateX = crestX + 4;
        int plateY = crestY + 4;
        int plateW = crestW - 8;
        int plateH = crestH - 8;
        Services.PLATFORM.fill(poseStackOrGraphics, plateX, plateY, plateX + plateW, plateY + plateH, applyAlpha(COLOR_INNER_DARK, alpha));

        Services.PLATFORM.fill(poseStackOrGraphics, plateX, plateY, plateX + plateW, plateY + 1, bShadow);
        Services.PLATFORM.fill(poseStackOrGraphics, plateX, plateY, plateX + 1, plateY + plateH, bShadow);
        Services.PLATFORM.fill(poseStackOrGraphics, plateX, plateY + plateH - 1, plateX + plateW, plateY + plateH, bHighlight);
        Services.PLATFORM.fill(poseStackOrGraphics, plateX + plateW - 1, plateY, plateX + plateW, plateY + plateH, bHighlight);

        int maxLogoW = plateW - 6;
        int maxLogoH = plateH - 4;
        int logoH = Math.min(36, maxLogoH);
        int logoW = (int) Math.round(logoH * (256.0 / 143.0));
        if (logoW > maxLogoW) {
            logoW = maxLogoW;
            logoH = (int) Math.round(logoW * (143.0 / 256.0));
        }
        int logoX = plateX + (plateW - logoW) / 2;
        int logoY = plateY + (plateH - logoH) / 2;

        try {
            Services.PLATFORM.blit(poseStackOrGraphics, LOGO_TEXTURE, logoX, logoY, logoW, logoH, 0.0f, 0.0f, 256, 143, 256, 143);
        } catch (Exception e) {
            int textCol = applyAlpha(COLOR_ACCENT, alpha);
            drawCenteredText(poseStackOrGraphics, font, "✦ BUILDSCAPE ✦", crestX + crestW / 2, plateY + (plateH - 8) / 2, textCol);
        }
    }
}
