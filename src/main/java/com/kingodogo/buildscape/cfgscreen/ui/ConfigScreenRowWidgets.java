package com.kingodogo.buildscape.cfgscreen.ui;

import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.client.gui.Font;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Shared row, toggle, slider, counter, palette, and scrollbar rendering helpers for {@link BuildScapeConfigScreen}.
 */
public final class ConfigScreenRowWidgets {

    private ConfigScreenRowWidgets() {}

    public static void renderHeaderThemeToggle(BuildScapeConfigScreen screen, Object graphics,
                                               int x, int y, int mouseX, int mouseY, float alpha) {
        float target = currentTheme.isLight() ? 1 : 0;
        if (screen.themeTogglePosition < 0) {
            screen.themeTogglePosition = target;
            screen.lastToggleTheme = currentTheme.id;
        } else if (!currentTheme.id.equals(screen.lastToggleTheme)) {
            screen.lastToggleTheme = currentTheme.id;
            screen.themeToggleFrom = screen.themeTogglePosition;
            screen.themeToggleChangedAt = System.currentTimeMillis();
        }
        float progress = Math.min(1, (System.currentTimeMillis() - screen.themeToggleChangedAt)
                / (float) Math.max(1, (int) (220 * screen.getAnimSpeedMultiplier())));
        screen.themeTogglePosition = screen.themeToggleFrom + (target - screen.themeToggleFrom) * easeOutCubic(progress);
        boolean hover = mouseX >= x && mouseX <= x + 44 && mouseY >= y && mouseY <= y + 16;
        drawBeveledButton(graphics, x, y, 44, 16, COLOR_SLOT_BG, hover, false, alpha);
        int knobX = x + 2 + Math.round(screen.themeTogglePosition * 28);
        drawBeveledButton(graphics, knobX, y + 2, 12, 12, hover ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hover, false, alpha);
        Services.PLATFORM.blitTinted(graphics, uiIcon("icon_moon"), x + 3, y + 3, 10, 10, 8, 8,
                applyAlpha(COLOR_TEXT_WHITE, alpha * (screen.themeTogglePosition > 0.5f ? 0.45f : 1)));
        Services.PLATFORM.blitTinted(graphics, uiIcon("icon_sun"), x + 31, y + 3, 10, 10, 8, 8,
                applyAlpha(COLOR_TEXT_WHITE, alpha * (screen.themeTogglePosition < 0.5f ? 0.45f : 1)));
        if (hover) {
            screen.deferredTooltip = Collections.singletonList(ComponentHelper.literal(currentTheme.isLight()
                    ? "Switch to dark mode" : "Switch to light mode"));
            screen.deferredTooltipX = screen.rawMouseX + 12;
            screen.deferredTooltipY = screen.rawMouseY;
        }
    }

    public static void renderToggle(BuildScapeConfigScreen screen, Object graphics,
                                    String key, int x, int y, boolean value, boolean hover, float alpha) {
        Boolean previous = screen.toggleLastState.put(key, value);
        long now = System.currentTimeMillis();
        if (previous != null && previous != value) screen.toggleChangedAt.put(key, now);
        float progress = value ? 1 : 0;
        Long started = screen.toggleChangedAt.get(key);
        if (started != null) {
            float t = Math.min(1, (now - started) / (float) Math.max(1, (int) (180 * screen.getAnimSpeedMultiplier())));
            float eased = easeOutCubic(t);
            progress = value ? eased : 1 - eased;
            if (t >= 1) screen.toggleChangedAt.remove(key);
        }
        int accent = hover ? COLOR_ACCENT_GLOW : COLOR_ACCENT;
        for (int state = 0; state < 2; state++) {
            float opacity = alpha * (state == 0 ? 1 - progress : progress);
            if (opacity <= 0) continue;
            String name = state == 0 ? "toggle_off" : "toggle_on";
            Services.PLATFORM.blitTinted(graphics, uiIcon(name + "_tint"), x, y, 26, 15, 24, 13, applyAlpha(accent, opacity));
            Services.PLATFORM.blitTinted(graphics, uiIcon(name), x, y, 26, 15, 24, 13, applyAlpha(0xFFFFFFFF, opacity));
        }
    }

