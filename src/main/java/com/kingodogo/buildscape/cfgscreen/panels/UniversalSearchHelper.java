package com.kingodogo.buildscape.cfgscreen.panels;

import com.kingodogo.buildscape.cfgscreen.tabs.LinksTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.RewardsTabHelper;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.rewards.RewardDefinition;
import com.kingodogo.buildscape.rewards.RewardRegistry;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Compact header search icon and clean floating search bar for {@link BuildScapeConfigScreen}.
 */
public final class UniversalSearchHelper {

    public static final int HEADER_BTN_W = 16;
    public static final int HEADER_BTN_H = 16;
    private static final int HEADER_BTN_GAP = 5;
    private static final int SEARCH_BAR_H = 22;
    private static final int ROW_H = 24;
    private static final int ROW_GAP = 2;
    private static final int MAX_VISIBLE_ROWS = 6;

    public record SearchEntry(
            String tabId,
            String tabLabel,
            String title,
            String description,
            int scrollYOffset,
            int itemsSubTab,
            boolean openPresets,
            boolean focusRewardInput
    ) {}

    private UniversalSearchHelper() {}

    public static int searchButtonX(Font font, int headerX, int headerW) {
        return themeToggleX(font, headerX, headerW) - HEADER_BTN_W - HEADER_BTN_GAP;
    }

    public static int searchButtonY(int headerY) {
        return headerY + 4;
    }

    /** Draws a crisp 9x9 magnifying glass icon centered at (cx, cy). */
    private static void drawSearchIcon(Object graphics, int cx, int cy, int color) {
        // Circle ring (6x6)
        int ox = cx - 4;
        int oy = cy - 4;
        Services.PLATFORM.fill(graphics, ox + 1, oy, ox + 4, oy + 1, color);
        Services.PLATFORM.fill(graphics, ox + 1, oy + 4, ox + 4, oy + 5, color);
        Services.PLATFORM.fill(graphics, ox, oy + 1, ox + 1, oy + 4, color);
        Services.PLATFORM.fill(graphics, ox + 4, oy + 1, ox + 5, oy + 4, color);
        // Diagonal handle
        Services.PLATFORM.fill(graphics, ox + 4, oy + 4, ox + 6, oy + 5, color);
        Services.PLATFORM.fill(graphics, ox + 5, oy + 5, ox + 7, oy + 6, color);
        Services.PLATFORM.fill(graphics, ox + 6, oy + 6, ox + 8, oy + 7, color);
    }

    public static void renderHeaderButton(BuildScapeConfigScreen s, Object graphics, Font font,
                                          int headerX, int headerY, int headerW,
                                          int mouseX, int mouseY, float alpha) {
        int btnX = searchButtonX(font, headerX, headerW);
        int btnY = searchButtonY(headerY);
        boolean hover = mouseX >= btnX && mouseX <= btnX + HEADER_BTN_W
                && mouseY >= btnY && mouseY <= btnY + HEADER_BTN_H;
        boolean active = s.universalSearchOpen;
        int bg = active ? COLOR_BTN_BG_ACTIVE : (hover ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG);
        drawBeveledButton(graphics, btnX, btnY, HEADER_BTN_W, HEADER_BTN_H, bg, hover, active, alpha);
        int iconCol = applyAlpha((active || hover) ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha);
        drawSearchIcon(graphics, btnX + HEADER_BTN_W / 2, btnY + HEADER_BTN_H / 2, iconCol);
        if (hover && !s.universalSearchOpen) {
            s.deferredTooltip = Collections.singletonList(ComponentHelper.literal("Search settings"));
            s.deferredTooltipX = s.rawMouseX + 12;
            s.deferredTooltipY = s.rawMouseY;
        }
    }

    public static void open(BuildScapeConfigScreen s) {
        s.universalSearchOpen = true;
        s.universalSearchFocused = true;
        s.universalSearchSelected = !s.universalSearchQuery.isEmpty();
        s.universalSearchHighlight = 0;
        s.universalSearchScroll = 0;
        s.focusedSearchField = 0;
        s.presetNameFocused = false;
        s.hexColorFocused = false;
        s.rewardCodeFocused = false;
    }

