package com.kingodogo.buildscape.cfgscreen.tabs;

import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.client.screen.ConfigBackgrounds;
import com.kingodogo.buildscape.client.screen.ConfigThemes;
import com.kingodogo.buildscape.config.BuildscapeClientConfig;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import net.minecraft.client.gui.Font;

import java.util.Locale;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenHitTests.*;

/**
 * Renders and handles clicks for the System tab of {@link BuildScapeConfigScreen}.
 */
public final class SystemTabHelper {

    private SystemTabHelper() {}

    public static void renderRows(BuildScapeConfigScreen screen, Object graphics, Font font,
                                  int x, int startY, int w, int gap, int clipY, int clipH,
                                  int mouseX, int mouseY, float alpha) {
        int curY = startY;
        int systemRowH = BuildScapeConfigScreen.getSystemSettingRowHeight();

        screen.renderConfigRowCycleDetailed(graphics, font, x, curY, w, systemRowH, clipY, clipH,
                "UI Theme", "Visual color palette for configuration interface",
                BuildScapeConfigScreen.currentTheme.displayName, mouseX, mouseY, alpha);
        curY += systemRowH + gap;

        screen.renderConfigRowCycleDetailed(graphics, font, x, curY, w, systemRowH, clipY, clipH,
                "UI Background", "Decorative backdrop pattern applied over the theme",
                ConfigBackgrounds.getCurrentBackground().displayName, mouseX, mouseY, alpha);
        curY += systemRowH + gap;

        screen.renderConfigRowCycleDetailed(graphics, font, x, curY, w, systemRowH, clipY, clipH,
                "Screen Animation", "Smooth UI transitions and animation speed",
                BuildScapeConfigScreen.ANIM_SPEEDS[screen.animSpeedIndex], mouseX, mouseY, alpha);
        curY += systemRowH + gap;

        PillarParticleConfig.EditPermissionMode policy = PillarParticleConfig.get().edit_permission_mode;
        screen.renderConfigRowCycleDetailed(graphics, font, x, curY, w, systemRowH, clipY, clipH,
                "Edit Permissions", "Choose Strict (level 4), Standard (limited level 2), or Open access",
                BuildScapeConfigScreen.capitalize(policy.name().toLowerCase(Locale.ROOT)), mouseX, mouseY, alpha);
        curY += systemRowH + gap;

        int opacity = BuildscapeClientConfig.get().getPlacementPreviewOpacity();
        screen.renderConfigRowSlider(graphics, font, x, curY, w, systemRowH, clipY, clipH,
                "Preview Opacity", "Opacity of vertical stair and slab placement previews (0% - 100%)",
                opacity, mouseX, mouseY, alpha);
    }

    public static boolean handleClick(BuildScapeConfigScreen screen, double mouseX, double mouseY,
                                      int x, int curY, int w, int gap, int clipY, int clipH) {
        int systemRowH = BuildScapeConfigScreen.getSystemSettingRowHeight();

        int themeStep = checkCycleClick(mouseX, mouseY, x, curY, w, systemRowH, clipY, clipH);
        if (themeStep != 0) {
            ConfigThemes.Theme next = (themeStep < 0) ? ConfigThemes.cyclePrevTheme() : ConfigThemes.cycleNextTheme();
            BuildScapeConfigScreen.applyTheme(next);
            return true;
        }
        curY += systemRowH + gap;

        int bgStep = checkCycleClick(mouseX, mouseY, x, curY, w, systemRowH, clipY, clipH);
        if (bgStep != 0) {
            if (bgStep < 0) {
                ConfigBackgrounds.cyclePrevBackground();
            } else {
                ConfigBackgrounds.cycleNextBackground();
            }
            return true;
        }
        curY += systemRowH + gap;

        int animStep = checkCycleClick(mouseX, mouseY, x, curY, w, systemRowH, clipY, clipH);
        if (animStep != 0) {
            screen.animSpeedIndex = (screen.animSpeedIndex + animStep + BuildScapeConfigScreen.ANIM_SPEEDS.length)
                    % BuildScapeConfigScreen.ANIM_SPEEDS.length;
            try {
                BuildscapeClientConfig.get().setAnimationSpeedIndex(screen.animSpeedIndex);
            } catch (Exception ignored) {}
            return true;
        }
        curY += systemRowH + gap;

        int permissionStep = checkCycleClick(mouseX, mouseY, x, curY, w, systemRowH, clipY, clipH);
        if (permissionStep != 0) {
            if (!screen.requireConfigModificationAccess(PillarParticleConfig.EditScope.POLICY)) return true;
            if (!screen.requireConfigFilesEditable(false, true)) return true;
            PillarParticleConfig cfg = PillarParticleConfig.get();
            PillarParticleConfig.EditPermissionMode[] modes = PillarParticleConfig.EditPermissionMode.values();
            int next = Math.floorMod(cfg.edit_permission_mode.ordinal() + permissionStep, modes.length);
            cfg.edit_permission_mode = modes[next];
            screen.persistServerConfig(cfg);
            return true;
        }
        curY += systemRowH + gap;

        int sliderW = 138;
        int sliderH = 15;
        int sliderX = x + w - sliderW - 8;
        int sliderY = curY + (systemRowH - sliderH) / 2;
        if (curY >= clipY && curY + systemRowH <= clipY + clipH
                && mouseX >= sliderX && mouseX <= sliderX + sliderW && mouseY >= sliderY && mouseY <= sliderY + sliderH) {
            screen.startPreviewOpacityDrag(sliderX, sliderY, sliderW, sliderH, mouseX);
            return true;
        }
        return false;
    }
}
