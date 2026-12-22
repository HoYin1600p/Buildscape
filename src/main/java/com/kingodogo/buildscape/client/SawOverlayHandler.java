package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.block.StarBlock;
import com.kingodogo.buildscape.block.StarShape;
import com.kingodogo.buildscape.block.StringLightBlock;
import com.kingodogo.buildscape.block.StringLightShape;
import com.kingodogo.buildscape.item.SawItem;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Renders a compact bottom-right HUD preview when holding a {@link SawItem} and looking at a {@link StringLightBlock},
 * showing the current shape item transitioning to the next/template shape item with exact color and lit state.
 */
public class SawOverlayHandler {

    private static final int MARGIN_RIGHT = 5;
    private static final int MARGIN_BOTTOM = 5;
    private static final int ICON_SIZE = 16;
    private static final int ARROW_WIDTH = 17;
    private static final int ARROW_HEIGHT = 9;

    public static void renderOverlay(Object poseStackOrGraphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        HitResult hitResult = mc.hitResult;
        if (hitResult == null || hitResult.getType() != HitResult.Type.BLOCK) {
            return;
        }

        ItemStack mainHand = mc.player.getMainHandItem();
        ItemStack offHand = mc.player.getOffhandItem();
        ItemStack sawStack = (mainHand.getItem() instanceof SawItem) ? mainHand
                : (offHand.getItem() instanceof SawItem) ? offHand : ItemStack.EMPTY;
        if (sawStack.isEmpty()) {
            return;
        }

        BlockHitResult blockHit = (BlockHitResult) hitResult;
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        boolean isStringLight = state.getBlock() instanceof StringLightBlock;
        boolean isStar = SawItem.isConfigurableStar(state);
        if (!isStringLight && !isStar) {
            return;
        }

        StringLightShape stringTemplate = SawItem.getAttachedTemplate(sawStack);
        StarShape starTemplate = SawItem.getAttachedStarTemplate(sawStack);
        if (isStar && stringTemplate != null) {
            return;
        }
        if (isStringLight && starTemplate != null) {
            return;
        }

        ItemStack currentPreview;
        ItemStack nextPreview;
        String leftText;
        String rightText;
        boolean sameTarget;

        if (isStar) {
            StarShape current = state.getValue(StarBlock.SHAPE);
            StarShape next = (starTemplate != null) ? starTemplate : current.nextShape();
            currentPreview = new ItemStack(state.getBlock());
            nextPreview = new ItemStack(state.getBlock());
            leftText = shortStarShapeName(current);
            rightText = shortStarShapeName(next);
            sameTarget = (starTemplate != null && current == next);
        } else {
            StringLightShape current = state.getValue(StringLightBlock.SHAPE);
            StringLightShape next = (stringTemplate != null) ? stringTemplate : current.nextSawShape();
            currentPreview = Services.PLATFORM.createStringLightPreviewStack(state, current);
            nextPreview = Services.PLATFORM.createStringLightPreviewStack(state, next);
            leftText = shortShapeName(current);
            rightText = shortShapeName(next);
            sameTarget = (stringTemplate != null && current == next);
        }

        Font font = mc.font;
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        String title = state.getBlock().getName().getString();
        String midArrow = "\u2192";

        int titleWidth = font.width(title);
        int midArrowWidth = font.width(midArrow);
        int leftTextWidth = font.width(leftText);
        int maxSideTextWidth = Math.max(font.width("Tiny Pointed"), font.width("Med Pointed"));
        int minHalfForText = (midArrowWidth / 2) + 5 + maxSideTextWidth + 10;
        int minHalfForIcons = (ARROW_WIDTH / 2) + 12 + ICON_SIZE + 10;
        int halfWidth = Math.max(Math.max(minHalfForText, minHalfForIcons), (titleWidth + 18) / 2);

        int overlayWidth = halfWidth * 2;
        int overlayHeight = 8 + 11 + ICON_SIZE + 11 + 6;

        double mcScale = mc.getWindow() != null ? mc.getWindow().getGuiScale() : 2.0;
        float uiScale = com.kingodogo.buildscape.client.screen.GuiScaleHelper.calculateUiScale(screenWidth, screenHeight, mcScale);
        int effW = com.kingodogo.buildscape.client.screen.GuiScaleHelper.getEffectiveWidth(screenWidth, uiScale);
        int effH = com.kingodogo.buildscape.client.screen.GuiScaleHelper.getEffectiveHeight(screenHeight, uiScale);

        int x = effW - overlayWidth - MARGIN_RIGHT;
        int y = effH - overlayHeight - MARGIN_BOTTOM;
        int centerX = x + overlayWidth / 2;

        boolean scaled = Math.abs(uiScale - 1.0F) > 0.001F;
        if (scaled) {
            Services.PLATFORM.pushGuiPose(poseStackOrGraphics);
            Services.PLATFORM.scaleGuiPose(poseStackOrGraphics, uiScale, uiScale);
        }
        try {
            PillarOverlayHandler.renderPanelBackground(poseStackOrGraphics, x, y, overlayWidth, overlayHeight);

            com.kingodogo.buildscape.client.screen.ConfigThemes.Theme theme =
                    com.kingodogo.buildscape.client.screen.ConfigThemes.getCurrentTheme();
            int titleX = centerX - titleWidth / 2;
            int titleY = y + 6;
            Services.PLATFORM.drawShadow(poseStackOrGraphics, font, title, titleX, titleY, theme.colorAccent);
            PillarOverlayHandler.renderTitleDivider(poseStackOrGraphics, x + 8, titleY + 10, overlayWidth - 16);

            int iconY = titleY + 13;
            int arrowX = centerX - ARROW_WIDTH / 2;
            int arrowY = iconY + 5;
            int leftIconX = arrowX - 12 - ICON_SIZE;
            int rightIconX = arrowX + ARROW_WIDTH + 12;

            Services.PLATFORM.renderScaledGuiItem(poseStackOrGraphics, currentPreview, leftIconX, iconY, uiScale);
            drawPixelArrow(poseStackOrGraphics, arrowX, arrowY, 0xFF55FFFF);

            int sawX = arrowX + 2;
            int sawY = arrowY - 5;
            Services.PLATFORM.renderHudScaledItem(poseStackOrGraphics, sawStack, sawX, sawY, 0.5f * uiScale);

            Services.PLATFORM.renderScaledGuiItem(poseStackOrGraphics, nextPreview, rightIconX, iconY, uiScale);

            int labelY = iconY + ICON_SIZE + 3;
            int labelColor = sameTarget ? 0xFFFFD700 : 0xFFE0E0E0;
            int midArrowX = centerX - midArrowWidth / 2;
            int leftTextX = midArrowX - 5 - leftTextWidth;
            int rightTextX = midArrowX + midArrowWidth + 5;
            Services.PLATFORM.drawShadow(poseStackOrGraphics, font, leftText, leftTextX, labelY, labelColor);
            Services.PLATFORM.drawShadow(poseStackOrGraphics, font, midArrow, midArrowX, labelY, 0xFF55FFFF);
            Services.PLATFORM.drawShadow(poseStackOrGraphics, font, rightText, rightTextX, labelY, labelColor);
        } finally {
            if (scaled) {
                Services.PLATFORM.popGuiPose(poseStackOrGraphics);
            }
        }
    }

