package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.ToolEnchantments;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public abstract class ToolEnchantmentMixin {
    @Inject(method = {"canEnchant", "isSupportedItem", "isPrimaryItem"}, at = @At("HEAD"), cancellable = true)
    private void buildscape$allowToolEnchantments(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (ToolEnchantments.supports((Enchantment) (Object) this, stack)) cir.setReturnValue(true);
    }
}
