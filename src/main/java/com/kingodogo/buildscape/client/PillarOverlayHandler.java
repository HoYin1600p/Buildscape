package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.block.PillarBlock;
import com.kingodogo.buildscape.block.PillarBlockEntity;
import com.kingodogo.buildscape.entity.ColoredItemFrameEntity;
import com.kingodogo.buildscape.event.ItemFrameParticleHandler;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

public class PillarOverlayHandler {

    private static final int MARGIN_RIGHT = 5;
    private static final int MARGIN_BOTTOM = 5;

    private static final int SWATCH_SIZE = 14;
    private static final int SWATCH_SPACING = 3;
    private static final int SWATCH_BORDER = 1;

    private static final int LIME_COLOR = 0xFF32CD32;
    private static final int BORDER_WIDTH = 2;
    private static final int CORNER_RADIUS = 3;

    public static void renderOverlay(Object poseStackOrGraphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        HitResult hitResult = mc.hitResult;
        if (hitResult == null) {
            return;
        }

        if (hitResult.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHit = (EntityHitResult) hitResult;
            // Colored frames extend ItemFrame on some versions, so they are matched first.
            if (entityHit.getEntity() instanceof ColoredItemFrameEntity coloredFrame) {
                if (ItemFrameParticleHandler.hasCustomColorsColored(coloredFrame)) {
                    renderColoredItemFrameOverlay(poseStackOrGraphics, mc, coloredFrame);
                }
            } else if (entityHit.getEntity() instanceof ItemFrame itemFrame
                    && ItemFrameParticleHandler.hasCustomColors(itemFrame)) {
                renderItemFrameOverlay(poseStackOrGraphics, mc, itemFrame);
            }
            return;
        }

        if (hitResult.getType() != HitResult.Type.BLOCK) {
            return;
        }

        BlockHitResult blockHit = (BlockHitResult) hitResult;
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);

        if (!(state.getBlock() instanceof PillarBlock)) {
            return;
        }

        ItemStack mainHand = mc.player.getMainHandItem();
        ItemStack offHand = mc.player.getOffhandItem();
        boolean holdingDye =
                mainHand.getItem() instanceof DyeItem ||
                        offHand.getItem() instanceof DyeItem;
        if (!holdingDye) {
            return;
        }

        BlockEntity be = mc.level.getBlockEntity(pos);
        if (!(be instanceof PillarBlockEntity pillarBE)) {
            return;
        }

        if (!pillarBE.hasCustomColors()) {
            return;
        }

