package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.item.BiomeBrushItem;
import com.kingodogo.buildscape.item.HammerItem;
import com.kingodogo.buildscape.item.SawItem;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/** Hammers, saws and biome brushes are not all in the vanilla enchantable tags. */
public final class ToolEnchantments {
    private ToolEnchantments() {}

    public static boolean supports(Enchantment enchantment, ItemStack stack) {
        Item item = stack.getItem();
        if (!(item instanceof HammerItem || item instanceof SawItem || item instanceof BiomeBrushItem)) return false;
        var holder = BuiltInRegistries.ENCHANTMENT.wrapAsHolder(enchantment);
        if (item instanceof HammerItem) return Services.PLATFORM.supportsHammerEnchantment(stack, holder);
        if (item instanceof SawItem) return Services.PLATFORM.supportsSawEnchantment(stack, holder);
        return Services.PLATFORM.supportsBiomeBrushEnchantment(stack, holder);
    }
}
