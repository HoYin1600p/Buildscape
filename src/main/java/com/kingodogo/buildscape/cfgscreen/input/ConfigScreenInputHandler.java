package com.kingodogo.buildscape.cfgscreen.input;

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
import com.kingodogo.buildscape.client.screen.ConfigThemes;
import com.kingodogo.buildscape.config.BuildscapeClientConfig;
import com.kingodogo.buildscape.network.ClaimCodeCommandPacket;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.Minecraft;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Mouse, scroll, and keyboard input handling for {@link BuildScapeConfigScreen}.
 */
public final class ConfigScreenInputHandler {

    private ConfigScreenInputHandler() {}

    public static boolean mouseClicked(BuildScapeConfigScreen s, double mouseX, double mouseY, int button) {
        if (s.isClosing || (s.isOpening && s.openProgress < 0.2f)) return true;

        float uiScale = s.getGuiUiScale();
        if (Math.abs(uiScale - 1.0f) > 0.001f) {
            mouseX /= uiScale;
            mouseY /= uiScale;
        }

        if (s.showColorModal) {
            return ColorPickerModalHelper.handleClick(s, mouseX, mouseY);
        }

        SidePanelLayout layout = s.calculateLayout();
        int panelX = layout.panelX;
        int panelY = layout.panelY;
        int panelW = layout.panelW;
        int panelH = layout.panelH;

        int headerH = 24;
        int headerX = panelX + 7;
        int headerY = panelY + 7;
        int headerW = panelW - 14;

        if (UniversalSearchHelper.handleClick(s, mouseX, mouseY, Minecraft.getInstance().font, headerX, headerY, headerW, panelX)) {
            return true;
        }

        if (s.sidePanelProgress > 0.05f && s.sidePanelType != SidePanelType.NONE && !s.isSidePanelClosing) {
            int activeLeft = Math.max(layout.sidePanelX, layout.frameRight - 2);
            if (mouseX >= activeLeft && mouseX <= layout.sidePanelX + layout.sidePanelW
                    && mouseY >= layout.sidePanelY && mouseY <= layout.sidePanelY + layout.sidePanelH) {
                if (SidePanelHelper.handleClick(s, mouseX, mouseY, button,
                        layout.sidePanelX, layout.sidePanelY, layout.sidePanelW, layout.sidePanelH)) {
                    return true;
                }
            }
        }

        int closeBtnSize = 14;
        int closeBtnX = headerX + headerW - closeBtnSize - 5;
        int closeBtnY = headerY + 5;
        if (mouseX >= closeBtnX && mouseX <= closeBtnX + closeBtnSize && mouseY >= closeBtnY && mouseY <= closeBtnY + closeBtnSize) {
            s.startClosing();
            return true;
        }

        int toggleXPos = themeToggleX(Minecraft.getInstance().font, headerX, headerW);
        int themeToggleY = headerY + 4;
        if (mouseX >= toggleXPos && mouseX <= toggleXPos + 44 && mouseY >= themeToggleY && mouseY <= themeToggleY + 16) {
            applyTheme(currentTheme.isLight() ? ConfigThemes.getDarkVariant(currentTheme) : ConfigThemes.getLightVariant(currentTheme));
            return true;
        }

        int navW = (int) Math.round(30 + 76 * s.navAnimProgress);
        int navX = panelX + 7;
        int navY = headerY + headerH + 5;
        int navH = panelH - headerH - 19;

        int toggleH = 16;
        int toggleW = navW - 6;
        int toggleX = navX + 3;
        int toggleY = navY + navH - toggleH - 3;
        if (mouseX >= toggleX && mouseX <= toggleX + toggleW && mouseY >= toggleY && mouseY <= toggleY + toggleH) {
            s.toggleNavExpansion();
            return true;
        }

        int tabH = 26;
        int tabGap = 3;
        int startY = navY + 4;
        for (int i = 0; i < s.navItems.size(); i++) {
            int tabY = startY + i * (tabH + tabGap);
            int tabW = navW - 6;
            int tabX = navX + 3;
            if (mouseX >= tabX && mouseX <= tabX + tabW && mouseY >= tabY && mouseY <= tabY + tabH) {
                if (s.selectedTabIndex != i) {
                    s.selectTab(i);
                }
                return true;
            }
        }

        int contentX = navX + navW + 5;
        int contentY = navY;
        int contentW = (panelX + panelW - 7) - contentX;
        int contentH = navH;

        int catHeaderH = 30;

        if (s.maxScroll > 0 && s.currentScrollbarTrackW > 0) {
            int pad = 3;
            if (mouseX >= s.currentScrollbarTrackX - pad && mouseX <= s.currentScrollbarTrackX + s.currentScrollbarTrackW + pad &&
                    mouseY >= s.currentScrollbarTrackY && mouseY <= s.currentScrollbarTrackY + s.currentScrollbarTrackH) {
                int thumbY = s.currentScrollbarTrackY + (int) ((s.scrollOffset / s.maxScroll) * (s.currentScrollbarTrackH - s.currentScrollbarThumbH));
                if (mouseY >= thumbY && mouseY <= thumbY + s.currentScrollbarThumbH) {
                    s.isDraggingScrollbar = true;
                    s.scrollDragStartY = mouseY;
                    s.scrollDragStartOffset = s.scrollOffset;
                } else if (mouseY < thumbY) {
                    s.targetScrollOffset = Math.max(0, s.targetScrollOffset - s.currentScrollbarTrackH * 0.75);
                } else {
                    s.targetScrollOffset = Math.min(s.maxScroll, s.targetScrollOffset + s.currentScrollbarTrackH * 0.75);
                }
                return true;
            }
        }

        if (mouseX >= contentX && mouseX <= contentX + contentW && mouseY >= contentY && mouseY <= contentY + contentH) {
            if (handleContentClick(s, mouseX, mouseY, button, contentX, contentY, contentW, contentH, catHeaderH)) {
                return true;
            }
        }

        if (s.activeTab != null && s.activeTab.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        return false;
    }

    public static boolean handleContentClick(BuildScapeConfigScreen s, double mouseX, double mouseY, int button,
                                             int contentX, int contentY, int contentW, int contentH, int catHeaderH) {
        NavItem current = s.navItems.get(s.selectedTabIndex);

        switch (current.id) {
            case "items" -> {
                if (ItemsAndTagsTabHelper.handleClick(s, mouseX, mouseY, button, contentX, contentY, contentW, contentH, catHeaderH)) {
                    return true;
                }
            }
            case "pillars" -> {
                return PillarsTabHelper.handleClick(s, mouseX, mouseY, button, contentX, contentY, contentW, contentH, catHeaderH);
            }
            default -> {
                int viewY = contentY + catHeaderH + 4;
                int viewH = contentH - catHeaderH - 8;
                int scrollbarW = 6;
                int scrollbarTrackX = contentX + contentW - scrollbarW - 5;
                int rowW = (scrollbarTrackX - 6) - (contentX + 6);
                int rowX = contentX + 6;
                int startY = viewY + 2 - (int) s.scrollOffset;
                int h = 26;
                int gap = 3;

                switch (current.id) {
                    case "particles" -> {
                        if (ParticlesTabHelper.handleClick(s, mouseX, mouseY, rowX, startY, rowW, h, gap, viewY, viewH)) {
                            return true;
                        }
                    }
                    case "world" -> {
                        if (WorldTabHelper.handleClick(s, mouseX, mouseY, rowX, startY, rowW, h, gap, viewY, viewH)) {
                            return true;
                        }
                    }
                    case "links" -> {
                        if (LinksTabHelper.handleClick(mouseX, mouseY, rowX, startY, rowW, h, gap, viewY, viewH)) {
                            return true;
                        }
                    }
                    case "system" -> {
                        if (SystemTabHelper.handleClick(s, mouseX, mouseY, rowX, startY, rowW, gap, viewY, viewH)) {
                            return true;
                        }
                    }
                    case "rewards" -> {
                        if (RewardsTabHelper.handleClick(s, mouseX, mouseY, rowX, startY, rowW, viewY, viewH)) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    public static boolean mouseReleased(BuildScapeConfigScreen s, double mouseX, double mouseY, int button) {
        float uiScale = s.getGuiUiScale();
        if (Math.abs(uiScale - 1.0f) > 0.001f) {
            mouseX /= uiScale;
            mouseY /= uiScale;
        }
        s.isDraggingScrollbar = false;
        s.draggingGradient = false;
        s.draggingHue = false;
        if (s.draggingPreviewOpacity) {
            s.draggingPreviewOpacity = false;
            BuildscapeClientConfig.get().save();
        }
        if (s.activeTab != null && s.activeTab.mouseReleased(mouseX, mouseY, button)) {
            return true;
        }
        return false;
    }

    public static boolean mouseDragged(BuildScapeConfigScreen s, double mouseX, double mouseY, int button,
                                       double dragX, double dragY) {
        float uiScale = s.getGuiUiScale();
        if (Math.abs(uiScale - 1.0f) > 0.001f) {
            mouseX /= uiScale;
            mouseY /= uiScale;
            dragX /= uiScale;
            dragY /= uiScale;
        }

        if (s.draggingPreviewOpacity && s.previewOpacitySliderW > 0) {
            int pct = Math.max(0, Math.min(100, (int) Math.round(((mouseX - s.previewOpacitySliderX) / (double) s.previewOpacitySliderW) * 100.0)));
            BuildscapeClientConfig.get().setPlacementPreviewOpacity(pct);
            return true;
        }

        if (s.isDraggingScrollbar && s.maxScroll > 0) {
            int trackH = s.currentScrollbarTrackH;
            int thumbH = s.currentScrollbarThumbH;
            int usableTrack = trackH - thumbH;
            if (usableTrack > 0) {
                double deltaThumb = mouseY - s.scrollDragStartY;
                double newOffset = s.scrollDragStartOffset + (deltaThumb / (double) usableTrack) * s.maxScroll;
                s.targetScrollOffset = Math.max(0, Math.min(s.maxScroll, newOffset));
                s.scrollOffset = s.targetScrollOffset;
            }
            return true;
        }

        int effW = s.getEffectiveWidth();
        int effH = s.getEffectiveHeight();

        if (s.sidePanelType == SidePanelType.COLOR_PICKER && s.sidePanelProgress > 0.05f) {
            SidePanelLayout layout = s.calculateLayout();
            // Too narrow while sliding in: the gradient width would be zero or negative.
            if (layout.sidePanelW < 60) return false;
            SidePanelContentGeometry geometry = calculateSidePanelContentGeometry(
                    layout.sidePanelX, layout.sidePanelY, layout.sidePanelW, layout.sidePanelH);
            int sContentX = geometry.contentX();
            int sContentY = geometry.contentY();
            int sContentW = geometry.contentWidth();

            int pad = 6;
            int hueW = 14;
            int gradW = sContentW - pad * 3 - hueW;
            int gradH = 82;
            int gradX = sContentX + pad;
            int gradY = sContentY + pad;
            int hueY = gradY;
            int hueH = gradH;

            if (gradW <= 0 || gradH <= 0) return false;

            if (s.draggingGradient) {
                s.pickerSat = Math.max(0.0f, Math.min(1.0f, (float) (mouseX - gradX) / gradW));
                s.pickerBri = Math.max(0.0f, Math.min(1.0f, 1.0f - ((float) (mouseY - gradY) / gradH)));
                return true;
            }
            if (s.draggingHue) {
                s.pickerHue = Math.max(0.0f, Math.min(360.0f, ((float) (mouseY - hueY) / hueH) * 360.0f));
                return true;
            }
        }

        if (s.showColorModal) {
            int modalW = 340;
            int modalH = 196;
            int modalX = (effW - modalW) / 2;
            int modalY = (effH - modalH) / 2;
            int headH = 24;

            int gradBoxX = modalX + 16;
            int gradBoxY = modalY + headH + 12;
            int gradBoxW = 110;
            int gradBoxH = 88;

            if (s.draggingGradient) {
                s.pickerSat = (float) Math.max(0.0, Math.min(1.0, (mouseX - gradBoxX) / (double) gradBoxW));
                s.pickerBri = (float) Math.max(0.0, Math.min(1.0, 1.0 - (mouseY - gradBoxY) / (double) gradBoxH));
                return true;
            }

            int hueY = gradBoxY;
            int hueH = gradBoxH;
            if (s.draggingHue) {
                s.pickerHue = (float) Math.max(0.0, Math.min(360.0, ((mouseY - hueY) / (double) hueH) * 360.0));
                return true;
            }
        }

        if (s.activeTab != null && s.activeTab.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        return false;
    }

    public static boolean mouseScrolled(BuildScapeConfigScreen s, double mouseX, double mouseY, double delta) {
        if (s.showColorModal) return true;

        float uiScale = s.getGuiUiScale();
        if (Math.abs(uiScale - 1.0f) > 0.001f) {
            mouseX /= uiScale;
            mouseY /= uiScale;
        }

        if (s.universalSearchOpen) {
            SidePanelLayout layout = s.calculateLayout();
            int headerX = layout.panelX + 7;
            int headerY = layout.panelY + 7;
            int headerW = layout.panelW - 14;
            if (UniversalSearchHelper.handleScroll(s, mouseX, mouseY, delta, Minecraft.getInstance().font,
                    headerX, headerY, headerW, layout.panelX)) {
                return true;
            }
        }

        if (s.sidePanelProgress > 0.05f && s.sidePanelType != SidePanelType.NONE) {
            SidePanelLayout layout = s.calculateLayout();
            int activeLeft = Math.max(layout.sidePanelX, layout.frameRight - 2);
            if (mouseX >= activeLeft && mouseX <= layout.sidePanelX + layout.sidePanelW
                    && mouseY >= layout.sidePanelY && mouseY <= layout.sidePanelY + layout.sidePanelH) {
                if (s.sidePanelMaxScroll > 0) {
                    s.sidePanelScrollOffset = Math.max(0, Math.min(s.sidePanelMaxScroll, s.sidePanelScrollOffset - (int) (delta * 16.0)));
                    return true;
                }
            }
        }

        if (s.maxScroll > 0) {
            s.targetScrollOffset = Math.max(0, Math.min(s.maxScroll, s.targetScrollOffset - delta * 24.0));
            return true;
        }
        if (s.activeTab != null && s.activeTab.mouseScrolled(mouseX, mouseY, delta)) {
            return true;
        }
        return false;
    }

    public static boolean keyPressed(BuildScapeConfigScreen s, int keyCode, int scanCode, int modifiers) {
        if (s.universalSearchOpen) {
            return UniversalSearchHelper.handleKeyPressed(s, keyCode, modifiers);
        }
        boolean ctrlGlobal = (modifiers & 2) != 0 || Services.PLATFORM.hasControlDown();
        if (ctrlGlobal && !s.showColorModal && (keyCode == 75 || (keyCode == 70 && s.selectedTabIndex != 0))) {
            UniversalSearchHelper.open(s);
            return true;
        }
        if (s.hexColorFocused) {
            if (ctrlGlobal && keyCode == 65) {
                s.hexColorSelected = true;
                return true;
            }
            if (ctrlGlobal && keyCode == 86) {
                String clipboard = Services.PLATFORM.getClipboardText();
                String candidate = clipboard == null ? "" : clipboard.trim();
                if (parseHexColor(candidate) >= 0) {
                    int rgb = parseHexColor(candidate);
                    s.hexColorInput = String.format("#%06X", rgb);
                    s.hexColorSelected = false;
                    ColorPickerModalHelper.applyHexColorInput(s);
                }
                return true;
            }
            if (keyCode == 259) {
                if (s.hexColorSelected) {
                    s.hexColorInput = "";
                    s.hexColorSelected = false;
                } else if (!s.hexColorInput.isEmpty()) {
                    s.hexColorInput = s.hexColorInput.substring(0, s.hexColorInput.length() - 1);
                }
                return true;
            }
            if (keyCode == 257 || keyCode == 335) {
                if (ColorPickerModalHelper.applyHexColorInput(s)) {
                    s.hexColorFocused = false;
                    s.hexColorSelected = false;
                }
                return true;
            }
            if (keyCode == 256) {
                s.hexColorInput = ColorPickerModalHelper.currentPickerHex(s);
                s.hexColorFocused = false;
                s.hexColorSelected = false;
                return true;
            }
        }
        if (s.rewardCodeFocused) {
            boolean ctrl = (modifiers & 2) != 0 || Services.PLATFORM.hasControlDown();
            if (ctrl && keyCode == 65) { // Ctrl+A
                s.rewardCodeSelected = true;
                return true;
            }
            if (ctrl && keyCode == 67) { // Ctrl+C
                if (s.rewardCodeInput != null && !s.rewardCodeInput.isEmpty()) {
                    Minecraft.getInstance().keyboardHandler.setClipboard(s.rewardCodeInput);
                }
                return true;
            }
            if (ctrl && keyCode == 88) { // Ctrl+X
                if (s.rewardCodeInput != null && !s.rewardCodeInput.isEmpty()) {
                    Minecraft.getInstance().keyboardHandler.setClipboard(s.rewardCodeInput);
                    s.rewardCodeUndo = s.rewardCodeInput;
                    s.rewardCodeInput = "";
                    s.rewardCodeSelected = false;
                }
                return true;
            }
            if (ctrl && keyCode == 86) { // Ctrl+V
                String clipboard = Services.PLATFORM.getClipboardText();
                String paste = clipboard == null ? "" : clipboard.replaceAll("[\\r\\n]+", "").trim();
                s.rewardCodeUndo = s.rewardCodeInput == null ? "" : s.rewardCodeInput;
                String base = s.rewardCodeSelected ? "" : s.rewardCodeUndo;
                String combined = base + paste;
                s.rewardCodeInput = combined.length() > ClaimCodeCommandPacket.MAX_CODE_LENGTH
                        ? combined.substring(0, ClaimCodeCommandPacket.MAX_CODE_LENGTH) : combined;
                s.rewardCodeSelected = false;
                return true;
            }
            if (ctrl && keyCode == 90) { // Ctrl+Z
                String prev = s.rewardCodeInput == null ? "" : s.rewardCodeInput;
                s.rewardCodeInput = s.rewardCodeUndo == null ? "" : s.rewardCodeUndo;
                s.rewardCodeUndo = prev;
                s.rewardCodeSelected = false;
                return true;
            }
            if (keyCode == 259 || keyCode == 261) {
                if (s.rewardCodeSelected) {
                    s.rewardCodeUndo = s.rewardCodeInput == null ? "" : s.rewardCodeInput;
                    s.rewardCodeInput = "";
                    s.rewardCodeSelected = false;
                } else if (s.rewardCodeInput != null && !s.rewardCodeInput.isEmpty()) {
                    s.rewardCodeUndo = s.rewardCodeInput;
                    s.rewardCodeInput = s.rewardCodeInput.substring(0, s.rewardCodeInput.length() - 1);
                }
                return true;
            }
            if (keyCode == 257 || keyCode == 335) {
                RewardsTabHelper.submitClaim(s);
                return true;
            }
            if (keyCode == 256) {
                s.rewardCodeFocused = false;
                s.rewardCodeSelected = false;
                return true;
            }
            if (keyCode == 258) {
                // Allow Tab to leave the reward code box so keyboard navigation is not trapped.
                s.rewardCodeFocused = false;
                s.rewardCodeSelected = false;
            } else if (keyCode == 263 || keyCode == 262) {
                return true;
            }
        }
        if (s.presetNameFocused) {
            if (ctrlGlobal && keyCode == 65) {
                s.presetNameSelected = true;
                return true;
            }
            if (ctrlGlobal && keyCode == 86) {
                s.presetNameInput = applyPresetNamePaste(s.presetNameInput, s.presetNameSelected, Services.PLATFORM.getClipboardText());
                s.presetNameSelected = false;
                return true;
            }
            if (keyCode == 259) {
                s.presetNameInput = applyPresetNameBackspace(s.presetNameInput, s.presetNameSelected);
                s.presetNameSelected = false;
                return true;
            }
            if (keyCode == 257 || keyCode == 335) {
                if (!s.requireConfigModificationAccess()) return true;
                SidePanelHelper.createPresetFromInput(s);
                return true;
            }
            if (keyCode == 256) {
                s.presetNameFocused = false;
                s.presetNameSelected = false;
                return true;
            }
        }
        if (s.focusedSearchField != 0) {
            if (ctrlGlobal && keyCode == 65) {
                s.searchTextSelected = true;
                return true;
            }
            if (keyCode == 259) {
                if (s.focusedSearchField == 1) {
                    s.itemSearchFilter = applySearchBackspace(s.itemSearchFilter, s.searchTextSelected);
                    s.itemsListDirty = true;
                } else if (s.focusedSearchField == 2) {
                    s.tagSearchFilter = applySearchBackspace(s.tagSearchFilter, s.searchTextSelected);
                    s.tagsListDirty = true;
                }
                s.searchTextSelected = false;
                s.resetSearchViewport();
                return true;
            }
            if (keyCode == 256 || keyCode == 257 || keyCode == 335) {
                s.focusedSearchField = 0;
                s.searchTextSelected = false;
                return true;
            }
        }
        if (ctrlGlobal && keyCode == 70 && s.selectedTabIndex == 0 && !s.showColorModal) {
            com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(s);
            s.focusedSearchField = s.itemsSubTab == 0 ? 1 : 2;
            return true;
        }
        if (s.showColorModal) {
            if (keyCode == 256) {
                s.showColorModal = false;
                s.draggingGradient = false;
                s.draggingHue = false;
                return true;
            }
            return true;
        }
        if (s.activeTab != null && s.activeTab.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (keyCode == 263 || keyCode == 262 || keyCode == 258) {
            if (s.focusedSearchField != 0 || s.presetNameFocused || s.rewardCodeFocused || s.showColorModal
                    || s.hexColorFocused) {
                return false;
            }
            int direction = keyCode == 263 ? -1 : 1;
            int nextTab = moveSelection(s.selectedTabIndex, direction, s.navItems.size());
            s.selectTab(nextTab);
            return true;
        }
        if (keyCode == 256) {
            if (s.sidePanelProgress > 0.05f && s.sidePanelType != SidePanelType.NONE) {
                if (s.returnSidePanelType == SidePanelType.PILLAR_DETAIL && s.sidePanelType == SidePanelType.COLOR_PICKER) {
                    s.openSidePanel(SidePanelType.PILLAR_DETAIL);
                } else {
                    if (s.sidePanelType == SidePanelType.PRESETS) {
                        BuildscapeClientConfig.get().setSidePanelExpanded(false);
                    }
                    s.closeSidePanel();
                }
                return true;
            }
            if (s.selectedPillarDetailId != null) {
                s.selectedPillarDetailId = null;
                return true;
            }
            s.startClosing();
            return true;
        }
        return false;
    }

    public static boolean charTyped(BuildScapeConfigScreen s, char codePoint, int modifiers) {
        if (s.universalSearchOpen) {
            return UniversalSearchHelper.handleCharTyped(s, codePoint);
        }
        if (s.hexColorFocused) {
            if (codePoint == '#' || Character.digit(codePoint, 16) >= 0) {
                String next = s.hexColorSelected ? "" : s.hexColorInput;
                if (next.length() < 7) {
                    s.hexColorInput = next + Character.toUpperCase(codePoint);
                    s.hexColorSelected = false;
                    if (parseHexColor(s.hexColorInput) >= 0) {
                        ColorPickerModalHelper.applyHexColorInput(s);
                    }
                }
            }
            return true;
        }
        boolean onRewardsTab = s.selectedTabIndex >= 0 && s.selectedTabIndex < s.navItems.size()
                && "rewards".equals(s.navItems.get(s.selectedTabIndex).id);
        if ((s.rewardCodeFocused || (onRewardsTab && !s.showColorModal && !s.presetNameFocused && s.focusedSearchField == 0))
                && !Character.isISOControl(codePoint)) {
            s.rewardCodeFocused = true;
            String cur = s.rewardCodeInput == null ? "" : s.rewardCodeInput;
            if (s.rewardCodeSelected) {
                s.rewardCodeUndo = cur;
            }
            String next = s.rewardCodeSelected ? "" : cur;
            if (next.length() < ClaimCodeCommandPacket.MAX_CODE_LENGTH) {
                s.rewardCodeInput = next + codePoint;
                s.rewardCodeSelected = false;
            }
            return true;
        }
        if (s.presetNameFocused && !Character.isISOControl(codePoint)) {
            String next = s.presetNameSelected ? "" : s.presetNameInput;
            if (next.length() < 32) {
                s.presetNameInput = next + codePoint;
                s.presetNameSelected = false;
            }
            return true;
        }
        if (s.focusedSearchField != 0 && !Character.isISOControl(codePoint)) {
            if (s.focusedSearchField == 1 && (s.searchTextSelected || s.itemSearchFilter.length() < 64)) {
                s.itemSearchFilter = applySearchCharacter(s.itemSearchFilter, s.searchTextSelected, codePoint);
                s.itemsListDirty = true;
            } else if (s.focusedSearchField == 2 && (s.searchTextSelected || s.tagSearchFilter.length() < 64)) {
                s.tagSearchFilter = applySearchCharacter(s.tagSearchFilter, s.searchTextSelected, codePoint);
                s.tagsListDirty = true;
            }
            s.searchTextSelected = false;
            s.resetSearchViewport();
            return true;
        }
        if (s.activeTab != null && s.activeTab.charTyped(codePoint, modifiers)) {
            return true;
        }
        return false;
    }
}
