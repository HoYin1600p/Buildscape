package com.kingodogo.buildscape.cfgscreen.tabs;

import com.kingodogo.buildscape.cfgscreen.ConfigScreenDataManager;
import com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenRowWidgets;
import com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen;
import com.kingodogo.buildscape.client.screen.ParticleRange;
import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.RemovePillarPacket;
import com.kingodogo.buildscape.network.ResetPillarsPacket;
import com.kingodogo.buildscape.network.UpdatePillarDataPacket;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenHitTests.*;
import static com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath.*;
import static com.kingodogo.buildscape.client.screen.BuildScapeConfigScreen.*;

/**
 * Renders and handles clicks for the Pillars tab (table and detail views) of {@link BuildScapeConfigScreen}.
 */
public final class PillarsTabHelper {

    private PillarsTabHelper() {}

    private static List<PillarIdManager.PillarData> sortedCache = Collections.emptyList();

    /** Re-sorts only when a record was added, removed or replaced, not on every frame. */
    private static List<PillarIdManager.PillarData> sortedPillars(PillarIdManager manager) {
        Collection<PillarIdManager.PillarData> current = manager.getAllData();
        boolean stale = sortedCache.size() != current.size();
        for (int i = 0; !stale && i < sortedCache.size(); i++) {
            PillarIdManager.PillarData data = sortedCache.get(i);
            stale = manager.getPillarData(data.id) != data;
        }
        if (stale) {
            List<PillarIdManager.PillarData> sorted = new ArrayList<>(current);
            sorted.sort(Comparator.comparing(d -> d.id != null ? d.id : ""));
            sortedCache = sorted;
        }
        return sortedCache;
    }

    public static void renderPanel(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                   int x, int y, int w, int h, int catHeaderH,
                                   int mouseX, int mouseY, float alpha) {
        renderTablePanel(s, poseStackOrGraphics, font, x, y, w, h, catHeaderH, mouseX, mouseY, alpha);
    }

