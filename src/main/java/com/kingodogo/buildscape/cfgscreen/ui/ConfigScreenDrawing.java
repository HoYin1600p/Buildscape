package com.kingodogo.buildscape.cfgscreen.ui;

import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

/**
 * Stateless GUI drawing primitives and scissor/text utilities for {@link BuildScapeConfigScreen}.
 */
public final class ConfigScreenDrawing {

    private ConfigScreenDrawing() {}

    public static int applyAlpha(int argb, float alpha) {
        int origA = (argb >> 24) & 0xFF;
        int newA = Math.max(0, Math.min(255, Math.round(origA * alpha)));
        return (newA << 24) | (argb & 0x00FFFFFF);
    }

    public static void drawHorizontalGradientLine(Object graphics, int x, int y, int w, int startCol, int endCol, float alpha) {
        if (w <= 0) return;
        if (w <= 6) {
            int col = ConfigScreenMath.lerpColor(startCol, endCol, 0.5f);
            Services.PLATFORM.fill(graphics, x, y, x + w, y + 1, applyAlpha(col, alpha));
            return;
        }
        int numSegments = Math.min(28, w);
        int segW = Math.max(1, w / numSegments);
        for (int i = 0; i < w; i += segW) {
            int curW = Math.min(segW, w - i);
            float t = (float) (i + curW / 2) / (float) Math.max(1, w - 1);
            int col = ConfigScreenMath.lerpColor(startCol, endCol, t);
            Services.PLATFORM.fill(graphics, x + i, y, x + i + curW, y + 1, applyAlpha(col, alpha));
        }
    }

    public static void drawVerticalGradientLine(Object graphics, int x, int y, int h, int startCol, int endCol, float alpha) {
        if (h <= 0) return;
        if (h <= 6) {
            int col = ConfigScreenMath.lerpColor(startCol, endCol, 0.5f);
            Services.PLATFORM.fill(graphics, x, y, x + 1, y + h, applyAlpha(col, alpha));
            return;
        }
        int numSegments = Math.min(28, h);
        int segH = Math.max(1, h / numSegments);
        for (int j = 0; j < h; j += segH) {
            int curH = Math.min(segH, h - j);
            float t = (float) (j + curH / 2) / (float) Math.max(1, h - 1);
            int col = ConfigScreenMath.lerpColor(startCol, endCol, t);
            Services.PLATFORM.fill(graphics, x, y + j, x + 1, y + j + curH, applyAlpha(col, alpha));
        }
    }

    public static void drawBeveledComponent(Object graphics, int x, int y, int w, int h, int bgRgb, float alpha) {
        Services.PLATFORM.fill(graphics, x + 1, y + 1, x + w - 1, y + h - 1, applyAlpha(bgRgb, alpha));
        int dark = applyAlpha(BuildScapeConfigScreen.COLOR_BEVEL_SHADOW, alpha);
        Services.PLATFORM.fill(graphics, x, y + h - 1, x + w, y + h, dark);
        Services.PLATFORM.fill(graphics, x + w - 1, y, x + w, y + h, dark);
        drawHorizontalGradientLine(graphics, x, y, w - 1, BuildScapeConfigScreen.COLOR_BEVEL_HIGHLIGHT, BuildScapeConfigScreen.COLOR_BORDER_SHADOW, alpha);
        drawVerticalGradientLine(graphics, x, y, h - 1, BuildScapeConfigScreen.COLOR_BEVEL_HIGHLIGHT, BuildScapeConfigScreen.COLOR_BORDER_SHADOW, alpha);
    }

    public static void drawBeveledButton(Object graphics, int x, int y, int w, int h, int bgRgb, boolean hover, boolean active, float alpha) {
        int bg = bgRgb;
        if (active) {
            bg = hover ? BuildScapeConfigScreen.COLOR_BTN_BG_HOVER : BuildScapeConfigScreen.COLOR_BTN_BG_ACTIVE;
        } else if (hover) {
            bg = BuildScapeConfigScreen.COLOR_BTN_BG_HOVER;
        }
        Services.PLATFORM.fill(graphics, x + 1, y + 1, x + w - 1, y + h - 1, applyAlpha(bg, alpha));

        int dark = applyAlpha(BuildScapeConfigScreen.COLOR_BEVEL_SHADOW, alpha);
        Services.PLATFORM.fill(graphics, x, y + h - 1, x + w, y + h, dark);
        Services.PLATFORM.fill(graphics, x + w - 1, y, x + w, y + h, dark);

        int startCol = active ? BuildScapeConfigScreen.COLOR_BEVEL_HIGHLIGHT
                : (hover ? BuildScapeConfigScreen.COLOR_BORDER_GRADIENT_START : BuildScapeConfigScreen.COLOR_BTN_BORDER);
        int endCol = active ? BuildScapeConfigScreen.COLOR_BORDER_SHADOW
                : (hover ? BuildScapeConfigScreen.COLOR_BORDER_GRADIENT_END : BuildScapeConfigScreen.COLOR_BEVEL_SHADOW);

        drawHorizontalGradientLine(graphics, x, y, w - 1, startCol, endCol, alpha);
        drawVerticalGradientLine(graphics, x, y, h - 1, startCol, endCol, alpha);
    }

