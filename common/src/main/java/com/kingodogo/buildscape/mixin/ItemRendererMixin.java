package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.FestiveRenderTypes;
import com.kingodogo.buildscape.adapter.client.FestiveStackBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.21.4 renders items through ItemStackRenderState (see ItemStackRenderStateMixin, which scopes the buffers to the
 * stack) and dropped getFoilBufferDirect; every item foil now goes through getFoilBuffer or getCompassFoilBuffer.
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {

    @Inject(method = "getFoilBuffer", at = @At("HEAD"), cancellable = true)
    private static void buildscape$festiveFoilBuffer(MultiBufferSource bufferSource, RenderType renderType, boolean isItem, boolean withFoil, CallbackInfoReturnable<VertexConsumer> cir) {
        if (withFoil && FestiveStackBufferSource.isFestive(bufferSource)) {
            cir.setReturnValue(Minecraft.useShaderTransparency() && renderType == Sheets.translucentItemSheet()
                    ? VertexMultiConsumer.create(bufferSource.getBuffer(FestiveRenderTypes.festiveGlintTranslucent()), bufferSource.getBuffer(renderType))
                    : VertexMultiConsumer.create(
                            bufferSource.getBuffer(isItem ? FestiveRenderTypes.festiveGlint() : FestiveRenderTypes.festiveEntityGlint()),
                            bufferSource.getBuffer(renderType)));
        }
    }

    @Inject(method = "getArmorFoilBuffer", at = @At("HEAD"), cancellable = true)
    private static void buildscape$festiveArmorFoilBuffer(MultiBufferSource bufferSource, RenderType renderType, boolean withFoil, CallbackInfoReturnable<VertexConsumer> cir) {
        if (withFoil && FestiveStackBufferSource.isFestive(bufferSource)) {
            cir.setReturnValue(VertexMultiConsumer.create(
                    bufferSource.getBuffer(FestiveRenderTypes.festiveArmorEntityGlint()),
                    bufferSource.getBuffer(renderType)));
        }
    }

    @Inject(method = "getCompassFoilBuffer", at = @At("HEAD"), cancellable = true)
    private static void buildscape$festiveCompassFoilBuffer(MultiBufferSource bufferSource, RenderType renderType, PoseStack.Pose pose, CallbackInfoReturnable<VertexConsumer> cir) {
        if (FestiveStackBufferSource.isFestive(bufferSource)) {
            cir.setReturnValue(VertexMultiConsumer.create(
                    // Keep this version's compass projection; only replace the foil texture.
                    new SheetedDecalTextureGenerator(bufferSource.getBuffer(FestiveRenderTypes.festiveGlint()), pose, ItemRenderer.COMPASS_FOIL_TEXTURE_SCALE),
                    bufferSource.getBuffer(renderType)));
        }
    }
}
