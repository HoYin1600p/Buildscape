package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.ISulfurCubeCushionRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.SulfurCubeModel;
import net.minecraft.client.model.object.cushion.CushionModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.client.renderer.entity.layers.SulfurCubeInnerLayer;
import net.minecraft.client.renderer.entity.state.CushionRenderState;
import net.minecraft.client.renderer.entity.state.SulfurCubeRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SulfurCubeInnerLayer.class)
public abstract class SulfurCubeInnerLayerMixin {

    @Unique
    private CushionModel buildscape$cushionModel;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void buildscape$initCushionModel(
            RenderLayerParent<SulfurCubeRenderState, SulfurCubeModel> parent,
            EntityModelSet modelSet,
            CallbackInfo ci) {
        this.buildscape$cushionModel = new CushionModel(modelSet.bakeLayer(ModelLayers.CUSHION));
    }

    @Inject(
            method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/SulfurCubeRenderState;FF)V",
            at = @At("RETURN")
    )
    private void buildscape$renderCushion(
            PoseStack poseStack,
            SubmitNodeCollector bufferSource,
            int packedLight,
            SulfurCubeRenderState renderState,
            float yRot,
            float xRot,
            CallbackInfo ci
    ) {
        if (renderState instanceof ISulfurCubeCushionRenderState cushionStateHolder) {
            BlockModelRenderState cushionBlock = cushionStateHolder.buildscape$getCushionBlock();
            Identifier vanillaTexture = cushionStateHolder.buildscape$getVanillaCushionTexture();
            if (cushionBlock.isEmpty() && vanillaTexture == null) {
                return;
            }
            int overlay = renderState.fuseRemainingTicks > 0.0F && TntRenderer.isLit(renderState.fuseRemainingTicks)
                    ? OverlayTexture.pack(OverlayTexture.u(1.0F), 10)
                    : LivingEntityRenderer.getOverlayCoords(renderState, 0.0F);
            if (!cushionBlock.isEmpty()) {
                poseStack.pushPose();
                try {
                    poseStack.rotate(Axis.XP.rotationDegrees(180.0F));
                    if (renderState.isBaby) {
                        poseStack.scale(0.5F, 0.5F, 0.5F);
                    }
                    // Render flush on the top surface of the sulfur cube outer box
                    poseStack.translate(-0.5F, 0.5625F, -0.5F);
                    cushionBlock.submit(poseStack, bufferSource, renderState.lightCoords, overlay, renderState.outlineColor);
                } finally {
                    poseStack.popPose();
                }
            } else if (this.buildscape$cushionModel != null) {
                CushionRenderState cushionState = new CushionRenderState();
                cushionState.direction = Direction.SOUTH;
                cushionState.texture = vanillaTexture;
                poseStack.pushPose();
                try {
                    if (renderState.isBaby) {
                        poseStack.scale(0.5F, 0.5F, 0.5F);
                    }
                    // CushionModel bottom is y=+0.25 and sulfur cube top is y=-0.5625 in model space.
                    poseStack.translate(0.0F, -0.8125F, 0.0F);
                    bufferSource.submitModel(
                            this.buildscape$cushionModel,
                            cushionState,
                            poseStack,
                            this.buildscape$cushionModel.renderType(vanillaTexture),
                            renderState.lightCoords,
                            overlay,
                            renderState.outlineColor);
                } finally {
                    poseStack.popPose();
                }
            }
        }
    }
}
