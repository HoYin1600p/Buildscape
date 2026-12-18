package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.FestiveStackHolder;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records which stack an ItemStackRenderState shows; the first stack wins, so a bundle keeps its own foil. */
@Mixin(ItemModelResolver.class)
public abstract class ItemModelResolverMixin {
    @Inject(method = "appendItemLayers", at = @At("HEAD"))
    private void buildscape$rememberStack(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context,
            Level level, LivingEntity entity, int seed, CallbackInfo ci) {
        FestiveStackHolder holder = (FestiveStackHolder) state;
        if (holder.buildscape$getFestiveStack().isEmpty()) holder.buildscape$setFestiveStack(stack);
    }
}