    public static void renderTablePanel(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                        int x, int y, int w, int h, int catHeaderH,
                                        int mouseX, int mouseY, float alpha) {
        List<PillarIdManager.PillarData> pillarList = sortedPillars(PillarIdManager.getClient());

        int curY = y + catHeaderH + 4;

        int bar1H = 20;
        int btnH = 14;
        int barY = curY + (bar1H - btnH) / 2;

        int relW = Math.max(60, font.width("⟳ Reload") + 14);
        int relX = x + 6;
        boolean hoverRel = mouseX >= relX && mouseX <= relX + relW && mouseY >= barY && mouseY <= barY + btnH;
        drawBeveledButton(poseStackOrGraphics, relX, barY, relW, btnH, hoverRel ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverRel, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "⟳ Reload", relX + relW / 2, barY + 3, applyAlpha(hoverRel ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));

        int selCount = s.selectedPillarIds.size();
        int remSelW = Math.max(105, font.width("✕ Remove Selected") + 14);
        int remSelX = relX + relW + 4;
        boolean hasSel = selCount > 0;
        boolean hoverRemSel = hasSel && mouseX >= remSelX && mouseX <= remSelX + remSelW && mouseY >= barY && mouseY <= barY + btnH;
        int remSelBg = hasSel ? (hoverRemSel ? (currentTheme.isLight() ? 0xFFFEE2E2 : 0xFF3D1616) : (currentTheme.isLight() ? 0xFFF1F5F9 : 0xFF241414)) : COLOR_BTN_BG;
        drawBeveledButton(poseStackOrGraphics, remSelX, barY, remSelW, btnH, remSelBg, hoverRemSel, false, alpha);
        boolean confirmingSelected = isConfirmedAction(s.pendingDestructiveAction, "remove:selected")
                && System.currentTimeMillis() <= s.pendingDestructiveActionUntil;
        String remSelLabel = confirmingSelected ? "Confirm Remove" : hasSel ? ("✕ Remove (" + selCount + ")") : "✕ Remove Selected";
        int remSelTextCol = hasSel ? (hoverRemSel ? (currentTheme.isLight() ? 0xFFDC2626 : 0xFFFFFFFF) : 0xFFE05050) : COLOR_TEXT_MUTED;
        drawCenteredText(poseStackOrGraphics, font, remSelLabel, remSelX + remSelW / 2, barY + 3, applyAlpha(remSelTextCol, alpha));

        int remAllW = Math.max(75, font.width("✕ Remove All") + 14);
        int remAllX = remSelX + remSelW + 4;
        boolean hasAny = !pillarList.isEmpty();
        boolean hoverRemAll = hasAny && mouseX >= remAllX && mouseX <= remAllX + remAllW && mouseY >= barY && mouseY <= barY + btnH;
        int remAllBg = hasAny ? (hoverRemAll ? (currentTheme.isLight() ? 0xFFFEE2E2 : 0xFF3D1616) : (currentTheme.isLight() ? 0xFFF1F5F9 : 0xFF241414)) : COLOR_BTN_BG;
        drawBeveledButton(poseStackOrGraphics, remAllX, barY, remAllW, btnH, remAllBg, hoverRemAll, false, alpha);
        int remAllTextCol = hasAny ? (hoverRemAll ? (currentTheme.isLight() ? 0xFFDC2626 : 0xFFFFFFFF) : 0xFFE05050) : COLOR_TEXT_MUTED;
        boolean confirmingAll = isConfirmedAction(s.pendingDestructiveAction, "remove:all")
                && System.currentTimeMillis() <= s.pendingDestructiveActionUntil;
        drawCenteredText(poseStackOrGraphics, font, confirmingAll ? "Confirm All" : "✕ Remove All", remAllX + remAllW / 2, barY + 3, applyAlpha(remAllTextCol, alpha));

        int resetW = Math.max(78, font.width("↻ Reset Selected") + 14);
        int resetX = remAllX + remAllW + 4;
        boolean hoverReset = hasSel && mouseX >= resetX && mouseX <= resetX + resetW && mouseY >= barY && mouseY <= barY + btnH;
        drawBeveledButton(poseStackOrGraphics, resetX, barY, resetW, btnH, COLOR_BTN_BG, hoverReset, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "↻ Reset Selected", resetX + resetW / 2, barY + 3,
                applyAlpha(hasSel ? (hoverReset ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER) : COLOR_TEXT_MUTED, alpha));

        String badgeText = pillarList.size() + (pillarList.size() == 1 ? " Pillar Placed" : " Pillars Placed");
        int badgeW = font.width(badgeText) + 10;
        int badgeX = x + w - badgeW - 6;
        drawBeveledButton(poseStackOrGraphics, badgeX, barY, badgeW, btnH, COLOR_BTN_BG, false, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, badgeText, badgeX + badgeW / 2, barY + 3, applyAlpha(COLOR_TEXT_SILVER, alpha));

        curY += bar1H + 2;

        int headH = 16;
        int scrollbarW = 6;
        int scrollbarTrackX = x + w - scrollbarW - 5;
        int availW = (scrollbarTrackX - 6) - (x + 6);
        int colX = x + 6;

        drawBeveledButton(poseStackOrGraphics, colX, curY, availW, headH, COLOR_HEADER_BG, false, true, alpha);

        int chkW = 16;
        int iconColW = 38;
        int colorsColW = 48;
        int dimColW = 58;
        int coordsColW = 72;
        int actionsColW = 58;
        int gap = 4;
        int idColW = Math.max(65, availW - (chkW + iconColW + colorsColW + dimColW + coordsColW + actionsColW + (gap * 6)));

        boolean allChecked = hasAny && s.selectedPillarIds.size() == pillarList.size();
        boolean someChecked = !s.selectedPillarIds.isEmpty() && !allChecked;
        int chkBoxSize = 10;
        int chkX = colX + (chkW - chkBoxSize) / 2;
        int chkY = curY + (headH - chkBoxSize) / 2;
        drawBeveledButton(poseStackOrGraphics, chkX, chkY, chkBoxSize, chkBoxSize, COLOR_SLOT_BG, false, allChecked, alpha);
        if (allChecked) {
            Services.PLATFORM.fill(poseStackOrGraphics, chkX + 2, chkY + 2, chkX + chkBoxSize - 2, chkY + chkBoxSize - 2, applyAlpha(0xFF22C55E, alpha));
        } else if (someChecked) {
            Services.PLATFORM.fill(poseStackOrGraphics, chkX + 2, chkY + (chkBoxSize / 2) - 1, chkX + chkBoxSize - 2, chkY + (chkBoxSize / 2) + 1, applyAlpha(0xFF22C55E, alpha));
        }

        int curColX = colX + chkW + gap;
        drawText(poseStackOrGraphics, font, "ID", curColX + 2, curY + 4, applyAlpha(COLOR_TEXT_SILVER, alpha));
        curColX += idColW + gap;
        drawCenteredText(poseStackOrGraphics, font, "ITEM", curColX + iconColW / 2, curY + 4, applyAlpha(COLOR_TEXT_SILVER, alpha));
        curColX += iconColW + gap;
        drawCenteredText(poseStackOrGraphics, font, "COLORS", curColX + colorsColW / 2, curY + 4, applyAlpha(COLOR_TEXT_SILVER, alpha));
        curColX += colorsColW + gap;
        drawCenteredText(poseStackOrGraphics, font, "DIMENSION", curColX + dimColW / 2, curY + 4, applyAlpha(COLOR_TEXT_SILVER, alpha));
        curColX += dimColW + gap;

        int cx = curColX + coordsColW / 2;
        int coordLabelW = font.width("X  Y  Z");
        int coordStartX = cx - coordLabelW / 2;
        drawText(poseStackOrGraphics, font, "X", coordStartX, curY + 4, applyAlpha(0xFFFF5555, alpha));
        drawText(poseStackOrGraphics, font, "Y", coordStartX + font.width("X  "), curY + 4, applyAlpha(0xFF5599FF, alpha));
        drawText(poseStackOrGraphics, font, "Z", coordStartX + font.width("X  Y  "), curY + 4, applyAlpha(0xFF55FF55, alpha));
        curColX += coordsColW + gap;

        drawCenteredText(poseStackOrGraphics, font, "ACTIONS", curColX + actionsColW / 2, curY + 4, applyAlpha(COLOR_TEXT_SILVER, alpha));

        curY += headH + 3;

        int viewportY = curY;
        int viewportH = (y + h - 6) - viewportY;

        int rowH = 24;
        int rowGap = 2;
        int totalContentHeight = Math.max(1, pillarList.size()) * (rowH + rowGap) + 4;
        s.maxScroll = Math.max(0, totalContentHeight - viewportH);
        s.scrollOffset = Math.max(0, Math.min(s.maxScroll, s.scrollOffset));

        int startY = viewportY + 2 - (int) s.scrollOffset;

        if (enableGuiScissor(poseStackOrGraphics, x + 4, viewportY, w - 8, viewportH)) {
            try {
                if (pillarList.isEmpty()) {
                    int emptyY = startY + 8;
                    drawBeveledButton(poseStackOrGraphics, colX, emptyY, availW, 36, COLOR_ROW_BG, false, false, alpha);
                    drawCenteredText(poseStackOrGraphics, font, "No placed pillars found in world.", colX + availW / 2, emptyY + 8, applyAlpha(COLOR_TEXT_SILVER, alpha));
                    drawCenteredText(poseStackOrGraphics, font, "Place and customize pillar columns to synchronize their IDs.", colX + availW / 2, emptyY + 20, applyAlpha(COLOR_TEXT_MUTED, alpha));
                } else {
                    int firstRow = firstVisibleRow(viewportY, startY, rowH + rowGap);
                    int endRow = endVisibleRow(viewportY, viewportH, startY, rowH + rowGap, pillarList.size());
                    for (int r = firstRow; r < endRow; r++) {
                        PillarIdManager.PillarData data = pillarList.get(r);
                        int rowY = startY + r * (rowH + rowGap);
                        if (rowY + rowH < viewportY || rowY > viewportY + viewportH) continue;

                        boolean isSelected = s.selectedPillarIds.contains(data.id);
                        boolean isEditingInSidePanel = s.sidePanelProgress > 0.05f && s.sidePanelType == SidePanelType.PILLAR_DETAIL && Objects.equals(s.selectedPillarDetailId, data.id);
                        boolean hover = mouseX >= colX && mouseX <= colX + availW && mouseY >= rowY && mouseY <= rowY + rowH &&
                                mouseY >= viewportY && mouseY <= viewportY + viewportH;

                        int rowBg = isEditingInSidePanel ? (currentTheme.isLight() ? 0xFFDCFCE7 : 0xFF1C2C22) : (isSelected ? (currentTheme.isLight() ? 0xFFF0FDF4 : 0xFF16241A) : (hover ? COLOR_ROW_BG_HOVER : COLOR_ROW_BG));
                        drawBeveledButton(poseStackOrGraphics, colX, rowY, availW, rowH, rowBg, hover, isSelected || isEditingInSidePanel, alpha);

                        int rChkX = colX + (chkW - chkBoxSize) / 2;
                        int rChkY = rowY + (rowH - chkBoxSize) / 2;
                        drawBeveledButton(poseStackOrGraphics, rChkX, rChkY, chkBoxSize, chkBoxSize, COLOR_SLOT_BG, hover, isSelected, alpha);
                        if (isSelected) {
                            Services.PLATFORM.fill(poseStackOrGraphics, rChkX + 2, rChkY + 2, rChkX + chkBoxSize - 2, rChkY + chkBoxSize - 2, applyAlpha(0xFF22C55E, alpha));
                        }

                        int rcX = colX + chkW + gap;

                        String idText = data.id != null ? data.id : "unknown";
                        int idTextCol = hover ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER;
                        drawText(poseStackOrGraphics, font, font.plainSubstrByWidth(idText, idColW - 4), rcX + 2, rowY + 8, applyAlpha(idTextCol, alpha));
                        rcX += idColW + gap;

                        ItemStack pillarTypeStack = s.getItemStackFromId(data.pillarType);
                        ItemStack dispStack = s.getItemStackFromId(data.displayedItem);
                        int iconY = rowY + (rowH - 16) / 2;
                        int iconStartX = rcX + (iconColW - 36) / 2;

                        if (!pillarTypeStack.isEmpty() || !dispStack.isEmpty()) {
                            if (!pillarTypeStack.isEmpty()) {
                                Services.PLATFORM.renderScaledGuiItem(poseStackOrGraphics, pillarTypeStack, iconStartX, iconY, s.getGuiUiScale());
                            }
                            if (!dispStack.isEmpty()) {
                                Services.PLATFORM.renderScaledGuiItem(poseStackOrGraphics, dispStack, iconStartX + 18, iconY, s.getGuiUiScale());
                            }
                        } else {
                            drawCenteredText(poseStackOrGraphics, font, "—", rcX + iconColW / 2, rowY + 8, applyAlpha(COLOR_TEXT_MUTED, alpha));
                        }
                        rcX += iconColW + gap;

                        List<String> colors = (data.dyeColors != null && !data.dyeColors.isEmpty()) ? data.dyeColors : PillarParticleConfig.get().particle_color;
                        int numSwatches = Math.min(5, colors != null ? colors.size() : 0);
                        if (numSwatches > 0) {
                            int swSize = 8;
                            int swGap = 2;
                            int totalSwW = numSwatches * swSize + (numSwatches - 1) * swGap;
                            int swStartX = rcX + (colorsColW - totalSwW) / 2;
                            int swY = rowY + (rowH - swSize) / 2;
                            for (int idx = 0; idx < numSwatches; idx++) {
                                int swX = swStartX + idx * (swSize + swGap);
                                int colInt = 0xFFFFFFFF;
                                try {
                                    String hex = colors.get(idx).replace("#", "");
                                    colInt = 0xFF000000 | Integer.parseInt(hex, 16);
                                } catch (Exception ignored) {}
                                Services.PLATFORM.fill(poseStackOrGraphics, swX, swY, swX + swSize, swY + swSize, applyAlpha(colInt, alpha));
                                drawBorder(poseStackOrGraphics, swX, swY, swSize, swSize, applyAlpha(0xFF000000, alpha));
                            }
                        } else {
                            drawCenteredText(poseStackOrGraphics, font, "—", rcX + colorsColW / 2, rowY + 8, applyAlpha(COLOR_TEXT_MUTED, alpha));
                        }
                        rcX += colorsColW + gap;

                        String dimName = formatDimensionName(data.dimension);
                        drawCenteredText(poseStackOrGraphics, font, font.plainSubstrByWidth(dimName, dimColW - 2), rcX + dimColW / 2, rowY + 8, applyAlpha(COLOR_TEXT_MUTED, alpha));
                        rcX += dimColW + gap;

                        String coordsStr = String.format("%d %d %d", data.x, data.y, data.z);
                        int coordTextW = font.width(coordsStr);
                        int cX = rcX + (coordsColW - coordTextW) / 2;
                        String xStr = String.valueOf(data.x);
                        String yStr = String.valueOf(data.y);
                        String zStr = String.valueOf(data.z);
                        drawText(poseStackOrGraphics, font, xStr, cX, rowY + 8, applyAlpha(0xFFFF5555, alpha));
                        int xW = font.width(xStr + " ");
                        drawText(poseStackOrGraphics, font, yStr, cX + xW, rowY + 8, applyAlpha(0xFF5599FF, alpha));
                        int yW = font.width(yStr + " ");
                        drawText(poseStackOrGraphics, font, zStr, cX + xW + yW, rowY + 8, applyAlpha(0xFF55FF55, alpha));
                        rcX += coordsColW + gap;

                        int actH = 13;
                        int actY = rowY + (rowH - actH) / 2;

                        int editW = 34;
                        int editX = rcX + 2;
                        boolean hoverEdit = mouseX >= editX && mouseX <= editX + editW && mouseY >= actY && mouseY <= actY + actH;
                        drawBeveledButton(poseStackOrGraphics, editX, actY, editW, actH, hoverEdit ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverEdit, false, alpha);
                        drawCenteredText(poseStackOrGraphics, font, "✎ Edit", editX + editW / 2, actY + 2, applyAlpha(hoverEdit ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));

                        int delW = 16;
                        int delX = editX + editW + 4;
                        boolean hoverDel = mouseX >= delX && mouseX <= delX + delW && mouseY >= actY && mouseY <= actY + actH;
                        int delBg = hoverDel ? (currentTheme.isLight() ? 0xFFFEE2E2 : 0xFF3D1616) : (currentTheme.isLight() ? 0xFFF1F5F9 : 0xFF241414);
                        drawBeveledButton(poseStackOrGraphics, delX, actY, delW, actH, delBg, hoverDel, false, alpha);
                        int delTextCol = hoverDel ? (currentTheme.isLight() ? 0xFFDC2626 : 0xFFFFFFFF) : 0xFFE05050;
                        drawCenteredText(poseStackOrGraphics, font, "✕", delX + delW / 2, actY + 2, applyAlpha(delTextCol, alpha));
                    }
                }
            } finally {
                disableGuiScissor(poseStackOrGraphics);
            }
        }

        ConfigScreenRowWidgets.renderCustomScrollbar(s, poseStackOrGraphics, scrollbarTrackX, viewportY, scrollbarW, viewportH, s.scrollOffset, s.maxScroll, mouseX, mouseY, alpha);
    }