    public static void renderCustomScrollbar(BuildScapeConfigScreen screen, Object poseStackOrGraphics,
                                             int trackX, int trackY, int trackW, int trackH,
                                             double scroll, double maxSc, int mouseX, int mouseY, float alpha) {
        if (maxSc <= 0 || trackH <= 0) return;

        screen.currentScrollbarTrackX = trackX;
        screen.currentScrollbarTrackY = trackY;
        screen.currentScrollbarTrackW = trackW;
        screen.currentScrollbarTrackH = trackH;

        int thumbH = Math.min(trackH, Math.max(18, (int) ((trackH / (float) (trackH + maxSc)) * trackH)));
        screen.currentScrollbarThumbH = thumbH;
        int thumbY = trackY + (int) ((scroll / maxSc) * (trackH - thumbH));

        Services.PLATFORM.fill(poseStackOrGraphics, trackX, trackY, trackX + trackW, trackY + trackH, applyAlpha(COLOR_SLOT_BG, alpha * 0.75f));
        drawBorder(poseStackOrGraphics, trackX, trackY, trackW, trackH, applyAlpha(COLOR_FRAME_BLACK, alpha * 0.40f));

        boolean hoverThumb = mouseX >= trackX && mouseX <= trackX + trackW && mouseY >= thumbY && mouseY <= thumbY + thumbH;
        int thumbColor = screen.isDraggingScrollbar ? COLOR_ACCENT : (hoverThumb ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG_ACTIVE);

        Services.PLATFORM.fill(poseStackOrGraphics, trackX + 1, thumbY + 1, trackX + trackW - 1, thumbY + thumbH - 1, applyAlpha(thumbColor, alpha));

        int highlight = applyAlpha(COLOR_BEVEL_HIGHLIGHT, alpha);
        int shadow = applyAlpha(COLOR_BEVEL_SHADOW, alpha);
        Services.PLATFORM.fill(poseStackOrGraphics, trackX, thumbY, trackX + trackW, thumbY + 1, highlight);
        Services.PLATFORM.fill(poseStackOrGraphics, trackX, thumbY + 1, trackX + 1, thumbY + thumbH - 1, highlight);
        Services.PLATFORM.fill(poseStackOrGraphics, trackX, thumbY + thumbH - 1, trackX + trackW, thumbY + thumbH, shadow);
        Services.PLATFORM.fill(poseStackOrGraphics, trackX + trackW - 1, thumbY + 1, trackX + trackW, thumbY + thumbH - 1, shadow);
    }

    public static void renderRowCardBase(Object poseStackOrGraphics, Font font, int x, int y, int w, int h,
                                         int clipY, int clipH, String label, String desc,
                                         int mouseX, int mouseY, float alpha) {
        if (y + h < clipY || y > clipY + clipH) return;

        boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h && mouseY >= clipY && mouseY <= clipY + clipH;
        int bg = hover ? COLOR_ROW_BG_HOVER : COLOR_ROW_BG;
        drawBeveledButton(poseStackOrGraphics, x, y, w, h, bg, hover, false, alpha);

        drawText(poseStackOrGraphics, font, label, x + 6, y + 5, applyAlpha(COLOR_TEXT_WHITE, alpha));
        if (desc != null && !desc.isEmpty()) {
            drawText(poseStackOrGraphics, font, desc, x + 6, y + 15, applyAlpha(COLOR_TEXT_MUTED, alpha));
        }
    }

    public static void renderConfigRowToggle(BuildScapeConfigScreen screen, Object poseStackOrGraphics, Font font,
                                             int x, int y, int w, int h, int clipY, int clipH,
                                             String label, String desc, boolean value,
                                             int mouseX, int mouseY, float alpha) {
        if (y < clipY || y + h > clipY + clipH) return;
        renderRowCardBase(poseStackOrGraphics, font, x, y, w, h, clipY, clipH, label, desc, mouseX, mouseY, alpha);

        int btnW = 38;
        int btnH = 15;
        int btnX = x + w - btnW - 8;
        int btnY = y + (h - btnH) / 2;

        boolean hoverBtn = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
        renderToggle(screen, poseStackOrGraphics, "main:" + label, btnX + btnW - 26, btnY, value, hoverBtn, alpha);
    }

