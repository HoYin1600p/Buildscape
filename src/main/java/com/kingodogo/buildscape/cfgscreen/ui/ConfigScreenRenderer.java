package com.kingodogo.buildscape.cfgscreen.ui;

import com.kingodogo.buildscape.cfgscreen.panels.ChassisAndNavHelper;
import com.kingodogo.buildscape.cfgscreen.panels.ColorPickerModalHelper;
import com.kingodogo.buildscape.cfgscreen.panels.SidePanelHelper;
import com.kingodogo.buildscape.cfgscreen.panels.UniversalSearchHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.ItemsAndTagsTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.LinksTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.ParticlesTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.PillarsTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.RewardsTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.SystemTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.WorldTabHelper;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.client.screen.ConfigBackgrounds;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.Item;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Top-level render orchestrator for {@link BuildScapeConfigScreen}.
 */
public final class ConfigScreenRenderer {

    private ConfigScreenRenderer() {}

    public static void render(BuildScapeConfigScreen s, Object poseStackOrGraphics,
                              int mouseX, int mouseY, float partialTick) {
        float alpha = s.updateAnimations();
        if (alpha <= 0.001f) return;

        s.rawMouseX = mouseX;
        s.rawMouseY = mouseY;
        s.deferredTooltip = null;

        Font font = Minecraft.getInstance().font;

        Services.PLATFORM.fill(poseStackOrGraphics, 0, 0, s.width, s.height, applyAlpha(COLOR_OVERLAY, alpha));

        float uiScale = s.getGuiUiScale();
        boolean scaled = Math.abs(uiScale - 1.0f) > 0.001f;
        if (scaled) {
            Services.PLATFORM.pushGuiPose(poseStackOrGraphics);
            Services.PLATFORM.scaleGuiPose(poseStackOrGraphics, uiScale, uiScale);
        }

        try {
            int effMouseX = scaled ? (int) Math.round(mouseX / uiScale) : mouseX;
            int effMouseY = scaled ? (int) Math.round(mouseY / uiScale) : mouseY;

            s.updateSidePanelAnimation();
            SidePanelLayout layout = s.calculateLayout();

            int offsetY = Math.round((1.0f - alpha) * 8.0f);
            int panelX = layout.panelX;
            int panelY = layout.panelY + offsetY;
            int panelW = layout.panelW;
            int panelH = layout.panelH;

            int frameX = layout.frameX;
            int frameY = layout.frameY + offsetY;
            int frameW = layout.frameW;
            int frameH = layout.frameH;
            int frameRight = layout.frameRight;

            int sidePanelX = layout.sidePanelX;
            int sidePanelY = layout.sidePanelY + offsetY;
            int sidePanelW = layout.sidePanelW;
            int sidePanelH = layout.sidePanelH;

            if (s.sidePanelProgress > 0.001f && s.sidePanelType != SidePanelType.NONE) {
                int visibleStartX = Math.max(sidePanelX, frameRight - 2);
                int visibleW = (sidePanelX + sidePanelW) - visibleStartX;
                if (visibleW > 0 && enableGuiScissor(poseStackOrGraphics, visibleStartX, sidePanelY, visibleW, sidePanelH)) {
                    try {
                        SidePanelHelper.render(s, poseStackOrGraphics, font, sidePanelX, sidePanelY, sidePanelW, sidePanelH, effMouseX, effMouseY, alpha);
                    } finally {
                        disableGuiScissor(poseStackOrGraphics);
                    }
                }
            }

            int headerH = 24;
            int headerX = panelX + 7;
            int headerY = panelY + 7;
            int headerW = panelW - 14;

            s.updateNavAnimation();
            int navW = (int) Math.round(30 + 76 * s.navAnimProgress);
            int navX = panelX + 7;
            int navY = headerY + headerH + 5;
            int navH = panelH - headerH - 19;

            int contentX = navX + navW + 5;
            int contentY = navY;
            int contentW = (panelX + panelW - 7) - contentX;
            int contentH = navH;

            ChassisAndNavHelper.drawMasterChassisFrame(poseStackOrGraphics, frameX, frameY, frameW, frameH,
                    headerX, headerY, headerW, headerH,
                    navX, navY, navW, navH,
                    contentX, contentY, contentW, contentH, alpha);

            int themeToggleX = themeToggleX(font, headerX, headerW);
            int searchBarLeft = UniversalSearchHelper.searchBarLeft(font, headerX, headerY, headerW);
            drawText(poseStackOrGraphics, font, trimTextToWidth(font, Services.PLATFORM.getPlatformName(),
                    Math.max(0, searchBarLeft - headerX - 14), false), headerX + 8, headerY + 7, applyAlpha(COLOR_TEXT_WHITE, alpha));
            String versionTag = modVersionTag();
            drawText(poseStackOrGraphics, font, versionTag, headerX + headerW - font.width(versionTag) - 28,
                    headerY + 7, applyAlpha(COLOR_TEXT_MUTED, alpha));
            UniversalSearchHelper.renderHeaderBar(s, poseStackOrGraphics, font, headerX, headerY, headerW, effMouseX, effMouseY, alpha);
            ConfigScreenRowWidgets.renderHeaderThemeToggle(s, poseStackOrGraphics, themeToggleX, headerY + 4, effMouseX, effMouseY, alpha);

            ChassisAndNavHelper.drawTopCrestBadge(poseStackOrGraphics, font, frameX, frameY, frameW, alpha);

            int closeBtnSize = 14;
            int closeBtnX = headerX + headerW - closeBtnSize - 5;
            int closeBtnY = headerY + 5;
            boolean hoverClose = effMouseX >= closeBtnX && effMouseX <= closeBtnX + closeBtnSize && effMouseY >= closeBtnY && effMouseY <= closeBtnY + closeBtnSize;
            drawBeveledButton(poseStackOrGraphics, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, hoverClose ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverClose, false, alpha);
            drawCenteredText(poseStackOrGraphics, font, "✕", closeBtnX + closeBtnSize / 2, closeBtnY + 3, applyAlpha(hoverClose ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));

            ChassisAndNavHelper.renderSidenav(s, poseStackOrGraphics, font, navX, navY, navW, navH, effMouseX, effMouseY, alpha);
            renderContentArea(s, poseStackOrGraphics, font, contentX, contentY, contentW, contentH, effMouseX, effMouseY, alpha);

            if (s.showColorModal) {
                ColorPickerModalHelper.render(s, poseStackOrGraphics, font, effMouseX, effMouseY, alpha);
            }

            if (s.universalSearchOpen) {
                UniversalSearchHelper.renderDropdown(s, poseStackOrGraphics, font, headerX, headerY, headerW, panelX, effMouseX, effMouseY, alpha);
            }

            if (s.activeTab != null) {
                s.activeTab.render(poseStackOrGraphics, effMouseX, effMouseY, partialTick);
                s.activeTab.renderTooltips(poseStackOrGraphics, effMouseX, effMouseY, partialTick);
            }
        } finally {
            if (scaled) {
                Services.PLATFORM.popGuiPose(poseStackOrGraphics);
            }
        }

        float deniedAlpha = readOnlyFeedbackAlpha(System.currentTimeMillis(), s.readOnlyDeniedAt) * alpha;
        if (deniedAlpha > 0.0F) {
            int pulse = 7 + Math.round(3.0F * deniedAlpha);
            int color = applyAlpha(0xFFFF3B30, deniedAlpha);
            drawBorder(poseStackOrGraphics, s.readOnlyDeniedX - pulse, s.readOnlyDeniedY - pulse, pulse * 2, pulse * 2, color);
            drawText(poseStackOrGraphics, font, "✕", s.readOnlyDeniedX - 3, s.readOnlyDeniedY - 4, color);
        }

        if (s.feedbackMessage != null && System.currentTimeMillis() <= s.feedbackUntil) {
            Services.PLATFORM.renderComponentTooltip(poseStackOrGraphics, font,
                    Collections.singletonList(ComponentHelper.literal(s.feedbackMessage)),
                    s.readOnlyDeniedX + 12, s.readOnlyDeniedY);
        } else if (s.deferredTooltip != null && !s.deferredTooltip.isEmpty()) {
            Services.PLATFORM.renderComponentTooltip(poseStackOrGraphics, font, s.deferredTooltip, s.deferredTooltipX, s.deferredTooltipY);
        }
    }