    public static void renderDetailPanel(BuildScapeConfigScreen s, Object poseStackOrGraphics, Font font,
                                         int x, int y, int w, int h, int catHeaderH,
                                         int mouseX, int mouseY, float alpha) {
        PillarIdManager.PillarData data = PillarIdManager.getClient().getPillarData(s.selectedPillarDetailId);
        if (data == null) {
            s.selectedPillarDetailId = null;
            return;
        }

        PillarParticleConfig globalCfg = PillarParticleConfig.get();

        int curY = y + catHeaderH + 4;

        int bar1H = 20;
        int btnH = 14;
        int barY = curY + (bar1H - btnH) / 2;

        int backW = 54;
        int backX = x + 6;
        boolean hoverBack = mouseX >= backX && mouseX <= backX + backW && mouseY >= barY && mouseY <= barY + btnH;
        drawBeveledButton(poseStackOrGraphics, backX, barY, backW, btnH, hoverBack ? COLOR_BTN_BG_HOVER : COLOR_BTN_BG, hoverBack, false, alpha);
        drawCenteredText(poseStackOrGraphics, font, "◀ Back", backX + backW / 2, barY + 3, applyAlpha(hoverBack ? COLOR_TEXT_WHITE : COLOR_TEXT_SILVER, alpha));

        String titleText = "Pillar: " + data.id;
        drawText(poseStackOrGraphics, font, titleText, backX + backW + 8, barY + 3, applyAlpha(COLOR_TEXT_WHITE, alpha));

        String locText = String.format("[%s · %d, %d, %d]", formatDimensionName(data.dimension), data.x, data.y, data.z);
        drawText(poseStackOrGraphics, font, locText, backX + backW + 8 + font.width(titleText) + 8, barY + 3, applyAlpha(COLOR_TEXT_MUTED, alpha));

        int saveW = 82;
        int saveX = x + w - saveW - 6;
        boolean hoverSave = mouseX >= saveX && mouseX <= saveX + saveW && mouseY >= barY && mouseY <= barY + btnH;
        drawBeveledGreenButton(poseStackOrGraphics, saveX, barY, saveW, btnH, hoverSave, alpha);
        drawCenteredText(poseStackOrGraphics, font, "✓ Save Pillar", saveX + saveW / 2, barY + 3, applyAlpha(hoverSave ? 0xFFFFFFFF : COLOR_TOGGLE_ON_TEXT, alpha));

        curY += bar1H + 3;

        int viewportY = curY;
        int viewportH = (y + h - 6) - viewportY;
        int rowH = 26;
        int rowGap = 3;

        int scrollbarW = 6;
        int scrollbarTrackX = x + w - scrollbarW - 5;
        int rowW = (scrollbarTrackX - 6) - (x + 6);
        int rowX = x + 6;

        int totalContentHeight = 7 * (rowH + rowGap) + 8;
        s.maxScroll = Math.max(0, totalContentHeight - viewportH);
        s.scrollOffset = Math.max(0, Math.min(s.maxScroll, s.scrollOffset));

        int startY = viewportY + 2 - (int) s.scrollOffset;
        int rY = startY;

        if (enableGuiScissor(poseStackOrGraphics, x + 4, viewportY, w - 8, viewportH)) {
            try {
                boolean usePat = data.use_pattern != null ? data.use_pattern : globalCfg.use_pattern;
                ConfigScreenRowWidgets.renderConfigRowToggle(s, poseStackOrGraphics, font, rowX, rY, rowW, rowH, viewportY, viewportH,
                        "Use Custom Pattern", "Override global particle pattern for this pillar", usePat, mouseX, mouseY, alpha);
                rY += rowH + rowGap;

                String curPat = data.pattern != null && !data.pattern.isEmpty() ? data.pattern : "default";
                String patDisplay = curPat.substring(0, 1).toUpperCase() + curPat.substring(1);
                ConfigScreenRowWidgets.renderConfigRowCycle(poseStackOrGraphics, font, rowX, rY, rowW, rowH, viewportY, viewportH,
                        "Particle Pattern", "Select particle movement animation", patDisplay, mouseX, mouseY, alpha);
                rY += rowH + rowGap;

                double speed = data.pattern_speed != null ? data.pattern_speed : globalCfg.pattern_speed;
                ConfigScreenRowWidgets.renderConfigRowCounter(poseStackOrGraphics, font, rowX, rY, rowW, rowH, viewportY, viewportH,
                        "Pattern Speed", "Animation rotation and movement speed", ParticleRange.PATTERN_SPEED.formatValue(speed), mouseX, mouseY, alpha);
                if (rY >= viewportY && rY + rowH <= viewportY + viewportH) {
                    s.offerRangeTooltip(ParticleRange.PATTERN_SPEED, speed, rowX + rowW - 94, rY + (rowH - 16) / 2, 86, 16, mouseX, mouseY);
                }
                rY += rowH + rowGap;

                double spread = data.pattern_spread != null ? data.pattern_spread : globalCfg.pattern_spread;
                ConfigScreenRowWidgets.renderConfigRowCounter(poseStackOrGraphics, font, rowX, rY, rowW, rowH, viewportY, viewportH,
                        "Pattern Spread", "Particle spread radius", ParticleRange.PATTERN_SPREAD.formatValue(spread), mouseX, mouseY, alpha);
                if (rY >= viewportY && rY + rowH <= viewportY + viewportH) {
                    s.offerRangeTooltip(ParticleRange.PATTERN_SPREAD, spread, rowX + rowW - 94, rY + (rowH - 16) / 2, 86, 16, mouseX, mouseY);
                }
                rY += rowH + rowGap;

                double intensity = data.pattern_intensity != null ? data.pattern_intensity : globalCfg.pattern_intensity;
                ConfigScreenRowWidgets.renderConfigRowCounter(poseStackOrGraphics, font, rowX, rY, rowW, rowH, viewportY, viewportH,
                        "Pattern Intensity", "Particle spawn rate and density multiplier", ParticleRange.PATTERN_INTENSITY.formatValue(intensity), mouseX, mouseY, alpha);
                if (rY >= viewportY && rY + rowH <= viewportY + viewportH) {
                    s.offerRangeTooltip(ParticleRange.PATTERN_INTENSITY, intensity, rowX + rowW - 94, rY + (rowH - 16) / 2, 86, 16, mouseX, mouseY);
                }
                rY += rowH + rowGap;

                List<String> colors = new ArrayList<>((data.dyeColors != null && !data.dyeColors.isEmpty()) ? data.dyeColors : globalCfg.particle_color);
                while (colors.size() < 5) {
                    colors.add(PillarParticleConfig.DEFAULT_COLORS[Math.min(colors.size(), PillarParticleConfig.DEFAULT_COLORS.length - 1)]);
                }
                int maxColors = data.max_particle_color != null ? data.max_particle_color : (globalCfg.max_particle_color != 0 ? globalCfg.max_particle_color : Math.min(5, Math.max(1, colors.size())));
                ConfigScreenRowWidgets.renderConfigRowPalette(poseStackOrGraphics, font, rowX, rY, rowW, rowH, viewportY, viewportH,
                        "Pillar Colors", colors, maxColors, mouseX, mouseY, alpha);
                rY += rowH + rowGap;

                ConfigScreenRowWidgets.renderConfigRowButton(poseStackOrGraphics, font, rowX, rY, rowW, rowH, viewportY, viewportH,
                        "Save Changes", "Save and sync pillar settings to server", "✓ Save", mouseX, mouseY, alpha);
            } finally {
                disableGuiScissor(poseStackOrGraphics);
            }
        }

        ConfigScreenRowWidgets.renderCustomScrollbar(s, poseStackOrGraphics, scrollbarTrackX, viewportY, scrollbarW, viewportH, s.scrollOffset, s.maxScroll, mouseX, mouseY, alpha);
    }

