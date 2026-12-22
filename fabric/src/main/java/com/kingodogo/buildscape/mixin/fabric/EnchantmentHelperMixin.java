package com.kingodogo.buildscape.mixin.fabric;

import com.kingodogo.buildscape.item.BiomeBrushItem;
import com.kingodogo.buildscape.item.HammerItem;
import com.kingodogo.buildscape.item.SawItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** Vanilla table offers filter by enchantment category, which excludes these tools. */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {

    @Inject(method = "getAvailableEnchantmentResults", at = @At("HEAD"), cancellable = true)
    private static void buildscape$toolTableOffers(int power, ItemStack stack, boolean allowTreasure,
                                                   CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        if (!(stack.getItem() instanceof HammerItem || stack.getItem() instanceof SawItem
                || stack.getItem() instanceof BiomeBrushItem)) return;
        List<EnchantmentInstance> results = new ArrayList<>();
        for (Enchantment enchantment : BuiltInRegistries.ENCHANTMENT) {
            if ((enchantment.isTreasureOnly() && !allowTreasure) || !enchantment.isDiscoverable()
                    || !enchantment.canEnchant(stack)) continue;
            for (int level = enchantment.getMaxLevel(); level >= enchantment.getMinLevel(); level--) {
                if (power >= enchantment.getMinCost(level) && power <= enchantment.getMaxCost(level)) {
                    results.add(new EnchantmentInstance(enchantment, level));
                    break;
                }
            }
        }
        cir.setReturnValue(results);
    }
}
