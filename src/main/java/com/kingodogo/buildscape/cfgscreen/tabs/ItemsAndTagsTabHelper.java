package com.kingodogo.buildscape.cfgscreen.tabs;

import com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenRowWidgets;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.config.BuildscapeClientConfig;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Renders and handles clicks for the Items & Tags tab of {@link BuildScapeConfigScreen}.
 */
public final class ItemsAndTagsTabHelper {

    private ItemsAndTagsTabHelper() {}

    public static void render(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                              int x, int y, int w, int h, int catHeaderH,
                              int mouseX, int mouseY, float alpha) {
        PillarParticleConfig cfg = PillarParticleConfig.get();

        int curY = y + catHeaderH + 4;

        int row1H = 18;
        int subBtnW = (w - 16) / 2;
        int subBtnH = 15;
        int subY = curY + 1;

        int sub0X = x + 6;
        boolean isSub0 = (s.itemsSubTab == 0);
        boolean hoverSub0 = mouseX >= sub0X && mouseX <= sub0X + subBtnW && mouseY >= subY && mouseY <= subY + subBtnH;
        drawBeveledButton(poseStackOrGraphics, sub0X, subY, subBtnW, subBtnH, isSub0 ? COLOR_BTN_BG_ACTIVE : COLOR_BTN_BG, hoverSub0, isSub0, alpha);
        String sub0Label = "Display Items (" + s.cachedActiveItems.size() + ")";
        int sub0Start = sub0X + (subBtnW - font.width(sub0Label) - 16) / 2;
        Services.PLATFORM.blitTinted(poseStackOrGraphics, uiIcon("subtab_items"), sub0Start, subY + 1,
                12, 12, 16, 16, applyAlpha(isSub0 ? COLOR_TEXT_WHITE : COLOR_TEXT_MUTED, alpha));
        drawText(poseStackOrGraphics, font, sub0Label, sub0Start + 16, subY + 3, applyAlpha(isSub0 ? COLOR_TEXT_WHITE : COLOR_TEXT_MUTED, alpha));

        int sub1X = sub0X + subBtnW + 4;
        boolean isSub1 = (s.itemsSubTab == 1);
        boolean hoverSub1 = mouseX >= sub1X && mouseX <= sub1X + subBtnW && mouseY >= subY && mouseY <= subY + subBtnH;
        drawBeveledButton(poseStackOrGraphics, sub1X, subY, subBtnW, subBtnH, isSub1 ? COLOR_BTN_BG_ACTIVE : COLOR_BTN_BG, hoverSub1, isSub1, alpha);
        String sub1Label = "Display Tags (" + s.cachedActiveTags.size() + ")";
        int sub1Start = sub1X + (subBtnW - font.width(sub1Label) - 16) / 2;
        Services.PLATFORM.blitTinted(poseStackOrGraphics, uiIcon("subtab_tags"), sub1Start, subY + 1,
                12, 12, 16, 16, applyAlpha(isSub1 ? COLOR_TEXT_WHITE : COLOR_TEXT_MUTED, alpha));
        drawText(poseStackOrGraphics, font, sub1Label, sub1Start + 16, subY + 3, applyAlpha(isSub1 ? COLOR_TEXT_WHITE : COLOR_TEXT_MUTED, alpha));

        curY += row1H + 2;

        int bar2H = 16;
        int pillH = getItemToolbarControlHeight();
        int pillY = curY + 1;
        int toolbarX = x + 6;
        int toolbarAvailableW = Math.max(120, w - 18);
        ItemToolbarGeometry toolbar = calculateItemToolbarGeometry(toolbarAvailableW);
        int pillW = toolbar.filterWidth();
        List<String> filterLabels = getCompactFilterLabels();
        for (int f = 0; f < 3; f++) {
            int px = toolbarX + f * (pillW + toolbar.gap());
            boolean isF = (s.itemsSubTab == 0 ? s.itemFilterMode : s.tagFilterMode) == f;
            boolean hoverPill = mouseX >= px && mouseX <= px + pillW && mouseY >= pillY && mouseY <= pillY + pillH;
            drawBeveledButton(poseStackOrGraphics, px, pillY, pillW, pillH, isF ? COLOR_BTN_BG_ACTIVE : COLOR_BTN_BG, hoverPill, isF, alpha);
            drawCenteredText(poseStackOrGraphics, font, trimTextToWidth(font, filterLabels.get(f), pillW - 4, false), px + pillW / 2, pillY + 3,
                    applyAlpha(isF ? COLOR_TEXT_WHITE : (hoverPill ? COLOR_TEXT_SILVER : COLOR_TEXT_MUTED), alpha));
        }

        int searchX = toolbarX + 3 * (pillW + toolbar.gap());
        int searchW = toolbar.searchWidth();
        int namespaceW = toolbar.namespaceWidth();
        int searchY = pillY;
        int searchH = getItemToolbarControlHeight();
        boolean itemSearch = s.itemsSubTab == 0;
        String searchValue = itemSearch ? s.itemSearchFilter : s.tagSearchFilter;
        boolean searchFocused = s.focusedSearchField == (itemSearch ? 1 : 2);
        drawBeveledButton(poseStackOrGraphics, searchX, searchY, searchW, searchH, COLOR_SLOT_BG, false, searchFocused, alpha);
        if (searchFocused) {
            drawBorder(poseStackOrGraphics, searchX, searchY, searchW, searchH, applyAlpha(COLOR_ACCENT, alpha));
            drawBorder(poseStackOrGraphics, searchX + 1, searchY + 1, Math.max(1, searchW - 2), Math.max(1, searchH - 2),
                    applyAlpha(COLOR_ACCENT_GLOW, alpha * 0.65F));
        }
        boolean caretVisible = searchFocused && (System.currentTimeMillis() / 450L) % 2L == 0L;
        String searchText = searchValue.isEmpty()
                ? (searchFocused ? "Type to search..." : "Search " + (itemSearch ? "items" : "tags") + "...")
                : searchValue + (caretVisible ? "|" : "");
        searchText = trimTextToWidth(font, searchText, Math.max(1, searchW - 10), !searchValue.isEmpty());
        if (searchFocused && s.searchTextSelected && !searchValue.isEmpty()) {
            int selectedWidth = Math.min(searchW - 8, font.width(trimTextToWidth(font, searchValue, Math.max(1, searchW - 10), true)));
            Services.PLATFORM.fill(poseStackOrGraphics, searchX + 4, searchY + 3, searchX + 5 + selectedWidth,
                    searchY + searchH - 2, applyAlpha(COLOR_ACCENT, alpha * 0.45F));
        }
        drawText(poseStackOrGraphics, font, searchText, searchX + 5, searchY + 4,
                applyAlpha(searchFocused ? COLOR_TEXT_WHITE : searchValue.isEmpty() ? COLOR_TEXT_MUTED : COLOR_TEXT_SILVER, alpha));

        List<String> namespaces = itemSearch ? s.availableModNamespaces : s.availableTagNamespaces;
        int namespaceIndex = itemSearch ? s.itemSearchNamespaceIndex : s.tagSearchNamespaceIndex;
        String namespaceLabel = getNamespaceSelectorLabel(namespaceIndex, namespaces);
        namespaceLabel = trimTextToWidth(font, namespaceLabel, Math.max(1, namespaceW - 8), false);
        int namespaceX = searchX + searchW + toolbar.gap();
        boolean namespaceHover = mouseX >= namespaceX && mouseX <= namespaceX + namespaceW && mouseY >= searchY && mouseY <= searchY + searchH;
        drawBeveledButton(poseStackOrGraphics, namespaceX, searchY, namespaceW, searchH, COLOR_BTN_BG, namespaceHover, namespaceIndex >= 0, alpha);
        drawCenteredText(poseStackOrGraphics, font, namespaceLabel, namespaceX + namespaceW / 2, searchY + 4,
                applyAlpha(namespaceHover ? COLOR_TEXT_WHITE : COLOR_TEXT_MUTED, alpha));

        curY += bar2H + 3;

        int transitionDuration = getTabTransitionAnimMs();
        float contentTransitionAlpha = s.itemContentTransitioning
                ? calculateItemContentTransitionAlpha(System.currentTimeMillis(), s.itemContentTransitionStartTime, transitionDuration) : 1.0F;
        if (contentTransitionAlpha >= 1.0F) s.itemContentTransitioning = false;
        int viewportY = curY + (s.itemContentTransitioning ? Math.round((1.0F - contentTransitionAlpha) * 4.0F) : 0);
        alpha *= contentTransitionAlpha;
        int viewportH = (y + h - 6) - viewportY;

        int scrollbarW = 6;
        int scrollbarTrackX = x + w - scrollbarW - 5;
        int availGridW = (scrollbarTrackX - 6) - (x + 6);

        ItemStack hoveredStack = null;
        boolean hoveredIsActive = false;

        if (s.itemsSubTab == 0) {
            List<Item> itemsToDisplay = s.getFilteredItemsList();
            int slotSize = 20;
            int slotGap = 2;
            int step = slotSize + slotGap;
            int cols = Math.max(1, availGridW / step);
            int totalGridW = cols * step - slotGap;
            int gridStartX = x + 6 + (availGridW - totalGridW) / 2;

            int rows = (int) Math.ceil((double) itemsToDisplay.size() / cols);
            int totalContentHeight = rows * step + 6;
            s.maxScroll = Math.max(0, totalContentHeight - viewportH);
            s.scrollOffset = Math.max(0, Math.min(s.maxScroll, s.scrollOffset));

            int startY = viewportY + 2 - (int) s.scrollOffset;

            if (enableGuiScissor(poseStackOrGraphics, x + 4, viewportY, w - 8, viewportH)) {
                try {
                    int startRow = Math.max(0, (int) (s.scrollOffset / step));
                    int endRow = Math.min(rows, (int) ((s.scrollOffset + viewportH) / step) + 1);

                    for (int r = startRow; r < endRow; r++) {
                        for (int c = 0; c < cols; c++) {
                            int index = r * cols + c;
                            if (index >= itemsToDisplay.size()) break;

                            int slotX = gridStartX + c * step;
                            int slotY = startY + r * step;

                            if (slotY + slotSize < viewportY || slotY > viewportY + viewportH) {
                                continue;
                            }

                            Item item = itemsToDisplay.get(index);
                            boolean isSelected = s.cachedActiveItems.contains(item);

                            boolean hover = mouseX >= slotX && mouseX <= slotX + slotSize && mouseY >= slotY && mouseY <= slotY + slotSize &&
                                    mouseY >= viewportY && mouseY <= viewportY + viewportH;

                            int bg = isSelected ? COLOR_TOGGLE_ON_BG : (hover ? COLOR_SLOT_BG_HOVER : COLOR_SLOT_BG);
                            int topLeft;
                            int bottomRight;
                            if (isSelected) {
                                topLeft = applyAlpha(hover ? 0xFF86EFAC : 0xFF4ADE80, alpha);
                                bottomRight = applyAlpha(0xFF14532D, alpha);
                            } else if (hover) {
                                topLeft = applyAlpha(COLOR_BEVEL_HIGHLIGHT, alpha);
                                bottomRight = applyAlpha(COLOR_BEVEL_SHADOW, alpha);
                            } else {
                                topLeft = applyAlpha(COLOR_BEVEL_SHADOW, alpha);
                                bottomRight = applyAlpha(COLOR_SLOT_BORDER, alpha);
                            }
                            Services.PLATFORM.fill(poseStackOrGraphics, slotX, slotY, slotX + slotSize, slotY + slotSize, bottomRight);
                            Services.PLATFORM.fill(poseStackOrGraphics, slotX, slotY, slotX + slotSize - 1, slotY + slotSize - 1, topLeft);
                            Services.PLATFORM.fill(poseStackOrGraphics, slotX + 1, slotY + 1, slotX + slotSize - 1, slotY + slotSize - 1, applyAlpha(bg, alpha));

                            // A null result is not cached, so the icon appears once a world has bound the item.
                            ItemStack stack = s.itemStackCache.computeIfAbsent(item,
                                    i -> Services.PLATFORM.areItemComponentsBound(i) ? new ItemStack(i) : null);
                            if (stack == null) continue;
                            Services.PLATFORM.renderScaledGuiItem(poseStackOrGraphics, stack, slotX + 2, slotY + 2, s.getGuiUiScale());

                            if (hover) {
                                hoveredStack = stack;
                                hoveredIsActive = isSelected;
                            }
                        }
                    }
                } finally {
                    disableGuiScissor(poseStackOrGraphics);
                }
            }

            ConfigScreenRowWidgets.renderCustomScrollbar(s, poseStackOrGraphics, scrollbarTrackX, viewportY, scrollbarW, viewportH, s.scrollOffset, s.maxScroll, mouseX, mouseY, alpha);

            if (hoveredStack != null) {
                List<Component> tooltip = new ArrayList<>();
                tooltip.add(hoveredStack.getHoverName());
                tooltip.add(ComponentHelper.literal(hoveredIsActive ? "§a[Active Display Item - Click to Remove]" : "§7[Click to Add as Display Item]"));
                s.deferredTooltip = tooltip;
                s.deferredTooltipX = s.rawMouseX + 12;
                s.deferredTooltipY = s.rawMouseY;
            }
        } else {
            List<String> tagsToDisplay = s.getFilteredTagsList();
            int tagRowH = 22;
            int tagRowGap = 2;
            int totalContentHeight = tagsToDisplay.size() * (tagRowH + tagRowGap) + 6;
            s.maxScroll = Math.max(0, totalContentHeight - viewportH);
            s.scrollOffset = Math.max(0, Math.min(s.maxScroll, s.scrollOffset));

            int startY = viewportY + 2 - (int) s.scrollOffset;
            int rowW = availGridW;
            int rowX = x + 6;

            if (enableGuiScissor(poseStackOrGraphics, x + 4, viewportY, w - 8, viewportH)) {
                try {
                    int firstTag = firstVisibleRow(viewportY, startY, tagRowH + tagRowGap);
                    int lastTag = endVisibleRow(viewportY, viewportH, startY, tagRowH + tagRowGap, tagsToDisplay.size());
                    for (int ti = firstTag; ti < lastTag; ti++) {
                        String tagId = tagsToDisplay.get(ti);
                        int rowY = startY + ti * (tagRowH + tagRowGap);
                        if (rowY + tagRowH < viewportY || rowY > viewportY + viewportH) continue;

                        boolean isActive = cfg.items.contains(tagId);
                        boolean hover = mouseX >= rowX && mouseX <= rowX + rowW && mouseY >= rowY && mouseY <= rowY + tagRowH &&
                                mouseY >= viewportY && mouseY <= viewportY + viewportH;

                        int rBg = isActive ? 0xFF142418 : (hover ? COLOR_ROW_BG_HOVER : COLOR_ROW_BG);
                        drawBeveledButton(poseStackOrGraphics, rowX, rowY, rowW, tagRowH, rBg, hover, isActive, alpha);

                        int emblemSize = 14;
                        int emblemX = rowX + 5;
                        int emblemY = rowY + (tagRowH - emblemSize) / 2;
                        int embCol = isActive ? (currentTheme.isLight() ? 0xFF15803D : 0xFF4ADE80) : COLOR_TEXT_SILVER;
                        drawBeveledButton(poseStackOrGraphics, emblemX, emblemY, emblemSize, emblemSize, isActive ? (currentTheme.isLight() ? 0xFFDCFCE7 : 0xFF1A3820) : COLOR_BTN_BG, false, isActive, alpha);
                        drawCenteredText(poseStackOrGraphics, font, "#", emblemX + emblemSize / 2, emblemY + 3, applyAlpha(embCol, alpha));

                        int textCol = isActive ? COLOR_TEXT_WHITE : (hover ? COLOR_TEXT_SILVER : COLOR_TEXT_MUTED);
                        drawText(poseStackOrGraphics, font, tagId, emblemX + emblemSize + 6, rowY + 7, applyAlpha(textCol, alpha));

                        int count = s.tagItemCounts.getOrDefault(tagId, 1);
                        String countStr = count + " items";
                        int countW = font.width(countStr) + 8;
                        int countX = rowX + rowW - countW - 52;
                        int countY = rowY + (tagRowH - 12) / 2;
                        drawBeveledButton(poseStackOrGraphics, countX, countY, countW, 12, COLOR_SLOT_BG, false, false, alpha);
                        drawCenteredText(poseStackOrGraphics, font, countStr, countX + countW / 2, countY + 2, applyAlpha(COLOR_TEXT_MUTED, alpha));

                        int tBtnW = 42;
                        int tBtnH = 14;
                        int tBtnX = rowX + rowW - tBtnW - 6;
                        int tBtnY = rowY + (tagRowH - tBtnH) / 2;
                        if (isActive) {
                            drawBeveledGreenButton(poseStackOrGraphics, tBtnX, tBtnY, tBtnW, tBtnH, hover, alpha);
                        } else {
                            drawBeveledButton(poseStackOrGraphics, tBtnX, tBtnY, tBtnW, tBtnH, COLOR_TOGGLE_OFF_BG, hover, false, alpha);
                        }
                        int tBtnTextCol = isActive ? (hover ? (currentTheme.isLight() ? 0xFF14532D : 0xFFFFFFFF) : COLOR_TOGGLE_ON_TEXT) : (hover ? (currentTheme.isLight() ? 0xFF1E293B : 0xFFFFFFFF) : COLOR_TOGGLE_OFF_TEXT);
                        drawCenteredText(poseStackOrGraphics, font, isActive ? "ON" : "OFF", tBtnX + tBtnW / 2, tBtnY + 3, applyAlpha(tBtnTextCol, alpha));

                        if (hover) {
                            List<Component> tooltip = new ArrayList<>();
                            tooltip.add(ComponentHelper.literal(tagId));
                            tooltip.add(ComponentHelper.literal(isActive ? "§a[Active Display Tag - Click to Remove]" : "§7[Click to Add as Display Tag]"));
                            s.deferredTooltip = tooltip;
                            s.deferredTooltipX = s.rawMouseX + 12;
                            s.deferredTooltipY = s.rawMouseY;
                        }
                    }
                } finally {
                    disableGuiScissor(poseStackOrGraphics);
                }
            }

            ConfigScreenRowWidgets.renderCustomScrollbar(s, poseStackOrGraphics, scrollbarTrackX, viewportY, scrollbarW, viewportH, s.scrollOffset, s.maxScroll, mouseX, mouseY, alpha);
        }
    }