    public static boolean handleClick(BuildScapeConfigScreen s, double mouseX, double mouseY, int button,
                                      int contentX, int contentY, int contentW, int contentH, int catHeaderH) {
        return handleTableClick(s, mouseX, mouseY, button, contentX, contentY, contentW, contentH, catHeaderH);
    }

    public static List<List<String>> pillarIdBatches(Collection<String> ids) {
        List<List<String>> batches = new ArrayList<>();
        List<String> batch = new ArrayList<>();
        int bytes = Integer.BYTES;
        for (String id : ids) {
            if (id == null) continue;
            int size = id.getBytes(StandardCharsets.UTF_8).length + 5;
            if (!batch.isEmpty() && (bytes + size > 24_000 || batch.size() >= 1024)) {
                batches.add(batch);
                batch = new ArrayList<>();
                bytes = Integer.BYTES;
            }
            batch.add(id);
            bytes += size;
        }
        if (!batch.isEmpty()) batches.add(batch);
        return batches;
    }

    private static void closePanelForRemoved(BuildScapeConfigScreen s, Collection<String> removed) {
        boolean shown = s.selectedPillarDetailId != null && removed.contains(s.selectedPillarDetailId);
        // The editing flag outlives the colour picker, so it only counts while the picker is shown.
        boolean editing = s.sidePanelType == SidePanelType.COLOR_PICKER && s.isEditingPillarColor
                && s.editingPillarId != null && removed.contains(s.editingPillarId);
        if (shown || editing) s.closeSidePanel();
    }

