package com.kingodogo.buildscape.client.renderer;

import com.kingodogo.buildscape.block.FlowerClusterBlockEntity;
import com.kingodogo.buildscape.platform.Services;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders up to 4 miniature quadrant flowers inside {@link FlowerClusterBlockEntity}.
 */
public final class FlowerClusterBlockEntityRenderer {

    private static final float[][] OFFSETS = {
            {0.25f, 0.25f},
            {0.75f, 0.25f},
            {0.25f, 0.75f},
            {0.75f, 0.75f}
    };

    private FlowerClusterBlockEntityRenderer() {}

    public static void render(FlowerClusterBlockEntity be, float partialTicks, PoseStack poseStack,
                              Object buffer, int packedLight, int packedOverlay) {
        if (be == null || be.getLevel() == null
                || Services.isVersionCluster("minecraft262")
                || Services.isVersionCluster("minecraft263")
                || Services.isVersionCluster("minecraft264")) {
            return;
        }
        ItemStack[] slots = be.getSlots();
        for (int i = 0; i < Math.min(slots.length, OFFSETS.length); i++) {
            ItemStack stack = slots[i];
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem bi)) {
                continue;
            }
            BlockState flowerState = bi.getBlock().defaultBlockState();
            poseStack.pushPose();
            poseStack.translate(OFFSETS[i][0] - 0.5f, 0.0f, OFFSETS[i][1] - 0.5f);
            Services.PLATFORM.renderBlockModelWithTint(flowerState, be.getBlockPos(), be.getLevel(),
                    poseStack, buffer, packedLight, packedOverlay);
            poseStack.popPose();
        }
    }
}
