package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.FestiveStackBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
    // 1.21.2+ passes the armour stack itself. Selected by name: Forge 1.21.4 appends the render state to the
    // vanilla parameters, and both start with (PoseStack, MultiBufferSource, ItemStack).
    @ModifyVariable(method = "renderArmorPiece", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private MultiBufferSource buildscape$armorStackBuffers(MultiBufferSource source, PoseStack poseStack, MultiBufferSource bufferSource, ItemStack stack) {
        return FestiveStackBufferSource.forStack(source, stack);
    }
}