    public static boolean handleTableClick(BuildScapeConfigScreen s, double mouseX, double mouseY, int button,
                                           int x, int y, int w, int h, int catHeaderH) {
        List<PillarIdManager.PillarData> pillarList = new ArrayList<>(PillarIdManager.getClient().copyDataSnapshot().values());
        pillarList.sort(Comparator.comparing(p -> p.id != null ? p.id : ""));

        int curY = y + catHeaderH + 4;

        int bar1H = 20;
        int btnH = 14;
        int barY = curY + (bar1H - btnH) / 2;

        Font font = Minecraft.getInstance().font;
        int relW = Math.max(60, font.width("⟳ Reload") + 14);
        int relX = x + 6;
        if (mouseX >= relX && mouseX <= relX + relW && mouseY >= barY && mouseY <= barY + btnH) {
            ConfigScreenDataManager.lastPillarsSyncTime = 0L;
            ConfigScreenDataManager.syncPillars(true);
            return true;
        }

        int remSelW = Math.max(105, font.width("✕ Remove Selected") + 14);
        int remSelX = relX + relW + 4;
        if (!s.selectedPillarIds.isEmpty() && mouseX >= remSelX && mouseX <= remSelX + remSelW && mouseY >= barY && mouseY <= barY + btnH) {
            if (!s.requireConfigModificationAccess()) return true;
            if (!s.confirmDestructiveAction("remove:selected")) return true;
            List<String> ids = new ArrayList<>(s.selectedPillarIds);
            PillarIdManager.getClient().removePillars(ids);
            for (List<String> batch : pillarIdBatches(ids)) PacketFactory.sendToServer(new RemovePillarPacket(batch));
            s.selectedPillarIds.clear();
            closePanelForRemoved(s, ids);
            return true;
        }

        int remAllW = Math.max(75, font.width("✕ Remove All") + 14);
        int remAllX = remSelX + remSelW + 4;
        if (!pillarList.isEmpty() && mouseX >= remAllX && mouseX <= remAllX + remAllW && mouseY >= barY && mouseY <= barY + btnH) {
            if (!s.requireConfigModificationAccess()) return true;
            if (!s.confirmDestructiveAction("remove:all")) return true;
            List<String> ids = new ArrayList<>();
            for (PillarIdManager.PillarData data : pillarList) {
                if (data.id != null) {
                    ids.add(data.id);
                }
            }
            PillarIdManager.getClient().removePillars(ids);
            for (List<String> batch : pillarIdBatches(ids)) PacketFactory.sendToServer(new RemovePillarPacket(batch));
            s.selectedPillarIds.clear();
            closePanelForRemoved(s, ids);
            return true;
        }

        int resetW = Math.max(78, font.width("↻ Reset Selected") + 14);
        int resetX = remAllX + remAllW + 4;
        if (!s.selectedPillarIds.isEmpty() && mouseX >= resetX && mouseX <= resetX + resetW && mouseY >= barY && mouseY <= barY + btnH) {
            if (!s.requireConfigModificationAccess()) return true;
            for (String id : s.selectedPillarIds) {
                PillarIdManager.clearPillarOverrides(PillarIdManager.getClient().getPillarData(id));
            }
            PillarIdManager.getClient().saveAllPillars();
            for (List<String> batch : pillarIdBatches(s.selectedPillarIds)) PacketFactory.sendToServer(new ResetPillarsPacket(batch));
            return true;
        }

        curY += bar1H + 2;

        int headH = 16;
        int scrollbarW = 6;
        int scrollbarTrackX = x + w - scrollbarW - 5;
        int availW = (scrollbarTrackX - 6) - (x + 6);
        int colX = x + 6;

        int chkW = 16;
        int iconColW = 38;
        int colorsColW = 48;
        int dimColW = 58;
        int coordsColW = 72;
        int actionsColW = 58;
        int gap = 4;
        int idColW = Math.max(65, availW - (chkW + iconColW + colorsColW + dimColW + coordsColW + actionsColW + (gap * 6)));

        if (mouseX >= colX && mouseX <= colX + chkW && mouseY >= curY && mouseY <= curY + headH) {
            if (!pillarList.isEmpty() && s.selectedPillarIds.size() == pillarList.size()) {
                s.selectedPillarIds.clear();
            } else {
                s.selectedPillarIds.clear();
                for (PillarIdManager.PillarData data : pillarList) {
                    if (data.id != null) {
                        s.selectedPillarIds.add(data.id);
                    }
                }
            }
            return true;
        }

        curY += headH + 3;

        int viewportY = curY;
        int viewportH = (y + h - 6) - viewportY;
        if (mouseY < viewportY || mouseY > viewportY + viewportH) {
            return false;
        }

        int rowH = 24;
        int rowGap = 2;
        int startY = viewportY + 2 - (int) s.scrollOffset;

        int firstRow = firstVisibleRow(viewportY, startY, rowH + rowGap);
        int endRow = endVisibleRow(viewportY, viewportH, startY, rowH + rowGap, pillarList.size());
        for (int r = firstRow; r < endRow; r++) {
            PillarIdManager.PillarData data = pillarList.get(r);
            int rowY = startY + r * (rowH + rowGap);
            if (rowY + rowH < viewportY || rowY > viewportY + viewportH) continue;

            if (mouseX >= colX && mouseX <= colX + availW && mouseY >= rowY && mouseY <= rowY + rowH) {
                if (mouseX >= colX && mouseX <= colX + chkW) {
                    if (s.selectedPillarIds.contains(data.id)) {
                        s.selectedPillarIds.remove(data.id);
                    } else {
                        s.selectedPillarIds.add(data.id);
                    }
                    return true;
                }

                int actH = 13;
                int actY = rowY + (rowH - actH) / 2;
                int rcX = colX + chkW + gap + idColW + gap + iconColW + gap + colorsColW + gap + dimColW + gap + coordsColW + gap;
                int editW = 34;
                int editX = rcX + 2;
                int delW = 16;
                int delX = editX + editW + 4;

                if (mouseX >= editX && mouseX <= editX + editW && mouseY >= actY && mouseY <= actY + actH) {
                    s.openPillarDetailInSidePanel(data.id);
                    return true;
                }

                if (mouseX >= delX && mouseX <= delX + delW && mouseY >= actY && mouseY <= actY + actH) {
                    if (!s.requireConfigModificationAccess()) return true;
                    PillarIdManager.getClient().removePillarData(data.id);
                    PacketFactory.sendToServer(new RemovePillarPacket(data.id));
                    s.selectedPillarIds.remove(data.id);
                    closePanelForRemoved(s, Collections.singletonList(data.id));
                    return true;
                }

                int idX = colX + chkW + gap;
                long now = System.currentTimeMillis();
                boolean isDouble = data.id != null && data.id.equals(s.lastPillarRowClickId) && (now - s.lastPillarRowClickTime < 350);
                s.lastPillarRowClickId = data.id;
                s.lastPillarRowClickTime = now;

                if (isDouble) {
                    s.locatePillarInWorld(data);
                    return true;
                }

                if (mouseX >= idX && mouseX <= idX + idColW) {
                    s.openPillarDetailInSidePanel(data.id);
                    return true;
                }

                if (s.selectedPillarIds.contains(data.id)) {
                    s.selectedPillarIds.remove(data.id);
                } else {
                    s.selectedPillarIds.add(data.id);
                }
                return true;
            }
        }

        return false;
    }

