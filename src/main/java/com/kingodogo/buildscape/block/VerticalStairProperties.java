package com.kingodogo.buildscape.block;

/** Material properties for vertical stairs registered with the generic 1.5/STONE placeholder. */
final class VerticalStairProperties {
    private static final String SUFFIX = "_vertical_stairs";

    private VerticalStairProperties() {}

    static void apply(String id, CommonBlockProperties p) {
        if (!id.endsWith(SUFFIX) || !isPlaceholder(p)) return;
        String base = id.substring(0, id.length() - SUFFIX.length());

        if (base.endsWith("glass")) set(p, 0.3f, 0.3f, "GLASS", "GLASS", false);
        else if (base.endsWith("wool")) set(p, 0.8f, 0.8f, "WOOL", "WOOL", false);
        else if (base.endsWith("slit_copper")) set(p, 3.0f, 6.0f, "COPPER", "METAL", true);
        else if (base.contains("flaming_")) set(p, 5.0f, 6.0f, "NETHERITE_BLOCK", "METAL", true);
        else if (base.contains("steel")) set(p, 5.0f, 6.0f, "COPPER", "METAL", true);
        else if (base.contains("bone")) set(p, 2.0f, 2.0f, "BONE", "STONE", true);
        else if (base.endsWith("_stem") || base.endsWith("_hyphae")) set(p, 2.0f, 2.0f, "STEM", "WOOD", false);
        else if (base.endsWith("_log") || base.endsWith("_wood")) set(p, 2.0f, 2.0f, "WOOD", "WOOD", false);
        else if (base.endsWith("terracotta") || base.equals("resin_block")) set(p, 1.25f, 4.2f, "STONE", "STONE", true);
        else if (base.endsWith("moss_block")) set(p, 0.1f, 0.1f, "MOSS", "DIRT", false);
        else switch (base) {
            case "poplar" -> set(p, 2.0f, 3.0f, "WOOD", "WOOD", false);
            case "crying_obsidian" -> set(p, 50.0f, 1200.0f, "STONE", "STONE", true);
            case "amethyst_block" -> set(p, 1.5f, 1.5f, "AMETHYST", "STONE", true);
            case "cut_sandstone", "cut_red_sandstone" -> set(p, 0.8f, 0.8f, "STONE", "STONE", true);
            case "smooth_stone" -> set(p, 2.0f, 6.0f, "STONE", "STONE", true);
            case "dirt", "podzol" -> set(p, 0.5f, 0.5f, "GRAVEL", "DIRT", false);
            case "mycelium" -> set(p, 0.6f, 0.6f, "GRASS", "DIRT", false);
            case "mud" -> set(p, 0.5f, 0.5f, "MUD", "DIRT", false);
            case "hay_bale" -> set(p, 0.5f, 0.5f, "GRASS", "GRASS", false);
            default -> { }
        }
    }

    private static boolean isPlaceholder(CommonBlockProperties p) {
        return p.getHardness() == 1.5f && p.getResistance() == 1.5f && "STONE".equals(p.getSound())
                && p.getMapColor() == null && !p.requiresCorrectTool();
    }

    private static void set(CommonBlockProperties p, float hardness, float resistance,
                            String sound, String material, boolean tool) {
        p.strength(hardness, resistance).sound(sound).material(material);
        if (tool) p.requiresCorrectToolForDrops();
    }
}