    public static void close(BuildScapeConfigScreen s) {
        s.universalSearchOpen = false;
        s.universalSearchFocused = false;
        s.universalSearchSelected = false;
    }

    private static List<SearchEntry> buildIndex() {
        List<SearchEntry> entries = new ArrayList<>();
        int rowStep = 26 + 3;
        int sysStep = getSystemSettingRowHeight() + 3;

        // Tabs & key sub-views
        entries.add(new SearchEntry("items", "Items & Tags", "Items & Tags", "Display items, tags, and presets", 0, 0, false, false));
        entries.add(new SearchEntry("items", "Items & Tags", "Items Browser", "Browse and toggle active pillar display items", 0, 0, false, false));
        entries.add(new SearchEntry("items", "Items & Tags", "Tags Browser", "Browse and toggle item tags for pillars", 0, 1, false, false));
        entries.add(new SearchEntry("items", "Items & Tags", "Item Presets", "Open and manage saved item/tag presets", 0, 0, true, false));
        entries.add(new SearchEntry("particles", "Particles", "Particles", "Particle speed, patterns, and colors", 0, -1, false, false));
        entries.add(new SearchEntry("pillars", "Pillar IDs", "Pillar IDs", "List and customize placed pillar blocks", 0, -1, false, false));
        entries.add(new SearchEntry("world", "World", "World Settings", "Griefing rules, tree felling, and stacking", 0, -1, false, false));
        entries.add(new SearchEntry("system", "System", "System Settings", "Client preferences, theme, and permissions", 0, -1, false, false));
        entries.add(new SearchEntry("rewards", "Rewards", "Buildscape Insider Rewards", "Redeem Insider Reward codes and view unlocked decor", 0, -1, false, true));
        entries.add(new SearchEntry("links", "Links", "Links", "Buildscape resources, releases, and support", 0, -1, false, false));

        // Particle settings
        String[][] particleRows = {
                {"Use Particle Pattern", "Enable animated particle patterns"},
                {"Particle Pattern", "Select particle movement animation"},
                {"Pattern Speed", "Animation rotation and movement speed"},
                {"Pattern Spread", "Particle spread radius"},
                {"Pattern Intensity", "Particle spawn rate and density multiplier"},
                {"Particle Speed", "Base vertical speed of particles"},
                {"Particle Spread", "Base spread distance of particles"},
                {"Particle Lifetime", "Particle duration in ticks before fading"},
                {"Particle Density", "Particle count emitted per pillar"},
                {"Particle Colors", "Global pillar particle color palette"},
                {"Reset Properties", "Restore default particle behavior"},
                {"Reset Colors", "Restore default particle colors"}
        };
        for (int i = 0; i < particleRows.length; i++) {
            entries.add(new SearchEntry("particles", "Particles", particleRows[i][0], particleRows[i][1],
                    Math.max(0, i * rowStep - 12), -1, false, false));
        }

        // World settings
        String[][] playerRows = {
                {"Creative Tree Breaker", "Break entire trees at once in Creative mode."},
                {"Shulker Box Preview", "Preview shulker box inventory contents on hover."}
        };
        for (int i = 0; i < playerRows.length; i++) {
            entries.add(new SearchEntry("world", "World", playerRows[i][0], playerRows[i][1],
                    Math.max(0, 14 + i * rowStep - 12), -1, false, false));
        }
        String[][] worldRules = {
                {"Cushion Entities", "Place cushions as seating entities on shaped surfaces."},
                {"Flush Overlays", "Make snow and moss overlays sit flush on slabs and stairs."},
                {"Fast Leaf Decay", "Leaves decay rapidly when tree trunks are broken."},
                {"Disable Enderman Griefing", "Prevent Endermen from picking up or placing blocks."},
                {"Disable Creeper Griefing", "Prevent Creepers from destroying blocks when exploding."},
                {"Disable Ghast Griefing", "Prevent Ghast fireballs from destroying blocks."},
                {"Cake Stacking", "Allow cakes to stack up to 64 in player inventories."},
                {"Placed Cake Stacking", "Allow cakes to stack up to 3 tiers when placed in the world."},
                {"Water Bottle Stacking", "Allow water bottles to stack up to 16 in player inventories."},
                {"Chain Climbing", "Allow players to climb vertical vanilla and Buildscape chains."},
                {"Homemaker Cooldown", "Cooldown in minutes between Wandering Homemaker summons."},
                {"Homemaker Despawn Delay", "Minutes before Wandering Homemaker despawns after all trades are taken."},
                {"Pipe Network Limit", "Maximum connected pipes per fluid network (default 512, max 1024)."}
        };
        int worldRuleBaseY = 14 + 2 * rowStep + 14;
        for (int i = 0; i < worldRules.length; i++) {
            entries.add(new SearchEntry("world", "World", worldRules[i][0], worldRules[i][1],
                    Math.max(0, worldRuleBaseY + i * rowStep - 12), -1, false, false));
        }

        // System settings
        String[][] systemRows = {
                {"UI Theme", "Visual color palette for configuration interface"},
                {"UI Background", "Decorative backdrop pattern applied over the theme"},
                {"Screen Animation", "Smooth UI transitions and animation speed"},
                {"Edit Permissions", "Choose Strict (level 4), Standard (limited level 2), or Open access"},
                {"Preview Opacity", "Opacity of vertical stair and slab placement previews (0% - 100%)"}
        };
        for (int i = 0; i < systemRows.length; i++) {
            entries.add(new SearchEntry("system", "System", systemRows[i][0], systemRows[i][1],
                    Math.max(0, i * sysStep - 12), -1, false, false));
        }

        // Visible Insider Rewards
        boolean isDev = PlayerUnlockManager.clientHasDevAccess();
        List<RewardDefinition> rewards = RewardRegistry.getVisibleRewards(isDev);
        int rewardsBaseY = RewardsTabHelper.REDEMPTION_CARD_H + RewardsTabHelper.SECTION_GAP;
        int rewardStep = RewardsTabHelper.REWARD_ROW_H + 3;
        for (int i = 0; i < rewards.size(); i++) {
            RewardDefinition def = rewards.get(i);
            entries.add(new SearchEntry("rewards", "Rewards", def.displayName(), def.description(),
                    Math.max(0, rewardsBaseY + i * rewardStep - 12), -1, false, false));
        }

        // Links
        for (int i = 0; i < LinksTabHelper.LINKS.size(); i++) {
            LinksTabHelper.ConfigLink link = LinksTabHelper.LINKS.get(i);
            entries.add(new SearchEntry("links", "Links", link.title(), link.description(),
                    Math.max(0, i * rowStep - 12), -1, false, false));
        }

        return entries;
    }

