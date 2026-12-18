package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.FestiveStackBufferSource;
import com.kingodogo.buildscape.adapter.client.FestiveStackHolder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.client.renderer.entity.state.ThrownTridentRenderState;
import net.minecraft.world.entity.projectile.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.2+ renders from a render state that keeps only the foil flag. The extracted trident's stack is attached to
 * that state (ThrownTridentRenderStateMixin), so each render scopes its buffers to its own trident.
 */
@Mixin(ThrownTridentRenderer.class)
public class ThrownTridentRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/projectile/ThrownTrident;Lnet/minecraft/client/renderer/entity/state/ThrownTridentRenderState;F)V", at = @At("RETURN"))
    private void buildscape$rememberTridentStack(ThrownTrident thrownTrident, ThrownTridentRenderState state, float partialTick, CallbackInfo ci) {
        ((FestiveStackHolder) state).buildscape$setFestiveStack(
                com.kingodogo.buildscape.mixinsupport.MixinFactory.getThrownTridentItem(thrownTrident));
    }

    @ModifyVariable(method = "render(Lnet/minecraft/client/renderer/entity/state/ThrownTridentRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private MultiBufferSource buildscape$tridentStackBuffers(MultiBufferSource source, ThrownTridentRenderState state) {
        return FestiveStackBufferSource.forStack(source, ((FestiveStackHolder) state).buildscape$getFestiveStack());
    }
}