    public static boolean handleDetailClick(BuildScapeConfigScreen s, double mouseX, double mouseY, int button,
                                            int x, int y, int w, int h, int catHeaderH) {
        PillarIdManager.PillarData data = PillarIdManager.getClient().getPillarData(s.selectedPillarDetailId);
        if (data == null) {
            s.selectedPillarDetailId = null;
            return false;
        }

        PillarParticleConfig globalCfg = PillarParticleConfig.get();
        int curY = y + catHeaderH + 4;

        int bar1H = 20;
        int btnH = 14;
        int barY = curY + (bar1H - btnH) / 2;

        int backW = 54;
        int backX = x + 6;
        if (mouseX >= backX && mouseX <= backX + backW && mouseY >= barY && mouseY <= barY + btnH) {
            s.selectedPillarDetailId = null;
            s.scrollOffset = 0.0;
            return true;
        }

        if (!s.requireConfigModificationAccess()) return true;

        int saveW = 82;
        int saveX = x + w - saveW - 6;
        if (mouseX >= saveX && mouseX <= saveX + saveW && mouseY >= barY && mouseY <= barY + btnH) {
            PillarIdManager.getClient().saveAllPillars();
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }

        curY += bar1H + 3;

        int viewportY = curY;
        int viewportH = (y + h - 6) - viewportY;
        if (mouseY < viewportY || mouseY > viewportY + viewportH) {
            return false;
        }

        int rowH = 26;
        int rowGap = 3;
        int scrollbarW = 4;
        int scrollbarTrackX = x + w - scrollbarW - 5;
        int rowW = (scrollbarTrackX - 6) - (x + 6);
        int rowX = x + 6;

        int startY = viewportY + 2 - (int) s.scrollOffset;
        int rY = startY;

        if (checkToggleClick(mouseX, mouseY, rowX, rY, rowW, rowH, viewportY, viewportH)) {
            boolean cur = data.use_pattern != null ? data.use_pattern : globalCfg.use_pattern;
            data.use_pattern = !cur;
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        rY += rowH + rowGap;

        int pillarPatStep = checkCycleClick(mouseX, mouseY, rowX, rY, rowW, rowH, viewportY, viewportH);
        if (pillarPatStep != 0) {
            String curPat = data.pattern != null && !data.pattern.isEmpty() ? data.pattern : "default";
            int idx = 0;
            for (int i = 0; i < PARTICLE_PATTERNS.length; i++) {
                if (PARTICLE_PATTERNS[i].equalsIgnoreCase(curPat)) {
                    idx = i;
                    break;
                }
            }
            data.pattern = PARTICLE_PATTERNS[(idx + pillarPatStep + PARTICLE_PATTERNS.length) % PARTICLE_PATTERNS.length];
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        rY += rowH + rowGap;

        int speedStep = checkCounterClick(mouseX, mouseY, rowX, rY, rowW, rowH, viewportY, viewportH);
        if (speedStep != 0) {
            double cur = data.pattern_speed != null ? data.pattern_speed : globalCfg.pattern_speed;
            Double next = s.stepRangeValue(ParticleRange.PATTERN_SPEED, data.id, cur, speedStep);
            if (next == null) return true;
            data.pattern_speed = next;
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        rY += rowH + rowGap;

        int spreadStep = checkCounterClick(mouseX, mouseY, rowX, rY, rowW, rowH, viewportY, viewportH);
        if (spreadStep != 0) {
            double cur = data.pattern_spread != null ? data.pattern_spread : globalCfg.pattern_spread;
            Double next = s.stepRangeValue(ParticleRange.PATTERN_SPREAD, data.id, cur, spreadStep);
            if (next == null) return true;
            data.pattern_spread = next;
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        rY += rowH + rowGap;

        int intStep = checkCounterClick(mouseX, mouseY, rowX, rY, rowW, rowH, viewportY, viewportH);
        if (intStep != 0) {
            double cur = data.pattern_intensity != null ? data.pattern_intensity : globalCfg.pattern_intensity;
            Double next = s.stepRangeValue(ParticleRange.PATTERN_INTENSITY, data.id, cur, intStep);
            if (next == null) return true;
            data.pattern_intensity = next;
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }
        rY += rowH + rowGap;

        List<String> colors = new ArrayList<>((data.dyeColors != null && !data.dyeColors.isEmpty()) ? data.dyeColors : globalCfg.particle_color);
        while (colors.size() < 5) {
            colors.add(PillarParticleConfig.DEFAULT_COLORS[Math.min(colors.size(), PillarParticleConfig.DEFAULT_COLORS.length - 1)]);
        }
        int maxColors = data.max_particle_color != null ? data.max_particle_color : (globalCfg.max_particle_color != 0 ? globalCfg.max_particle_color : Math.min(5, Math.max(1, colors.size())));

        int colorStep = checkCounterClick(mouseX, mouseY, rowX, rY, rowW, rowH, viewportY, viewportH);
        if (colorStep != 0) {
            data.max_particle_color = Math.max(1, Math.min(5, maxColors + colorStep));
            if (data.dyeColors == null) {
                data.dyeColors = new ArrayList<>(colors);
            }
            PillarIdManager.getClient().updatePillarData(data);
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }

        int counterW = 86;
        int counterX = rowX + rowW - counterW - 8;
        int swatchSize = 13;
        int swatchGap = 3;
        int swatchesTotalW = 7 * (swatchSize + swatchGap) - swatchGap;
        int swatchStartX = counterX - swatchesTotalW - 10;
        int swatchY = rY + (rowH - swatchSize) / 2;

        for (int i = 0; i < 5; i++) {
            int swX = swatchStartX + i * (swatchSize + swatchGap);
            if (mouseX >= swX && mouseX <= swX + swatchSize && mouseY >= swatchY && mouseY <= swatchY + swatchSize) {
                s.editingColorIndex = i;
                s.isEditingPillarColor = true;
                s.editingPillarId = data.id;
                String hex = colors.get(i).replace("#", "");
                try {
                    int rgb = Integer.parseInt(hex, 16);
                    float[] hsb = new float[3];
                    rgbToHsb(rgb, hsb);
                    s.pickerHue = hsb[0];
                    s.pickerSat = hsb[1];
                    s.pickerBri = hsb[2];
                } catch (Exception ignored) {}
                s.showColorModal = true;
                return true;
            }
        }
        rY += rowH + rowGap;

        Font font = Minecraft.getInstance().font;
        int saveBtnW = font.width("✓ Save Pillar") + 16;
        if (checkButtonClick(mouseX, mouseY, rowX, rY, rowW, rowH, viewportY, viewportH, saveBtnW)) {
            PillarIdManager.getClient().saveAllPillars();
            PacketFactory.sendToServer(new UpdatePillarDataPacket(data));
            return true;
        }

        return false;
    }
}