    private static void renderContentArea(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                          int x, int y, int w, int h, int mouseX, int mouseY, float alpha) {
        ConfigBackgrounds.drawCurrentBackground(poseStackOrGraphics, x + 1, y + 1, w - 2, h - 2, alpha, currentTheme);

        if (s.selectedTabIndex < 0 || s.selectedTabIndex >= s.navItems.size()) return;
        NavItem current = s.navItems.get(s.selectedTabIndex);

        long now = System.currentTimeMillis();
        float transProgress = 1.0f;
        if (s.isTabTransitioning) {
            long transElapsed = now - s.tabTransitionStartTime;
            int transDuration = getTabTransitionAnimMs();
            if (transElapsed < transDuration) {
                float t = (float) transElapsed / transDuration;
                transProgress = easeOutCubic(t);
            } else {
                s.isTabTransitioning = false;
            }
        }

        int slideDir = (s.selectedTabIndex >= s.prevTabIndex) ? 1 : -1;
        int slideOffsetY = (int) Math.round((1.0f - transProgress) * 3 * slideDir);
        float tabAlpha = alpha * Math.min(1.0f, 0.65f + 0.35f * transProgress);

        int catHeaderH = 30;
        int textY = y + (catHeaderH - 8) / 2;
        Services.PLATFORM.blitTinted(poseStackOrGraphics, uiIcon("nav_" + current.id), x + 8, y + (catHeaderH - 16) / 2,
                16, 16, 16, 16, applyAlpha(COLOR_ACCENT, tabAlpha));
        String title = current.title.toUpperCase(Locale.ROOT);
        drawText(poseStackOrGraphics, font, title, x + 29, textY, applyAlpha(COLOR_TEXT_WHITE, tabAlpha));
        drawText(poseStackOrGraphics, font, current.subtitle, x + 39 + font.width(title), textY + 1, applyAlpha(COLOR_TEXT_MUTED, tabAlpha));
        PillarParticleConfig.EditScope tabScope = "items".equals(current.id) || "pillars".equals(current.id)
                ? PillarParticleConfig.EditScope.LIMITED : PillarParticleConfig.EditScope.GENERAL;
        boolean restricted = ("items".equals(current.id) || "particles".equals(current.id)
                || "pillars".equals(current.id) || "world".equals(current.id)) && !s.hasEditAccess(tabScope);
        boolean limited = "particles".equals(current.id) && !s.hasEditAccess(PillarParticleConfig.EditScope.GENERAL)
                && s.hasEditAccess(PillarParticleConfig.EditScope.LIMITED);
        if (restricted || limited) {
            int badgeW = 62;
            int badgeX = x + w - badgeW - 7;
            int badgeY = y + (catHeaderH - 14) / 2;
            float pulse = 0.80F + 0.20F * (float) Math.sin(System.currentTimeMillis() / 180.0D);
            drawBeveledButton(poseStackOrGraphics, badgeX, badgeY, badgeW, 14, limited ? COLOR_BTN_BG_ACTIVE : 0xFF351616, false, true, tabAlpha);
            drawCenteredText(poseStackOrGraphics, font, limited ? "LIMITED" : "READ ONLY", badgeX + badgeW / 2, badgeY + 3,
                    applyAlpha(limited ? COLOR_ACCENT : 0xFFFF5A52, tabAlpha * pulse));
        } else if ("items".equals(current.id)) {
            int presetBtnW = 32;
            int presetBtnH = 24;
            int presetBtnX = (x + w) - presetBtnW;
            int presetBtnY = y + (catHeaderH - presetBtnH) / 2;
            boolean presetOpen = s.sidePanelProgress > 0.05f && s.sidePanelType == SidePanelType.PRESETS && !s.isSidePanelClosing;
            boolean hoverPresetBtn = mouseX >= presetBtnX && mouseX <= presetBtnX + presetBtnW && mouseY >= presetBtnY && mouseY <= presetBtnY + presetBtnH;
            SidePanelHelper.drawInlinePresetsTab(poseStackOrGraphics, presetBtnX, presetBtnY, presetBtnW, presetBtnH, hoverPresetBtn, presetOpen, tabAlpha);
            if (hoverPresetBtn) {
                s.deferredTooltip = Collections.singletonList(ComponentHelper.literal(presetOpen ? "Presets (Click to Close)" : "Presets (Click to Open)"));
                s.deferredTooltipX = s.rawMouseX + 12;
                s.deferredTooltipY = s.rawMouseY;
            }
        }
        drawGroove(poseStackOrGraphics, x + 2, y + catHeaderH, w - 4, true, alpha);

        if ("items".equals(current.id)) {
            ItemsAndTagsTabHelper.render(s, poseStackOrGraphics, font, x, y + slideOffsetY, w, h, catHeaderH, mouseX, mouseY, tabAlpha);
        } else if ("pillars".equals(current.id)) {
            PillarsTabHelper.renderPanel(s, poseStackOrGraphics, font, x, y + slideOffsetY, w, h, catHeaderH, mouseX, mouseY, tabAlpha);
        } else {
            int clipY = y + catHeaderH + 4;
            int viewH = h - catHeaderH - 8;
            int viewY = clipY + slideOffsetY;
            int rowH = 26;
            int rowGap = 3;

            int scrollbarW = 6;
            int scrollbarTrackX = x + w - scrollbarW - 5;
            int rowW = (scrollbarTrackX - 6) - (x + 6);
            int rowX = x + 6;

            int totalContentHeight = calculateTotalContentHeight(s, current.id, rowW, rowH, rowGap);
            s.maxScroll = Math.max(0, totalContentHeight - viewH);
            s.scrollOffset = Math.max(0, Math.min(s.maxScroll, s.scrollOffset));

            int startY = viewY + 2 - (int) s.scrollOffset;

            if (enableGuiScissor(poseStackOrGraphics, x + 4, clipY, w - 8, viewH)) {
                try {
                    switch (current.id) {
                        case "particles" -> ParticlesTabHelper.renderRows(s, poseStackOrGraphics, font, rowX, startY, rowW, rowH, rowGap, clipY, viewH, mouseX, mouseY, tabAlpha);
                        case "world" -> WorldTabHelper.renderRows(s, poseStackOrGraphics, font, rowX, startY, rowW, rowH, rowGap, clipY, viewH, mouseX, mouseY, tabAlpha);
                        case "system" -> SystemTabHelper.renderRows(s, poseStackOrGraphics, font, rowX, startY, rowW, rowGap, clipY, viewH, mouseX, mouseY, tabAlpha);
                        case "rewards" -> RewardsTabHelper.renderRows(s, poseStackOrGraphics, font, rowX, startY, rowW, rowGap, clipY, viewH, mouseX, mouseY, tabAlpha);
                        case "links" -> LinksTabHelper.renderRows(s, poseStackOrGraphics, font, rowX, startY, rowW, rowH, rowGap, clipY, viewH, mouseX, mouseY, tabAlpha);
                    }
                } finally {
                    disableGuiScissor(poseStackOrGraphics);
                }
            }

            ConfigScreenRowWidgets.renderCustomScrollbar(s, poseStackOrGraphics, scrollbarTrackX, clipY, scrollbarW, viewH, s.scrollOffset, s.maxScroll, mouseX, mouseY, tabAlpha);
        }
    }

    private static int calculateTotalContentHeight(BuildScapeConfigScreen s, String tabId, int contentW, int rowH, int gap) {
        if ("items".equals(tabId)) {
            if (s.itemsSubTab == 0) {
                int slotSize = 20;
                int slotGap = 2;
                int step = slotSize + slotGap;
                int cols = Math.max(1, contentW / step);
                List<Item> items = s.getFilteredItemsList();
                int rows = (int) Math.ceil((double) items.size() / cols);
                return rows * step + 6;
            } else {
                List<String> tags = s.getFilteredTagsList();
                int tagRowH = 22;
                int tagRowGap = 2;
                return tags.size() * (tagRowH + tagRowGap) + 6;
            }
        }
        if ("world".equals(tabId)) {
            int rows = 15;
            return 28 + rows * (rowH + gap) + 6;
        }
        if ("rewards".equals(tabId)) {
            return RewardsTabHelper.calculateContentHeight(gap);
        }
        int count = switch (tabId) {
            case "particles" -> 12;
            case "system" -> 0;
            case "links" -> LinksTabHelper.LINKS.size();
            default -> 0;
        };
        return "system".equals(tabId) ? calculateSystemContentHeight(gap) + 6 : count * (rowH + gap) + 6;
    }
}
