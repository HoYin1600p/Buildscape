package com.kingodogo.buildscape.entity;

import com.kingodogo.buildscape.item.ItemDefinition;
import com.kingodogo.buildscape.item.ModItems;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.registry.RegistrySupplier;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class WanderingHomemakerTrades {

    private WanderingHomemakerTrades() {}

    public static List<MerchantOffer> getStandardTrades() {
        List<MerchantOffer> list = new ArrayList<>();
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:sculk_catalyst", "buildscape:sculk_catalyst", 2, 3, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.MUFF_BLOCK, 2, 4, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.CONFETTI_ITEM, 32, 6, 0.05f);
        add(list, new ItemStack(Items.EMERALD, 1),
                com.kingodogo.buildscape.item.CustomizableConfettiItem.createPreset("Christmas Confetti", 16, 0xFF0000, 0xBFFE00, 0xFFFF00),
                6, 1, 0.05f);
        add(list, new ItemStack(Items.EMERALD, 1),
                com.kingodogo.buildscape.item.CustomizableConfettiItem.createPreset("Halloween Confetti", 16, 0xAB87FF, 0xFF5C00),
                6, 1, 0.05f);
        add(list, new ItemStack(Items.EMERALD, 1),
                com.kingodogo.buildscape.item.CustomizableConfettiItem.createPreset("New Year's Confetti", 16, 0xFFD700, 0xC0C0C0),
                6, 1, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:resin_clump", "buildscape:resin_clump", 16, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:resin_block", "buildscape:resin_block", 16, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:creaking_heart", "buildscape:creaking_heart", 2, 2, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.BOTTLE_OF_MIST, 16, 4, 0.05f);
        for (var color : net.minecraft.world.item.DyeColor.values()) {
            if (color == net.minecraft.world.item.DyeColor.WHITE) continue;
            addId(list, new ItemStack(Items.EMERALD, 1), "buildscape:" + color.getName() + "_haze_bush", null, 6, 6, 0.05f);
        }
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:mangrove_propagule", "buildscape:mangrove_propagule", 5, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:poplar_sapling", "buildscape:poplar_sapling", 4, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:cherry_sapling", "buildscape:cherry_sapling", 4, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:pale_oak_sapling", "buildscape:pale_oak_sapling", 4, 8, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.RED_MONETS, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.BLUE_MONETS, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.PURPLE_MONETS, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.LIGHT_BLUE_MONETS, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.PINK_MONETS, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.YELLOW_MONETS, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.CLOVER, 7, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.RED_ROSE_VINES, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.BLACK_ROSE_VINES, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.BLUE_ROSE_VINES, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.WHITE_ROSE_VINES, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.SNOWY_GRASS_BLOCK, 2, 2, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.RED_SPORE_BLOSSOM, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.CYAN_SPORE_BLOSSOM, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.BLUE_SPORE_BLOSSOM, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.PURPLE_SPORE_BLOSSOM, 2, 6, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.ORANGE_SPORE_BLOSSOM, 2, 6, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:icicle", "buildscape:icicle", 32, 8, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 4), ModItems.AURORITE_CRYSTAL, 2, 5, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:sulfur_spike", "buildscape:sulfur_spike", 32, 8, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.PACKED_ICICLE_BLOCK, 4, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:sulfur", "buildscape:sulfur", 4, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:cinnabar", "buildscape:cinnabar", 2, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:wildflowers", "buildscape:wildflowers", 4, 6, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:leaf_litter", "buildscape:leaf_litter", 4, 6, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:short_dry_grass", "buildscape:dry_grass", 6, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:tall_dry_grass", "buildscape:tall_dry_grass", 6, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:bush", "buildscape:bush", 6, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:cactus_flower", "buildscape:cactus_flower", 6, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:red_bush", "buildscape:red_bush", 6, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:firefly_bush", "buildscape:firefly_bush", 6, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:open_eyeblossom", "buildscape:open_eyeblossom", 6, 8, 0.05f);
        addId(list, new ItemStack(Items.EMERALD, 1), "minecraft:closed_eyeblossom", "buildscape:closed_eyeblossom", 6, 8, 0.05f);
        return list;
    }

    public static List<MerchantOffer> getFestiveTrades(Random random) {
        return getFestiveTrades(random, Services.isVersionCluster("minecraft1182"));
    }

    public static List<MerchantOffer> getFestiveTrades(Random random, boolean includeLegacySnowyLeaves) {
        List<MerchantOffer> list = new ArrayList<>();
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.WHITE_SAND, 8, 8, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.GREEN_SAND, 8, 8, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.RED_SAND, 8, 8, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.RED_TILES, 8, 8, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.LIME_TILES, 8, 8, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.SNOW_OVERLAY, 4, 4, 0.05f);

        addRandomDef(list, random, new ItemStack(Items.EMERALD, 1), List.of(
                ModItems.BLACK_FESTIVE_STOCKING, ModItems.BLUE_FESTIVE_STOCKING, ModItems.BROWN_FESTIVE_STOCKING,
                ModItems.CYAN_FESTIVE_STOCKING, ModItems.GRAY_FESTIVE_STOCKING, ModItems.GREEN_FESTIVE_STOCKING,
                ModItems.LIGHT_BLUE_FESTIVE_STOCKING, ModItems.LIGHT_GRAY_FESTIVE_STOCKING,
                ModItems.LIME_FESTIVE_STOCKING,
                ModItems.MAGENTA_FESTIVE_STOCKING, ModItems.ORANGE_FESTIVE_STOCKING, ModItems.PINK_FESTIVE_STOCKING,
                ModItems.PURPLE_FESTIVE_STOCKING, ModItems.RED_FESTIVE_STOCKING, ModItems.WHITE_FESTIVE_STOCKING,
                ModItems.YELLOW_FESTIVE_STOCKING, ModItems.FESTIVE_STOCKING
        ), 8, 4, 0.05f);

        addRandomDef(list, random, new ItemStack(Items.EMERALD, 2), List.of(
                ModItems.WHITE_STRING_LIGHT, ModItems.ORANGE_STRING_LIGHT, ModItems.MAGENTA_STRING_LIGHT,
                ModItems.LIGHT_BLUE_STRING_LIGHT, ModItems.YELLOW_STRING_LIGHT, ModItems.LIME_STRING_LIGHT,
                ModItems.PINK_STRING_LIGHT, ModItems.GRAY_STRING_LIGHT, ModItems.LIGHT_GRAY_STRING_LIGHT,
                ModItems.CYAN_STRING_LIGHT, ModItems.PURPLE_STRING_LIGHT, ModItems.BLUE_STRING_LIGHT,
                ModItems.BROWN_STRING_LIGHT, ModItems.GREEN_STRING_LIGHT, ModItems.RED_STRING_LIGHT,
                ModItems.BLACK_STRING_LIGHT, ModItems.MULTICOLOR_STRING_LIGHT
        ), 16, 8, 0.05f);

        List<RegistrySupplier<ItemDefinition>> snowyLeaves = new ArrayList<>(List.of(
                ModItems.SNOWY_OAK_LEAVES, ModItems.SNOWY_SPRUCE_LEAVES,
                ModItems.SNOWY_BIRCH_LEAVES, ModItems.SNOWY_JUNGLE_LEAVES, ModItems.SNOWY_ACACIA_LEAVES,
                ModItems.SNOWY_DARK_OAK_LEAVES, ModItems.SNOWY_MANGROVE_LEAVES, ModItems.SNOWY_AZALEA_LEAVES,
                ModItems.SNOWY_FLOWERING_AZALEA_LEAVES, ModItems.SNOWY_CHERRY_LEAVES, ModItems.SNOWY_PALE_OAK_LEAVES,
                ModItems.SNOWY_ORANGE_POPLAR_LEAVES, ModItems.SNOWY_RED_POPLAR_LEAVES,
                ModItems.SNOWY_YELLOW_POPLAR_LEAVES));
        if (includeLegacySnowyLeaves && ModItems.SNOWY_LEAVES != null) snowyLeaves.add(0, ModItems.SNOWY_LEAVES);
        addRandomDef(list, random, new ItemStack(Items.EMERALD, 1), snowyLeaves, 8, 8, 0.05f);

        addRandomDef(list, random, new ItemStack(Items.EMERALD, 2), List.of(
                ModItems.WHITE_ORNAMENT, ModItems.ORANGE_ORNAMENT, ModItems.MAGENTA_ORNAMENT,
                ModItems.LIGHT_BLUE_ORNAMENT, ModItems.YELLOW_ORNAMENT, ModItems.LIME_ORNAMENT,
                ModItems.PINK_ORNAMENT, ModItems.GRAY_ORNAMENT, ModItems.LIGHT_GRAY_ORNAMENT,
                ModItems.CYAN_ORNAMENT, ModItems.PURPLE_ORNAMENT, ModItems.BLUE_ORNAMENT,
                ModItems.BROWN_ORNAMENT, ModItems.GREEN_ORNAMENT, ModItems.RED_ORNAMENT,
                ModItems.BLACK_ORNAMENT, ModItems.GLASS_ORNAMENT, ModItems.TINTED_GLASS_ORNAMENT
        ), 16, 8, 0.05f);

        addRandomDef(list, random, new ItemStack(Items.EMERALD, 1), List.of(
                ModItems.WHITE_STAR, ModItems.ORANGE_STAR, ModItems.MAGENTA_STAR,
                ModItems.LIGHT_BLUE_STAR, ModItems.YELLOW_STAR, ModItems.LIME_STAR,
                ModItems.PINK_STAR, ModItems.GRAY_STAR, ModItems.LIGHT_GRAY_STAR,
                ModItems.CYAN_STAR, ModItems.PURPLE_STAR, ModItems.BLUE_STAR,
                ModItems.BROWN_STAR, ModItems.GREEN_STAR, ModItems.RED_STAR,
                ModItems.BLACK_STAR, ModItems.GLOW_STAR
        ), 8, 8, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.PACKED_ICICLE_BLOCK, 8, 8, 0.05f);

        addRandomDef(list, random, new ItemStack(Items.EMERALD, 1), List.of(
                ModItems.GLOW_LIGHTS, ModItems.MULTICOLOR_GLOW_LIGHTS,
                ModItems.WHITE_GLOW_LIGHTS, ModItems.LIGHT_GRAY_GLOW_LIGHTS, ModItems.GRAY_GLOW_LIGHTS,
                ModItems.BLACK_GLOW_LIGHTS, ModItems.BROWN_GLOW_LIGHTS, ModItems.RED_GLOW_LIGHTS,
                ModItems.ORANGE_GLOW_LIGHTS, ModItems.YELLOW_GLOW_LIGHTS, ModItems.LIME_GLOW_LIGHTS,
                ModItems.GREEN_GLOW_LIGHTS, ModItems.CYAN_GLOW_LIGHTS, ModItems.LIGHT_BLUE_GLOW_LIGHTS,
                ModItems.BLUE_GLOW_LIGHTS, ModItems.PURPLE_GLOW_LIGHTS, ModItems.MAGENTA_GLOW_LIGHTS,
                ModItems.PINK_GLOW_LIGHTS
        ), 8, 8, 0.05f);
        addDef(list, new ItemStack(Items.EMERALD, 1), ModItems.FESTIVE_LAMP, 8, 8, 0.05f);
        return list;
    }

    private static void addDef(List<MerchantOffer> list, ItemStack cost, RegistrySupplier<ItemDefinition> supplier,
                               int count, int maxUses, float priceMultiplier) {
        if (supplier == null) return;
        ItemDefinition def = supplier.get();
        if (def == null) return;
        add(list, cost, def.createStack(count), maxUses, 1, priceMultiplier);
    }

    private static void addRandomDef(List<MerchantOffer> list, Random random, ItemStack cost,
                                     List<RegistrySupplier<ItemDefinition>> candidates, int count, int maxUses, float priceMultiplier) {
        List<ItemStack> valid = new ArrayList<>();
        for (RegistrySupplier<ItemDefinition> supplier : candidates) {
            if (supplier == null) continue;
            ItemDefinition def = supplier.get();
            if (def == null) continue;
            ItemStack stack = def.createStack(count);
            if (!stack.isEmpty() && stack.getItem() != Items.AIR) {
                valid.add(stack);
            }
        }
        if (!valid.isEmpty()) {
            add(list, cost, valid.get(random.nextInt(valid.size())), maxUses, 1, priceMultiplier);
        }
    }

    private static void addId(List<MerchantOffer> list, ItemStack cost, String primaryId, String fallbackId,
                              int count, int maxUses, float priceMultiplier) {
        Item item = resolveItem(primaryId);
        if ((item == null || item == Items.AIR) && fallbackId != null) {
            item = resolveItem(fallbackId);
        }
        if (item != null && item != Items.AIR) {
            add(list, cost, new ItemStack(item, count), maxUses, 1, priceMultiplier);
        }
    }

    private static Item resolveItem(String id) {
        if (id == null) return null;
        return Services.PLATFORM.getItem(CommonId.parse(id));
    }

    private static void add(List<MerchantOffer> list, ItemStack cost, ItemStack result, int maxUses, int xp, float priceMultiplier) {
        if (cost == null || cost.isEmpty() || cost.getItem() == Items.AIR) return;
        if (result == null || result.isEmpty() || result.getItem() == Items.AIR) return;
        MerchantOffer offer = Services.PLATFORM.createMerchantOffer(cost, result, maxUses, xp, priceMultiplier);
        if (offer != null) {
            list.add(offer);
        }
    }
}
