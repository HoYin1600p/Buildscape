package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.block.FlowerClusterBlock;
import com.kingodogo.buildscape.block.FlowerClusterBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBlockRenderer.class)
public abstract class ModelBlockRendererMixin {

    @Unique
    private static final float[][] BUILDSCAPE$QUAD_OFFSETS = {
            {-0.25F, -0.25F},
            {0.25F, -0.25F},
            {-0.25F, 0.25F},
            {0.25F, 0.25F}
    };

    @Shadow
    public abstract void tesselateBlock(
            BlockQuadOutput output, float x, float y, float z,
            BlockAndTintGetter level, BlockPos pos, BlockState state,
            BlockStateModel model, long seed);

    @Inject(method = "tesselateBlock", at = @At("HEAD"), cancellable = true)
    private void buildscape$renderFlowerCluster(
            BlockQuadOutput output, float x, float y, float z,
            BlockAndTintGetter level, BlockPos pos, BlockState state,
            BlockStateModel model, long seed, CallbackInfo ci) {
        if (!(state.getBlock() instanceof FlowerClusterBlock)) {
            return;
        }
        ci.cancel();
        if (level == null || pos == null) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof FlowerClusterBlockEntity be)) {
            return;
        }
        BlockStateModelSet modelSet = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        ItemStack[] slots = be.getSlots();
        for (int i = 0; i < Math.min(slots.length, BUILDSCAPE$QUAD_OFFSETS.length); i++) {
            ItemStack stack = slots[i];
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem bi)) {
                continue;
            }
            BlockState flowerState = bi.getBlock().defaultBlockState();
            BlockStateModel flowerModel = modelSet.get(flowerState);
            this.tesselateBlock(
                    output,
                    x + BUILDSCAPE$QUAD_OFFSETS[i][0],
                    y,
                    z + BUILDSCAPE$QUAD_OFFSETS[i][1],
                    level,
                    pos,
                    flowerState,
                    flowerModel,
                    seed + i
            );
        }
    }
}
