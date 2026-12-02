package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.RotateBlockPacket;
import com.kingodogo.buildscape.network.RotateBlockPacket.ArrowDirection;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WrenchClientHandler {

    public static boolean hasWrench(Player player) {
        if (player == null) return false;
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        Item wrench = Services.PLATFORM.getItem(new CommonId("buildscape", "wrench"));
        if (wrench == null) return false;
        return (!mainHand.isEmpty() && mainHand.getItem() == wrench) ||
               (!offHand.isEmpty() && offHand.getItem() == wrench);
    }

    public static boolean shouldCancelBlockHighlight(LocalPlayer player, HitResult target) {
        if (player == null || !player.isCrouching()) return false;
        if (!hasWrench(player)) return false;
        if (target == null || target.getType() != HitResult.Type.BLOCK) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        BlockPos pos = ((BlockHitResult) target).getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        return !state.isAir();
    }

    public static void renderWrenchHighlight(PoseStack poseStack, Object bufferSource, Camera camera, BlockPos pos, BlockState state, LocalPlayer player) {
        renderWrenchHighlight(poseStack, bufferSource, Services.PLATFORM.getCameraPosition(camera), pos, state, player);
    }

    public static void renderWrenchHighlight(PoseStack poseStack, Object bufferSource, Vec3 cameraPos, BlockPos pos, BlockState state, LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        poseStack.pushPose();
        poseStack.translate(pos.getX() - cameraPos.x, pos.getY() - cameraPos.y, pos.getZ() - cameraPos.z);

        VoxelShape shape = state.getShape(mc.level, pos, CollisionContext.of(player));
        if (!shape.isEmpty()) {
            AABB bounds = shape.bounds();
            renderGlowingOutline(poseStack, bufferSource, bounds);
        }

        poseStack.popPose();
    }

    public static void renderGlowingOutline(PoseStack poseStack, Object bufferSource, AABB box) {
        Services.PLATFORM.renderLineBox(
                poseStack, bufferSource,
                box.minX, box.minY, box.minZ,
                box.maxX, box.maxY, box.maxZ,
                1.0f, 0.6f, 0.1f, 1.0f
        );

        AABB inflated = box.inflate(0.003);
        Services.PLATFORM.renderLineBox(
                poseStack, bufferSource,
                inflated.minX, inflated.minY, inflated.minZ,
                inflated.maxX, inflated.maxY, inflated.maxZ,
                1.0f, 0.85f, 0.4f, 0.6f
        );
    }

    public static final int GLFW_PRESS = 1;
    public static final int GLFW_KEY_RIGHT = 262;
    public static final int GLFW_KEY_LEFT = 263;
    public static final int GLFW_KEY_DOWN = 264;
    public static final int GLFW_KEY_UP = 265;
    public static final int GLFW_KEY_KP_2 = 322;
    public static final int GLFW_KEY_KP_4 = 324;
    public static final int GLFW_KEY_KP_6 = 326;
    public static final int GLFW_KEY_KP_8 = 328;

    private static boolean wasUpDown = false;
    private static boolean wasDownDown = false;
    private static boolean wasLeftDown = false;
    private static boolean wasRightDown = false;
    private static long lastWrenchActionMs = 0L;

    public static void clientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (Services.PLATFORM.isScreenOpen() || mc.player == null || mc.level == null) {
            wasUpDown = false;
            wasDownDown = false;
            wasLeftDown = false;
            wasRightDown = false;
            return;
        }
        boolean upDown = Services.PLATFORM.isKeyDown(GLFW_KEY_UP) || Services.PLATFORM.isKeyDown(GLFW_KEY_KP_8);
        boolean downDown = Services.PLATFORM.isKeyDown(GLFW_KEY_DOWN) || Services.PLATFORM.isKeyDown(GLFW_KEY_KP_2);
        boolean leftDown = Services.PLATFORM.isKeyDown(GLFW_KEY_LEFT) || Services.PLATFORM.isKeyDown(GLFW_KEY_KP_4);
        boolean rightDown = Services.PLATFORM.isKeyDown(GLFW_KEY_RIGHT) || Services.PLATFORM.isKeyDown(GLFW_KEY_KP_6);

        if (upDown && !wasUpDown) sendWrenchAction(mc, ArrowDirection.UP);
        if (downDown && !wasDownDown) sendWrenchAction(mc, ArrowDirection.DOWN);
        if (leftDown && !wasLeftDown) sendWrenchAction(mc, ArrowDirection.LEFT);
        if (rightDown && !wasRightDown) sendWrenchAction(mc, ArrowDirection.RIGHT);

        wasUpDown = upDown;
        wasDownDown = downDown;
        wasLeftDown = leftDown;
        wasRightDown = rightDown;
    }

    private static boolean sendWrenchAction(Minecraft mc, ArrowDirection dir) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !hasWrench(player)) return false;
        HitResult hit = mc.hitResult;
        if (hit == null || hit.getType() != HitResult.Type.BLOCK) return false;
        BlockPos pos = ((BlockHitResult) hit).getBlockPos();

        boolean isHollowScale = (dir == ArrowDirection.UP || dir == ArrowDirection.DOWN)
                && mc.level.getBlockEntity(pos) instanceof com.kingodogo.buildscape.block.HollowLogBlockEntity hollowBe
                && hollowBe.hasAnyDecoration();
        if (!isHollowScale && !player.isCrouching()) return false;

        long now = System.currentTimeMillis();
        if (now - lastWrenchActionMs < 80L) return true;
        lastWrenchActionMs = now;
        PacketFactory.sendToServer(new RotateBlockPacket(pos, dir, player.getDirection()));
        return true;
    }

    public static boolean handleKeyInput(int key, int action) {
        if (action != GLFW_PRESS) return false;

        Minecraft mc = Minecraft.getInstance();
        if (Services.PLATFORM.isScreenOpen() || mc.player == null || mc.level == null) return false;

        ArrowDirection arrowDir = switch (key) {
            case GLFW_KEY_UP, GLFW_KEY_KP_8 -> ArrowDirection.UP;
            case GLFW_KEY_DOWN, GLFW_KEY_KP_2 -> ArrowDirection.DOWN;
            case GLFW_KEY_LEFT, GLFW_KEY_KP_4 -> ArrowDirection.LEFT;
            case GLFW_KEY_RIGHT, GLFW_KEY_KP_6 -> ArrowDirection.RIGHT;
            default -> null;
        };

        return arrowDir != null && sendWrenchAction(mc, arrowDir);
    }

    public static void renderOverlay(Object poseStackOrGraphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || Services.PLATFORM.isScreenOpen()) return;
        if (!hasWrench(mc.player)) return;

        HitResult hitResult = mc.hitResult;
        if (hitResult == null || hitResult.getType() != HitResult.Type.BLOCK) return;

        BlockPos pos = ((BlockHitResult) hitResult).getBlockPos();
        if (!(mc.level.getBlockEntity(pos) instanceof com.kingodogo.buildscape.block.HollowLogBlockEntity hollowBe)) return;
        boolean hasStand = hollowBe.getArmorStandData().isPresent();
        if (!hasStand && !hollowBe.hasAnyDecoration()) return;

        var font = mc.font;
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        float scale = hollowBe.getRenderConfig().getScale();
        String sizeLabel;
        if (hasStand) {
            sizeLabel = scale <= 0.01F ? "1/4 (Small)"
                    : (scale < 0.42F ? "2/4 (Medium)"
                    : (scale < 0.52F ? "3/4 (Large)" : "4/4 (Max)"));
        } else {
            sizeLabel = scale <= 0.01F ? "1/2 (Small)" : "2/2 (Medium)";
        }

        com.kingodogo.buildscape.client.screen.ConfigThemes.Theme theme =
                com.kingodogo.buildscape.client.screen.ConfigThemes.getCurrentTheme();

        String title = (hasStand ? "Armor Stand" : "Hollow Log") + " \u2022 " + sizeLabel;
        String lineRotate = "Right-Click \u2192 Rotate";
        String lineUp = "\u25B2 Arrow Up \u2192 Bigger";
        String lineDown = "\u25BC Arrow Down \u2192 Smaller";

        int textW = Math.max(font.width(title), Math.max(font.width(lineUp), font.width(lineDown)));
        textW = Math.max(textW, font.width(lineRotate));

        int iconPad = hasStand ? 22 : 0;
        int overlayW = textW + 22 + iconPad;
        int overlayH = 22 + 3 * 11 + 6;

        double mcScale = mc.getWindow() != null ? mc.getWindow().getGuiScale() : 2.0;
        float uiScale = com.kingodogo.buildscape.client.screen.GuiScaleHelper.calculateUiScale(screenWidth, screenHeight, mcScale);
        int effW = com.kingodogo.buildscape.client.screen.GuiScaleHelper.getEffectiveWidth(screenWidth, uiScale);
        int effH = com.kingodogo.buildscape.client.screen.GuiScaleHelper.getEffectiveHeight(screenHeight, uiScale);

        int x = effW - overlayW - 8;
        int y = effH - overlayH - 8;

        boolean scaled = Math.abs(uiScale - 1.0F) > 0.001F;
        if (scaled) {
            Services.PLATFORM.pushGuiPose(poseStackOrGraphics);
            Services.PLATFORM.scaleGuiPose(poseStackOrGraphics, uiScale, uiScale);
        }
        try {
            PillarOverlayHandler.renderPanelBackground(poseStackOrGraphics, x, y, overlayW, overlayH);

            if (hasStand) {
                Services.PLATFORM.renderGuiItem(poseStackOrGraphics,
                        new ItemStack(net.minecraft.world.item.Items.ARMOR_STAND),
                        x + 8, y + (overlayH - 16) / 2);
            }

            int contentCenterX = x + 6 + iconPad + (overlayW - 12 - iconPad) / 2;
            int ty = y + 8;
            Services.PLATFORM.drawShadow(poseStackOrGraphics, font, title, contentCenterX - font.width(title) / 2, ty, theme.colorAccent);
            ty += 14;
            Services.PLATFORM.drawShadow(poseStackOrGraphics, font, lineRotate, contentCenterX - font.width(lineRotate) / 2, ty, theme.colorTextWhite);
            ty += 11;
            Services.PLATFORM.drawShadow(poseStackOrGraphics, font, lineUp, contentCenterX - font.width(lineUp) / 2, ty, theme.colorTextSilver);
            ty += 11;
            Services.PLATFORM.drawShadow(poseStackOrGraphics, font, lineDown, contentCenterX - font.width(lineDown) / 2, ty, theme.colorTextSilver);
        } finally {
            if (scaled) {
                Services.PLATFORM.popGuiPose(poseStackOrGraphics);
            }
        }
    }
}