    public static List<SearchEntry> getMatches(String query) {
        String q = normalizeSearchText(query);
        List<SearchEntry> all = buildIndex();
        if (q.isEmpty()) {
            return all;
        }
        List<SearchEntry> titleStarts = new ArrayList<>();
        List<SearchEntry> titleContains = new ArrayList<>();
        List<SearchEntry> otherMatches = new ArrayList<>();
        for (SearchEntry e : all) {
            String t = normalizeSearchText(e.title());
            String d = normalizeSearchText(e.description());
            String tab = normalizeSearchText(e.tabLabel());
            if (t.startsWith(q)) {
                titleStarts.add(e);
            } else if (t.contains(q)) {
                titleContains.add(e);
            } else if (d.contains(q) || tab.contains(q)) {
                otherMatches.add(e);
            }
        }
        List<SearchEntry> merged = new ArrayList<>(titleStarts.size() + titleContains.size() + otherMatches.size());
        merged.addAll(titleStarts);
        merged.addAll(titleContains);
        merged.addAll(otherMatches);
        return merged;
    }

    private static int[] modalBounds(BuildScapeConfigScreen s) {
        SidePanelLayout layout = s.calculateLayout();
        int modalW = Math.min(286, Math.max(196, layout.panelW - 44));
        int modalH = Math.min(182, Math.max(120, layout.panelH - 36));
        int modalX = layout.panelX + (layout.panelW - modalW) / 2;
        int modalY = layout.panelY + 34;
        return new int[]{modalX, modalY, modalW, modalH};
    }

