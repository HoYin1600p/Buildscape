package com.kingodogo.buildscape.cfgscreen.panels;

import com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper;
import com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenRowWidgets;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.client.screen.ParticleRange;
import com.kingodogo.buildscape.config.BuildscapeClientConfig;
import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.config.PresetsConfig;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.UpdatePillarDataPacket;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.client.gui.Font;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenHitTests.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Renders and handles clicks for the sliding side panel (presets, pillar detail, color picker) and presets tabs.
 */
public final class SidePanelHelper {

    private SidePanelHelper() {}

    public static void render(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                              int x, int y, int w, int h, int mouseX, int mouseY, float alpha) {
        if (s.sidePanelType == SidePanelType.NONE) return;

        ChassisAndNavHelper.drawConnectedSidePanelFrame(poseStackOrGraphics, x, y, w, h, COLOR_PANEL_BG, alpha);

        if (w >= 60 && h >= 40) {
            SidePanelContentGeometry geometry = calculateSidePanelContentGeometry(x, y, w, h);
            int sHeadX = geometry.headerX();
            int sHeadY = geometry.headerY();
            int sHeadW = geometry.headerWidth();
            int sHeadH = 22;
            drawBeveledComponent(poseStackOrGraphics, sHeadX, sHeadY, sHeadW, sHeadH, COLOR_HEADER_BG, alpha);

            String titleText = "Modifiers";
            if (s.sidePanelType == SidePanelType.PILLAR_DETAIL) {
                String activeId = s.selectedPillarDetailId != null ? s.selectedPillarDetailId : s.closingPillarDetailId;
                PillarIdManager.PillarData data = PillarIdManager.getClient().getPillarData(activeId);
                if (data != null && data.id != null) {
                    titleText = "Pillar: " + font.plainSubstrByWidth(data.id, sHeadW - 32);
                } else {
                    titleText = "Pillar Modifiers";
                }
            } else if (s.sidePanelType == SidePanelType.COLOR_PICKER) {
                titleText = s.isEditingPillarColor ? "Pillar Color" : "Particle Color";
            } else if (s.sidePanelType == SidePanelType.PRESETS) {
                titleText = "Presets";
            }

            long now = System.currentTimeMillis();
            float switchProgress = 1.0f;
            if (s.sidePanelType == SidePanelType.PILLAR_DETAIL && s.isPillarSwitching) {
                long switchElapsed = now - s.pillarSwitchStartTime;
                int switchDur = Math.max(1, (int) (220 * getAnimSpeedMultiplier()));
                if (switchElapsed < switchDur) {
                    switchProgress = easeOutCubic((float) switchElapsed / switchDur);
                } else {
                    s.isPillarSwitching = false;
                }
            }

            int titleOffsetX = (s.sidePanelType == SidePanelType.PILLAR_DETAIL && s.isPillarSwitching)
                    ? (int) Math.round((1.0f - switchProgress) * 8) : 0;
            float titleAlpha = (s.sidePanelType == SidePanelType.PILLAR_DETAIL && s.isPillarSwitching)
                    ? alpha * (0.25f + 0.75f * switchProgress) : alpha;

            String panelIcon = s.sidePanelType == SidePanelType.PILLAR_DETAIL ? "panel_pillar"
                    : s.sidePanelType == SidePanelType.COLOR_PICKER ? "panel_color" : null;
            int titleX = sHeadX + 6 + titleOffsetX;
            if (panelIcon != null) {
                Services.PLATFORM.blitTinted(poseStackOrGraphics, uiIcon(panelIcon), titleX, sHeadY + 4,
                        14, 14, 16, 16, applyAlpha(COLOR_ACCENT, titleAlpha));
                titleX += 19;
            }
            drawText(poseStackOrGraphics, font, titleText, titleX, sHeadY + 7, applyAlpha(COLOR_TEXT_WHITE, titleAlpha));

            if (s.sidePanelType == SidePanelType.PILLAR_DETAIL && s.isPillarSwitching) {
                float glowAlpha = (1.0f - switchProgress) * 0.45f * alpha;
                drawBorder(poseStackOrGraphics, sHeadX, sHeadY, sHeadW, sHeadH, applyAlpha(COLOR_ACCENT, glowAlpha));
            }

            int closeSize = 14;
            int closeX = sHeadX + sHeadW - closeSize - 4;
            int closeY = sHeadY + 4;
            boolean hoverClose = mouseX >= closeX && mouseX <= closeX + closeSize && mouseY >= closeY && mouseY <= closeY + closeSize;
            int closeBg = hoverClose ? (currentTheme.isLight() ? 0xFFFEE2E2 : 0xFF3D1616) : (currentTheme.isLight() ? 0xFFF1F5F9 : 0xFF241414);
            drawBeveledButton(poseStackOrGraphics, closeX, closeY, closeSize, closeSize, closeBg, hoverClose, false, alpha);
            int closeCol = hoverClose ? (currentTheme.isLight() ? 0xFFDC2626 : 0xFFFFFFFF) : 0xFFE05050;
            drawCenteredText(poseStackOrGraphics, font, "✕", closeX + closeSize / 2, closeY + 3, applyAlpha(closeCol, alpha));

            int sContentX = geometry.contentX();
            int sContentY = geometry.contentY();
            int sContentW = geometry.contentWidth();
            int sContentH = geometry.contentHeight();

            if (sContentH > 20) {
                if (s.sidePanelType == SidePanelType.PILLAR_DETAIL) {
                    renderPillarDetail(s, poseStackOrGraphics, font, sContentX, sContentY, sContentW, sContentH, mouseX, mouseY, alpha);
                } else if (s.sidePanelType == SidePanelType.COLOR_PICKER) {
                    renderColorPicker(s, poseStackOrGraphics, font, sContentX, sContentY, sContentW, sContentH, mouseX, mouseY, alpha);
                } else if (s.sidePanelType == SidePanelType.PRESETS) {
                    renderPresets(s, poseStackOrGraphics, font, sContentX, sContentY, sContentW, sContentH, mouseX, mouseY, alpha);
                }
            }
        }
    }

    private static float updatePresetDeleteReveal(BuildScapeConfigScreen s, boolean showDelete) {
        float target = showDelete ? 1.0F : 0.0F;
        long now = System.currentTimeMillis();
        int duration = Math.max(1, (int) (180 * getAnimSpeedMultiplier()));
        s.presetDeleteReveal = interpolatePresetDeleteReveal(now, s.presetDeleteRevealStartedAt,
                s.presetDeleteRevealFrom, s.presetDeleteRevealTarget, duration);
        if (Math.abs(target - s.presetDeleteRevealTarget) > 0.001F) {
            s.presetDeleteRevealFrom = s.presetDeleteReveal;
            s.presetDeleteRevealTarget = target;
            s.presetDeleteRevealStartedAt = now;
        }
        s.presetDeleteReveal = interpolatePresetDeleteReveal(now, s.presetDeleteRevealStartedAt,
                s.presetDeleteRevealFrom, s.presetDeleteRevealTarget, duration);
        return s.presetDeleteReveal;
    }

