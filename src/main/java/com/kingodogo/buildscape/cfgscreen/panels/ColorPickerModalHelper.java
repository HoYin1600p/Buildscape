package com.kingodogo.buildscape.cfgscreen.panels;

import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.UpdatePillarDataPacket;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.gui.Font;

import java.util.ArrayList;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Renders and handles clicks for the modal color picker in {@link BuildScapeConfigScreen}.
 */
public final class ColorPickerModalHelper {

    private ColorPickerModalHelper() {}

    public static void render(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                              int mouseX, int mouseY, float alpha) {
        int effW = s.getEffectiveWidth();
        int effH = s.getEffectiveHeight();
        Services.PLATFORM.fill(poseStackOrGraphics, 0, 0, effW, effH, applyAlpha(0xA0000000, alpha));

        int modalW = 340;
        int modalH = 196;
        int modalX = (effW - modalW) / 2;
        int modalY = (effH - modalH) / 2;

        ChassisAndNavHelper.drawVaultHuntersFrame(poseStackOrGraphics, modalX, modalY, modalW, modalH, COLOR_PANEL_BG, alpha);

        int headH = 24;
        Services.PLATFORM.fill(poseStackOrGraphics, modalX + 7, modalY + 7, modalX + modalW - 7, modalY + headH, applyAlpha(COLOR_HEADER_BG, alpha));
        drawBorder(poseStackOrGraphics, modalX + 7, modalY + 7, modalW - 14, headH - 7, applyAlpha(COLOR_FRAME_BLACK, alpha));
        String modalTitle = s.isEditingPillarColor ? "Customize Pillar Color" : "Customize Particle Color";
        drawText(poseStackOrGraphics, font, modalTitle, modalX + 12, modalY + 9, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int closeSize = 14;
        int closeX = modalX + modalW - closeSize - 10;
        int closeY = modalY + 7;
        boolean hoverClose = mouseX >= closeX && mouseX <= closeX + closeSize && mouseY >= closeY && mouseY <= closeY + closeSize;
        int closeBg = hoverClose ? (currentTheme.isLight() ? 0xFFFEE2E2 : 0xFF3D1616) : (currentTheme.isLight() ? 0xFFF1F5F9 : 0xFF241414);
        drawBeveledButton(poseStackOrGraphics, closeX, closeY, closeSize, closeSize, closeBg, hoverClose, false, alpha);
        int closeCol = hoverClose ? (currentTheme.isLight() ? 0xFFDC2626 : 0xFFFFFFFF) : 0xFFE05050;
        drawCenteredText(poseStackOrGraphics, font, "✕", closeX + closeSize / 2, closeY + 3, applyAlpha(closeCol, alpha));

        int gradBoxX = modalX + 16;
        int gradBoxY = modalY + headH + 12;
        int gradBoxW = 110;
        int gradBoxH = 88;

        for (int x = 0; x < gradBoxW; x += 3) {
            float sat = x / (float) gradBoxW;
            int topRgb = hsbToRgb(s.pickerHue, sat, 1.0f);
            int gw = Math.min(3, gradBoxW - x);
            for (int y = 0; y < gradBoxH; y += 3) {
                float bri = 1.0f - (y / (float) gradBoxH);
                int pixelCol = scaleBrightness(topRgb, bri);
                int gh = Math.min(3, gradBoxH - y);
                Services.PLATFORM.fill(poseStackOrGraphics, gradBoxX + x, gradBoxY + y, gradBoxX + x + gw, gradBoxY + y + gh, applyAlpha(pixelCol, alpha));
            }
        }
        drawBorder(poseStackOrGraphics, gradBoxX - 1, gradBoxY - 1, gradBoxW + 2, gradBoxH + 2, applyAlpha(COLOR_FRAME_BLACK, alpha));

        int curCrossX = gradBoxX + (int) (s.pickerSat * gradBoxW);
        int curCrossY = gradBoxY + (int) ((1.0f - s.pickerBri) * gradBoxH);
        drawBorder(poseStackOrGraphics, curCrossX - 3, curCrossY - 3, 6, 6, applyAlpha(COLOR_FRAME_BLACK, alpha));
        drawBorder(poseStackOrGraphics, curCrossX - 2, curCrossY - 2, 4, 4, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int hueX = gradBoxX + gradBoxW + 10;
        int hueY = gradBoxY;
        int hueW = 16;
        int hueH = gradBoxH;

        for (int y = 0; y < hueH; y += 3) {
            float h = (y / (float) hueH) * 360.0f;
            int col = hsbToRgb(h, 1.0f, 1.0f);
            int hh = Math.min(3, hueH - y);
            Services.PLATFORM.fill(poseStackOrGraphics, hueX, hueY + y, hueX + hueW, hueY + y + hh, applyAlpha(col, alpha));
        }
        drawBorder(poseStackOrGraphics, hueX - 1, hueY - 1, hueW + 2, hueH + 2, applyAlpha(COLOR_FRAME_BLACK, alpha));

        int curHueY = hueY + (int) ((s.pickerHue / 360.0f) * hueH);
        Services.PLATFORM.fill(poseStackOrGraphics, hueX - 2, curHueY - 1, hueX + hueW + 2, curHueY + 2, applyAlpha(COLOR_TEXT_WHITE, alpha));
        drawBorder(poseStackOrGraphics, hueX - 2, curHueY - 1, hueW + 4, 3, applyAlpha(COLOR_FRAME_BLACK, alpha));

        int currentColorInt = hsbToRgb(s.pickerHue, s.pickerSat, s.pickerBri);
        int r = (currentColorInt >> 16) & 0xFF;
        int g = (currentColorInt >> 8) & 0xFF;
        int b = currentColorInt & 0xFF;
        String hexString = String.format("#%02X%02X%02X", r, g, b);

        int previewX = hueX + hueW + 14;
        int previewY = gradBoxY;
        int previewSize = 36;
        Services.PLATFORM.fill(poseStackOrGraphics, previewX, previewY, previewX + previewSize, previewY + previewSize, applyAlpha(currentColorInt, alpha));
        drawBorder(poseStackOrGraphics, previewX, previewY, previewSize, previewSize, applyAlpha(COLOR_FRAME_BLACK, alpha));

        drawText(poseStackOrGraphics, font, hexString, previewX, previewY + previewSize + 4, applyAlpha(COLOR_TEXT_WHITE, alpha));

        int presetStartX = previewX + previewSize + 8;
        int presetStartY = previewY;
        int swatchSize = 13;
        int swatchGap = 3;
        for (int p = 0; p < PALETTE_PRESETS.length; p++) {
            int px = presetStartX + (p % 4) * (swatchSize + swatchGap);
            int py = presetStartY + (p / 4) * (swatchSize + swatchGap);
            Services.PLATFORM.fill(poseStackOrGraphics, px, py, px + swatchSize, py + swatchSize, applyAlpha(PALETTE_PRESETS[p], alpha));
            drawBorder(poseStackOrGraphics, px, py, swatchSize, swatchSize, applyAlpha(0xFF000000, alpha));
        }

        int applyW = 90;
        int applyH = 16;
        int applyX = modalX + modalW - applyW - 16;
        int applyY = modalY + modalH - applyH - 12;
        boolean hoverApply = mouseX >= applyX && mouseX <= applyX + applyW && mouseY >= applyY && mouseY <= applyY + applyH;
        drawBeveledGreenButton(poseStackOrGraphics, applyX, applyY, applyW, applyH, hoverApply, alpha);
        int applyTextCol = hoverApply ? (currentTheme.isLight() ? 0xFF14532D : 0xFFFFFFFF) : COLOR_TOGGLE_ON_TEXT;
        drawCenteredText(poseStackOrGraphics, font, "✓ Apply Color", applyX + applyW / 2, applyY + 4, applyAlpha(applyTextCol, alpha));
    }

    public static boolean handleClick(BuildScapeConfigScreen s, double mouseX, double mouseY) {
        int effW = s.getEffectiveWidth();
        int effH = s.getEffectiveHeight();
        int modalW = 340;
        int modalH = 196;
        int modalX = (effW - modalW) / 2;
        int modalY = (effH - modalH) / 2;

        int closeSize = 14;
        int closeX = modalX + modalW - closeSize - 10;
        int closeY = modalY + 7;
        if (mouseX >= closeX && mouseX <= closeX + closeSize && mouseY >= closeY && mouseY <= closeY + closeSize) {
            s.showColorModal = false;
            s.draggingGradient = false;
            s.draggingHue = false;
            return true;
        }

        int headH = 24;
        int gradBoxX = modalX + 16;
        int gradBoxY = modalY + headH + 12;
        int gradBoxW = 110;
        int gradBoxH = 88;

        if (mouseX >= gradBoxX && mouseX <= gradBoxX + gradBoxW && mouseY >= gradBoxY && mouseY <= gradBoxY + gradBoxH) {
            s.draggingGradient = true;
            s.pickerSat = (float) Math.max(0.0, Math.min(1.0, (mouseX - gradBoxX) / (double) gradBoxW));
            s.pickerBri = (float) Math.max(0.0, Math.min(1.0, 1.0 - (mouseY - gradBoxY) / (double) gradBoxH));
            return true;
        }

        int hueX = gradBoxX + gradBoxW + 10;
        int hueY = gradBoxY;
        int hueW = 16;
        int hueH = gradBoxH;
        if (mouseX >= hueX && mouseX <= hueX + hueW && mouseY >= hueY && mouseY <= hueY + hueH) {
            s.draggingHue = true;
            s.pickerHue = (float) Math.max(0.0, Math.min(360.0, ((mouseY - hueY) / (double) hueH) * 360.0));
            return true;
        }

        int previewX = hueX + hueW + 14;
        int previewSize = 36;
        int presetStartX = previewX + previewSize + 8;
        int presetStartY = gradBoxY;
        int swatchSize = 13;
        int swatchGap = 3;
        for (int p = 0; p < PALETTE_PRESETS.length; p++) {
            int px = presetStartX + (p % 4) * (swatchSize + swatchGap);
            int py = presetStartY + (p / 4) * (swatchSize + swatchGap);
            if (mouseX >= px && mouseX <= px + swatchSize && mouseY >= py && mouseY <= py + swatchSize) {
                int col = PALETTE_PRESETS[p];
                float[] hsb = new float[3];
                rgbToHsb(col, hsb);
                s.pickerHue = hsb[0];
                s.pickerSat = hsb[1];
                s.pickerBri = hsb[2];
                return true;
            }
        }

        int applyW = 90;
        int applyH = 16;
        int applyX = modalX + modalW - applyW - 16;
        int applyY = modalY + modalH - applyH - 12;
        if (mouseX >= applyX && mouseX <= applyX + applyW && mouseY >= applyY && mouseY <= applyY + applyH) {
            PillarParticleConfig.EditScope colorScope = s.isEditingPillarColor
                    ? PillarParticleConfig.EditScope.GENERAL : PillarParticleConfig.EditScope.LIMITED;
            if (!s.requireConfigModificationAccess(colorScope)) return true;
            int currentColorInt = hsbToRgb(s.pickerHue, s.pickerSat, s.pickerBri);
            int r = (currentColorInt >> 16) & 0xFF;
            int g = (currentColorInt >> 8) & 0xFF;
            int b = currentColorInt & 0xFF;
            String hexString = String.format("#%02X%02X%02X", r, g, b);

            if (s.isEditingPillarColor && s.editingPillarId != null) {
                PillarIdManager.PillarData data = PillarIdManager.getClient().getPillarData(s.editingPillarId);
                if (data != null) {
                    if (data.dyeColors == null) {
                        data.dyeColors = new ArrayList<>(PillarParticleConfig.get().particle_color);
                    }
                    s.setPaletteColor(data.dyeColors, s.editingColorIndex, hexString);
                    PillarIdManager.getClient().updatePillarData(data);
                    PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
                }
            } else {
                PillarParticleConfig cfg = PillarParticleConfig.get();
                if (!s.requireConfigFilesEditable(false, true)) return true;
                s.setPaletteColor(cfg.particle_color, s.editingColorIndex, hexString);
                s.persistServerConfig(cfg);
            }

            s.showColorModal = false;
            s.draggingGradient = false;
            s.draggingHue = false;
            return true;
        }

        return true;
    }

    public static String currentPickerHex(BuildScapeConfigScreen s) {
        return String.format("#%06X", hsbToRgb(s.pickerHue, s.pickerSat, s.pickerBri) & 0xFFFFFF);
    }

    public static boolean applyHexColorInput(BuildScapeConfigScreen s) {
        int rgb = parseHexColor(s.hexColorInput);
        if (rgb < 0) return false;
        s.hexColorInput = String.format("#%06X", rgb);
        float[] hsb = new float[3];
        rgbToHsb(0xFF000000 | rgb, hsb);
        s.pickerHue = hsb[0];
        s.pickerSat = hsb[1];
        s.pickerBri = hsb[2];
        return true;
    }
}