    public static void render(BuildScapeConfigScreen s, Object graphics, Font font, int mouseX, int mouseY, float alpha) {
        int effW = s.getEffectiveWidth();
        int effH = s.getEffectiveHeight();
        Services.PLATFORM.fill(graphics, 0, 0, effW, effH, applyAlpha(0x88000000, alpha));

        int[] b = modalBounds(s);
        int modalX = b[0];
        int modalY = b[1];
        int modalW = b[2];
        int modalH = b[3];

        // Clean search bar at the top (no title header)
        int barX = modalX;
        int barY = modalY;
        int barW = modalW;
        int barH = SEARCH_BAR_H;
        drawBeveledComponent(graphics, barX, barY, barW, barH, COLOR_INNER_DARK, alpha);
        int borderCol = applyAlpha(s.universalSearchFocused ? COLOR_ROW_BORDER : COLOR_FRAME_BLACK, alpha);
        drawBorder(graphics, barX, barY, barW, barH, borderCol);

        drawSearchIcon(graphics, barX + 12, barY + barH / 2, applyAlpha(COLOR_TEXT_MUTED, alpha));

        String raw = s.universalSearchQuery == null ? "" : s.universalSearchQuery;
        boolean hasQuery = !raw.isEmpty();
        int clearW = 14;
        int textX = barX + 23;
        int textMaxW = barW - 28 - (hasQuery ? clearW + 4 : 0);
        int textY = barY + (barH - 8) / 2;

        if (!hasQuery) {
            drawText(graphics, font, BuildScapeConfigScreen.trimTextToWidth(font, "Search settings", textMaxW, false),
                    textX, textY, applyAlpha(COLOR_TEXT_MUTED, alpha));
            if (s.universalSearchFocused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                Services.PLATFORM.fill(graphics, textX, barY + 5, textX + 1, barY + barH - 5,
                        applyAlpha(COLOR_ACCENT_GLOW, alpha));
            }
        } else {
            String visible = BuildScapeConfigScreen.trimTextToWidth(font, raw, textMaxW, true);
            if (s.universalSearchSelected && !visible.isEmpty()) {
                int selW = Math.min(textMaxW, font.width(visible) + 2);
                Services.PLATFORM.fill(graphics, textX - 1, barY + 4, textX - 1 + selW, barY + barH - 4,
                        applyAlpha(0xFF2D5B88, alpha));
            }
            drawText(graphics, font, visible, textX, textY, applyAlpha(COLOR_TEXT_WHITE, alpha));
            if (s.universalSearchFocused && !s.universalSearchSelected && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                int cursorX = Math.min(textX + textMaxW, textX + font.width(visible));
                Services.PLATFORM.fill(graphics, cursorX, barY + 5, cursorX + 1, barY + barH - 5,
                        applyAlpha(COLOR_ACCENT_GLOW, alpha));
            }

            int clearX = barX + barW - clearW - 5;
            int clearY = barY + (barH - clearW) / 2;
            boolean hoverClear = mouseX >= clearX && mouseX <= clearX + clearW && mouseY >= clearY && mouseY <= clearY + clearW;
            drawCenteredText(graphics, font, "✕", clearX + clearW / 2, clearY + 3,
                    applyAlpha(hoverClear ? COLOR_TEXT_WHITE : COLOR_TEXT_MUTED, alpha));
        }

        // Results dropdown directly below search bar
        List<SearchEntry> matches = getMatches(raw);
        int listX = modalX;
        int listY = barY + barH + 4;
        int listW = modalW;
        int maxListH = modalH - barH - 4;
        int maxVisible = Math.max(1, Math.min(MAX_VISIBLE_ROWS, maxListH / (ROW_H + ROW_GAP)));
        int visibleCount = matches.isEmpty() ? 1 : Math.min(matches.size(), maxVisible);
        int actualListH = matches.isEmpty() ? 32 : visibleCount * (ROW_H + ROW_GAP) + 6;

        drawBeveledComponent(graphics, listX, listY, listW, actualListH, COLOR_PANEL_BG, alpha);

        if (matches.isEmpty()) {
            drawCenteredText(graphics, font, "No matching settings", listX + listW / 2, listY + actualListH / 2 - 4,
                    applyAlpha(COLOR_TEXT_MUTED, alpha));
            return;
        }

        s.universalSearchHighlight = Math.max(0, Math.min(matches.size() - 1, s.universalSearchHighlight));
        int maxScroll = Math.max(0, matches.size() - maxVisible);
        s.universalSearchScroll = Math.max(0, Math.min(maxScroll, s.universalSearchScroll));

        int innerX = listX + 4;
        int innerW = listW - 8;
        enableGuiScissor(graphics, innerX, listY + 3, innerW, actualListH - 6);
        for (int i = s.universalSearchScroll; i < Math.min(matches.size(), s.universalSearchScroll + maxVisible); i++) {
            SearchEntry entry = matches.get(i);
            int rowY = listY + 4 + (i - s.universalSearchScroll) * (ROW_H + ROW_GAP);
            boolean hovered = mouseX >= innerX && mouseX <= innerX + innerW && mouseY >= rowY && mouseY <= rowY + ROW_H;
            if (hovered) {
                s.universalSearchHighlight = i;
            }
            boolean selected = i == s.universalSearchHighlight;
            int bg = selected ? COLOR_BTN_BG_ACTIVE : (hovered ? COLOR_BTN_BG_HOVER : COLOR_INNER_DARK);
            drawBeveledComponent(graphics, innerX, rowY, innerW, ROW_H, bg, alpha);

            int badgeW = Math.max(44, font.width(entry.tabLabel()) + 10);
            int badgeX = innerX + innerW - badgeW - 5;
            int badgeY = rowY + (ROW_H - 13) / 2;
            drawBeveledButton(graphics, badgeX, badgeY, badgeW, 13, COLOR_BTN_BG, false, selected, alpha);
            drawCenteredText(graphics, font, entry.tabLabel(), badgeX + badgeW / 2, badgeY + 2,
                    applyAlpha(selected ? COLOR_ACCENT : COLOR_TEXT_SILVER, alpha));

            int textW = Math.max(20, badgeX - (innerX + 7) - 6);
            drawText(graphics, font, BuildScapeConfigScreen.trimTextToWidth(font, entry.title(), textW, false),
                    innerX + 7, rowY + 4, applyAlpha(COLOR_TEXT_WHITE, alpha));
            drawText(graphics, font, BuildScapeConfigScreen.trimTextToWidth(font, entry.description(), textW, false),
                    innerX + 7, rowY + 14, applyAlpha(COLOR_TEXT_MUTED, alpha));
        }
        disableGuiScissor(graphics);
    }

