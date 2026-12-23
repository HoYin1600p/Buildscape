package com.kingodogo.buildscape.cfgscreen.tabs;

import com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenRowWidgets;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.client.screen.ParticleRange;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenHitTests.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Renders and handles clicks for the Particles tab of {@link BuildScapeConfigScreen}.
 */
public final class ParticlesTabHelper {

    private ParticlesTabHelper() {}

    public static void renderRows(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                  int x, int startY, int w, int h, int gap, int clipY, int clipH,
                                  int mouseX, int mouseY, float alpha) {
        PillarParticleConfig cfg = PillarParticleConfig.get();
        int curY = startY;

        ConfigScreenRowWidgets.renderConfigRowToggle(s, poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Use Particle Pattern", "Enable animated particle patterns", cfg.use_pattern, mouseX, mouseY, alpha);
        curY += h + gap;

        String rawPattern = (cfg.pattern == null || cfg.pattern.isBlank()) ? "ring" : cfg.pattern;
        String patternDisplay = rawPattern.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + rawPattern.substring(1);
        ConfigScreenRowWidgets.renderConfigRowCycle(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Particle Pattern", "Select particle movement animation", patternDisplay, mouseX, mouseY, alpha);
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowCounter(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Pattern Speed", "Animation rotation and movement speed", ParticleRange.PATTERN_SPEED.formatValue(cfg.pattern_speed), mouseX, mouseY, alpha);
        if (curY >= clipY && curY + h <= clipY + clipH) {
            s.offerRangeTooltip(ParticleRange.PATTERN_SPEED, cfg.pattern_speed, x + w - 94, curY + (h - 16) / 2, 86, 16, mouseX, mouseY);
        }
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowCounter(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Pattern Spread", "Particle spread radius", ParticleRange.PATTERN_SPREAD.formatValue(cfg.pattern_spread), mouseX, mouseY, alpha);
        if (curY >= clipY && curY + h <= clipY + clipH) {
            s.offerRangeTooltip(ParticleRange.PATTERN_SPREAD, cfg.pattern_spread, x + w - 94, curY + (h - 16) / 2, 86, 16, mouseX, mouseY);
        }
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowCounter(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Pattern Intensity", "Particle spawn rate and density multiplier", ParticleRange.PATTERN_INTENSITY.formatValue(cfg.pattern_intensity), mouseX, mouseY, alpha);
        if (curY >= clipY && curY + h <= clipY + clipH) {
            s.offerRangeTooltip(ParticleRange.PATTERN_INTENSITY, cfg.pattern_intensity, x + w - 94, curY + (h - 16) / 2, 86, 16, mouseX, mouseY);
        }
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowCounter(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Particle Speed", "Base vertical speed of particles", ParticleRange.PARTICLE_SPEED.formatValue(cfg.particle_speed), mouseX, mouseY, alpha);
        if (curY >= clipY && curY + h <= clipY + clipH) {
            s.offerRangeTooltip(ParticleRange.PARTICLE_SPEED, cfg.particle_speed, x + w - 94, curY + (h - 16) / 2, 86, 16, mouseX, mouseY);
        }
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowCounter(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Particle Spread", "Base spread distance of particles", ParticleRange.PARTICLE_SPREAD.formatValue(cfg.particle_spread), mouseX, mouseY, alpha);
        if (curY >= clipY && curY + h <= clipY + clipH) {
            s.offerRangeTooltip(ParticleRange.PARTICLE_SPREAD, cfg.particle_spread, x + w - 94, curY + (h - 16) / 2, 86, 16, mouseX, mouseY);
        }
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowCounter(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Particle Lifetime", "Particle duration in ticks before fading", cfg.particle_lifetime + " ticks", mouseX, mouseY, alpha);
        if (curY >= clipY && curY + h <= clipY + clipH) {
            s.offerRangeTooltip(ParticleRange.PARTICLE_LIFETIME, cfg.particle_lifetime, x + w - 94, curY + (h - 16) / 2, 86, 16, mouseX, mouseY);
        }
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowCounter(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Particle Density", "Particle count emitted per pillar", cfg.particle_density + "x", mouseX, mouseY, alpha);
        if (curY >= clipY && curY + h <= clipY + clipH) {
            s.offerRangeTooltip(ParticleRange.PARTICLE_DENSITY, cfg.particle_density, x + w - 94, curY + (h - 16) / 2, 86, 16, mouseX, mouseY);
        }
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowPalette(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Particle Colors", cfg.particle_color, cfg.max_particle_color, mouseX, mouseY, alpha);
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowButton(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Reset Properties", "Restore default particle behavior", "↻ Reset Properties", mouseX, mouseY, alpha);
        curY += h + gap;

        ConfigScreenRowWidgets.renderConfigRowButton(poseStackOrGraphics, font, x, curY, w, h, clipY, clipH,
                "Reset Colors", "Restore default particle colors", "↻ Reset Colors", mouseX, mouseY, alpha);
    }

    public static boolean handleClick(BuildScapeConfigScreen s, double mouseX, double mouseY,
                                      int x, int curY, int w, int h, int gap, int clipY, int clipH) {
        PillarParticleConfig cfg = PillarParticleConfig.get();

        if (checkToggleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH)) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.GENERAL)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            cfg.use_pattern = !cfg.use_pattern;
            s.persistServerConfig(cfg);
            return true;
        }
        curY += h + gap;

        int patStep = checkCycleClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (patStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.GENERAL)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            int pIndex = 0;
            for (int i = 0; i < GLOBAL_PARTICLE_PATTERNS.length; i++) {
                if (GLOBAL_PARTICLE_PATTERNS[i].equalsIgnoreCase(cfg.pattern)) {
                    pIndex = i;
                    break;
                }
            }
            cfg.pattern = GLOBAL_PARTICLE_PATTERNS[(pIndex + patStep + GLOBAL_PARTICLE_PATTERNS.length) % GLOBAL_PARTICLE_PATTERNS.length];
            s.persistServerConfig(cfg);
            return true;
        }
        curY += h + gap;

        int pSpeedStep = checkCounterClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (pSpeedStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.GENERAL)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            Double next = s.stepRangeValue(ParticleRange.PATTERN_SPEED, "global", cfg.pattern_speed, pSpeedStep);
            if (next == null) return true;
            cfg.pattern_speed = next;
            s.persistServerConfig(cfg);
            return true;
        }
        curY += h + gap;

        int pSpreadStep = checkCounterClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (pSpreadStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.GENERAL)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            Double next = s.stepRangeValue(ParticleRange.PATTERN_SPREAD, "global", cfg.pattern_spread, pSpreadStep);
            if (next == null) return true;
            cfg.pattern_spread = next;
            s.persistServerConfig(cfg);
            return true;
        }
        curY += h + gap;

        int pIntStep = checkCounterClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (pIntStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.GENERAL)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            Double next = s.stepRangeValue(ParticleRange.PATTERN_INTENSITY, "global", cfg.pattern_intensity, pIntStep);
            if (next == null) return true;
            cfg.pattern_intensity = next;
            s.persistServerConfig(cfg);
            return true;
        }
        curY += h + gap;

        int speedStep = checkCounterClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (speedStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.GENERAL)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            Double next = s.stepRangeValue(ParticleRange.PARTICLE_SPEED, "global", cfg.particle_speed, speedStep);
            if (next == null) return true;
            cfg.particle_speed = next;
            s.persistServerConfig(cfg);
            return true;
        }
        curY += h + gap;

        int spreadStep = checkCounterClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (spreadStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.GENERAL)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            Double next = s.stepRangeValue(ParticleRange.PARTICLE_SPREAD, "global", cfg.particle_spread, spreadStep);
            if (next == null) return true;
            cfg.particle_spread = next;
            s.persistServerConfig(cfg);
            return true;
        }
        curY += h + gap;

        int lifeStep = checkCounterClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (lifeStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.GENERAL)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            Double next = s.stepRangeValue(ParticleRange.PARTICLE_LIFETIME, "global", cfg.particle_lifetime, lifeStep);
            if (next == null) return true;
            cfg.particle_lifetime = next.intValue();
            s.persistServerConfig(cfg);
            return true;
        }
        curY += h + gap;

        int denStep = checkCounterClick(mouseX, mouseY, x, curY, w, h, clipY, clipH);
        if (denStep != 0) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.GENERAL)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            Double next = s.stepRangeValue(ParticleRange.PARTICLE_DENSITY, "global", cfg.particle_density, denStep);
            if (next == null) return true;
            cfg.particle_density = next.intValue();
            s.persistServerConfig(cfg);
            return true;
        }
        curY += h + gap;