    public static void renderPresets(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                     int x, int y, int w, int h, int mouseX, int mouseY, float alpha) {
        drawBeveledComponent(poseStackOrGraphics, x, y, w, h, COLOR_INNER_DARK, alpha);

        PresetsConfig presetsCfg = PresetsConfig.get();
        List<PresetsConfig.Preset> presets = presetsCfg.getPresets();
        List<String> keys = presetsCfg.getPresetKeys();
        if (s.selectedPresetIndex >= presets.size()) {
            s.selectedPresetIndex = Math.max(0, presets.size() - 1);
        }
        PresetsConfig.Preset currentPreset = presets.isEmpty() ? null : presets.get(s.selectedPresetIndex);
        String currentKey = (keys.isEmpty() || s.selectedPresetIndex >= keys.size()) ? "default" : keys.get(s.selectedPresetIndex);
        String currentPresetName = currentPreset != null ? currentPreset.name : "Default";
        boolean isDefault = "default".equalsIgnoreCase(currentKey);
        float deleteReveal = updatePresetDeleteReveal(s, !isDefault);
        int groupH = 218;
        PresetPanelGeometry geometry = calculatePresetPanelGeometry(x, y, w, h, groupH, 284);
        int rowX = geometry.x();
        int rowW = geometry.width();
        int curY = geometry.y();
        int cardPad = 6;
        int btnH = 18;

        int selectedCardH = 64;
        drawBeveledButton(poseStackOrGraphics, rowX, curY, rowW, selectedCardH, COLOR_ROW_BG, false, false, alpha);
        drawText(poseStackOrGraphics, font, "Selected Preset", rowX + cardPad, curY + 5, applyAlpha(COLOR_TEXT_SILVER, alpha));
        int selectorY = curY + 18;
        int selectorX = rowX + cardPad;
        int selectorW = rowW - cardPad * 2;
        int arrowW = 20;
        boolean hoverPrev = mouseX >= selectorX && mouseX <= selectorX + arrowW && mouseY >= selectorY && mouseY <= selectorY + btnH;
        boolean hoverNext = mouseX >= selectorX + selectorW - arrowW && mouseX <= selectorX + selectorW && mouseY >= selectorY && mouseY <= selectorY + btnH;
        drawBeveledButton(poseStackOrGraphics, selectorX, selectorY, arrowW, btnH, hoverPrev ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverPrev, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "‹", selectorX + arrowW / 2, selectorY + 5, applyAlpha(hoverPrev ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
        int valueX = selectorX + arrowW;
        int valueW = selectorW - arrowW * 2;
        drawBeveledButton(poseStackOrGraphics, valueX, selectorY, valueW, btnH, COLOR_SLOT_BG, false, false, alpha);
        String valueText = currentPresetName + " (" + (currentPreset != null ? currentPreset.items.size() : 0) + ")";
        drawCenteredText(poseStackOrGraphics, font, trimTextToWidth(font, valueText, valueW - 8, false), valueX + valueW / 2, selectorY + 5, applyAlpha(COLOR_TEXT_WHITE, alpha));
        int nextX = selectorX + selectorW - arrowW;
        drawBeveledButton(poseStackOrGraphics, nextX, selectorY, arrowW, btnH, hoverNext ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverNext, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "›", nextX + arrowW / 2, selectorY + 5, applyAlpha(hoverNext ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
        int applyY = selectorY + btnH + 5;
        boolean hoverApply = mouseX >= selectorX && mouseX <= selectorX + selectorW && mouseY >= applyY && mouseY <= applyY + btnH;
        drawBeveledGreenButton(poseStackOrGraphics, selectorX, applyY, selectorW, btnH, hoverApply, alpha);
        drawCenteredText(poseStackOrGraphics, font, "✓ Apply Preset", selectorX + selectorW / 2, applyY + 5, applyAlpha(hoverApply ? (currentTheme.isLight() ? 0xFF14532D : 0xFFFFFFFF) : COLOR_TOGGLE_ON_TEXT, alpha));
        int sectionGap = Math.round(8.0F - 4.0F * deleteReveal);
        int resetGap = Math.round(18.0F - 12.0F * deleteReveal);
        curY += selectedCardH + sectionGap;

        int manageCardH = Math.round(41.0F + 20.0F * deleteReveal);
        drawBeveledButton(poseStackOrGraphics, rowX, curY, rowW, manageCardH, COLOR_ROW_BG, false, false, alpha);
        drawText(poseStackOrGraphics, font, "Manage Preset", rowX + cardPad, curY + 5, applyAlpha(COLOR_TEXT_SILVER, alpha));
        int manageY = curY + 19;
        boolean hoverSave = mouseX >= selectorX && mouseX <= selectorX + selectorW && mouseY >= manageY && mouseY <= manageY + btnH;
        drawBeveledButton(poseStackOrGraphics, selectorX, manageY, selectorW, btnH, hoverSave ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverSave, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "Save Changes", selectorX + selectorW / 2, manageY + 5, applyAlpha(hoverSave ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
        int visibleDeleteH = Math.round(btnH * deleteReveal);
        if (visibleDeleteH > 0) {
            int deleteY = manageY + btnH + 4;
            boolean hoverDelete = mouseX >= selectorX && mouseX <= selectorX + selectorW && mouseY >= deleteY && mouseY <= deleteY + btnH;
            drawBeveledRedButton(poseStackOrGraphics, selectorX, deleteY, selectorW, visibleDeleteH, hoverDelete, alpha * deleteReveal);
            if (deleteReveal > 0.45F) {
                boolean confirmingDelete = isConfirmedAction(s.pendingDestructiveAction, "preset:delete:" + currentKey)
                        && System.currentTimeMillis() <= s.pendingDestructiveActionUntil;
                drawCenteredText(poseStackOrGraphics, font, confirmingDelete ? "Confirm Delete" : "✕ Delete Preset",
                        selectorX + selectorW / 2, deleteY + 5,
                        applyAlpha(hoverDelete ? (currentTheme.isLight() ? 0xFF1E293B : 0xFFFFFFFF) : COLOR_TOGGLE_OFF_TEXT, alpha * deleteReveal));
            }
        }
        curY += manageCardH + sectionGap;

        int createCardH = 61;
        drawBeveledButton(poseStackOrGraphics, rowX, curY, rowW, createCardH, COLOR_ROW_BG, false, false, alpha);
        drawText(poseStackOrGraphics, font, "New Preset", rowX + cardPad, curY + 5, applyAlpha(COLOR_TEXT_SILVER, alpha));
        int nameY = curY + 19;
        boolean hoverName = mouseX >= selectorX && mouseX <= selectorX + selectorW && mouseY >= nameY && mouseY <= nameY + btnH;
        drawBeveledButton(poseStackOrGraphics, selectorX, nameY, selectorW, btnH, COLOR_SLOT_BG, hoverName, s.presetNameFocused, alpha);
        String nameText = s.presetNameInput.isEmpty() ? "Preset name..." : s.presetNameInput + (s.presetNameFocused && !s.presetNameSelected ? "_" : "");
        drawText(poseStackOrGraphics, font, trimTextToWidth(font, nameText, selectorW - 10, !s.presetNameInput.isEmpty()), selectorX + 5, nameY + 5,
                applyAlpha(s.presetNameSelected ? COLOR_ACCENT : s.presetNameInput.isEmpty() ? COLOR_TEXT_MUTED : COLOR_TEXT_WHITE, alpha));
        int createY = nameY + btnH + 4;
        boolean hoverNew = mouseX >= selectorX && mouseX <= selectorX + selectorW && mouseY >= createY && mouseY <= createY + btnH;
        drawBeveledButton(poseStackOrGraphics, selectorX, createY, selectorW, btnH, hoverNew ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverNew, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "+ Create Preset", selectorX + selectorW / 2, createY + 5, applyAlpha(hoverNew ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
        curY += createCardH + resetGap;

        boolean hoverReset = mouseX >= rowX && mouseX <= rowX + rowW && mouseY >= curY && mouseY <= curY + btnH;
        drawBeveledButton(poseStackOrGraphics, rowX, curY, rowW, btnH, hoverReset ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverReset, false, alpha);
        boolean confirmingReset = isConfirmedAction(s.pendingDestructiveAction, "preset:reset")
                && System.currentTimeMillis() <= s.pendingDestructiveActionUntil;
        drawCenteredText(poseStackOrGraphics, font, confirmingReset ? "Confirm Reset" : "Reset to Defaults", rowX + rowW / 2, curY + 5, applyAlpha(hoverReset ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
    }

    public static void drawInlinePresetsTab(Object poseStackOrGraphics, int btnX, int btnY, int btnW, int btnH,
                                            boolean hover, boolean active, float alpha) {
        int btnRight = btnX + btnW;
        Services.PLATFORM.fill(poseStackOrGraphics, btnX, btnY, btnRight, btnY + btnH, applyAlpha(COLOR_CHASSIS_BODY, alpha));

        int black = applyAlpha(COLOR_FRAME_BLACK, alpha);
        int shadow = applyAlpha(COLOR_BORDER_SHADOW, alpha);
        int band = applyAlpha(COLOR_CHASSIS_BAND, alpha);
        int bevelShadow = applyAlpha(COLOR_BEVEL_SHADOW, alpha);
        int bevelHighlight = applyAlpha(COLOR_BEVEL_HIGHLIGHT, alpha);

        Services.PLATFORM.fill(poseStackOrGraphics, btnX, btnY, btnX + 1, btnY + btnH, black);
        Services.PLATFORM.fill(poseStackOrGraphics, btnX, btnY, btnRight, btnY + 1, black);
        Services.PLATFORM.fill(poseStackOrGraphics, btnX, btnY + btnH - 1, btnRight, btnY + btnH, black);

        drawVerticalGradientLine(poseStackOrGraphics, btnX + 1, btnY + 1, btnH - 2, COLOR_BORDER_GRADIENT_START, COLOR_BORDER_SHADOW, alpha);
        drawHorizontalGradientLine(poseStackOrGraphics, btnX + 1, btnY + 1, btnW - 1, COLOR_BORDER_GRADIENT_START, COLOR_BORDER_GRADIENT_END, alpha);
        Services.PLATFORM.fill(poseStackOrGraphics, btnX + 1, btnY + btnH - 2, btnRight, btnY + btnH - 1, shadow);

        Services.PLATFORM.fill(poseStackOrGraphics, btnX + 2, btnY + 2, btnX + 3, btnY + btnH - 2, band);
        Services.PLATFORM.fill(poseStackOrGraphics, btnX + 2, btnY + 2, btnRight, btnY + 3, band);
        Services.PLATFORM.fill(poseStackOrGraphics, btnX + 2, btnY + btnH - 3, btnRight, btnY + btnH - 2, band);

        Services.PLATFORM.fill(poseStackOrGraphics, btnX + 3, btnY + 3, btnX + 4, btnY + btnH - 3, bevelShadow);
        Services.PLATFORM.fill(poseStackOrGraphics, btnX + 3, btnY + 3, btnRight, btnY + 4, bevelShadow);
        Services.PLATFORM.fill(poseStackOrGraphics, btnX + 3, btnY + btnH - 4, btnRight, btnY + btnH - 3, bevelHighlight);

        int faceX = btnX + 4;
        int faceY = btnY + 4;
        int faceW = btnRight - faceX;
        int faceH = btnH - 8;
        int bgCol = active
                ? (hover ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG_ACTIVE)
                : (hover ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG);
        Services.PLATFORM.fill(poseStackOrGraphics, faceX, faceY, btnRight, faceY + faceH, applyAlpha(bgCol, alpha));

        if (active) {
            int accentGlow = applyAlpha(COLOR_ACCENT, (hover ? 0.90f : 0.70f) * alpha);
            Services.PLATFORM.fill(poseStackOrGraphics, faceX, faceY, faceX + 1, faceY + faceH, accentGlow);
            Services.PLATFORM.fill(poseStackOrGraphics, faceX, faceY, btnRight, faceY + 1, accentGlow);
            Services.PLATFORM.fill(poseStackOrGraphics, faceX, faceY + faceH - 1, btnRight, faceY + faceH, accentGlow);
        } else if (hover) {
            int hoverGlow = applyAlpha(COLOR_ROW_BORDER_HOVER, alpha * 0.75f);
            Services.PLATFORM.fill(poseStackOrGraphics, faceX, faceY, faceX + 1, faceY + faceH, hoverGlow);
            Services.PLATFORM.fill(poseStackOrGraphics, faceX, faceY, btnRight, faceY + 1, hoverGlow);
            Services.PLATFORM.fill(poseStackOrGraphics, faceX, faceY + faceH - 1, btnRight, faceY + faceH, hoverGlow);
        }

        int cx = faceX + faceW / 2;
        int cy = btnY + btnH / 2;
        int trkCol = applyAlpha(active ? COLOR_ACCENT : (hover ? COLOR_ROW_BORDER_HOVER : COLOR_CHASSIS_BAND), alpha);
        int knobCol = applyAlpha(active || hover ? COLOR_ACCENT : COLOR_TEXT_WHITE, alpha);
        int knobHl = applyAlpha(COLOR_BEVEL_HIGHLIGHT, alpha * (active ? 0.95f : 0.75f));
        int knobShadow = applyAlpha(COLOR_BEVEL_SHADOW, alpha * 0.65f);

        Services.PLATFORM.fill(poseStackOrGraphics, cx - 7, cy - 4, cx + 7, cy - 3, trkCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx - 5, cy - 6, cx - 2, cy - 1, knobCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx - 5, cy - 6, cx - 2, cy - 5, knobHl);
        Services.PLATFORM.fill(poseStackOrGraphics, cx - 3, cy - 5, cx - 2, cy - 1, knobShadow);

        Services.PLATFORM.fill(poseStackOrGraphics, cx - 7, cy, cx + 7, cy + 1, trkCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx + 2, cy - 2, cx + 5, cy + 3, knobCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx + 2, cy - 2, cx + 5, cy - 1, knobHl);
        Services.PLATFORM.fill(poseStackOrGraphics, cx + 4, cy - 1, cx + 5, cy + 3, knobShadow);

        Services.PLATFORM.fill(poseStackOrGraphics, cx - 7, cy + 4, cx + 7, cy + 5, trkCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx - 2, cy + 2, cx + 1, cy + 7, knobCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx - 2, cy + 2, cx + 1, cy + 3, knobHl);
        Services.PLATFORM.fill(poseStackOrGraphics, cx, cy + 3, cx + 1, cy + 7, knobShadow);
    }

    public static void drawPresetsSideTab(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                          int frameRight, int tabY, int mouseX, int mouseY, float alpha) {
        PresetSideTabGeometry hoverBounds = calculatePresetSideTabGeometry(frameRight, tabY, true);
        boolean hover = mouseX >= hoverBounds.x() && mouseX <= hoverBounds.x() + hoverBounds.width()
                && mouseY >= hoverBounds.y() && mouseY <= hoverBounds.y() + hoverBounds.height();
        PresetSideTabGeometry geometry = calculatePresetSideTabGeometry(frameRight, tabY, hover);
        int tabX = geometry.x();
        int tabH = geometry.height();
        int currentW = geometry.width();

        int black = applyAlpha(COLOR_FRAME_BLACK, alpha);
        int shadow = applyAlpha(COLOR_BORDER_SHADOW, alpha);
        int sideBand = applyAlpha(COLOR_CHASSIS_BAND, alpha);
        int sideBevelShadow = applyAlpha(COLOR_BEVEL_SHADOW, alpha);
        int sideBevelHighlight = applyAlpha(COLOR_BEVEL_HIGHLIGHT, alpha);
        int btnBg = applyAlpha(hover ? COLOR_BTN_BG_HOVER : COLOR_PANEL_BG, alpha);

        Services.PLATFORM.fill(poseStackOrGraphics, tabX, tabY, tabX + currentW, tabY + tabH, applyAlpha(COLOR_CHASSIS_BODY, alpha));

        Services.PLATFORM.fill(poseStackOrGraphics, tabX, tabY, tabX + currentW, tabY + 1, black);
        Services.PLATFORM.fill(poseStackOrGraphics, tabX, tabY + tabH - 1, tabX + currentW, tabY + tabH, black);
        Services.PLATFORM.fill(poseStackOrGraphics, tabX + currentW - 1, tabY, tabX + currentW, tabY + tabH, black);

        drawHorizontalGradientLine(poseStackOrGraphics, tabX, tabY + 1, currentW - 1, COLOR_BORDER_GRADIENT_START, COLOR_BORDER_GRADIENT_END, alpha);
        Services.PLATFORM.fill(poseStackOrGraphics, tabX, tabY + tabH - 2, tabX + currentW - 1, tabY + tabH - 1, shadow);
        Services.PLATFORM.fill(poseStackOrGraphics, tabX + currentW - 2, tabY + 1, tabX + currentW - 1, tabY + tabH - 1, shadow);

        for (int o = 2; o <= 3; o++) {
            Services.PLATFORM.fill(poseStackOrGraphics, tabX, tabY + o, tabX + currentW - o, tabY + o + 1, sideBand);
            Services.PLATFORM.fill(poseStackOrGraphics, tabX, tabY + tabH - o - 1, tabX + currentW - o, tabY + tabH - o, sideBand);
            Services.PLATFORM.fill(poseStackOrGraphics, tabX + currentW - o - 1, tabY + o, tabX + currentW - o, tabY + tabH - o, sideBand);
        }

        int o5 = 5;
        if (currentW > 14 && tabH > 14) {
            Services.PLATFORM.fill(poseStackOrGraphics, tabX, tabY + o5, tabX + currentW - o5, tabY + o5 + 1, sideBevelShadow);
            Services.PLATFORM.fill(poseStackOrGraphics, tabX, tabY + tabH - o5 - 1, tabX + currentW - o5, tabY + tabH - o5, sideBevelHighlight);
            Services.PLATFORM.fill(poseStackOrGraphics, tabX + currentW - o5 - 1, tabY + o5, tabX + currentW - o5, tabY + tabH - o5, sideBevelHighlight);
            Services.PLATFORM.fill(poseStackOrGraphics, tabX, tabY + 6, tabX + currentW - 6, tabY + tabH - 6, btnBg);
        } else {
            Services.PLATFORM.fill(poseStackOrGraphics, tabX, tabY + 4, tabX + currentW - 4, tabY + tabH - 4, btnBg);
        }

        int cx = geometry.centerX();
        int cy = geometry.centerY() - 1;
        int trkCol = applyAlpha(hover ? (currentTheme.isLight() ? 0xFF64748B : 0xFF94A3B8) : (currentTheme.isLight() ? 0xFF94A3B8 : COLOR_CHASSIS_BAND), alpha);
        int knobCol = applyAlpha(hover ? COLOR_ACCENT : (currentTheme.isLight() ? 0xFF334155 : COLOR_TEXT_WHITE), alpha);
        int knobHighlight = applyAlpha(hover ? 0xFFFFFFFF : (currentTheme.isLight() ? 0xFFFFFFFF : 0xFFCCCCCC), alpha);

        Services.PLATFORM.fill(poseStackOrGraphics, cx - 6, cy - 4, cx + 6, cy - 3, trkCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx - 4, cy - 6, cx - 2, cy - 1, knobCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx - 3, cy - 5, cx - 2, cy - 2, knobHighlight);

        Services.PLATFORM.fill(poseStackOrGraphics, cx - 6, cy, cx + 6, cy + 1, trkCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx + 2, cy - 2, cx + 4, cy + 3, knobCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx + 3, cy - 1, cx + 4, cy + 2, knobHighlight);

        Services.PLATFORM.fill(poseStackOrGraphics, cx - 6, cy + 4, cx + 6, cy + 5, trkCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx - 1, cy + 2, cx + 1, cy + 7, knobCol);
        Services.PLATFORM.fill(poseStackOrGraphics, cx, cy + 3, cx + 1, cy + 6, knobHighlight);

        Services.PLATFORM.fill(poseStackOrGraphics, tabX + currentW - 1, tabY, tabX + currentW, tabY + tabH, black);

        if (hover) {
            s.deferredTooltip = Collections.singletonList(ComponentHelper.literal("Presets (Click to Open)"));
            s.deferredTooltipX = s.rawMouseX + 12;
            s.deferredTooltipY = s.rawMouseY;
        }
    }

    public static void renderPillarDetail(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                          int x, int y, int w, int h, int mouseX, int mouseY, float alpha) {
        String activeId = s.selectedPillarDetailId != null ? s.selectedPillarDetailId : s.closingPillarDetailId;
        PillarIdManager.PillarData data = PillarIdManager.getClient().getPillarData(activeId);
        if (data == null) {
            drawBeveledComponent(poseStackOrGraphics, x, y, w, h, COLOR_INNER_DARK, alpha);
            drawCenteredText(poseStackOrGraphics, font, "No pillar selected", x + w / 2, y + h / 2 - 4, applyAlpha(COLOR_TEXT_MUTED, alpha));
            return;
        }

        drawBeveledComponent(poseStackOrGraphics, x, y, w, h, COLOR_INNER_DARK, alpha);

        PillarParticleConfig globalCfg = PillarParticleConfig.get();
        s.sidePanelScrollOffset = 0;
        s.sidePanelMaxScroll = 0;

        long now = System.currentTimeMillis();
        float switchProgress = 1.0f;
        if (s.isPillarSwitching) {
            long switchElapsed = now - s.pillarSwitchStartTime;
            int switchDur = Math.max(1, (int) (220 * getAnimSpeedMultiplier()));
            if (switchElapsed < switchDur) {
                switchProgress = easeOutCubic((float) switchElapsed / switchDur);
            } else {
                s.isPillarSwitching = false;
                s.prevPillarDetailId = null;
            }
        }

        int slideOffsetX = (int) Math.round((1.0f - switchProgress) * 12);
        float contentAlpha = alpha * Math.min(1.0f, 0.15f + 0.85f * switchProgress);

        if (s.isPillarSwitching) {
            float pulseAlpha = (1.0f - switchProgress) * 0.45f * alpha;
            Services.PLATFORM.fill(poseStackOrGraphics, x + 2, y + 1, x + w - 2, y + 2, applyAlpha(COLOR_ACCENT, pulseAlpha));
        }

        if (enableGuiScissor(poseStackOrGraphics, x + 2, y + 2, Math.max(1, w - 4), Math.max(1, h - 4))) {
            try {
                renderPillarDetailRows(s, poseStackOrGraphics, font, x, y, w, data, globalCfg, slideOffsetX,
                        mouseX, mouseY, contentAlpha);
            } finally {
                disableGuiScissor(poseStackOrGraphics);
            }
        }
    }

    private static void renderPillarDetailRows(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                               int x, int y, int w, PillarIdManager.PillarData data,
                                               PillarParticleConfig globalCfg, int slideOffsetX,
                                               int mouseX, int mouseY, float contentAlpha) {
        int curY = y + 4;
        int rowH = 22;
        int rowGap = 3;
        int rowX = x + 4 + slideOffsetX;
        int rowW = w - 8;

        String dimStr = formatDimensionName(data.dimension);
        String locStr = String.format("%s · %d, %d, %d", dimStr, data.x, data.y, data.z);
        drawBeveledButton(poseStackOrGraphics, rowX, curY, rowW, 15, COLOR_BTN_BG, false, false, contentAlpha);
        drawCenteredText(poseStackOrGraphics, font, font.plainSubstrByWidth(locStr, rowW - 4), rowX + rowW / 2, curY + 4, applyAlpha(COLOR_TEXT_SILVER, contentAlpha));
        curY += 15 + rowGap;

        boolean usePat = data.use_pattern != null ? data.use_pattern : globalCfg.use_pattern;
        renderSideRowToggle(s, poseStackOrGraphics, font, rowX, curY, rowW, rowH, "Custom Pattern", usePat, mouseX, mouseY, contentAlpha);
        curY += rowH + rowGap;

        String curPat = data.pattern != null && !data.pattern.isEmpty() ? data.pattern : "default";
        String patDisplay = curPat.substring(0, 1).toUpperCase() + curPat.substring(1);
        renderSideRowCycle(poseStackOrGraphics, font, rowX, curY, rowW, rowH, "Pattern", patDisplay, mouseX, mouseY, contentAlpha);
        curY += rowH + rowGap;

        double speed = data.pattern_speed != null ? data.pattern_speed : globalCfg.pattern_speed;
        renderSideRowCounter(poseStackOrGraphics, font, rowX, curY, rowW, rowH, "Speed", ParticleRange.PATTERN_SPEED.formatValue(speed), mouseX, mouseY, contentAlpha);
        s.offerRangeTooltip(ParticleRange.PATTERN_SPEED, speed, rowX + rowW - 78, curY + (rowH - 15) / 2, 74, 15, mouseX, mouseY);
        curY += rowH + rowGap;

        double spread = data.pattern_spread != null ? data.pattern_spread : globalCfg.pattern_spread;
        renderSideRowCounter(poseStackOrGraphics, font, rowX, curY, rowW, rowH, "Spread", ParticleRange.PATTERN_SPREAD.formatValue(spread), mouseX, mouseY, contentAlpha);
        s.offerRangeTooltip(ParticleRange.PATTERN_SPREAD, spread, rowX + rowW - 78, curY + (rowH - 15) / 2, 74, 15, mouseX, mouseY);
        curY += rowH + rowGap;

        double intensity = data.pattern_intensity != null ? data.pattern_intensity : globalCfg.pattern_intensity;
        renderSideRowCounter(poseStackOrGraphics, font, rowX, curY, rowW, rowH, "Intensity", ParticleRange.PATTERN_INTENSITY.formatValue(intensity), mouseX, mouseY, contentAlpha);
        s.offerRangeTooltip(ParticleRange.PATTERN_INTENSITY, intensity, rowX + rowW - 78, curY + (rowH - 15) / 2, 74, 15, mouseX, mouseY);
        curY += rowH + rowGap;

        List<String> colors = new ArrayList<>((data.dyeColors != null && !data.dyeColors.isEmpty()) ? data.dyeColors : globalCfg.particle_color);
        while (colors.size() < 5) {
            colors.add(PillarParticleConfig.DEFAULT_COLORS[Math.min(colors.size(), PillarParticleConfig.DEFAULT_COLORS.length - 1)]);
        }
        int maxColors = shownColorCount(data, globalCfg);
        renderSideRowPalette(poseStackOrGraphics, font, rowX, curY, rowW, 34, colors, maxColors, mouseX, mouseY, contentAlpha);
        curY += 34 + rowGap;

        int btnH = 16;
        boolean hoverSave = mouseX >= rowX && mouseX <= rowX + rowW && mouseY >= curY && mouseY <= curY + btnH;
        drawBeveledGreenButton(poseStackOrGraphics, rowX, curY, rowW, btnH, hoverSave, contentAlpha);
        drawCenteredText(poseStackOrGraphics, font, "✓ Save Pillar", rowX + rowW / 2, curY + 4, applyAlpha(hoverSave ? (currentTheme.isLight() ? 0xFF14532D : 0xFFFFFFFF) : COLOR_TOGGLE_ON_TEXT, contentAlpha));
        curY += btnH + rowGap;

        boolean hoverLoc = mouseX >= rowX && mouseX <= rowX + rowW && mouseY >= curY && mouseY <= curY + btnH;
        drawBeveledButton(poseStackOrGraphics, rowX, curY, rowW, btnH, hoverLoc ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverLoc, false, contentAlpha);
        drawCenteredText(poseStackOrGraphics, font, "⌖ Locate in World", rowX + rowW / 2, curY + 4, applyAlpha(hoverLoc ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, contentAlpha));
    }

    public static void renderColorPicker(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                         int x, int y, int w, int h, int mouseX, int mouseY, float alpha) {
        drawBeveledComponent(poseStackOrGraphics, x, y, w, h, COLOR_INNER_DARK, alpha);

        int pad = 6;
        int curY = y + pad;

        int hueW = 14;
        int gradW = w - pad * 3 - hueW;
        int gradH = 82;
        int gradX = x + pad;
        int gradY = curY;
        int hueX = gradX + gradW + pad;
        int hueY = gradY;
        int hueH = gradH;

        for (int gx = 0; gx < gradW; gx += 3) {
            float sat = gx / (float) gradW;
            int topRgb = hsbToRgb(s.pickerHue, sat, 1.0f);
            int gw = Math.min(3, gradW - gx);
            for (int gy = 0; gy < gradH; gy += 3) {
                float bri = 1.0f - (gy / (float) gradH);
                int pixelCol = scaleBrightness(topRgb, bri);
                int gh = Math.min(3, gradH - gy);
                Services.PLATFORM.fill(poseStackOrGraphics, gradX + gx, gradY + gy, gradX + gx + gw, gradY + gy + gh, applyAlpha(pixelCol, alpha));
            }
        }
        drawBorder(poseStackOrGraphics, gradX - 1, gradY - 1, gradW + 2, gradH + 2, applyAlpha(COLOR_FRAME_BLACK, alpha));

        int crossX = gradX + (int) (s.pickerSat * gradW);
        int crossY = gradY + (int) ((1.0f - s.pickerBri) * gradH);
        drawBorder(poseStackOrGraphics, crossX - 3, crossY - 3, 6, 6, applyAlpha(COLOR_FRAME_BLACK, alpha));
        drawBorder(poseStackOrGraphics, crossX - 2, crossY - 2, 4, 4, applyAlpha(COLOR_TEXT_WHITE, alpha));

        for (int hy = 0; hy < hueH; hy += 3) {
            float hVal = (hy / (float) hueH) * 360.0f;
            int col = hsbToRgb(hVal, 1.0f, 1.0f);
            int hh = Math.min(3, hueH - hy);
            Services.PLATFORM.fill(poseStackOrGraphics, hueX, hueY + hy, hueX + hueW, hueY + hy + hh, applyAlpha(col, alpha));
        }
        drawBorder(poseStackOrGraphics, hueX - 1, hueY - 1, hueW + 2, hueH + 2, applyAlpha(COLOR_FRAME_BLACK, alpha));

        int thumbY = hueY + (int) ((s.pickerHue / 360.0f) * hueH);
        Services.PLATFORM.fill(poseStackOrGraphics, hueX - 2, thumbY - 1, hueX + hueW + 2, thumbY + 2, applyAlpha(COLOR_TEXT_WHITE, alpha));
        drawBorder(poseStackOrGraphics, hueX - 2, thumbY - 1, hueW + 4, 3, applyAlpha(COLOR_FRAME_BLACK, alpha));

        curY += gradH + 8;

        int currentColorInt = hsbToRgb(s.pickerHue, s.pickerSat, s.pickerBri);
        int r = (currentColorInt >> 16) & 0xFF;
        int g = (currentColorInt >> 8) & 0xFF;
        int b = currentColorInt & 0xFF;
        String hexString = String.format("#%02X%02X%02X", r, g, b);
        if (!s.hexColorFocused) {
            s.hexColorInput = hexString;
        }

        int prevSize = 20;
        Services.PLATFORM.fill(poseStackOrGraphics, gradX, curY, gradX + prevSize, curY + prevSize, applyAlpha(currentColorInt, alpha));
        drawBorder(poseStackOrGraphics, gradX, curY, prevSize, prevSize, applyAlpha(COLOR_FRAME_BLACK, alpha));
        int hexX = gradX + prevSize + 6;
        int hexW = gradW + hueW + pad - prevSize - 6;
        boolean validHex = parseHexColor(s.hexColorInput) >= 0;
        drawBeveledButton(poseStackOrGraphics, hexX, curY, hexW, prevSize, COLOR_SLOT_BG, false, s.hexColorFocused, alpha);
        drawBorder(poseStackOrGraphics, hexX, curY, hexW, prevSize,
                applyAlpha(validHex || !s.hexColorFocused ? COLOR_SLOT_BORDER : COLOR_TOGGLE_OFF_BORDER, alpha));
        String displayedHex = s.hexColorInput + (s.hexColorFocused && !s.hexColorSelected ? "_" : "");
        drawText(poseStackOrGraphics, font, trimTextToWidth(font, displayedHex, hexW - 10, true), hexX + 5, curY + 6,
                applyAlpha(s.hexColorSelected ? COLOR_ACCENT : COLOR_TEXT_WHITE, alpha));

        curY += prevSize + 8;

        drawText(poseStackOrGraphics, font, "Presets:", gradX, curY, applyAlpha(COLOR_TEXT_MUTED, alpha));
        curY += 11;
        int pSize = 13;
        int pGap = 3;
        int pCols = Math.max(1, (w - pad * 2) / (pSize + pGap));
        for (int p = 0; p < PALETTE_PRESETS.length; p++) {
            int px = gradX + (p % pCols) * (pSize + pGap);
            int py = curY + (p / pCols) * (pSize + pGap);
            Services.PLATFORM.fill(poseStackOrGraphics, px, py, px + pSize, py + pSize, applyAlpha(PALETTE_PRESETS[p], alpha));
            drawBorder(poseStackOrGraphics, px, py, pSize, pSize, applyAlpha(0xFF000000, alpha));
        }
        int pRows = (int) Math.ceil((double) PALETTE_PRESETS.length / pCols);
        curY += pRows * (pSize + pGap) + 10;

        int btnW = w - pad * 2;
        int btnH = 16;
        boolean hoverApply = mouseX >= gradX && mouseX <= gradX + btnW && mouseY >= curY && mouseY <= curY + btnH;
        drawBeveledGreenButton(poseStackOrGraphics, gradX, curY, btnW, btnH, hoverApply, alpha);
        drawCenteredText(poseStackOrGraphics, font, "✓ Apply Color", gradX + btnW / 2, curY + 4, applyAlpha(hoverApply ? (currentTheme.isLight() ? 0xFF14532D : 0xFFFFFFFF) : COLOR_TOGGLE_ON_TEXT, alpha));
        curY += btnH + 4;

        if (s.returnSidePanelType == SidePanelType.PILLAR_DETAIL) {
            boolean hoverBack = mouseX >= gradX && mouseX <= gradX + btnW && mouseY >= curY && mouseY <= curY + btnH;
            drawBeveledButton(poseStackOrGraphics, gradX, curY, btnW, btnH, hoverBack ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverBack, false, alpha);
            drawCenteredText(poseStackOrGraphics, font, "◀ Back to Pillar", gradX + btnW / 2, curY + 4, applyAlpha(hoverBack ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
        }
    }

    private static void renderSideRowToggle(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                            int x, int y, int w, int h, String label, boolean val,
                                            int mouseX, int mouseY, float alpha) {
        drawBeveledButton(poseStackOrGraphics, x, y, w, h, COLOR_ROW_BG, false, false, alpha);
        drawText(poseStackOrGraphics, font, label, x + 4, y + 7, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int btnW = 36;
        int btnH = 15;
        int btnX = x + w - btnW - 4;
        int btnY = y + (h - btnH) / 2;
        boolean hover = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;

        ConfigScreenRowWidgets.renderToggle(s, poseStackOrGraphics, "side:" + label, btnX + btnW - 26, btnY, val, hover, alpha);
    }

    private static void renderSideRowCycle(Object poseStackOrGraphics, Font font, int x, int y, int w, int h,
                                           String label, String value, int mouseX, int mouseY, float alpha) {
        drawBeveledButton(poseStackOrGraphics, x, y, w, h, COLOR_ROW_BG, false, false, alpha);
        drawText(poseStackOrGraphics, font, label, x + 4, y + 7, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int btnW = 66;
        int btnH = 15;
        int btnX = x + w - btnW - 4;
        int btnY = y + (h - btnH) / 2;
        boolean hover = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
        drawBeveledButton(poseStackOrGraphics, btnX, btnY, btnW, btnH, hover ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hover, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, font.plainSubstrByWidth(value, btnW - 4), btnX + btnW / 2, btnY + 4, applyAlpha(hover ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));
    }

    private static void renderSideRowCounter(Object poseStackOrGraphics, Font font, int x, int y, int w, int h,
                                             String label, String value, int mouseX, int mouseY, float alpha) {
        drawBeveledButton(poseStackOrGraphics, x, y, w, h, COLOR_ROW_BG, false, false, alpha);
        drawText(poseStackOrGraphics, font, label, x + 4, y + 7, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int counterW = 74;
        int counterH = 15;
        int counterX = x + w - counterW - 4;
        int counterY = y + (h - counterH) / 2;
        int stepW = 15;

        boolean hoverMinus = mouseX >= counterX && mouseX <= counterX + stepW && mouseY >= counterY && mouseY <= counterY + counterH;
        drawBeveledButton(poseStackOrGraphics, counterX, counterY, stepW, counterH, hoverMinus ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverMinus, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "−", counterX + stepW / 2, counterY + 4, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int valX = counterX + stepW;
        int valW = counterW - stepW * 2;
        Services.PLATFORM.fill(poseStackOrGraphics, valX, counterY, valX + valW, counterY + counterH, applyAlpha(COLOR_SLOT_BG, alpha));
        drawBorder(poseStackOrGraphics, valX, counterY, valW, counterH, applyAlpha(COLOR_SLOT_BORDER, alpha));
        drawCenteredText(poseStackOrGraphics, font, value, valX + valW / 2, counterY + 4, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int plusX = counterX + counterW - stepW;
        boolean hoverPlus = mouseX >= plusX && mouseX <= plusX + stepW && mouseY >= counterY && mouseY <= counterY + counterH;
        drawBeveledButton(poseStackOrGraphics, plusX, counterY, stepW, counterH, hoverPlus ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverPlus, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "+", plusX + stepW / 2, counterY + 4, applyAlpha(COLOR_TEXT_WHITE, alpha));
    }

    private static void renderSideRowPalette(Object poseStackOrGraphics, Font font, int x, int y, int w, int h,
                                             List<String> colors, int maxColors, int mouseX, int mouseY, float alpha) {
        drawBeveledButton(poseStackOrGraphics, x, y, w, h, COLOR_ROW_BG, false, false, alpha);
        drawText(poseStackOrGraphics, font, "Colors (" + maxColors + "/5)", x + 4, y + 4, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int counterW = 60;
        int counterH = 14;
        int counterX = x + w - counterW - 4;
        int counterY = y + 2;
        int stepW = 13;

        boolean hoverMinus = mouseX >= counterX && mouseX <= counterX + stepW && mouseY >= counterY && mouseY <= counterY + counterH;
        drawBeveledButton(poseStackOrGraphics, counterX, counterY, stepW, counterH, hoverMinus ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverMinus, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "−", counterX + stepW / 2, counterY + 3, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int valX = counterX + stepW;
        int valW = counterW - stepW * 2;
        Services.PLATFORM.fill(poseStackOrGraphics, valX, counterY, valX + valW, counterY + counterH, applyAlpha(COLOR_SLOT_BG, alpha));
        drawBorder(poseStackOrGraphics, valX, counterY, valW, counterH, applyAlpha(COLOR_SLOT_BORDER, alpha));
        drawCenteredText(poseStackOrGraphics, font, String.valueOf(maxColors), valX + valW / 2, counterY + 3, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int plusX = counterX + counterW - stepW;
        boolean hoverPlus = mouseX >= plusX && mouseX <= plusX + stepW && mouseY >= counterY && mouseY <= counterY + counterH;
        drawBeveledButton(poseStackOrGraphics, plusX, counterY, stepW, counterH, hoverPlus ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverPlus, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "+", plusX + stepW / 2, counterY + 3, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int swSize = 13;
        int swGap = 4;
        int swY = y + 17;
        for (int i = 0; i < 5; i++) {
            int swX = x + 6 + i * (swSize + swGap);
            int colInt = 0xFFFFFFFF;
            if (colors != null && i < colors.size()) {
                try {
                    String hex = colors.get(i).replace("#", "");
                    colInt = 0xFF000000 | Integer.parseInt(hex, 16);
                } catch (Exception ignored) {}
            }

            boolean active = i < maxColors;
            Services.PLATFORM.fill(poseStackOrGraphics, swX, swY, swX + swSize, swY + swSize, applyAlpha(colInt, active ? alpha : alpha * 0.30f));
            int borderCol = active ? COLOR_TEXT_WHITE : COLOR_SLOT_BORDER;
            drawBorder(poseStackOrGraphics, swX, swY, swSize, swSize, applyAlpha(borderCol, alpha));
        }
    }

    /** The pillar's color count, else its dye count, else the global limit (five when unset), within 1..5. */
    static int shownColorCount(PillarIdManager.PillarData data, PillarParticleConfig globalCfg) {
        int count;
        if (data.max_particle_color != null) {
            count = data.max_particle_color;
        } else if (data.dyeColors != null && !data.dyeColors.isEmpty()) {
            count = data.dyeColors.size();
        } else {
            count = globalCfg.max_particle_color != 0 ? globalCfg.max_particle_color : 5;
        }
        return Math.max(1, Math.min(5, count));
    }

    static void seedDyeColors(PillarIdManager.PillarData data) {
        seedDyeColors(data, shownColorCount(data, PillarParticleConfig.get()));
    }

    /** Seeds/pads a pillar's dye list only up to the needed swatch count so untouched slots stay free. */
    static void seedDyeColors(PillarIdManager.PillarData data, int requiredCount) {
        PillarParticleConfig globalCfg = PillarParticleConfig.get();
        int targetCount = Math.max(1, Math.min(5, requiredCount));
        if (data.dyeColors == null || data.dyeColors.isEmpty()) {
            int initialCount = Math.max(targetCount, shownColorCount(data, globalCfg));
            List<String> shown = new ArrayList<>(globalCfg.particle_color);
            while (shown.size() < initialCount) {
                shown.add(PillarParticleConfig.DEFAULT_COLORS[Math.min(shown.size(), PillarParticleConfig.DEFAULT_COLORS.length - 1)]);
            }
            data.dyeColors = new ArrayList<>(shown.subList(0, Math.min(5, initialCount)));
            if (data.max_particle_color == null) {
                data.max_particle_color = Math.max(1, Math.min(5, initialCount));
            }
            return;
        }
        if (data.max_particle_color == null) {
            data.max_particle_color = Math.max(shownColorCount(data, globalCfg), targetCount);
        }
        List<String> list = new ArrayList<>(data.dyeColors);
        while (list.size() < targetCount) {
            int idx = list.size();
            list.add(PillarParticleConfig.DEFAULT_COLORS[Math.min(idx, PillarParticleConfig.DEFAULT_COLORS.length - 1)]);
        }
        data.dyeColors = list;
    }

    public static boolean handleClick(BuildScapeConfigScreen s, double mouseX, double mouseY, int button,
                                      int x, int y, int w, int h) {
        SidePanelContentGeometry geometry = calculateSidePanelContentGeometry(x, y, w, h);
        int sHeadX = geometry.headerX();
        int sHeadY = geometry.headerY();
        int sHeadW = geometry.headerWidth();

        int closeSize = 14;
        int closeX = sHeadX + sHeadW - closeSize - 4;
        int closeY = sHeadY + 4;
        if (mouseX >= closeX && mouseX <= closeX + closeSize && mouseY >= closeY && mouseY <= closeY + closeSize) {
            if (s.sidePanelType == SidePanelType.PRESETS) {
                try {
                    BuildscapeClientConfig.get().setSidePanelExpanded(false);
                } catch (Exception ignored) {}
            }
            s.closeSidePanel();
            return true;
        }

        int sContentX = geometry.contentX();
        int sContentY = geometry.contentY();
        int sContentW = geometry.contentWidth();
        int sContentH = geometry.contentHeight();

        if (s.sidePanelType == SidePanelType.PILLAR_DETAIL) {
            return handlePillarClick(s, mouseX, mouseY, button, sContentX, sContentY, sContentW, sContentH);
        } else if (s.sidePanelType == SidePanelType.COLOR_PICKER) {
            return handleColorPickerClick(s, mouseX, mouseY, button, sContentX, sContentY, sContentW, sContentH);
        } else if (s.sidePanelType == SidePanelType.PRESETS) {
            return handlePresetsClick(s, mouseX, mouseY, button, sContentX, sContentY, sContentW, sContentH);
        }

        return false;
    }

    public static boolean handlePresetsClick(BuildScapeConfigScreen s, double mouseX, double mouseY, int button,
                                             int x, int y, int w, int h) {
        PresetsConfig presetsCfg = PresetsConfig.get();
        List<PresetsConfig.Preset> presets = presetsCfg.getPresets();
        List<String> keys = presetsCfg.getPresetKeys();
        if (s.selectedPresetIndex >= presets.size()) {
            s.selectedPresetIndex = Math.max(0, presets.size() - 1);
        }
        String currentKey = (keys.isEmpty() || s.selectedPresetIndex >= keys.size()) ? "default" : keys.get(s.selectedPresetIndex);
        boolean isDefault = "default".equalsIgnoreCase(currentKey);
        float deleteReveal = updatePresetDeleteReveal(s, !isDefault);
        int groupH = 218;
        PresetPanelGeometry geometry = calculatePresetPanelGeometry(x, y, w, h, groupH, 284);
        int rowX = geometry.x();
        int rowW = geometry.width();
        int curY = geometry.y();
        int cardPad = 6;
        int btnH = 18;
        int selectorX = rowX + cardPad;
        int selectorW = rowW - cardPad * 2;
        int arrowW = 20;
        int selectorY = curY + 18;
        // Only the name field below takes focus again.
        ConfigScreenLifecycleHelper.clearTextFocus(s);

        if (mouseY >= selectorY && mouseY <= selectorY + btnH && !presets.isEmpty()) {
            if (mouseX >= selectorX && mouseX <= selectorX + arrowW) {
                s.selectedPresetIndex = cyclePresetIndex(s.selectedPresetIndex, -1, presets.size());
                s.presetNameInput = "";
                return true;
            }
            int nextX = selectorX + selectorW - arrowW;
            if (mouseX >= nextX && mouseX <= nextX + arrowW) {
                s.selectedPresetIndex = cyclePresetIndex(s.selectedPresetIndex, 1, presets.size());
                s.presetNameInput = "";
                return true;
            }
        }

        int applyY = selectorY + btnH + 5;
        if (mouseX >= selectorX && mouseX <= selectorX + selectorW && mouseY >= applyY && mouseY <= applyY + btnH) {
            if (!s.requireConfigModificationAccess()) return true;
            if (!keys.isEmpty() && s.selectedPresetIndex < keys.size()) {
                if (!requirePresetApplyAccess(s, presetsCfg, keys.get(s.selectedPresetIndex))) return true;
                presetsCfg.applyPreset(keys.get(s.selectedPresetIndex));
                BuildscapeClientConfig.get().setLastPreset(keys.get(s.selectedPresetIndex));
                s.persistServerConfig(PillarParticleConfig.get());
                s.rebuildActiveItemsCache();
                s.itemsListDirty = true;
                s.tagsListDirty = true;
            }
            return true;
        }

        int sectionGap = Math.round(8.0F - 4.0F * deleteReveal);
        int resetGap = Math.round(18.0F - 12.0F * deleteReveal);
        curY += 64 + sectionGap;
        int manageY = curY + 19;
        if (mouseX >= selectorX && mouseX <= selectorX + selectorW && mouseY >= manageY && mouseY <= manageY + btnH) {
            if (!s.requireConfigModificationAccess()) return true;
            if (!presets.isEmpty() && s.selectedPresetIndex < keys.size()) {
                String key = keys.get(s.selectedPresetIndex);
                PillarParticleConfig cfg = PillarParticleConfig.get();
                String currentName = presets.get(s.selectedPresetIndex).name;
                if (!presetsCfg.savePreset(key, currentName, new HashSet<>(cfg.items))) {
                    showPresetEditFailure(s, presetsCfg);
                    return true;
                }
                s.rebuildActiveItemsCache();
                s.itemsListDirty = true;
                s.tagsListDirty = true;
            }
            return true;
        }

        if (!isDefault && deleteReveal > 0.75F) {
            int deleteY = manageY + btnH + 4;
            if (mouseX >= selectorX && mouseX <= selectorX + selectorW && mouseY >= deleteY && mouseY <= deleteY + btnH) {
                if (!s.requireConfigModificationAccess()) return true;
                if (!s.confirmDestructiveAction("preset:delete:" + currentKey)) return true;
                // Deleting a preset that is not in use must leave the active item list alone.
                PresetsConfig.Preset doomed = presetsCfg.getPreset(currentKey);
                boolean wasApplied = doomed != null
                        && (currentKey.equals(presetsCfg.getLastAppliedPreset())
                        || currentKey.equals(BuildscapeClientConfig.get().getLastPreset()))
                        && doomed.items != null && doomed.items.equals(PillarParticleConfig.get().items);
                if (wasApplied && !requirePresetApplyAccess(s, presetsCfg, "default")) return true;
                if (!presetsCfg.deletePreset(currentKey)) {
                    showPresetEditFailure(s, presetsCfg);
                    return true;
                }
                s.selectedPresetIndex = 0;
                if (wasApplied) {
                    presetsCfg.applyPreset("default");
                    BuildscapeClientConfig.get().setLastPreset("default");
                    s.persistServerConfig(PillarParticleConfig.get());
                }
                s.rebuildActiveItemsCache();
                s.itemsListDirty = true;
                s.tagsListDirty = true;
                return true;
            }
        }

        int manageCardH = Math.round(41.0F + 20.0F * deleteReveal);
        curY += manageCardH + sectionGap;
        int nameY = curY + 19;
        if (mouseX >= selectorX && mouseX <= selectorX + selectorW && mouseY >= nameY && mouseY <= nameY + btnH) {
            s.presetNameFocused = true;
            if (button == 1) {
                s.presetNameInput = "";
                s.presetNameSelected = false;
            } else {
                s.presetNameSelected = true;
            }
            return true;
        }

        int createY = nameY + btnH + 4;
        if (mouseX >= selectorX && mouseX <= selectorX + selectorW && mouseY >= createY && mouseY <= createY + btnH) {
            if (!s.requireConfigModificationAccess()) return true;
            createPresetFromInput(s);
            return true;
        }

        curY += 61 + resetGap;
        if (mouseX >= rowX && mouseX <= rowX + rowW && mouseY >= curY && mouseY <= curY + btnH) {
            if (!s.requireConfigModificationAccess()) return true;
            if (!requirePresetApplyAccess(s, presetsCfg, "default")) return true;
            if (!s.confirmDestructiveAction("preset:reset")) return true;
            presetsCfg.applyPreset("default");
            BuildscapeClientConfig.get().setLastPreset("default");
            s.persistServerConfig(PillarParticleConfig.get());
            s.selectedPresetIndex = 0;
            s.rebuildActiveItemsCache();
            s.itemsListDirty = true;
            s.tagsListDirty = true;
            return true;
        }

        return false;
    }

    public static void createPresetFromInput(BuildScapeConfigScreen s) {
        PresetsConfig presetsCfg = PresetsConfig.get();
        PillarParticleConfig cfg = PillarParticleConfig.get();
        String newKey = presetsCfg.generatePresetKey();
        if (!presetsCfg.savePreset(newKey, normalizePresetName(s.presetNameInput), new HashSet<>(cfg.items))) {
            showPresetEditFailure(s, presetsCfg);
            return;
        }
        s.selectedPresetIndex = Math.max(0, presetsCfg.getPresetKeys().indexOf(newKey));
        s.presetNameInput = "";
        s.presetNameFocused = false;
        s.presetNameSelected = false;
        s.rebuildActiveItemsCache();
        s.itemsListDirty = true;
        s.tagsListDirty = true;
    }

    private static void showPresetEditFailure(BuildScapeConfigScreen s, PresetsConfig presets) {
        String message = switch (presets.getLastEditFailure()) {
            case "limit" -> "No custom preset slots are available.";
            case "unreadable" -> "Preset settings are read-only.";
            default -> "Could not save the preset.";
        };
        s.readOnlyDeniedAt = System.currentTimeMillis();
        s.readOnlyDeniedX = s.rawMouseX;
        s.readOnlyDeniedY = s.rawMouseY;
        s.showFeedback(message, 4000L);
    }

    private static boolean requirePresetApplyAccess(BuildScapeConfigScreen s, PresetsConfig presets, String key) {
        if (presets.canApplyPreset(key)) return true;
        s.readOnlyDeniedAt = System.currentTimeMillis();
        s.readOnlyDeniedX = s.rawMouseX;
        s.readOnlyDeniedY = s.rawMouseY;
        s.showFeedback("This preset cannot be applied while its settings are unavailable or read-only.", 4000L);
        return false;
    }

    public static boolean handlePillarClick(BuildScapeConfigScreen s, double mouseX, double mouseY, int button,
                                            int x, int y, int w, int h) {
        PillarIdManager.PillarData data = PillarIdManager.getClient().getPillarData(s.selectedPillarDetailId);
        if (data == null) return false;

        PillarParticleConfig globalCfg = PillarParticleConfig.get();
        int curY = y + 4 - s.sidePanelScrollOffset;
        int rowH = 22;
        int rowGap = 3;
        int rowX = x + 4;
        int rowW = w - 8;

        curY += 15 + rowGap;

        if (checkSideRowToggleClick(mouseX, mouseY, rowX, curY, rowW, rowH)) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
            boolean cur = data.use_pattern != null ? data.use_pattern : globalCfg.use_pattern;
            data.use_pattern = !cur;
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        curY += rowH + rowGap;

        if (checkSideRowCycleClick(mouseX, mouseY, rowX, curY, rowW, rowH)) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
            String curPat = data.pattern != null && !data.pattern.isEmpty() ? data.pattern : "default";
            int idx = 0;
            for (int i = 0; i < PARTICLE_PATTERNS.length; i++) {
                if (PARTICLE_PATTERNS[i].equalsIgnoreCase(curPat)) {
                    idx = i;
                    break;
                }
            }
            data.pattern = PARTICLE_PATTERNS[(idx + 1) % PARTICLE_PATTERNS.length];
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        curY += rowH + rowGap;

        int speedStep = checkSideRowCounterClick(mouseX, mouseY, rowX, curY, rowW, rowH);
        if (speedStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
            double cur = data.pattern_speed != null ? data.pattern_speed : globalCfg.pattern_speed;
            Double next = s.stepRangeValue(ParticleRange.PATTERN_SPEED, data.id, cur, speedStep);
            if (next == null) return true;
            data.pattern_speed = next;
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        curY += rowH + rowGap;

        int spreadStep = checkSideRowCounterClick(mouseX, mouseY, rowX, curY, rowW, rowH);
        if (spreadStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
            double cur = data.pattern_spread != null ? data.pattern_spread : globalCfg.pattern_spread;
            Double next = s.stepRangeValue(ParticleRange.PATTERN_SPREAD, data.id, cur, spreadStep);
            if (next == null) return true;
            data.pattern_spread = next;
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        curY += rowH + rowGap;

        int intStep = checkSideRowCounterClick(mouseX, mouseY, rowX, curY, rowW, rowH);
        if (intStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
            double cur = data.pattern_intensity != null ? data.pattern_intensity : globalCfg.pattern_intensity;
            Double next = s.stepRangeValue(ParticleRange.PATTERN_INTENSITY, data.id, cur, intStep);
            if (next == null) return true;
            data.pattern_intensity = next;
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        curY += rowH + rowGap;

        List<String> colors = new ArrayList<>((data.dyeColors != null && !data.dyeColors.isEmpty()) ? data.dyeColors : globalCfg.particle_color);
        while (colors.size() < 5) {
            colors.add(PillarParticleConfig.DEFAULT_COLORS[Math.min(colors.size(), PillarParticleConfig.DEFAULT_COLORS.length - 1)]);
        }
        int maxColors = shownColorCount(data, globalCfg);

        int counterW = 60;
        int counterH = 14;
        int counterX = rowX + rowW - counterW - 4;
        int counterY = curY + 2;
        int stepW = 13;
        if (mouseY >= counterY && mouseY <= counterY + counterH) {
            if (mouseX >= counterX && mouseX <= counterX + stepW) {
                if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
                data.max_particle_color = Math.max(1, maxColors - 1);
                seedDyeColors(data, data.max_particle_color);
                PillarIdManager.getClient().updatePillarData(data);
                PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
                return true;
            } else if (mouseX >= counterX + counterW - stepW && mouseX <= counterX + counterW) {
                if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
                data.max_particle_color = Math.min(5, maxColors + 1);
                seedDyeColors(data, data.max_particle_color);
                PillarIdManager.getClient().updatePillarData(data);
                PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
                return true;
            }
        }

        int swSize = 13;
        int swGap = 4;
        int swY = curY + 17;
        for (int i = 0; i < 5; i++) {
            int swX = rowX + 6 + i * (swSize + swGap);
            if (mouseX >= swX && mouseX <= swX + swSize && mouseY >= swY && mouseY <= swY + swSize) {
                s.editingColorIndex = i;
                s.isEditingPillarColor = true;
                s.editingPillarId = data.id;
                s.returnSidePanelType = SidePanelType.PILLAR_DETAIL;
                String raw = colors.get(i);
                String hex = raw == null ? "" : raw.replace("#", "");
                try {
                    int rgb = Integer.parseInt(hex, 16);
                    float[] hsb = new float[3];
                    rgbToHsb(rgb, hsb);
                    s.pickerHue = hsb[0];
                    s.pickerSat = hsb[1];
                    s.pickerBri = hsb[2];
                } catch (Exception ignored) {}
                s.openSidePanel(SidePanelType.COLOR_PICKER);
                return true;
            }
        }
        curY += 34 + rowGap;

        int btnH = 16;
        if (mouseX >= rowX && mouseX <= rowX + rowW && mouseY >= curY && mouseY <= curY + btnH) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
            PillarIdManager.getClient().saveAllPillars();
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        curY += btnH + rowGap;

        if (mouseX >= rowX && mouseX <= rowX + rowW && mouseY >= curY && mouseY <= curY + btnH) {
            s.locatePillarInWorld(data);
            return true;
        }

        return false;
    }

    public static boolean handleColorPickerClick(BuildScapeConfigScreen s, double mouseX, double mouseY, int button,
                                                 int x, int y, int w, int h) {
        int pad = 6;
        int curY = y + pad;

        int hueW = 14;
        int gradW = w - pad * 3 - hueW;
        int gradH = 82;
        int gradX = x + pad;
        int gradY = curY;
        int hueX = gradX + gradW + pad;
        int hueY = gradY;
        int hueH = gradH;

        // The panel can still be sliding in; dividing by a zero width would poison the picker with NaN.
        if (gradW <= 0 || gradH <= 0) return false;

        if (mouseX >= gradX && mouseX <= gradX + gradW && mouseY >= gradY && mouseY <= gradY + gradH) {
            ConfigScreenLifecycleHelper.clearTextFocus(s);
            s.draggingGradient = true;
            s.pickerSat = Math.max(0.0f, Math.min(1.0f, (float) (mouseX - gradX) / gradW));
            s.pickerBri = Math.max(0.0f, Math.min(1.0f, 1.0f - ((float) (mouseY - gradY) / gradH)));
            return true;
        }

        if (mouseX >= hueX && mouseX <= hueX + hueW && mouseY >= hueY && mouseY <= hueY + hueH) {
            ConfigScreenLifecycleHelper.clearTextFocus(s);
            s.draggingHue = true;
            s.pickerHue = Math.max(0.0f, Math.min(360.0f, ((float) (mouseY - hueY) / hueH) * 360.0f));
            return true;
        }

        curY += gradH + 8;
        int prevSize = 20;
        int hexX = gradX + prevSize + 6;
        int hexW = gradW + hueW + pad - prevSize - 6;
        if (mouseX >= hexX && mouseX <= hexX + hexW && mouseY >= curY && mouseY <= curY + prevSize) {
            ConfigScreenLifecycleHelper.clearTextFocus(s);
            s.hexColorFocused = true;
            if (button == 1) {
                s.hexColorInput = "";
                s.hexColorSelected = false;
            } else {
                if (s.hexColorInput.isEmpty()) {
                    s.hexColorInput = ColorPickerModalHelper.currentPickerHex(s);
                }
                s.hexColorSelected = true;
            }
            return true;
        }
        s.hexColorFocused = false;
        s.hexColorSelected = false;
        curY += prevSize + 8;

        curY += 11;
        int pSize = 13;
        int pGap = 3;
        int pCols = Math.max(1, (w - pad * 2) / (pSize + pGap));
        for (int p = 0; p < PALETTE_PRESETS.length; p++) {
            int px = gradX + (p % pCols) * (pSize + pGap);
            int py = curY + (p / pCols) * (pSize + pGap);
            if (mouseX >= px && mouseX <= px + pSize && mouseY >= py && mouseY <= py + pSize) {
                int col = PALETTE_PRESETS[p];
                float[] hsb = new float[3];
                rgbToHsb(col, hsb);
                s.pickerHue = hsb[0];
                s.pickerSat = hsb[1];
                s.pickerBri = hsb[2];
                return true;
            }
        }
        int pRows = (int) Math.ceil((double) PALETTE_PRESETS.length / pCols);
        curY += pRows * (pSize + pGap) + 10;

        int btnW = w - pad * 2;
        int btnH = 16;
        if (mouseX >= gradX && mouseX <= gradX + btnW && mouseY >= curY && mouseY <= curY + btnH) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
            int currentColorInt = hsbToRgb(s.pickerHue, s.pickerSat, s.pickerBri);
            int r = (currentColorInt >> 16) & 0xFF;
            int g = (currentColorInt >> 8) & 0xFF;
            int b = currentColorInt & 0xFF;
            String hexString = String.format("#%02X%02X%02X", r, g, b);

            if (s.isEditingPillarColor && s.editingPillarId != null) {
                PillarIdManager.PillarData data = PillarIdManager.getClient().getPillarData(s.editingPillarId);
                if (data != null) {
                    seedDyeColors(data, Math.max(shownColorCount(data, PillarParticleConfig.get()), s.editingColorIndex + 1));
                    // A colour applied to a dimmed swatch must become visible.
                    data.max_particle_color = Math.max(data.max_particle_color, s.editingColorIndex + 1);
                    s.setPaletteColor(data.dyeColors, s.editingColorIndex, hexString);
                    PillarIdManager.getClient().updatePillarData(data);
                    PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
                }
            } else {
                PillarParticleConfig cfg = PillarParticleConfig.get();
                if (!s.requireConfigFilesEditable(false, true)) return true;
                s.setPaletteColor(cfg.particle_color, s.editingColorIndex, hexString);
                cfg.max_particle_color = Math.max(cfg.max_particle_color, s.editingColorIndex + 1);
                s.persistServerConfig(cfg);
            }

            if (s.returnSidePanelType == SidePanelType.PILLAR_DETAIL) {
                s.openSidePanel(SidePanelType.PILLAR_DETAIL);
            } else {
                s.closeSidePanel();
            }
            return true;
        }
        curY += btnH + 4;

        if (s.returnSidePanelType == SidePanelType.PILLAR_DETAIL) {
            if (mouseX >= gradX && mouseX <= gradX + btnW && mouseY >= curY && mouseY <= curY + btnH) {
                s.openSidePanel(SidePanelType.PILLAR_DETAIL);
                return true;
            }
        }

        return false;
    }
}