    public static boolean handleClick(BuildScapeConfigScreen s, double mouseX, double mouseY) {
        int[] b = modalBounds(s);
        int modalX = b[0];
        int modalY = b[1];
        int modalW = b[2];
        int modalH = b[3];

        int barX = modalX;
        int barY = modalY;
        int barW = modalW;
        int barH = SEARCH_BAR_H;

        boolean hasQuery = s.universalSearchQuery != null && !s.universalSearchQuery.isEmpty();
        if (hasQuery) {
            int clearW = 14;
            int clearX = barX + barW - clearW - 5;
            int clearY = barY + (barH - clearW) / 2;
            if (mouseX >= clearX && mouseX <= clearX + clearW && mouseY >= clearY && mouseY <= clearY + clearW) {
                s.universalSearchUndo = s.universalSearchQuery;
                s.universalSearchQuery = "";
                s.universalSearchSelected = false;
                s.universalSearchHighlight = 0;
                s.universalSearchScroll = 0;
                s.universalSearchFocused = true;
                return true;
            }
        }

        if (mouseX >= barX && mouseX <= barX + barW && mouseY >= barY && mouseY <= barY + barH) {
            s.universalSearchFocused = true;
            s.universalSearchSelected = false;
            return true;
        }

        List<SearchEntry> matches = getMatches(s.universalSearchQuery);
        int listX = modalX;
        int listY = barY + barH + 4;
        int listW = modalW;
        int maxListH = modalH - barH - 4;
        int maxVisible = Math.max(1, Math.min(MAX_VISIBLE_ROWS, maxListH / (ROW_H + ROW_GAP)));
        int visibleCount = matches.isEmpty() ? 1 : Math.min(matches.size(), maxVisible);
        int actualListH = matches.isEmpty() ? 32 : visibleCount * (ROW_H + ROW_GAP) + 6;

        if (mouseX < listX || mouseX > listX + listW || mouseY < listY || mouseY > listY + actualListH) {
            close(s);
            return true;
        }

        int innerX = listX + 4;
        int innerW = listW - 8;
        for (int i = s.universalSearchScroll; i < Math.min(matches.size(), s.universalSearchScroll + maxVisible); i++) {
            int rowY = listY + 4 + (i - s.universalSearchScroll) * (ROW_H + ROW_GAP);
            if (mouseX >= innerX && mouseX <= innerX + innerW && mouseY >= rowY && mouseY <= rowY + ROW_H) {
                activate(s, matches.get(i));
                return true;
            }
        }
        return true;
    }