        renderPillarOverlay(poseStackOrGraphics, mc, pillarBE);
    }

    private static void renderItemFrameOverlay(
            Object poseStackOrGraphics,
            Minecraft mc,
            ItemFrame itemFrame
    ) {
        Font font = mc.font;
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        String frameId = ItemFrameParticleHandler.getFrameId(itemFrame);
        List<String> colors = ItemFrameParticleHandler.getParticleColors(itemFrame);

        if (frameId == null && (colors == null || colors.isEmpty())) {
            return;
        }

        renderOverlayContent(
                poseStackOrGraphics,
                font,
                screenWidth,
                screenHeight,
                frameId != null ? frameId : "Unknown",
                colors,
                ItemFrameParticleHandler.MAX_DYE_COLORS
        );
    }

    private static void renderColoredItemFrameOverlay(
            Object poseStackOrGraphics,
            Minecraft mc,
            ColoredItemFrameEntity frame
    ) {
        String frameId = ItemFrameParticleHandler.getFrameIdColored(frame);
        renderOverlayContent(
                poseStackOrGraphics,
                mc.font,
                mc.getWindow().getGuiScaledWidth(),
                mc.getWindow().getGuiScaledHeight(),
                frameId != null ? frameId : "Unknown",
                ItemFrameParticleHandler.getParticleColorsColored(frame),
                ItemFrameParticleHandler.MAX_DYE_COLORS
        );
    }

    private static void renderPillarOverlay(
            Object poseStackOrGraphics,
            Minecraft mc,
            PillarBlockEntity pillarBE
    ) {
        Font font = mc.font;
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        String pillarId = pillarBE.getPillarId();
        List<String> colors = pillarBE.getParticleColors();

        if (pillarId == null && (colors == null || colors.isEmpty())) {
            return;
        }

        renderOverlayContent(
                poseStackOrGraphics,
                font,
                screenWidth,
                screenHeight,
                pillarId != null ? pillarId : "Unknown",
                colors,
                PillarBlockEntity.MAX_DYE_COLORS
        );
    }

    private static void renderOverlayContent(
            Object poseStackOrGraphics,
            Font font,
            int screenWidth,
            int screenHeight,
            String id,
            List<String> colors,
            int maxColors
    ) {
        int numColors = colors != null ? colors.size() : 0;
        int swatchRowWidth = numColors > 0
                ? numColors * (SWATCH_SIZE + SWATCH_SPACING) - SWATCH_SPACING
                : 0;

        int idWidth = font.width(id);

        String colorCountText = "Colors: " + numColors + "/" + maxColors;
        int colorCountWidth = font.width(colorCountText);

        int overlayWidth =
                Math.max(idWidth, Math.max(colorCountWidth, swatchRowWidth)) + 16;
        int overlayHeight = 10 + 12 + SWATCH_SIZE + 12 + 8;

        Minecraft mc = Minecraft.getInstance();
        double mcScale = mc.getWindow() != null ? mc.getWindow().getGuiScale() : 2.0;
        float uiScale = com.kingodogo.buildscape.client.screen.GuiScaleHelper.calculateUiScale(screenWidth, screenHeight, mcScale);
        int effW = com.kingodogo.buildscape.client.screen.GuiScaleHelper.getEffectiveWidth(screenWidth, uiScale);
        int effH = com.kingodogo.buildscape.client.screen.GuiScaleHelper.getEffectiveHeight(screenHeight, uiScale);

        int x = effW - overlayWidth - MARGIN_RIGHT;
        int y = effH - overlayHeight - MARGIN_BOTTOM;

        boolean scaled = Math.abs(uiScale - 1.0F) > 0.001F;
        if (scaled) {
            Services.PLATFORM.pushGuiPose(poseStackOrGraphics);
            Services.PLATFORM.scaleGuiPose(poseStackOrGraphics, uiScale, uiScale);
        }
        try {
            renderPanelBackground(poseStackOrGraphics, x, y, overlayWidth, overlayHeight);

            com.kingodogo.buildscape.client.screen.ConfigThemes.Theme theme =
                    com.kingodogo.buildscape.client.screen.ConfigThemes.getCurrentTheme();
            int textX = x + (overlayWidth - idWidth) / 2;
            int textY = y + 7;
            Services.PLATFORM.drawShadow(poseStackOrGraphics, font, id, textX, textY, theme.colorAccent);
            renderTitleDivider(poseStackOrGraphics, x + 8, textY + 10, overlayWidth - 16);

            if (numColors > 0) {
                int swatchStartX = x + (overlayWidth - swatchRowWidth) / 2;
                int swatchY = textY + 14;

                for (int i = 0; i < numColors; i++) {
                    String colorCode = colors.get(i);
                    int color = parseColorCode(colorCode);
                    int swatchX = swatchStartX + i * (SWATCH_SIZE + SWATCH_SPACING);

                    Services.PLATFORM.fill(poseStackOrGraphics, swatchX - SWATCH_BORDER, swatchY - SWATCH_BORDER, swatchX + SWATCH_SIZE + SWATCH_BORDER, swatchY + SWATCH_SIZE + SWATCH_BORDER, 0xFF000000);
                    Services.PLATFORM.fill(poseStackOrGraphics, swatchX, swatchY, swatchX + SWATCH_SIZE, swatchY + SWATCH_SIZE, 0xFF000000 | color);
                }

                int countY = swatchY + SWATCH_SIZE + 4;
                int countX = x + (overlayWidth - colorCountWidth) / 2;
                Services.PLATFORM.drawShadow(poseStackOrGraphics, font, colorCountText, countX, countY, theme.colorTextSilver);
            }
        } finally {
            if (scaled) {
                Services.PLATFORM.popGuiPose(poseStackOrGraphics);
            }
        }
    }

    static void renderTitleDivider(Object poseStackOrGraphics, int x, int y, int width) {
        if (width <= 2) return;
        int half = width / 2;
        com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.drawHorizontalGradientLine(
                poseStackOrGraphics, x, y, half, 0x00FFFFFF, 0xCCFFFFFF, 1.0F);
        com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.drawHorizontalGradientLine(
                poseStackOrGraphics, x + half, y, width - half, 0xCCFFFFFF, 0x00FFFFFF, 1.0F);
    }

    static void renderPanelBackground(Object poseStackOrGraphics, int x, int y, int overlayWidth, int overlayHeight) {
        com.kingodogo.buildscape.client.screen.ConfigThemes.Theme theme =
                com.kingodogo.buildscape.client.screen.ConfigThemes.getCurrentTheme();
        int frameColor = theme.colorFrameBlack;
        int chassisColor = (theme.colorChassisBody & 0x00FFFFFF) | 0xF0000000;
        int innerColor = (theme.colorInnerDark & 0x00FFFFFF) | 0xEB000000;
        int bevelHighlight = theme.colorBevelHighlight;
        int bevelShadow = theme.colorBevelShadow;

        // 1. Outer black frame (1px)
        Services.PLATFORM.fill(poseStackOrGraphics, x, y, x + overlayWidth, y + overlayHeight, frameColor);
        // 2. Chassis body (inset 1px)
        Services.PLATFORM.fill(poseStackOrGraphics, x + 1, y + 1, x + overlayWidth - 1, y + overlayHeight - 1, chassisColor);
        // 3. Outer bevel (uniform 1px on all 4 sides: white gradient top & left, shadow bottom & right)
        com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.drawHorizontalGradientLine(
                poseStackOrGraphics, x + 1, y + 1, overlayWidth - 2,
                0xD0FFFFFF, theme.colorBorderShadow, 1.0F);
        com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenDrawing.drawVerticalGradientLine(
                poseStackOrGraphics, x + 1, y + 1, overlayHeight - 2,
                0xD0FFFFFF, theme.colorBorderShadow, 1.0F);
        Services.PLATFORM.fill(poseStackOrGraphics, x + 1, y + overlayHeight - 2, x + overlayWidth - 1, y + overlayHeight - 1, bevelShadow);
        Services.PLATFORM.fill(poseStackOrGraphics, x + overlayWidth - 2, y + 1, x + overlayWidth - 1, y + overlayHeight - 1, bevelShadow);
        // 4. Inner bevel (uniform 1px on all 4 sides: recessed shadow top/left, highlight bottom/right)
        int ix = x + 4;
        int iy = y + 4;
        int iw = overlayWidth - 8;
        int ih = overlayHeight - 8;
        Services.PLATFORM.fill(poseStackOrGraphics, ix, iy, ix + iw, iy + ih, innerColor);
        Services.PLATFORM.fill(poseStackOrGraphics, ix, iy, ix + iw, iy + 1, bevelShadow);
        Services.PLATFORM.fill(poseStackOrGraphics, ix, iy, ix + 1, iy + ih, bevelShadow);
        Services.PLATFORM.fill(poseStackOrGraphics, ix, iy + ih - 1, ix + iw, iy + ih, bevelHighlight);
        Services.PLATFORM.fill(poseStackOrGraphics, ix + iw - 1, iy, ix + iw, iy + ih, bevelHighlight);
    }

    private static void drawRoundedBorder(
            Object poseStackOrGraphics,
            int x,
            int y,
            int width,
            int height,
            int color,
            int borderWidth,
            int cornerRadius
    ) {
        for (int i = 0; i < borderWidth; i++) {
            Services.PLATFORM.fill(poseStackOrGraphics, x + cornerRadius, y + i, x + width - cornerRadius, y + i + 1, color);
            Services.PLATFORM.fill(poseStackOrGraphics, x + cornerRadius, y + height - borderWidth + i, x + width - cornerRadius, y + height - borderWidth + i + 1, color);
            Services.PLATFORM.fill(poseStackOrGraphics, x + i, y + cornerRadius, x + i + 1, y + height - cornerRadius, color);
            Services.PLATFORM.fill(poseStackOrGraphics, x + width - borderWidth + i, y + cornerRadius, x + width - borderWidth + i + 1, y + height - cornerRadius, color);
        }

        Services.PLATFORM.fill(poseStackOrGraphics, x + 1, y, x + cornerRadius, y + borderWidth, color);
        Services.PLATFORM.fill(poseStackOrGraphics, x, y + 1, x + borderWidth, y + cornerRadius, color);
        Services.PLATFORM.fill(poseStackOrGraphics, x + width - cornerRadius, y, x + width - 1, y + borderWidth, color);
        Services.PLATFORM.fill(poseStackOrGraphics, x + width - borderWidth, y + 1, x + width, y + cornerRadius, color);

        Services.PLATFORM.fill(poseStackOrGraphics, x + 1, y + height - borderWidth, x + cornerRadius, y + height, color);
        Services.PLATFORM.fill(poseStackOrGraphics, x, y + height - cornerRadius, x + borderWidth, y + height - 1, color);
        Services.PLATFORM.fill(poseStackOrGraphics, x + width - cornerRadius, y + height - borderWidth, x + width - 1, y + height, color);
        Services.PLATFORM.fill(poseStackOrGraphics, x + width - borderWidth, y + height - cornerRadius, x + width, y + height - 1, color);
    }

    private static int parseColorCode(String colorCode) {
        if (colorCode == null || colorCode.isEmpty()) {
            return 0xFFFFFF;
        }

        try {
            String hex = colorCode.startsWith("#") ? colorCode.substring(1) : colorCode;
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            return 0xFFFFFF;
        }
    }
}
