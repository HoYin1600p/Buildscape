package com.kingodogo.buildscape.cfgscreen.tabs;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import java.net.URI;
import java.util.List;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenHitTests.*;

/**
 * Renders and handles clicks for the Links tab of {@link BuildScapeConfigScreen}.
 */
public final class LinksTabHelper {

    public record ConfigLink(String title, String description, String url) {}

    public static final List<ConfigLink> LINKS = List.of(
            new ConfigLink("Buildscape Website", "News, documentation, and project information", "https://buildscape.online/"),
            new ConfigLink("Report a Bug", "Report issues with Buildscape", "https://buildscape.online/report"),
            new ConfigLink("Ko-fi", "Support continued Buildscape development", "https://ko-fi.com/itzmedga"),
            new ConfigLink("CurseForge", "View releases on CurseForge", "https://www.curseforge.com/minecraft/mc-mods/buildscape"),
            new ConfigLink("Modrinth", "View releases on Modrinth", "https://modrinth.com/project/9qweL5rw")
    );

    private static final String[] ICONS = {
            "link_website", "link_bugs", "link_kofi", "link_curseforge", "link_modrinth"
    };

    private LinksTabHelper() {}

    public static void renderRows(BuildScapeConfigScreen screen, Object graphics, Font font,
                                  int x, int startY, int w, int h, int gap,
                                  int clipY, int clipH, int mouseX, int mouseY, float alpha) {
        int curY = startY;
        for (int i = 0; i < LINKS.size(); i++) {
            ConfigLink link = LINKS.get(i);
            if (curY >= clipY && curY + h <= clipY + clipH) {
                screen.renderRowCardBase(graphics, font, x, curY, w, h, clipY, clipH, "", "", mouseX, mouseY, alpha);
                Services.PLATFORM.blitTinted(graphics, BuildScapeConfigScreen.uiIcon(ICONS[i]), x + 6, curY + (h - 16) / 2,
                        16, 16, 16, 16, applyAlpha(BuildScapeConfigScreen.COLOR_ACCENT, alpha));
                int btnW = BuildScapeConfigScreen.getConfigRowButtonWidth(font, "Open \u2197");
                int btnX = x + w - btnW - 8;
                int btnY = curY + (h - 14) / 2;
                int textWidth = Math.max(0, btnX - x - 33);
                drawText(graphics, font, BuildScapeConfigScreen.trimTextToWidth(font, link.title(), textWidth, false),
                        x + 27, curY + 5, applyAlpha(BuildScapeConfigScreen.COLOR_TEXT_WHITE, alpha));
                drawText(graphics, font, BuildScapeConfigScreen.trimTextToWidth(font, link.description(), textWidth, false),
                        x + 27, curY + 15, applyAlpha(BuildScapeConfigScreen.COLOR_TEXT_MUTED, alpha));
                boolean hover = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + 14;
                drawBeveledButton(graphics, btnX, btnY, btnW, 14,
                        hover ? BuildScapeConfigScreen.COLOR_BTN_BG_HOVER : BuildScapeConfigScreen.COLOR_BTN_BG, hover, false, alpha);
                drawCenteredText(graphics, font, "Open \u2197", btnX + btnW / 2, btnY + 3,
                        applyAlpha(hover ? BuildScapeConfigScreen.COLOR_TEXT_WHITE : BuildScapeConfigScreen.COLOR_TEXT_SILVER, alpha));
            }
            curY += h + gap;
        }
    }

    public static boolean handleClick(double mouseX, double mouseY, int x, int curY, int w, int h, int gap, int clipY, int clipH) {
        for (ConfigLink link : LINKS) {
            if (checkButtonClick(mouseX, mouseY, x, curY, w, h, clipY, clipH,
                    BuildScapeConfigScreen.getConfigRowButtonWidth(Minecraft.getInstance().font, "Open \u2197"))) {
                try {
                    Services.PLATFORM.openUri(new URI(link.url()));
                } catch (Exception error) {
                    BuildscapeCommon.LOGGER.warn("Unable to open Buildscape link {}", link.url(), error);
                }
                return true;
            }
            curY += h + gap;
        }
        return false;
    }
}