    public static boolean handleScroll(BuildScapeConfigScreen s, double delta) {
        List<SearchEntry> matches = getMatches(s.universalSearchQuery);
        int[] b = modalBounds(s);
        int maxListH = b[3] - SEARCH_BAR_H - 4;
        int maxVisible = Math.max(1, Math.min(MAX_VISIBLE_ROWS, maxListH / (ROW_H + ROW_GAP)));
        int maxScroll = Math.max(0, matches.size() - maxVisible);
        s.universalSearchScroll = Math.max(0, Math.min(maxScroll, s.universalSearchScroll - (int) Math.signum(delta)));
        return true;
    }

    public static boolean handleKeyPressed(BuildScapeConfigScreen s, int keyCode, int modifiers) {
        if (keyCode == 256) { // Escape
            close(s);
            return true;
        }
        boolean ctrl = (modifiers & 2) != 0 || Services.PLATFORM.hasControlDown();
        if (ctrl && keyCode == 75) { // Ctrl+K closes when open
            close(s);
            return true;
        }
        if (ctrl && keyCode == 65) { // Ctrl+A
            s.universalSearchSelected = true;
            return true;
        }
        if (ctrl && keyCode == 67) { // Ctrl+C
            if (s.universalSearchQuery != null && !s.universalSearchQuery.isEmpty()) {
                Minecraft.getInstance().keyboardHandler.setClipboard(s.universalSearchQuery);
            }
            return true;
        }
        if (ctrl && keyCode == 88) { // Ctrl+X
            if (s.universalSearchQuery != null && !s.universalSearchQuery.isEmpty()) {
                Minecraft.getInstance().keyboardHandler.setClipboard(s.universalSearchQuery);
                s.universalSearchUndo = s.universalSearchQuery;
                s.universalSearchQuery = "";
                s.universalSearchSelected = false;
                s.universalSearchHighlight = 0;
                s.universalSearchScroll = 0;
            }
            return true;
        }
        if (ctrl && keyCode == 86) { // Ctrl+V
            String clipboard = Services.PLATFORM.getClipboardText();
            String paste = clipboard == null ? "" : clipboard.replaceAll("[\\r\\n]+", " ").trim();
            s.universalSearchUndo = s.universalSearchQuery == null ? "" : s.universalSearchQuery;
            String base = s.universalSearchSelected ? "" : s.universalSearchUndo;
            String combined = base + paste;
            s.universalSearchQuery = combined.length() > 64 ? combined.substring(0, 64) : combined;
            s.universalSearchSelected = false;
            s.universalSearchHighlight = 0;
            s.universalSearchScroll = 0;
            return true;
        }
        if (ctrl && keyCode == 90) { // Ctrl+Z
            String prev = s.universalSearchQuery == null ? "" : s.universalSearchQuery;
            s.universalSearchQuery = s.universalSearchUndo == null ? "" : s.universalSearchUndo;
            s.universalSearchUndo = prev;
            s.universalSearchSelected = false;
            s.universalSearchHighlight = 0;
            s.universalSearchScroll = 0;
            return true;
        }
        if (keyCode == 259 || keyCode == 261) { // Backspace / Delete
            if (s.universalSearchSelected) {
                s.universalSearchUndo = s.universalSearchQuery == null ? "" : s.universalSearchQuery;
                s.universalSearchQuery = "";
                s.universalSearchSelected = false;
            } else if (s.universalSearchQuery != null && !s.universalSearchQuery.isEmpty()) {
                s.universalSearchUndo = s.universalSearchQuery;
                s.universalSearchQuery = s.universalSearchQuery.substring(0, s.universalSearchQuery.length() - 1);
            }
            s.universalSearchHighlight = 0;
            s.universalSearchScroll = 0;
            return true;
        }
        List<SearchEntry> matches = getMatches(s.universalSearchQuery);
        if (keyCode == 264 && !matches.isEmpty()) { // Down
            s.universalSearchHighlight = (s.universalSearchHighlight + 1) % matches.size();
            ensureHighlightVisible(s);
            return true;
        }
        if (keyCode == 265 && !matches.isEmpty()) { // Up
            s.universalSearchHighlight = (s.universalSearchHighlight - 1 + matches.size()) % matches.size();
            ensureHighlightVisible(s);
            return true;
        }
        if ((keyCode == 257 || keyCode == 335) && !matches.isEmpty()) { // Enter
            int idx = Math.max(0, Math.min(matches.size() - 1, s.universalSearchHighlight));
            activate(s, matches.get(idx));
            return true;
        }
        return true;
    }

