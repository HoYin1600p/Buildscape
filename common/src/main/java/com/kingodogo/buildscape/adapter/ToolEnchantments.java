package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.item.BiomeBrushItem;
import com.kingodogo.buildscape.item.HammerItem;
import com.kingodogo.buildscape.item.SawItem;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** Hammers, saws and biome brushes are not all in the vanilla enchantable tags. */
public final class ToolEnchantments {
    private static final HolderOwner<Enchantment> OWNER = new HolderOwner<>() {};

    private ToolEnchantments() {}

    public static boolean supports(Enchantment enchantment, ItemStack stack) {
        Item item = stack.getItem();
        if (!(item instanceof HammerItem || item instanceof SawItem || item instanceof BiomeBrushItem)) return false;
        Holder<Enchantment> holder = keyedHolder(enchantment);
        if (holder == null) return false;
        if (item instanceof HammerItem) return Services.PLATFORM.supportsHammerEnchantment(stack, holder);
        if (item instanceof SawItem) return Services.PLATFORM.supportsSawEnchantment(stack, holder);
        return Services.PLATFORM.supportsBiomeBrushEnchantment(stack, holder);
    }

    /** Enchantments are datapack objects with no registry at hand, so identify them by their description id. */
    private static Holder<Enchantment> keyedHolder(Enchantment enchantment) {
        if (!(enchantment.description().getContents() instanceof TranslatableContents contents)) return null;
        for (var key : java.util.List.of(Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.SILK_TOUCH)) {
            if (contents.getKey().equals(Util.makeDescriptionId("enchantment", key.location()))) {
                return Holder.Reference.createStandAlone(OWNER, key);
            }
        }
        return null;
    }
}