    public static boolean handleClick(BuildScapeConfigScreen s, double mouseX, double mouseY, int button,
                                      int contentX, int contentY, int contentW, int contentH, int catHeaderH) {
        int presetBtnW = 32;
        int presetBtnH = 24;
        int presetBtnX = (contentX + contentW) - presetBtnW;
        int presetBtnY = contentY + (catHeaderH - presetBtnH) / 2;
        if (mouseX >= presetBtnX && mouseX <= presetBtnX + presetBtnW
                && mouseY >= presetBtnY && mouseY <= presetBtnY + presetBtnH
                && s.hasEditAccess(PillarParticleConfig.EditScope.LIMITED)) {
            boolean presetOpen = s.sidePanelProgress > 0.05f && s.sidePanelType == SidePanelType.PRESETS && !s.isSidePanelClosing;
            if (presetOpen) {
                s.closeSidePanel();
                try { BuildscapeClientConfig.get().setSidePanelExpanded(false); } catch (Exception ignored) {}
            } else {
                s.openSidePanel(SidePanelType.PRESETS);
            }
            return true;
        }

        PillarParticleConfig cfg = PillarParticleConfig.get();
        int curY = contentY + catHeaderH + 4;

        int row1H = 18;
        int subBtnW = (contentW - 16) / 2;
        int subBtnH = 15;
        int subY = curY + 1;

        int sub0X = contentX + 6;
        if (mouseX >= sub0X && mouseX <= sub0X + subBtnW && mouseY >= subY && mouseY <= subY + subBtnH) {
            com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(s);
            if (s.itemsSubTab != 0) {
                s.itemsSubTab = 0;
                s.itemsListDirty = true;
                s.startItemContentTransition();
            }
            s.resetSearchViewport();
            return true;
        }

        int sub1X = sub0X + subBtnW + 4;
        if (mouseX >= sub1X && mouseX <= sub1X + subBtnW && mouseY >= subY && mouseY <= subY + subBtnH) {
            com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(s);
            if (s.itemsSubTab != 1) {
                s.itemsSubTab = 1;
                s.tagsListDirty = true;
                s.loadRegisteredTags();
                s.startItemContentTransition();
            }
            s.resetSearchViewport();
            return true;
        }

        curY += row1H + 2;

        int bar2H = 16;
        int toolbarX = contentX + 6;
        ItemToolbarGeometry toolbar = calculateItemToolbarGeometry(Math.max(120, contentW - 18));
        int pillW = toolbar.filterWidth();
        int pillH = getItemToolbarControlHeight();
        int pillY = curY + 1;

        for (int f = 0; f < 3; f++) {
            int px = toolbarX + f * (pillW + toolbar.gap());
            if (mouseX >= px && mouseX <= px + pillW && mouseY >= pillY && mouseY <= pillY + pillH) {
                com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(s);
                if (s.itemsSubTab == 0) {
                    s.itemFilterMode = f;
                    s.itemsListDirty = true;
                } else {
                    s.tagFilterMode = f;
                    s.tagsListDirty = true;
                }
                s.startItemContentTransition();
                s.resetSearchViewport();
                return true;
            }
        }

        int searchX = toolbarX + 3 * (pillW + toolbar.gap());
        int searchW = toolbar.searchWidth();
        int namespaceW = toolbar.namespaceWidth();
        int searchY = pillY;
        int searchH = getItemToolbarControlHeight();
        if (mouseY >= searchY && mouseY <= searchY + searchH) {
            if (mouseX >= searchX && mouseX <= searchX + searchW) {
                com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(s);
                s.focusedSearchField = s.itemsSubTab == 0 ? 1 : 2;
                if (button == 1) {
                    s.clearActiveSearch();
                    return true;
                }
                long now = System.currentTimeMillis();
                if (s.lastSearchClickField == s.focusedSearchField && now - s.lastSearchClickTime <= 350L) {
                    s.searchTextSelected = true;
                } else {
                    s.searchTextSelected = false;
                }
                s.lastSearchClickField = s.focusedSearchField;
                s.lastSearchClickTime = now;
                return true;
            }
            int namespaceX = searchX + searchW + toolbar.gap();
            if (mouseX >= namespaceX && mouseX <= namespaceX + namespaceW) {
                List<String> namespaces = s.itemsSubTab == 0 ? s.availableModNamespaces : s.availableTagNamespaces;
                int currentIndex = s.itemsSubTab == 0 ? s.itemSearchNamespaceIndex : s.tagSearchNamespaceIndex;
                int direction = button == 1 || Services.PLATFORM.hasShiftDown() ? -1 : 1;
                int optionCount = namespaces.size() + 1;
                int option = (currentIndex + 1 + direction + optionCount) % optionCount;
                if (s.itemsSubTab == 0) {
                    s.itemSearchNamespaceIndex = option - 1;
                    s.itemsListDirty = true;
                } else {
                    s.tagSearchNamespaceIndex = option - 1;
                    s.tagsListDirty = true;
                }
                s.focusedSearchField = 0;
                s.searchTextSelected = false;
                s.startItemContentTransition();
                s.resetSearchViewport();
                return true;
            }
        }
        com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(s);
        curY += bar2H + 3;

        int viewportY = curY;
        int viewportH = (contentY + contentH - 6) - viewportY;

        if (mouseY >= viewportY && mouseY <= viewportY + viewportH) {
            int scrollbarW = 6;
            int scrollbarTrackX = contentX + contentW - scrollbarW - 5;
            int availGridW = (scrollbarTrackX - 6) - (contentX + 6);

            if (s.itemsSubTab == 0) {
                List<Item> itemsToDisplay = s.getFilteredItemsList();
                int slotSize = 20;
                int slotGap = 2;
                int step = slotSize + slotGap;
                int cols = Math.max(1, availGridW / step);
                int totalGridW = cols * step - slotGap;
                int gridStartX = contentX + 6 + (availGridW - totalGridW) / 2;

                int col = (int) (mouseX - gridStartX) / step;
                int row = (int) ((mouseY - (viewportY + 2 - (int) s.scrollOffset)) / step);

                if (col >= 0 && col < cols && row >= 0) {
                    int index = row * cols + col;
                    if (index < itemsToDisplay.size()) {
                        int slotX = gridStartX + col * step;
                        int slotY = viewportY + 2 - (int) s.scrollOffset + row * step;
                        if (mouseX >= slotX && mouseX <= slotX + slotSize && mouseY >= slotY && mouseY <= slotY + slotSize) {
                            if (!s.requireConfigModificationAccess()) return true;
                            if (!s.requireConfigFilesEditable(true, false)) return true;
                            Item item = itemsToDisplay.get(index);
                            CommonId cid = Services.PLATFORM.getItemId(item);
                            if (cid != null) {
                                String idStr = cid.toString();
                                if (cfg.items.contains(idStr)) {
                                    cfg.items.remove(idStr);
                                    s.cachedActiveItems.remove(item);
                                } else {
                                    cfg.items.add(idStr);
                                    s.cachedActiveItems.add(item);
                                }
                                s.persistServerConfig(cfg);
                                if (s.itemFilterMode == 2) {
                                    s.itemsListDirty = true;
                                }
                            }
                            return true;
                        }
                    }
                }
            } else {
                List<String> tagsToDisplay = s.getFilteredTagsList();
                int tagRowH = 22;
                int tagRowGap = 2;
                int startY = viewportY + 2 - (int) s.scrollOffset;
                int rowW = availGridW;
                int rowX = contentX + 6;

                int firstTag = firstVisibleRow(viewportY, startY, tagRowH + tagRowGap);
                int lastTag = endVisibleRow(viewportY, viewportH, startY, tagRowH + tagRowGap, tagsToDisplay.size());
                for (int ti = firstTag; ti < lastTag; ti++) {
                    int rowY = startY + ti * (tagRowH + tagRowGap);
                    if (rowY + tagRowH < viewportY || rowY > viewportY + viewportH) continue;

                    if (mouseX >= rowX && mouseX <= rowX + rowW && mouseY >= rowY && mouseY <= rowY + tagRowH) {
                        if (!s.requireConfigModificationAccess()) return true;
                        if (!s.requireConfigFilesEditable(true, false)) return true;
                        String tagId = tagsToDisplay.get(ti);
                        if (cfg.items.contains(tagId)) {
                            cfg.items.remove(tagId);
                            s.cachedActiveTags.remove(tagId);
                        } else {
                            cfg.items.add(tagId);
                            s.cachedActiveTags.add(tagId);
                        }
                        s.persistServerConfig(cfg);
                        if (s.tagFilterMode == 2) s.tagsListDirty = true;
                        return true;
                    }
                }
            }
        }

        return false;
    }
}