    public static void drawBeveledGreenButton(Object graphics, int x, int y, int w, int h, boolean hover, float alpha) {
        boolean light = BuildScapeConfigScreen.currentTheme != null && BuildScapeConfigScreen.currentTheme.isLight();
        int bg = hover ? (light ? 0xFFBBF7D0 : 0xFF1E4828) : BuildScapeConfigScreen.COLOR_TOGGLE_ON_BG;
        Services.PLATFORM.fill(graphics, x + 1, y + 1, x + w - 1, y + h - 1, applyAlpha(bg, alpha));

        int dark = applyAlpha(light ? 0xFF86EFAC : 0xFF0A2412, alpha);
        Services.PLATFORM.fill(graphics, x, y + h - 1, x + w, y + h, dark);
        Services.PLATFORM.fill(graphics, x + w - 1, y, x + w, y + h, dark);

        int startCol = hover ? (light ? 0xFF4ADE80 : 0xFFCEFFE0) : 0xFF86EFAC;
        int endCol = 0xFF22C55E;

        drawHorizontalGradientLine(graphics, x, y, w - 1, startCol, endCol, alpha);
        drawVerticalGradientLine(graphics, x, y, h - 1, startCol, endCol, alpha);
    }

    public static void drawBeveledRedButton(Object graphics, int x, int y, int w, int h, boolean hover, float alpha) {
        boolean light = BuildScapeConfigScreen.currentTheme != null && BuildScapeConfigScreen.currentTheme.isLight();
        int bg = hover ? (light ? 0xFFE2E8F0 : 0xFF4A1A1A) : BuildScapeConfigScreen.COLOR_TOGGLE_OFF_BG;
        Services.PLATFORM.fill(graphics, x + 1, y + 1, x + w - 1, y + h - 1, applyAlpha(bg, alpha));

        int dark = applyAlpha(light ? BuildScapeConfigScreen.COLOR_BEVEL_SHADOW : 0xFF200808, alpha);
        Services.PLATFORM.fill(graphics, x, y + h - 1, x + w, y + h, dark);
        Services.PLATFORM.fill(graphics, x + w - 1, y, x + w, y + h, dark);

        int startCol = hover ? (light ? 0xFFCBD5E1 : 0xFFFFD2D2) : (light ? BuildScapeConfigScreen.COLOR_BTN_BORDER : 0xFFFCA5A5);
        int endCol = hover ? (light ? 0xFF94A3B8 : 0xFFF87171) : (light ? BuildScapeConfigScreen.COLOR_BEVEL_SHADOW : 0xFFEF4444);

        drawHorizontalGradientLine(graphics, x, y, w - 1, startCol, endCol, alpha);
        drawVerticalGradientLine(graphics, x, y, h - 1, startCol, endCol, alpha);
    }

    /** Returns true only if a scissor was pushed; call {@link #disableGuiScissor} exactly then. */
    public static boolean enableGuiScissor(Object graphics, int guiX, int guiY, int guiW, int guiH) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow() == null) return false;
        float uiScale = BuildScapeConfigScreen.currentInstance != null
                ? BuildScapeConfigScreen.currentInstance.getGuiUiScale() : 1.0F;
        double scale = mc.getWindow().getGuiScale() * uiScale;
        int winH = mc.getWindow().getHeight();
        int sx = (int) Math.round(guiX * scale);
        int sy = (int) Math.round(winH - (guiY + guiH) * scale);
        int sw = (int) Math.round(guiW * scale);
        int sh = (int) Math.round(guiH * scale);
        if (sw <= 0 || sh <= 0) return false;
        Services.PLATFORM.enableScissor(graphics, sx, sy, sw, sh);
        return true;
    }

    public static void disableGuiScissor(Object graphics) {
        Services.PLATFORM.disableScissor(graphics);
    }

    public static void drawInsetBox(Object graphics, int x, int y, int w, int h, int fillRgb, float alpha) {
        drawBeveledComponent(graphics, x, y, w, h, fillRgb, alpha);
    }

    public static void drawGroove(Object graphics, int x, int y, int w, boolean horizontal, float alpha) {
        int dark = applyAlpha(BuildScapeConfigScreen.COLOR_BEVEL_SHADOW, alpha);
        int light = applyAlpha(BuildScapeConfigScreen.COLOR_BEVEL_HIGHLIGHT, alpha);
        if (horizontal) {
            Services.PLATFORM.fill(graphics, x, y, x + w, y + 1, dark);
            Services.PLATFORM.fill(graphics, x, y + 1, x + w, y + 2, light);
        }
    }

    public static void drawBorder(Object graphics, int x, int y, int w, int h, int color) {
        Services.PLATFORM.fill(graphics, x, y, x + w, y + 1, color);
        Services.PLATFORM.fill(graphics, x, y + h - 1, x + w, y + h, color);
        Services.PLATFORM.fill(graphics, x, y + 1, x + 1, y + h - 1, color);
        Services.PLATFORM.fill(graphics, x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void drawText(Object graphics, Font font, String text, int x, int y, int color) {
        if (BuildScapeConfigScreen.currentTheme != null && BuildScapeConfigScreen.currentTheme.isLight()) {
            Services.PLATFORM.draw(graphics, font, text, x, y, color);
        } else {
            Services.PLATFORM.drawShadow(graphics, font, text, x, y, color);
        }
    }

    public static void drawCenteredText(Object graphics, Font font, String text, int centerX, int y, int color) {
        if (text == null) return;
        int startX = centerX - font.width(text) / 2;
        drawText(graphics, font, text, startX, y, color);
    }
}
