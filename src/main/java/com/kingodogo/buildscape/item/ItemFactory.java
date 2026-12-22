package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.platform.Services;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
public final class ItemFactory {

    private ItemFactory() {}
    public static BlockItem createBlockItem(Block block, CommonItemProperties props) {
        com.kingodogo.buildscape.util.CommonId id = Services.PLATFORM.getBlockId(block);
        if (id == null) throw new IllegalArgumentException("Block item requires the block's registry id");
        return createBlockItem(id, block, props);
    }
    public static BlockItem createBlockItem(String id, Block block, CommonItemProperties props) {
        return createBlockItem(new com.kingodogo.buildscape.util.CommonId(
                com.kingodogo.buildscape.BuildscapeCommon.MOD_ID, id), block, props);
    }
    private static BlockItem createBlockItem(com.kingodogo.buildscape.util.CommonId registryId, Block block, CommonItemProperties props) {
        String id = registryId.getPath();
        Item.Properties p = Services.PLATFORM.prepareBlockItemProperties(registryId, createProperties(props));
        if (block instanceof com.kingodogo.buildscape.block.HazeBushBlock bush) {
            return bush.createHazeItem(p);
        }
        if ("muff_block".equals(id)) {
            return Services.PLATFORM.createMuffBlockItem(block, p);
        }
        if ("cascade_block".equals(id) || "cascade_block_no_mist".equals(id)) {
            return Services.PLATFORM.createMistBlockItem(block, p);
        }
        if ("festive_star".equals(id)) {
            return Services.PLATFORM.createFestiveStarItem(block, p);
        }
        if ("golden_jar".equals(id)) {
            return Services.PLATFORM.createGoldenJarItem(block, p);
        }
        if (id.contains("glass_jar") || id.contains("creeper_jar")) {
            return Services.PLATFORM.createGlassJarItem(block, p);
        }
        if (id.contains("festive_stocking")) {
            String color = id.equals("festive_stocking") ? null : id.replace("_festive_stocking", "");
            return Services.PLATFORM.createFestiveStockingItem(block, p, color);
        }
        if (block instanceof com.kingodogo.buildscape.block.SnowyLargeFernBlock
                || block instanceof com.kingodogo.buildscape.block.SnowyTallGrassBlock) {
            return Services.PLATFORM.createDoublePlantBlockItem(block, p);
        }
        if (block instanceof com.kingodogo.buildscape.block.CushionBlock) {
            return new CushionBlockItem(block, p, getColorFromId(id));
        }
        if (block instanceof com.kingodogo.buildscape.block.StringLightBlock) {
            return Services.PLATFORM.createStringLightBlockItem(block, p);
        }
        if (block instanceof com.kingodogo.buildscape.block.StarBlock) {
            return Services.PLATFORM.createStarBlockItem(block, p);
        }
        if (block instanceof com.kingodogo.buildscape.block.MossOverlayBlock
                || block instanceof com.kingodogo.buildscape.block.SnowOverlayBlock) {
            return new BlockItem(block, p) {
                @Override
                public net.minecraft.world.item.context.BlockPlaceContext updatePlacementContext(
                        net.minecraft.world.item.context.BlockPlaceContext context) {
                    return com.kingodogo.buildscape.block.OverlaySupport.adjustPlacementContext(context);
                }
            };
        }
        return new BlockItem(block, p);
    }