    public static void renderConfigRowCycle(Object poseStackOrGraphics, Font font, int x, int y, int w, int h,
                                            int clipY, int clipH, String label, String desc, String currentVal,
                                            int mouseX, int mouseY, float alpha) {
        if (y < clipY || y + h > clipY + clipH) return;
        int cycleW = 138;
        String visibleDescription = trimTextToWidth(font, desc, calculateCycleDescriptionWidth(w, cycleW), false);
        renderRowCardBase(poseStackOrGraphics, font, x, y, w, h, clipY, clipH, label, visibleDescription, mouseX, mouseY, alpha);

        int cycleH = 15;
        int cycleX = x + w - cycleW - 8;
        int cycleY = y + (h - cycleH) / 2;
        int arrowW = 14;

        boolean hoverPrev = mouseX >= cycleX && mouseX <= cycleX + arrowW && mouseY >= cycleY && mouseY <= cycleY + cycleH;
        drawBeveledButton(poseStackOrGraphics, cycleX, cycleY, arrowW, cycleH, hoverPrev ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverPrev, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "‹", cycleX + arrowW / 2, cycleY + 3, applyAlpha(hoverPrev ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));

        int valX = cycleX + arrowW + 1;
        int valW = cycleW - (arrowW * 2) - 2;
        boolean hoverVal = mouseX >= valX && mouseX <= valX + valW && mouseY >= cycleY && mouseY <= cycleY + cycleH;
        Services.PLATFORM.fill(poseStackOrGraphics, valX, cycleY, valX + valW, cycleY + cycleH, applyAlpha(hoverVal ? COLOR_BTN_BG_HOVER : COLOR_SLOT_BG, alpha));
        drawBorder(poseStackOrGraphics, valX, cycleY, valW, cycleH, applyAlpha(hoverVal ? COLOR_ROW_BORDER_HOVER : COLOR_SLOT_BORDER, alpha));

        String displayVal = currentVal;
        if (font.width(displayVal) > valW - 6) {
            while (displayVal.length() > 3 && font.width(displayVal + "…") > valW - 6) {
                displayVal = displayVal.substring(0, displayVal.length() - 1);
            }
            displayVal = displayVal + "…";
        }
        drawCenteredText(poseStackOrGraphics, font, displayVal, valX + valW / 2, cycleY + 3, applyAlpha(hoverVal ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));

        int rightX = cycleX + cycleW - arrowW;
        boolean hoverNext = mouseX >= rightX && mouseX <= rightX + arrowW && mouseY >= cycleY && mouseY <= cycleY + cycleH;
        drawBeveledButton(poseStackOrGraphics, rightX, cycleY, arrowW, cycleH, hoverNext ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverNext, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "›", rightX + arrowW / 2, cycleY + 3, applyAlpha(hoverNext ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
    }

    public static void renderConfigRowCycleDetailed(Object graphics, Font font, int x, int y, int w, int h, int clipY,
                                                    int clipH, String label, String description, String value,
                                                    int mouseX, int mouseY, float alpha) {
        if (y < clipY || y + h > clipY + clipH) return;
        renderConfigRowCycle(graphics, font, x, y, w, h, clipY, clipH, label, "", value, mouseX, mouseY, alpha);
        int descriptionWidth = calculateCycleDescriptionWidth(w, 138);
        List<String> lines = wrapTextToLines(font, description, descriptionWidth, 2);
        for (int line = 0; line < lines.size(); line++) {
            drawText(graphics, font, lines.get(line), x + 6, y + 15 + line * 9, applyAlpha(COLOR_TEXT_MUTED, alpha));
        }
    }

    public static List<String> wrapTextToLines(Font font, String text, int maxWidth, int maxLines) {
        List<String> lines = new ArrayList<>();
        String remaining = text == null ? "" : text.trim();
        while (!remaining.isEmpty() && lines.size() < maxLines) {
            String line = trimTextToWidth(font, remaining, maxWidth, false);
            if (font.width(remaining) <= maxWidth) {
                lines.add(remaining);
                break;
            }
            int split = line.lastIndexOf(' ');
            if (split > 0) line = line.substring(0, split);
            if (line.isEmpty()) break;
            lines.add(line);
            remaining = remaining.substring(Math.min(remaining.length(), line.length())).trim();
        }
        return lines;
    }

    public static void renderConfigRowCounter(Object poseStackOrGraphics, Font font, int x, int y, int w, int h,
                                              int clipY, int clipH, String label, String desc, String valText,
                                              int mouseX, int mouseY, float alpha) {
        if (y < clipY || y + h > clipY + clipH) return;
        renderRowCardBase(poseStackOrGraphics, font, x, y, w, h, clipY, clipH, label, desc, mouseX, mouseY, alpha);

        int counterW = 86;
        int counterH = 16;
        int counterX = x + w - counterW - 8;
        int counterY = y + (h - counterH) / 2;
        int stepBtnW = 16;

        boolean hoverMinus = mouseX >= counterX && mouseX <= counterX + stepBtnW && mouseY >= counterY && mouseY <= counterY + counterH;
        drawBeveledButton(poseStackOrGraphics, counterX, counterY, stepBtnW, counterH, hoverMinus ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverMinus, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "−", counterX + stepBtnW / 2, counterY + 4, applyAlpha(hoverMinus ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));

        int valX = counterX + stepBtnW;
        int valW = counterW - stepBtnW * 2;
        Services.PLATFORM.fill(poseStackOrGraphics, valX, counterY, valX + valW, counterY + counterH, applyAlpha(COLOR_SLOT_BG, alpha));
        drawBorder(poseStackOrGraphics, valX, counterY, valW, counterH, applyAlpha(COLOR_SLOT_BORDER, alpha));
        drawCenteredText(poseStackOrGraphics, font, valText, valX + valW / 2, counterY + 4, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int plusX = counterX + counterW - stepBtnW;
        boolean hoverPlus = mouseX >= plusX && mouseX <= plusX + stepBtnW && mouseY >= counterY && mouseY <= counterY + counterH;
        drawBeveledButton(poseStackOrGraphics, plusX, counterY, stepBtnW, counterH, hoverPlus ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverPlus, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "+", plusX + stepBtnW / 2, counterY + 4, applyAlpha(hoverPlus ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
    }

    public static void renderConfigRowSlider(BuildScapeConfigScreen screen, Object poseStackOrGraphics, Font font,
                                             int x, int y, int w, int h, int clipY, int clipH,
                                             String label, String desc, int percent,
                                             int mouseX, int mouseY, float alpha) {
        if (y < clipY || y + h > clipY + clipH) return;
        int sliderW = 138;
        String visibleDescription = trimTextToWidth(font, desc, calculateCycleDescriptionWidth(w, sliderW), false);
        renderRowCardBase(poseStackOrGraphics, font, x, y, w, h, clipY, clipH, label, visibleDescription, mouseX, mouseY, alpha);

        int sliderH = 15;
        int sliderX = x + w - sliderW - 8;
        int sliderY = y + (h - sliderH) / 2;
        screen.previewOpacitySliderX = sliderX;
        screen.previewOpacitySliderY = sliderY;
        screen.previewOpacitySliderW = sliderW;
        screen.previewOpacitySliderH = sliderH;

        boolean hover = mouseX >= sliderX && mouseX <= sliderX + sliderW && mouseY >= sliderY && mouseY <= sliderY + sliderH;
        Services.PLATFORM.fill(poseStackOrGraphics, sliderX, sliderY, sliderX + sliderW, sliderY + sliderH, applyAlpha(COLOR_SLOT_BG, alpha));
        int fillW = (int) Math.round(sliderW * (Math.max(0, Math.min(100, percent)) / 100.0));
        if (fillW > 0) {
            Services.PLATFORM.fill(poseStackOrGraphics, sliderX, sliderY, sliderX + fillW, sliderY + sliderH, applyAlpha(hover ? COLOR_ACCENT : 0xFF3A7CA5, alpha));
        }
        drawBorder(poseStackOrGraphics, sliderX, sliderY, sliderW, sliderH, applyAlpha(hover ? COLOR_TEXT_WHITE : COLOR_SLOT_BORDER, alpha));
        drawCenteredText(poseStackOrGraphics, font, percent + "%", sliderX + sliderW / 2, sliderY + 3, applyAlpha(COLOR_TEXT_WHITE, alpha));
    }

    public static void renderConfigRowButton(Object poseStackOrGraphics, Font font, int x, int y, int w, int h,
                                             int clipY, int clipH, String label, String desc, String btnText,
                                             int mouseX, int mouseY, float alpha) {
        if (y < clipY || y + h > clipY + clipH) return;
        renderRowCardBase(poseStackOrGraphics, font, x, y, w, h, clipY, clipH, label, desc, mouseX, mouseY, alpha);

        int btnW = getConfigRowButtonWidth(font, btnText);
        int btnH = 14;
        int btnX = x + w - btnW - 8;
        int btnY = y + (h - btnH) / 2;

        boolean hoverBtn = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
        drawBeveledButton(poseStackOrGraphics, btnX, btnY, btnW, btnH, hoverBtn ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverBtn, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, btnText, btnX + btnW / 2, btnY + 3, applyAlpha(hoverBtn ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
    }

    public static int getConfigRowButtonWidth(Font font, String buttonText) {
        return Math.max(86, font.width(buttonText) + 14);
    }

    public static void renderConfigRowBadge(Object poseStackOrGraphics, Font font, int x, int y, int w, int h,
                                            int clipY, int clipH, String label, String desc, String badgeText, float alpha) {
        if (y < clipY || y + h > clipY + clipH) return;
        renderRowCardBase(poseStackOrGraphics, font, x, y, w, h, clipY, clipH, label, desc, -1, -1, alpha);

        int textW = font.width(badgeText);
        int badgeW = textW + 10;
        int badgeH = 14;
        int badgeX = x + w - badgeW - 8;
        int badgeY = y + (h - badgeH) / 2;

        Services.PLATFORM.fill(poseStackOrGraphics, badgeX, badgeY, badgeX + badgeW, badgeY + badgeH, applyAlpha(COLOR_SLOT_BG, alpha));
        drawBorder(poseStackOrGraphics, badgeX, badgeY, badgeW, badgeH, applyAlpha(COLOR_SLOT_BORDER, alpha));
        drawCenteredText(poseStackOrGraphics, font, badgeText, badgeX + badgeW / 2, badgeY + 3, applyAlpha(COLOR_TEXT_SILVER, alpha));
    }

    public static void renderConfigRowPalette(Object poseStackOrGraphics, Font font, int x, int y, int w, int h,
                                              int clipY, int clipH, String label, List<String> colors, int maxColors,
                                              int mouseX, int mouseY, float alpha) {
        if (y < clipY || y + h > clipY + clipH) return;
        renderRowCardBase(poseStackOrGraphics, font, x, y, w, h, clipY, clipH, label, "Max active colors: " + maxColors + " / 7", mouseX, mouseY, alpha);

        int counterW = 86;
        int counterH = 16;
        int counterX = x + w - counterW - 8;
        int counterY = y + (h - counterH) / 2;
        int stepBtnW = 16;

        boolean hoverMinus = mouseX >= counterX && mouseX <= counterX + stepBtnW && mouseY >= counterY && mouseY <= counterY + counterH;
        drawBeveledButton(poseStackOrGraphics, counterX, counterY, stepBtnW, counterH, hoverMinus ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverMinus, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "−", counterX + stepBtnW / 2, counterY + 4, applyAlpha(hoverMinus ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));

        int valX = counterX + stepBtnW;
        int valW = counterW - stepBtnW * 2;
        Services.PLATFORM.fill(poseStackOrGraphics, valX, counterY, valX + valW, counterY + counterH, applyAlpha(COLOR_SLOT_BG, alpha));
        drawBorder(poseStackOrGraphics, valX, counterY, valW, counterH, applyAlpha(COLOR_SLOT_BORDER, alpha));
        drawCenteredText(poseStackOrGraphics, font, String.valueOf(maxColors), valX + valW / 2, counterY + 4, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int plusX = counterX + counterW - stepBtnW;
        boolean hoverPlus = mouseX >= plusX && mouseX <= plusX + stepBtnW && mouseY >= counterY && mouseY <= counterY + counterH;
        drawBeveledButton(poseStackOrGraphics, plusX, counterY, stepBtnW, counterH, hoverPlus ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverPlus, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "+", plusX + stepBtnW / 2, counterY + 4, applyAlpha(hoverPlus ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));

        int swatchSize = 13;
        int swatchGap = 3;
        int swatchesTotalW = 7 * (swatchSize + swatchGap) - swatchGap;
        int swatchStartX = counterX - swatchesTotalW - 10;
        int swatchY = y + (h - swatchSize) / 2;

        for (int i = 0; i < 7; i++) {
            int swX = swatchStartX + i * (swatchSize + swatchGap);
            int colorInt = 0xFFFFFFFF;
            String color = colors != null && i < colors.size() ? colors.get(i)
                    : com.kingodogo.buildscape.config.PillarParticleConfig.DEFAULT_COLORS[
                            Math.min(i, com.kingodogo.buildscape.config.PillarParticleConfig.DEFAULT_COLORS.length - 1)];
            try {
                String hex = color.replace("#", "");
                colorInt = 0xFF000000 | Integer.parseInt(hex, 16);
            } catch (Exception ignored) {}

            boolean active = i < maxColors;
            Services.PLATFORM.fill(poseStackOrGraphics, swX, swatchY, swX + swatchSize, swatchY + swatchSize, applyAlpha(colorInt, active ? alpha : alpha * 0.30f));
            int borderCol = active ? COLOR_TEXT_WHITE : COLOR_SLOT_BORDER;
            drawBorder(poseStackOrGraphics, swX, swatchY, swatchSize, swatchSize, applyAlpha(borderCol, alpha));
        }
    }
}