    public static boolean handleCharTyped(BuildScapeConfigScreen s, char codePoint) {
        if (Character.isISOControl(codePoint)) return true;
        String cur = s.universalSearchQuery == null ? "" : s.universalSearchQuery;
        if (s.universalSearchSelected) {
            s.universalSearchUndo = cur;
        }
        String base = s.universalSearchSelected ? "" : cur;
        if (base.length() < 64) {
            s.universalSearchQuery = base + codePoint;
            s.universalSearchSelected = false;
            s.universalSearchHighlight = 0;
            s.universalSearchScroll = 0;
        }
        return true;
    }

    private static void ensureHighlightVisible(BuildScapeConfigScreen s) {
        int[] b = modalBounds(s);
        int maxListH = b[3] - SEARCH_BAR_H - 4;
        int maxVisible = Math.max(1, Math.min(MAX_VISIBLE_ROWS, maxListH / (ROW_H + ROW_GAP)));
        if (s.universalSearchHighlight < s.universalSearchScroll) {
            s.universalSearchScroll = s.universalSearchHighlight;
        } else if (s.universalSearchHighlight >= s.universalSearchScroll + maxVisible) {
            s.universalSearchScroll = s.universalSearchHighlight - maxVisible + 1;
        }
    }

    private static void activate(BuildScapeConfigScreen s, SearchEntry entry) {
        close(s);
        int targetTab = -1;
        for (int i = 0; i < s.navItems.size(); i++) {
            if (entry.tabId().equals(s.navItems.get(i).id)) {
                targetTab = i;
                break;
            }
        }
        if (targetTab >= 0) {
            s.selectTab(targetTab);
        }
        if ("items".equals(entry.tabId())) {
            if (entry.itemsSubTab() >= 0) {
                s.itemsSubTab = entry.itemsSubTab();
            }
            if (entry.openPresets()) {
                s.openSidePanel(SidePanelType.PRESETS);
            }
        }
        if (entry.focusRewardInput()) {
            s.rewardCodeFocused = true;
        }
        s.scrollOffset = entry.scrollYOffset();
        s.targetScrollOffset = entry.scrollYOffset();
    }
}
