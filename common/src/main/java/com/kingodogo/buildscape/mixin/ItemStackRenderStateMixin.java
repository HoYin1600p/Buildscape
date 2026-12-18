package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.FestiveStackBufferSource;
import com.kingodogo.buildscape.adapter.client.FestiveStackHolder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.4 replaced ItemRenderer.render(ItemStack, ...) with ItemStackRenderState.render. The resolver records the
 * stack (ItemModelResolverMixin) and each render scopes its buffers to it, so the foil hooks see the right stack.
 */
@Mixin(ItemStackRenderState.class)
public abstract class ItemStackRenderStateMixin implements FestiveStackHolder {
    @Unique
    private ItemStack buildscape$festiveStack = ItemStack.EMPTY;

    @Override
    public ItemStack buildscape$getFestiveStack() {
        return buildscape$festiveStack;
    }

    @Override
    public void buildscape$setFestiveStack(ItemStack stack) {
        buildscape$festiveStack = stack == null ? ItemStack.EMPTY : stack;
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void buildscape$forgetStack(CallbackInfo ci) {
        buildscape$festiveStack = ItemStack.EMPTY;
    }

    @ModifyVariable(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private MultiBufferSource buildscape$stackBuffers(MultiBufferSource source) {
        return FestiveStackBufferSource.forStack(source, buildscape$festiveStack);
    }
}
