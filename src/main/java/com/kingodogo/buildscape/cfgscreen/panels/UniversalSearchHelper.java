package com.kingodogo.buildscape.cfgscreen.panels;

import com.kingodogo.buildscape.cfgscreen.tabs.LinksTabHelper;
import com.kingodogo.buildscape.cfgscreen.tabs.RewardsTabHelper;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.rewards.RewardDefinition;
import com.kingodogo.buildscape.rewards.RewardRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import java.util.ArrayList;
import java.util.List;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Inline rounded header search bar and inline results dropdown for {@link BuildScapeConfigScreen}.
 */
public final class UniversalSearchHelper {

    public static final int BAR_H = 16;
    private static final int BAR_GAP = 6;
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

    public static int[] headerBarBounds(Font font, int headerX, int headerY, int headerW) {
        int barRight = themeToggleX(font, headerX, headerW) - BAR_GAP;
        int minLeft = headerX + 8 + Math.min(font.width(Services.PLATFORM.getPlatformName()), 96) + 10;
        int barW = Math.max(96, Math.min(148, barRight - minLeft));
        int barX = barRight - barW;
        int barY = headerY + 4;
        return new int[]{barX, barY, barW, BAR_H};
    }

    public static int searchBarLeft(Font font, int headerX, int headerY, int headerW) {
        return headerBarBounds(font, headerX, headerY, headerW)[0];
    }

    private static int[] dropdownBounds(BuildScapeConfigScreen s, Font font,
                                        int headerX, int headerY, int headerW, int panelX) {
        int[] bar = headerBarBounds(font, headerX, headerY, headerW);
        int dropW = Math.max(bar[2], 236);
        int dropX = Math.max(panelX + 8, bar[0] + bar[2] - dropW);
        int dropY = bar[1] + bar[3] + 3;
        List<SearchEntry> matches = getMatches(s.universalSearchQuery);
        int visibleCount = matches.isEmpty() ? 1 : Math.min(matches.size(), MAX_VISIBLE_ROWS);
        int dropH = matches.isEmpty() ? 30 : visibleCount * (ROW_H + ROW_GAP) + 6;
        return new int[]{dropX, dropY, dropW, dropH};
    }

    /** Draws a crisp 9x9 magnifying glass icon centered at (cx, cy). */
    private static void drawSearchIcon(Object graphics, int cx, int cy, int color) {
        int ox = cx - 4;
        int oy = cy - 4;
        Services.PLATFORM.fill(graphics, ox + 1, oy, ox + 4, oy + 1, color);
        Services.PLATFORM.fill(graphics, ox + 1, oy + 4, ox + 4, oy + 5, color);
        Services.PLATFORM.fill(graphics, ox, oy + 1, ox + 1, oy + 4, color);
        Services.PLATFORM.fill(graphics, ox + 4, oy + 1, ox + 5, oy + 4, color);
        Services.PLATFORM.fill(graphics, ox + 4, oy + 4, ox + 6, oy + 5, color);
        Services.PLATFORM.fill(graphics, ox + 5, oy + 5, ox + 7, oy + 6, color);
        Services.PLATFORM.fill(graphics, ox + 6, oy + 6, ox + 8, oy + 7, color);
    }

    /** Draws a rounded-corner pill rectangle (2px cut corners) with 1px border. */
    private static void drawRoundedPill(Object graphics, int x, int y, int w, int h,
                                        int fillColor, int borderColor) {
        // Fill (2px rounded corners)
        Services.PLATFORM.fill(graphics, x + 2, y + 1, x + w - 2, y + h - 1, fillColor);
        Services.PLATFORM.fill(graphics, x + 1, y + 2, x + w - 1, y + h - 2, fillColor);

        // Border (top, bottom, sides, and corner pixels)
        Services.PLATFORM.fill(graphics, x + 2, y, x + w - 2, y + 1, borderColor);
        Services.PLATFORM.fill(graphics, x + 2, y + h - 1, x + w - 2, y + h, borderColor);
        Services.PLATFORM.fill(graphics, x, y + 2, x + 1, y + h - 2, borderColor);
        Services.PLATFORM.fill(graphics, x + w - 1, y + 2, x + w, y + h - 2, borderColor);
        Services.PLATFORM.fill(graphics, x + 1, y + 1, x + 2, y + 2, borderColor);
        Services.PLATFORM.fill(graphics, x + w - 2, y + 1, x + w - 1, y + 2, borderColor);
        Services.PLATFORM.fill(graphics, x + 1, y + h - 2, x + 2, y + h - 1, borderColor);
        Services.PLATFORM.fill(graphics, x + w - 2, y + h - 2, x + w - 1, y + h - 1, borderColor);
    }

