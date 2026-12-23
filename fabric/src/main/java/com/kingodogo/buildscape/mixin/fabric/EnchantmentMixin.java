package com.kingodogo.buildscape.mixin.fabric;

import com.kingodogo.buildscape.item.BiomeBrushItem;
import com.kingodogo.buildscape.item.HammerItem;
import com.kingodogo.buildscape.item.SawItem;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {

    @Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
    private void buildscape$toolEnchantments(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Enchantment self = (Enchantment) (Object) this;
        if (stack.getItem() instanceof HammerItem) {
            cir.setReturnValue(Services.PLATFORM.supportsHammerEnchantment(stack, self));
        } else if (stack.getItem() instanceof SawItem) {
            cir.setReturnValue(Services.PLATFORM.supportsSawEnchantment(stack, self));
        } else if (stack.getItem() instanceof BiomeBrushItem) {
            cir.setReturnValue(Services.PLATFORM.supportsBiomeBrushEnchantment(stack, self));
        }
    }
}