        if (curY >= clipY && curY + h <= clipY + clipH) {
            int counterW = 86;
            int counterH = 16;
            int counterX = x + w - counterW - 8;
            int counterY = curY + (h - counterH) / 2;
            int stepBtnW = 16;

            if (mouseY >= counterY && mouseY <= counterY + counterH) {
                if (mouseX >= counterX && mouseX <= counterX + stepBtnW) {
                    if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
                    if (!s.requireConfigFilesEditable(false, true)) return true;
                    cfg.max_particle_color = Math.max(1, cfg.max_particle_color - 1);
                    s.persistServerConfig(cfg);
                    return true;
                } else if (mouseX >= counterX + counterW - stepBtnW && mouseX <= counterX + counterW) {
                    if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
                    if (!s.requireConfigFilesEditable(false, true)) return true;
                    cfg.max_particle_color = Math.min(7, cfg.max_particle_color + 1);
                    // The loader caps the colour count at the list size, so the new slot needs a colour.
                    while (cfg.particle_color.size() < cfg.max_particle_color) {
                        cfg.particle_color.add(PillarParticleConfig.DEFAULT_COLORS[
                                Math.min(cfg.particle_color.size(), PillarParticleConfig.DEFAULT_COLORS.length - 1)]);
                    }
                    s.persistServerConfig(cfg);
                    return true;
                }
            }

            int swatchSize = 13;
            int swatchGap = 3;
            int swatchesTotalW = 7 * (swatchSize + swatchGap) - swatchGap;
            int swatchStartX = counterX - swatchesTotalW - 10;
            int swatchY = curY + (h - swatchSize) / 2;

            for (int i = 0; i < 7; i++) {
                int swX = swatchStartX + i * (swatchSize + swatchGap);
                if (mouseX >= swX && mouseX <= swX + swatchSize && mouseY >= swatchY && mouseY <= swatchY + swatchSize) {
                    if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
                    if (!s.requireConfigFilesEditable(false, true)) return true;
                    s.editingColorIndex = i;
                    s.isEditingPillarColor = false;
                    s.editingPillarId = null;
                    String color = i < cfg.particle_color.size() ? cfg.particle_color.get(i)
                            : PillarParticleConfig.DEFAULT_COLORS[Math.min(i, PillarParticleConfig.DEFAULT_COLORS.length - 1)];
                    String hex = color == null ? "" : color.replace("#", "");
                    try {
                        int rgb = Integer.parseInt(hex, 16);
                        float[] hsb = new float[3];
                        rgbToHsb(rgb, hsb);
                        s.pickerHue = hsb[0];
                        s.pickerSat = hsb[1];
                        s.pickerBri = hsb[2];
                    } catch (Exception ignored) {}
                    s.returnSidePanelType = SidePanelType.NONE;
                    s.openSidePanel(SidePanelType.COLOR_PICKER);
                    return true;
                }
            }
        }
        curY += h + gap;

        if (checkButtonClick(mouseX, mouseY, x, curY, w, h, clipY, clipH,
                getConfigRowButtonWidth(Minecraft.getInstance().font, "↻ Reset Properties"))) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.GENERAL)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            s.resetParticleProperties(cfg);
            s.persistServerConfig(cfg);
            return true;
        }
        curY += h + gap;

        if (checkButtonClick(mouseX, mouseY, x, curY, w, h, clipY, clipH,
                getConfigRowButtonWidth(Minecraft.getInstance().font, "↻ Reset Colors"))) {
            if (!s.requireConfigModificationAccess(PillarParticleConfig.EditScope.LIMITED)) return true;
            if (!s.requireConfigFilesEditable(false, true)) return true;
            s.resetParticleColors(cfg);
            s.persistServerConfig(cfg);
            return true;
        }

        return false;
    }
}