    private static net.minecraft.world.item.DyeColor getColorFromId(String id) {
        for (net.minecraft.world.item.DyeColor color : net.minecraft.world.item.DyeColor.values()) {
            if (id.startsWith(color.getName())) {
                return color;
            }
        }
        return net.minecraft.world.item.DyeColor.WHITE;
    }
    public static Item createItem(ItemDefinition def) {
        String id = def.getId();
        Item.Properties props = createProperties(id, def.getProperties());
        return switch (id) {
            case "builders_pouch" -> com.kingodogo.buildscape.platform.Services.PLATFORM.createBuildersPouchItem(props);
            case "music_disc_celebration", "music_disc_snowfall", "music_disc_builder" ->
                    Services.PLATFORM.createMusicDiscItem(id, props);
            case "wrench" -> Services.PLATFORM.createWrenchItem(props);
            case "iron_hammer" -> com.kingodogo.buildscape.platform.Services.PLATFORM.createHammerItem(HammerItem.HammerTier.IRON, props);
            case "diamond_hammer" -> com.kingodogo.buildscape.platform.Services.PLATFORM.createHammerItem(HammerItem.HammerTier.DIAMOND, props);
            case "netherite_hammer" -> com.kingodogo.buildscape.platform.Services.PLATFORM.createHammerItem(HammerItem.HammerTier.NETHERITE, props);
            case "copper_biome_brush" -> com.kingodogo.buildscape.platform.Services.PLATFORM.createBiomeBrushItem(BiomeBrushItem.BiomeBrushTier.COPPER, props);
            case "diamond_biome_brush" -> com.kingodogo.buildscape.platform.Services.PLATFORM.createBiomeBrushItem(BiomeBrushItem.BiomeBrushTier.DIAMOND, props);
            case "netherite_biome_brush" -> com.kingodogo.buildscape.platform.Services.PLATFORM.createBiomeBrushItem(BiomeBrushItem.BiomeBrushTier.NETHERITE, props);
            case "iron_saw" -> Services.PLATFORM.createSawItem(SawItem.SawTier.IRON, props);
            case "diamond_saw" -> Services.PLATFORM.createSawItem(SawItem.SawTier.DIAMOND, props);
            case "netherite_saw" -> Services.PLATFORM.createSawItem(SawItem.SawTier.NETHERITE, props);
            case "cube_string_light_template" -> Services.PLATFORM.createSawTemplateItem(com.kingodogo.buildscape.block.StringLightShape.CUBE, props);
            case "tiny_cube_string_light_template" -> Services.PLATFORM.createSawTemplateItem(com.kingodogo.buildscape.block.StringLightShape.TINY_CUBE, props);
            case "pointed_string_light_template" -> Services.PLATFORM.createSawTemplateItem(com.kingodogo.buildscape.block.StringLightShape.POINTED, props);
            case "medium_pointed_string_light_template" -> Services.PLATFORM.createSawTemplateItem(com.kingodogo.buildscape.block.StringLightShape.MEDIUM_POINTED, props);
            case "tiny_pointed_string_light_template" -> Services.PLATFORM.createSawTemplateItem(com.kingodogo.buildscape.block.StringLightShape.TINY_POINTED, props);
            case "classic_star_template" -> Services.PLATFORM.createStarSawTemplateItem(com.kingodogo.buildscape.block.StarShape.CLASSIC, props);
            case "star_no_base_template" -> Services.PLATFORM.createStarSawTemplateItem(com.kingodogo.buildscape.block.StarShape.NO_BASE, props);
            case "confetti" -> com.kingodogo.buildscape.platform.Services.PLATFORM.createConfettiItem(props);
            case "customizable_confetti" -> com.kingodogo.buildscape.platform.Services.PLATFORM.createCustomizableConfettiItem(props);
            case "bottle_of_mist" -> com.kingodogo.buildscape.platform.Services.PLATFORM.createBottleOfMistItem(props);
            case "festive_glint_shard" -> Services.PLATFORM.createFestiveGlintShardItem(props);
            case "big_ornament_template" -> Services.PLATFORM.createBigOrnamentTemplateItem(props);
            case "stringlight_frame" -> Services.PLATFORM.createStringlightFrameItem(props);
            case "golden_jar_pattern" -> Services.PLATFORM.createPatternItem(props, "tooltip.buildscape.golden_jar_pattern");
            case "festive_star_pattern" -> Services.PLATFORM.createPatternItem(props, "tooltip.buildscape.festive_star_pattern");
            case "stringlight_frame_pattern" -> Services.PLATFORM.createPatternItem(props, "tooltip.buildscape.stringlight_frame_pattern");
            case "infinite_phoenix_firework_star" -> Services.PLATFORM.createInfinitePhoenixFireworkStarItem(props);
            case "experience_bucket" -> Services.PLATFORM.createExperienceBucketItem(props);
            case "wandering_homemaker_spawn_egg" -> Services.PLATFORM.createHomemakerSpawnEggItem(props, false);
            case "festive_wandering_homemaker_spawn_egg" -> Services.PLATFORM.createHomemakerSpawnEggItem(props, true);
            case "poplar_boat" -> Services.PLATFORM.createPoplarBoatItem(props);
            case "builders_hat" -> new BuildersHatItem(props);
            default -> {
                if (id.contains("item_frame")) {
                    String color = id.equals("invisible_item_frame") ? "invisible" : id.replace("_item_frame", "");
                    yield Services.PLATFORM.createColoredItemFrameItem(props, color);
                }
                yield new Item(props);
            }
        };
    }
    public static Item.Properties createProperties(CommonItemProperties props) {
        Item.Properties p = new Item.Properties();

        if (props.getMaxStackSize() > 0 && props.getMaxStackSize() != 64) {
            p.stacksTo(props.getMaxStackSize());
        }

        if (props.getDurability() > 0) {
            p.durability(props.getDurability());
        }

        if (props.isFireResistant()) {
            p.fireResistant();
        }

        if (props.getRarity() != null) {
            p.rarity(resolveRarity(props.getRarity()));
        }

        return p;
    }
    public static Item.Properties createProperties(String id, CommonItemProperties props) {
        return Services.PLATFORM.prepareItemProperties(
                new com.kingodogo.buildscape.util.CommonId(com.kingodogo.buildscape.BuildscapeCommon.MOD_ID, id),
                createProperties(props));
    }
    public static Rarity resolveRarity(String rarity) {
        if (rarity == null) return Rarity.COMMON;
        return switch (rarity.toUpperCase(java.util.Locale.ROOT)) {
            case "UNCOMMON" -> Rarity.UNCOMMON;
            case "RARE" -> Rarity.RARE;
            case "EPIC" -> Rarity.EPIC;
            default -> Rarity.COMMON;
        };
    }
}