    public static void renderHeaderBar(BuildScapeConfigScreen s, Object graphics, Font font,
                                       int headerX, int headerY, int headerW,
                                       int mouseX, int mouseY, float alpha) {
        int[] b = headerBarBounds(font, headerX, headerY, headerW);
        int barX = b[0];
        int barY = b[1];
        int barW = b[2];
        int barH = b[3];

        boolean hover = mouseX >= barX && mouseX <= barX + barW
                && mouseY >= barY && mouseY <= barY + barH;
        boolean focused = s.universalSearchOpen || s.universalSearchFocused;

        int fillCol = applyAlpha(focused ? COLOR_INNER_DARK : COLOR_BTN_BG, alpha);
        int borderCol = applyAlpha(focused ? COLOR_ACCENT : (hover ? COLOR_TEXT_SILVER : COLOR_ROW_BORDER), alpha);
        drawRoundedPill(graphics, barX, barY, barW, barH, fillCol, borderCol);

        // Search icon on right side
        int iconCol = applyAlpha(focused ? COLOR_ACCENT : (hover ? COLOR_TEXT_WHITE : COLOR_TEXT_MUTED), alpha);
        drawSearchIcon(graphics, barX + barW - 10, barY + barH / 2, iconCol);

        String raw = s.universalSearchQuery == null ? "" : s.universalSearchQuery;
        boolean hasQuery = !raw.isEmpty();
        int clearW = 12;
        int clearX = barX + barW - 27;
        int clearY = barY + (barH - clearW) / 2;

        int textX = barX + 7;
        int rightReserve = hasQuery ? 30 : 17;
        int textMaxW = Math.max(16, barW - 7 - rightReserve);
        int textY = barY + (barH - 8) / 2;

        if (!hasQuery) {
            drawText(graphics, font, BuildScapeConfigScreen.trimTextToWidth(font, "Search settings", textMaxW, false),
                    textX, textY, applyAlpha(COLOR_TEXT_MUTED, alpha));
            if (focused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                Services.PLATFORM.fill(graphics, textX, barY + 3, textX + 1, barY + barH - 3,
                        applyAlpha(COLOR_ACCENT_GLOW, alpha));
            }
        } else {
            String visible = BuildScapeConfigScreen.trimTextToWidth(font, raw, textMaxW, true);
            if (s.universalSearchSelected && !visible.isEmpty()) {
                int selW = Math.min(textMaxW, font.width(visible) + 2);
                Services.PLATFORM.fill(graphics, textX - 1, barY + 3, textX - 1 + selW, barY + barH - 3,
                        applyAlpha(0xFF2D5B88, alpha));
            }
            drawText(graphics, font, visible, textX, textY, applyAlpha(COLOR_TEXT_WHITE, alpha));
            if (focused && !s.universalSearchSelected && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                int cursorX = Math.min(textX + textMaxW, textX + font.width(visible));
                Services.PLATFORM.fill(graphics, cursorX, barY + 3, cursorX + 1, barY + barH - 3,
                        applyAlpha(COLOR_ACCENT_GLOW, alpha));
            }

            boolean hoverClear = mouseX >= clearX && mouseX <= clearX + clearW && mouseY >= clearY && mouseY <= clearY + clearW;
            drawCenteredText(graphics, font, "✕", clearX + clearW / 2, clearY + 2,
                    applyAlpha(hoverClear ? COLOR_TEXT_WHITE : COLOR_TEXT_MUTED, alpha));
        }
    }