    private static void drawPixelArrow(Object graphics, int x, int y, int color) {
        drawArrowShape(graphics, x + 1, y + 1, 0xFF000000);
        drawArrowShape(graphics, x, y, color);
    }

    private static void drawArrowShape(Object graphics, int x, int y, int color) {
        Services.PLATFORM.fill(graphics, x, y + 3, x + 11, y + 6, color);
        Services.PLATFORM.fill(graphics, x + 11, y, x + 12, y + 9, color);
        Services.PLATFORM.fill(graphics, x + 12, y + 1, x + 13, y + 8, color);
        Services.PLATFORM.fill(graphics, x + 13, y + 2, x + 14, y + 7, color);
        Services.PLATFORM.fill(graphics, x + 14, y + 3, x + 15, y + 6, color);
        Services.PLATFORM.fill(graphics, x + 15, y + 4, x + 16, y + 5, color);
    }

    private static String shortShapeName(StringLightShape shape) {
        return switch (shape) {
            case DEFAULT -> "Default";
            case CUBE -> "Cube";
            case TINY_CUBE -> "Tiny Cube";
            case POINTED -> "Pointed";
            case MEDIUM_POINTED -> "Med Pointed";
            case TINY_POINTED -> "Tiny Pointed";
        };
    }

    private static String shortStarShapeName(StarShape shape) {
        return switch (shape) {
            case CLASSIC -> "Classic";
            case NO_BASE -> "No Base";
        };
    }
}