    public static void renderDropdown(BuildScapeConfigScreen s, Object graphics, Font font,
                                      int headerX, int headerY, int headerW, int panelX,
                                      int mouseX, int mouseY, float alpha) {
        if (!s.universalSearchOpen) return;

        int[] d = dropdownBounds(s, font, headerX, headerY, headerW, panelX);
        int dropX = d[0];
        int dropY = d[1];
        int dropW = d[2];
        int dropH = d[3];

        drawBeveledComponent(graphics, dropX, dropY, dropW, dropH, COLOR_PANEL_BG, alpha);
        drawBorder(graphics, dropX, dropY, dropW, dropH, applyAlpha(COLOR_FRAME_BLACK, alpha));

        List<SearchEntry> matches = getMatches(s.universalSearchQuery);
        if (matches.isEmpty()) {
            drawCenteredText(graphics, font, "No matching settings", dropX + dropW / 2, dropY + dropH / 2 - 4,
                    applyAlpha(COLOR_TEXT_MUTED, alpha));
            return;
        }

        s.universalSearchHighlight = Math.max(0, Math.min(matches.size() - 1, s.universalSearchHighlight));
        int maxScroll = Math.max(0, matches.size() - MAX_VISIBLE_ROWS);
        s.universalSearchScroll = Math.max(0, Math.min(maxScroll, s.universalSearchScroll));

        // A pointer resting over the list must not override the row picked with the arrow keys.
        boolean mouseMoved = s.universalSearchMouseX != Integer.MIN_VALUE
                && (mouseX != s.universalSearchMouseX || mouseY != s.universalSearchMouseY);
        s.universalSearchMouseX = mouseX;
        s.universalSearchMouseY = mouseY;

        int innerX = dropX + 4;
        int innerW = dropW - 8;
        if (enableGuiScissor(graphics, innerX, dropY + 3, innerW, dropH - 6)) {
            try {
                for (int i = s.universalSearchScroll; i < Math.min(matches.size(), s.universalSearchScroll + MAX_VISIBLE_ROWS); i++) {
                    SearchEntry entry = matches.get(i);
                    int rowY = dropY + 4 + (i - s.universalSearchScroll) * (ROW_H + ROW_GAP);
                    boolean hovered = mouseX >= innerX && mouseX <= innerX + innerW && mouseY >= rowY && mouseY <= rowY + ROW_H;
                    if (hovered && mouseMoved) {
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
            } finally {
                disableGuiScissor(graphics);
            }
        }
    }

    public static void open(BuildScapeConfigScreen s) {
        com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(s);
        s.universalSearchOpen = true;
        s.universalSearchFocused = true;
        s.universalSearchSelected = s.universalSearchQuery != null && !s.universalSearchQuery.isEmpty();
        s.universalSearchHighlight = 0;
        s.universalSearchScroll = 0;
        s.universalSearchMouseX = Integer.MIN_VALUE;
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

        boolean isDev = PlayerUnlockManager.clientHasDevAccess();
        List<RewardDefinition> rewards = RewardRegistry.getVisibleRewards(isDev);
        int rewardsBaseY = RewardsTabHelper.REDEMPTION_CARD_H + RewardsTabHelper.SECTION_GAP;
        int rewardStep = RewardsTabHelper.REWARD_ROW_H + 3;
        for (int i = 0; i < rewards.size(); i++) {
            RewardDefinition def = rewards.get(i);
            entries.add(new SearchEntry("rewards", "Rewards", def.displayName(), def.description(),
                    Math.max(0, rewardsBaseY + i * rewardStep - 12), -1, false, false));
        }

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

    public static boolean handleClick(BuildScapeConfigScreen s, double mouseX, double mouseY, Font font,
                                      int headerX, int headerY, int headerW, int panelX) {
        int[] bar = headerBarBounds(font, headerX, headerY, headerW);
        int barX = bar[0];
        int barY = bar[1];
        int barW = bar[2];
        int barH = bar[3];

        boolean hasQuery = s.universalSearchQuery != null && !s.universalSearchQuery.isEmpty();
        if (hasQuery) {
            int clearW = 12;
            int clearX = barX + barW - 27;
            int clearY = barY + (barH - clearW) / 2;
            if (mouseX >= clearX && mouseX <= clearX + clearW && mouseY >= clearY && mouseY <= clearY + clearW) {
                s.universalSearchUndo = s.universalSearchQuery;
                s.universalSearchQuery = "";
                s.universalSearchSelected = false;
                s.universalSearchHighlight = 0;
                s.universalSearchScroll = 0;
                com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(s);
                s.universalSearchOpen = true;
                s.universalSearchFocused = true;
                return true;
            }
        }

        if (mouseX >= barX && mouseX <= barX + barW && mouseY >= barY && mouseY <= barY + barH) {
            com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(s);
            s.universalSearchOpen = true;
            s.universalSearchFocused = true;
            s.universalSearchSelected = false;
            return true;
        }

        if (s.universalSearchOpen) {
            int[] d = dropdownBounds(s, font, headerX, headerY, headerW, panelX);
            int dropX = d[0];
            int dropY = d[1];
            int dropW = d[2];
            int dropH = d[3];

            if (mouseX >= dropX && mouseX <= dropX + dropW && mouseY >= dropY && mouseY <= dropY + dropH) {
                List<SearchEntry> matches = getMatches(s.universalSearchQuery);
                int innerX = dropX + 4;
                int innerW = dropW - 8;
                for (int i = s.universalSearchScroll; i < Math.min(matches.size(), s.universalSearchScroll + MAX_VISIBLE_ROWS); i++) {
                    int rowY = dropY + 4 + (i - s.universalSearchScroll) * (ROW_H + ROW_GAP);
                    if (mouseX >= innerX && mouseX <= innerX + innerW && mouseY >= rowY && mouseY <= rowY + ROW_H) {
                        activate(s, matches.get(i));
                        return true;
                    }
                }
                return true;
            }
            // Clicked outside both bar and dropdown: close dropdown and allow click to pass through
            close(s);
        }
        return false;
    }

    public static boolean handleScroll(BuildScapeConfigScreen s, double mouseX, double mouseY, double delta, Font font,
                                       int headerX, int headerY, int headerW, int panelX) {
        if (!s.universalSearchOpen) return false;
        int[] d = dropdownBounds(s, font, headerX, headerY, headerW, panelX);
        if (mouseX >= d[0] && mouseX <= d[0] + d[2] && mouseY >= d[1] && mouseY <= d[1] + d[3]) {
            List<SearchEntry> matches = getMatches(s.universalSearchQuery);
            int maxScroll = Math.max(0, matches.size() - MAX_VISIBLE_ROWS);
            s.universalSearchScroll = Math.max(0, Math.min(maxScroll, s.universalSearchScroll - (int) Math.signum(delta)));
            return true;
        }
        return false;
    }

    public static boolean handleKeyPressed(BuildScapeConfigScreen s, int keyCode, int modifiers) {
        if (keyCode == 256) { // Escape
            close(s);
            return true;
        }
        boolean ctrl = (modifiers & 2) != 0 || Services.PLATFORM.hasControlDown();
        if (ctrl && keyCode == 75) { // Ctrl+K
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
        if (s.universalSearchHighlight < s.universalSearchScroll) {
            s.universalSearchScroll = s.universalSearchHighlight;
        } else if (s.universalSearchHighlight >= s.universalSearchScroll + MAX_VISIBLE_ROWS) {
            s.universalSearchScroll = s.universalSearchHighlight - MAX_VISIBLE_ROWS + 1;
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
                com.kingodogo.buildscape.cfgscreen.ConfigScreenLifecycleHelper.clearTextFocus(s);
                s.itemsSubTab = entry.itemsSubTab();
            }
            if (entry.openPresets()) {
                s.openSidePanel(SidePanelType.PRESETS);
            }
        }
        if (entry.focusRewardInput()) {
            s.rewardCodeFocused = true;
        }
        // An unvisited tab has no scroll range until it is drawn, which would clamp the jump to the top.
        s.maxScroll = Math.max(s.maxScroll, entry.scrollYOffset());
        s.scrollOffset = entry.scrollYOffset();
        s.targetScrollOffset = entry.scrollYOffset();
    }
}
