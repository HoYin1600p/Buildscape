package com.kingodogo.buildscape.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
public final class ModCreativeTabs {
    public static final CommonId TAB_ID = CommonId.of(BuildscapeCommon.MOD_ID, "buildscape_tab");
    public static final String TAB_TRANSLATION_KEY = "itemGroup.buildscape";
    private static final List<String> ORDERED_ITEM_IDS = loadOrderedItemIds();

    public static boolean shouldSkipFallback(String id) {
        if (id != null && (id.endsWith("_vertical_slab") || id.endsWith("_vertical_stairs"))) {
            return true;
        }
        return !com.kingodogo.buildscape.rewards.PlayerUnlockManager.clientCanAccessItemId(id);
    }

    private ModCreativeTabs() {}
    public static CreativeModeTab createTab(Map<String, Item> modItems) {
        return Services.PLATFORM.createCreativeTab(
                TAB_ID,
                TAB_TRANSLATION_KEY,
                () -> {
                    Item iconItem = modItems.get("bit_oxidized_copper_block");
                    return new ItemStack(iconItem != null ? iconItem : modItems.values().iterator().next());
                },
                ORDERED_ITEM_IDS,
                modItems
        );
    }
    private static List<String> legacyItemOrder() {
        return List.of(
                "bit_copper_block", "bit_copper_block_stairs", "bit_copper_block_slab", "bit_copper_block_vertical_slab", "bit_copper_block_wall", "bit_cut_copper", "bit_cut_copper_stairs", "bit_cut_copper_slab",
                "bit_cut_copper_vertical_slab", "bit_cut_copper_wall", "bit_chiseled_copper", "bit_copper_bulb", "bit_copper_grate", "bit_exposed_copper_block", "bit_exposed_copper_block_stairs", "bit_exposed_copper_block_slab",
                "bit_exposed_copper_block_vertical_slab", "bit_exposed_copper_block_wall", "bit_exposed_cut_copper", "bit_exposed_cut_copper_stairs", "bit_exposed_cut_copper_slab", "bit_exposed_cut_copper_vertical_slab", "bit_exposed_cut_copper_wall", "bit_exposed_chiseled_copper",
                "bit_exposed_copper_bulb", "bit_exposed_copper_grate", "bit_weathered_copper_block", "bit_weathered_copper_block_stairs", "bit_weathered_copper_block_slab", "bit_weathered_copper_block_vertical_slab", "bit_weathered_copper_block_wall", "bit_weathered_cut_copper",
                "bit_weathered_cut_copper_stairs", "bit_weathered_cut_copper_slab", "bit_weathered_cut_copper_vertical_slab", "bit_weathered_cut_copper_wall", "bit_weathered_chiseled_copper", "bit_weathered_copper_bulb", "bit_weathered_copper_grate", "bit_oxidized_copper_block",
                "bit_oxidized_copper_block_stairs", "bit_oxidized_copper_block_slab", "bit_oxidized_copper_block_vertical_slab", "bit_oxidized_copper_block_wall", "bit_oxidized_cut_copper", "bit_oxidized_cut_copper_stairs", "bit_oxidized_cut_copper_slab", "bit_oxidized_cut_copper_vertical_slab",
                "bit_oxidized_cut_copper_wall", "bit_oxidized_chiseled_copper", "bit_oxidized_copper_bulb", "bit_oxidized_copper_grate", "copper_nugget", "copper_torch", "copper_rod", "waxed_copper_rod",
                "exposed_copper_rod", "waxed_exposed_copper_rod", "weathered_copper_rod", "waxed_weathered_copper_rod", "oxidized_copper_rod", "waxed_oxidized_copper_rod", "copper_lantern", "waxed_copper_lantern",
                "exposed_copper_lantern", "waxed_exposed_copper_lantern", "weathered_copper_lantern", "waxed_weathered_copper_lantern", "oxidized_copper_lantern", "waxed_oxidized_copper_lantern", "chiseled_copper", "waxed_chiseled_copper",
                "exposed_chiseled_copper", "waxed_exposed_chiseled_copper", "weathered_chiseled_copper", "waxed_weathered_chiseled_copper", "oxidized_chiseled_copper", "waxed_oxidized_chiseled_copper", "slit_copper", "slit_copper_stairs",
                "slit_copper_slab", "slit_copper_vertical_slab", "waxed_slit_copper", "waxed_slit_copper_stairs", "waxed_slit_copper_slab", "waxed_slit_copper_vertical_slab", "exposed_slit_copper", "exposed_slit_copper_stairs",
                "exposed_slit_copper_slab", "exposed_slit_copper_vertical_slab", "waxed_exposed_slit_copper", "waxed_exposed_slit_copper_stairs", "waxed_exposed_slit_copper_slab", "waxed_exposed_slit_copper_vertical_slab", "weathered_slit_copper", "weathered_slit_copper_stairs",
                "weathered_slit_copper_slab", "weathered_slit_copper_vertical_slab", "waxed_weathered_slit_copper", "waxed_weathered_slit_copper_stairs", "waxed_weathered_slit_copper_slab", "waxed_weathered_slit_copper_vertical_slab", "oxidized_slit_copper", "oxidized_slit_copper_stairs",
                "oxidized_slit_copper_slab", "oxidized_slit_copper_vertical_slab", "waxed_oxidized_slit_copper", "waxed_oxidized_slit_copper_stairs", "waxed_oxidized_slit_copper_slab", "waxed_oxidized_slit_copper_vertical_slab", "copper_grate", "waxed_copper_grate",
                "exposed_copper_grate", "waxed_exposed_copper_grate", "weathered_copper_grate", "waxed_weathered_copper_grate", "oxidized_copper_grate", "waxed_oxidized_copper_grate", "copper_bulb", "waxed_copper_bulb",
                "exposed_copper_bulb", "waxed_exposed_copper_bulb", "weathered_copper_bulb", "waxed_weathered_copper_bulb", "oxidized_copper_bulb", "waxed_oxidized_copper_bulb", "copper_door", "waxed_copper_door",
                "exposed_copper_door", "waxed_exposed_copper_door", "weathered_copper_door", "waxed_weathered_copper_door", "oxidized_copper_door", "waxed_oxidized_copper_door", "copper_trapdoor", "waxed_copper_trapdoor",
                "exposed_copper_trapdoor", "waxed_exposed_copper_trapdoor", "weathered_copper_trapdoor", "waxed_weathered_copper_trapdoor", "oxidized_copper_trapdoor", "waxed_oxidized_copper_trapdoor", "copper_bars", "waxed_copper_bars",
                "exposed_copper_bars", "waxed_exposed_copper_bars", "weathered_copper_bars", "waxed_weathered_copper_bars", "oxidized_copper_bars", "waxed_oxidized_copper_bars", "gold_bars", "steel_bars",
                "iron_mesh", "gold_mesh", "steel_mesh", "copper_mesh", "waxed_copper_mesh", "exposed_copper_mesh", "waxed_exposed_copper_mesh", "weathered_copper_mesh",
                "waxed_weathered_copper_mesh", "oxidized_copper_mesh", "waxed_oxidized_copper_mesh", "copper_chest", "waxed_copper_chest", "exposed_copper_chest", "waxed_exposed_copper_chest", "weathered_copper_chest",
                "waxed_weathered_copper_chest", "oxidized_copper_chest", "waxed_oxidized_copper_chest", "copper_button", "waxed_copper_button", "exposed_copper_button", "waxed_exposed_copper_button", "weathered_copper_button",
                "waxed_weathered_copper_button", "oxidized_copper_button", "waxed_oxidized_copper_button", "copper_pressure_plate", "waxed_copper_pressure_plate", "exposed_copper_pressure_plate", "waxed_exposed_copper_pressure_plate", "weathered_copper_pressure_plate",
                "waxed_weathered_copper_pressure_plate", "oxidized_copper_pressure_plate", "waxed_oxidized_copper_pressure_plate", "copper_chain", "exposed_copper_chain", "weathered_copper_chain", "oxidized_copper_chain", "large_copper_chain",
                "large_exposed_copper_chain", "large_weathered_copper_chain", "large_oxidized_copper_chain", "large_iron_chain", "ancient_steel_chain", "large_ancient_steel_chain", "gold_chain", "large_gold_chain",
                "diamond_chain", "large_diamond_chain", "emerald_chain", "large_emerald_chain", "netherite_chain", "large_netherite_chain", "copper_bolts", "waxed_copper_bolts",
                "exposed_copper_bolts", "waxed_exposed_copper_bolts", "weathered_copper_bolts", "waxed_weathered_copper_bolts", "oxidized_copper_bolts", "waxed_oxidized_copper_bolts", "steel_bolts", "flaming_steel_bolts",
                "steel_ingot", "steel_nugget", "steel_block", "steel_block_stairs", "steel_block_slab", "steel_block_vertical_slab", "steel_block_wall", "polished_steel",
                "polished_steel_stairs", "polished_steel_slab", "polished_steel_vertical_slab", "polished_steel_wall", "pressed_steel", "pressed_steel_stairs", "pressed_steel_slab", "pressed_steel_vertical_slab",
                "pressed_steel_wall", "cut_steel", "cut_steel_stairs", "cut_steel_slab", "cut_steel_vertical_slab", "cut_steel_wall", "factory_steel_panel", "steel_casing",
                "steel_trim", "steel_pillar", "bolted_steel_pillar", "steel_pipe", "hollow_steel_pipe", "scraped_steel", "scraped_steel_slab", "scraped_steel_vertical_slab",
                "rustic_scraped_steel", "rustic_scraped_steel_slab", "rustic_scraped_steel_vertical_slab", "stacked_steel", "stacked_steel_stairs", "stacked_steel_slab", "stacked_steel_vertical_slab", "steel_panels",
                "steel_panels_stairs", "steel_panels_slab", "steel_panels_vertical_slab", "crossed_steel_panels", "crossed_steel_panels_slab", "crossed_steel_panels_vertical_slab", "steel_mesh_block", "steel_mesh_block_stairs",
                "steel_mesh_block_slab", "steel_mesh_block_vertical_slab", "steel_door", "steel_trapdoor", "steel_button", "steel_pressure_plate", "steel_grate", "steel_fan",
                "flaming_steel_ingot", "flaming_steel_nugget", "flaming_steel_block", "flaming_steel_block_stairs", "flaming_steel_block_slab", "flaming_steel_block_vertical_slab", "flaming_steel_block_wall", "flaming_cut_steel",
                "flaming_cut_steel_stairs", "flaming_cut_steel_slab", "flaming_cut_steel_vertical_slab", "flaming_cut_steel_wall", "flaming_polished_steel", "flaming_polished_steel_stairs", "flaming_polished_steel_slab", "flaming_polished_steel_vertical_slab",
                "flaming_polished_steel_wall", "flaming_pressed_steel", "flaming_pressed_steel_stairs", "flaming_pressed_steel_slab", "flaming_pressed_steel_vertical_slab", "flaming_pressed_steel_wall", "flaming_steel_casing", "flaming_steel_grate",
                "flaming_steel_pillar", "flaming_bolted_steel_pillar", "flaming_steel_door", "flaming_steel_trapdoor", "flaming_steel_button", "flaming_steel_pressure_plate", "light_gray_flaming_steel_block", "light_gray_flaming_steel_block_stairs",
                "light_gray_flaming_steel_block_slab", "light_gray_flaming_steel_block_vertical_slab", "light_gray_flaming_steel_block_wall", "light_gray_flaming_cut_steel", "light_gray_flaming_cut_steel_stairs", "light_gray_flaming_cut_steel_slab", "light_gray_flaming_cut_steel_vertical_slab", "light_gray_flaming_cut_steel_wall",
                "light_gray_flaming_polished_steel", "light_gray_flaming_polished_steel_stairs", "light_gray_flaming_polished_steel_slab", "light_gray_flaming_polished_steel_vertical_slab", "light_gray_flaming_polished_steel_wall", "light_gray_flaming_pressed_steel", "light_gray_flaming_pressed_steel_stairs", "light_gray_flaming_pressed_steel_slab",
                "light_gray_flaming_pressed_steel_vertical_slab", "light_gray_flaming_pressed_steel_wall", "light_gray_flaming_steel_casing", "light_gray_flaming_steel_grate", "light_gray_flaming_steel_pillar", "light_gray_flaming_bolted_steel_pillar", "gray_flaming_steel_block", "gray_flaming_steel_block_stairs",
                "gray_flaming_steel_block_slab", "gray_flaming_steel_block_vertical_slab", "gray_flaming_steel_block_wall", "gray_flaming_cut_steel", "gray_flaming_cut_steel_stairs", "gray_flaming_cut_steel_slab", "gray_flaming_cut_steel_vertical_slab", "gray_flaming_cut_steel_wall",
                "gray_flaming_polished_steel", "gray_flaming_polished_steel_stairs", "gray_flaming_polished_steel_slab", "gray_flaming_polished_steel_vertical_slab", "gray_flaming_polished_steel_wall", "gray_flaming_pressed_steel", "gray_flaming_pressed_steel_stairs", "gray_flaming_pressed_steel_slab",
                "gray_flaming_pressed_steel_vertical_slab", "gray_flaming_pressed_steel_wall", "gray_flaming_steel_casing", "gray_flaming_steel_grate", "gray_flaming_steel_pillar", "gray_flaming_bolted_steel_pillar", "black_flaming_steel_block", "black_flaming_steel_block_stairs",
                "black_flaming_steel_block_slab", "black_flaming_steel_block_vertical_slab", "black_flaming_steel_block_wall", "black_flaming_cut_steel", "black_flaming_cut_steel_stairs", "black_flaming_cut_steel_slab", "black_flaming_cut_steel_vertical_slab", "black_flaming_cut_steel_wall",
                "black_flaming_polished_steel", "black_flaming_polished_steel_stairs", "black_flaming_polished_steel_slab", "black_flaming_polished_steel_vertical_slab", "black_flaming_polished_steel_wall", "black_flaming_pressed_steel", "black_flaming_pressed_steel_stairs", "black_flaming_pressed_steel_slab",
                "black_flaming_pressed_steel_vertical_slab", "black_flaming_pressed_steel_wall", "black_flaming_steel_casing", "black_flaming_steel_grate", "black_flaming_steel_pillar", "black_flaming_bolted_steel_pillar", "brown_flaming_steel_block", "brown_flaming_steel_block_stairs",
                "brown_flaming_steel_block_slab", "brown_flaming_steel_block_vertical_slab", "brown_flaming_steel_block_wall", "brown_flaming_cut_steel", "brown_flaming_cut_steel_stairs", "brown_flaming_cut_steel_slab", "brown_flaming_cut_steel_vertical_slab", "brown_flaming_cut_steel_wall",
                "brown_flaming_polished_steel", "brown_flaming_polished_steel_stairs", "brown_flaming_polished_steel_slab", "brown_flaming_polished_steel_vertical_slab", "brown_flaming_polished_steel_wall", "brown_flaming_pressed_steel", "brown_flaming_pressed_steel_stairs", "brown_flaming_pressed_steel_slab",
                "brown_flaming_pressed_steel_vertical_slab", "brown_flaming_pressed_steel_wall", "brown_flaming_steel_casing", "brown_flaming_steel_grate", "brown_flaming_steel_pillar", "brown_flaming_bolted_steel_pillar", "red_flaming_steel_block", "red_flaming_steel_block_stairs",
                "red_flaming_steel_block_slab", "red_flaming_steel_block_vertical_slab", "red_flaming_steel_block_wall", "red_flaming_cut_steel", "red_flaming_cut_steel_stairs", "red_flaming_cut_steel_slab", "red_flaming_cut_steel_vertical_slab", "red_flaming_cut_steel_wall",
                "red_flaming_polished_steel", "red_flaming_polished_steel_stairs", "red_flaming_polished_steel_slab", "red_flaming_polished_steel_vertical_slab", "red_flaming_polished_steel_wall", "red_flaming_pressed_steel", "red_flaming_pressed_steel_stairs", "red_flaming_pressed_steel_slab",
                "red_flaming_pressed_steel_vertical_slab", "red_flaming_pressed_steel_wall", "red_flaming_steel_casing", "red_flaming_steel_grate", "red_flaming_steel_pillar", "red_flaming_bolted_steel_pillar", "yellow_flaming_steel_block", "yellow_flaming_steel_block_stairs",
                "yellow_flaming_steel_block_slab", "yellow_flaming_steel_block_vertical_slab", "yellow_flaming_steel_block_wall", "yellow_flaming_cut_steel", "yellow_flaming_cut_steel_stairs", "yellow_flaming_cut_steel_slab", "yellow_flaming_cut_steel_vertical_slab", "yellow_flaming_cut_steel_wall",
                "yellow_flaming_polished_steel", "yellow_flaming_polished_steel_stairs", "yellow_flaming_polished_steel_slab", "yellow_flaming_polished_steel_vertical_slab", "yellow_flaming_polished_steel_wall", "yellow_flaming_pressed_steel", "yellow_flaming_pressed_steel_stairs", "yellow_flaming_pressed_steel_slab",
                "yellow_flaming_pressed_steel_vertical_slab", "yellow_flaming_pressed_steel_wall", "yellow_flaming_steel_casing", "yellow_flaming_steel_grate", "yellow_flaming_steel_pillar", "yellow_flaming_bolted_steel_pillar", "lime_flaming_steel_block", "lime_flaming_steel_block_stairs",
                "lime_flaming_steel_block_slab", "lime_flaming_steel_block_vertical_slab", "lime_flaming_steel_block_wall", "lime_flaming_cut_steel", "lime_flaming_cut_steel_stairs", "lime_flaming_cut_steel_slab", "lime_flaming_cut_steel_vertical_slab", "lime_flaming_cut_steel_wall",
                "lime_flaming_polished_steel", "lime_flaming_polished_steel_stairs", "lime_flaming_polished_steel_slab", "lime_flaming_polished_steel_vertical_slab", "lime_flaming_polished_steel_wall", "lime_flaming_pressed_steel", "lime_flaming_pressed_steel_stairs", "lime_flaming_pressed_steel_slab",
                "lime_flaming_pressed_steel_vertical_slab", "lime_flaming_pressed_steel_wall", "lime_flaming_steel_casing", "lime_flaming_steel_grate", "lime_flaming_steel_pillar", "lime_flaming_bolted_steel_pillar", "green_flaming_steel_block", "green_flaming_steel_block_stairs",
                "green_flaming_steel_block_slab", "green_flaming_steel_block_vertical_slab", "green_flaming_steel_block_wall", "green_flaming_cut_steel", "green_flaming_cut_steel_stairs", "green_flaming_cut_steel_slab", "green_flaming_cut_steel_vertical_slab", "green_flaming_cut_steel_wall",
                "green_flaming_polished_steel", "green_flaming_polished_steel_stairs", "green_flaming_polished_steel_slab", "green_flaming_polished_steel_vertical_slab", "green_flaming_polished_steel_wall", "green_flaming_pressed_steel", "green_flaming_pressed_steel_stairs", "green_flaming_pressed_steel_slab",
                "green_flaming_pressed_steel_vertical_slab", "green_flaming_pressed_steel_wall", "green_flaming_steel_casing", "green_flaming_steel_grate", "green_flaming_steel_pillar", "green_flaming_bolted_steel_pillar", "cyan_flaming_steel_block", "cyan_flaming_steel_block_stairs",
                "cyan_flaming_steel_block_slab", "cyan_flaming_steel_block_vertical_slab", "cyan_flaming_steel_block_wall", "cyan_flaming_cut_steel", "cyan_flaming_cut_steel_stairs", "cyan_flaming_cut_steel_slab", "cyan_flaming_cut_steel_vertical_slab", "cyan_flaming_cut_steel_wall",
                "cyan_flaming_polished_steel", "cyan_flaming_polished_steel_stairs", "cyan_flaming_polished_steel_slab", "cyan_flaming_polished_steel_vertical_slab", "cyan_flaming_polished_steel_wall", "cyan_flaming_pressed_steel", "cyan_flaming_pressed_steel_stairs", "cyan_flaming_pressed_steel_slab",
                "cyan_flaming_pressed_steel_vertical_slab", "cyan_flaming_pressed_steel_wall", "cyan_flaming_steel_casing", "cyan_flaming_steel_grate", "cyan_flaming_steel_pillar", "cyan_flaming_bolted_steel_pillar", "light_blue_flaming_steel_block", "light_blue_flaming_steel_block_stairs",
                "light_blue_flaming_steel_block_slab", "light_blue_flaming_steel_block_vertical_slab", "light_blue_flaming_steel_block_wall", "light_blue_flaming_cut_steel", "light_blue_flaming_cut_steel_stairs", "light_blue_flaming_cut_steel_slab", "light_blue_flaming_cut_steel_vertical_slab", "light_blue_flaming_cut_steel_wall",
                "light_blue_flaming_polished_steel", "light_blue_flaming_polished_steel_stairs", "light_blue_flaming_polished_steel_slab", "light_blue_flaming_polished_steel_vertical_slab", "light_blue_flaming_polished_steel_wall", "light_blue_flaming_pressed_steel", "light_blue_flaming_pressed_steel_stairs", "light_blue_flaming_pressed_steel_slab",
                "light_blue_flaming_pressed_steel_vertical_slab", "light_blue_flaming_pressed_steel_wall", "light_blue_flaming_steel_casing", "light_blue_flaming_steel_grate", "light_blue_flaming_steel_pillar", "light_blue_flaming_bolted_steel_pillar", "blue_flaming_steel_block", "blue_flaming_steel_block_stairs",
                "blue_flaming_steel_block_slab", "blue_flaming_steel_block_vertical_slab", "blue_flaming_steel_block_wall", "blue_flaming_cut_steel", "blue_flaming_cut_steel_stairs", "blue_flaming_cut_steel_slab", "blue_flaming_cut_steel_vertical_slab", "blue_flaming_cut_steel_wall",
                "blue_flaming_polished_steel", "blue_flaming_polished_steel_stairs", "blue_flaming_polished_steel_slab", "blue_flaming_polished_steel_vertical_slab", "blue_flaming_polished_steel_wall", "blue_flaming_pressed_steel", "blue_flaming_pressed_steel_stairs", "blue_flaming_pressed_steel_slab",
                "blue_flaming_pressed_steel_vertical_slab", "blue_flaming_pressed_steel_wall", "blue_flaming_steel_casing", "blue_flaming_steel_grate", "blue_flaming_steel_pillar", "blue_flaming_bolted_steel_pillar", "purple_flaming_steel_block", "purple_flaming_steel_block_stairs",
                "purple_flaming_steel_block_slab", "purple_flaming_steel_block_vertical_slab", "purple_flaming_steel_block_wall", "purple_flaming_cut_steel", "purple_flaming_cut_steel_stairs", "purple_flaming_cut_steel_slab", "purple_flaming_cut_steel_vertical_slab", "purple_flaming_cut_steel_wall",
                "purple_flaming_polished_steel", "purple_flaming_polished_steel_stairs", "purple_flaming_polished_steel_slab", "purple_flaming_polished_steel_vertical_slab", "purple_flaming_polished_steel_wall", "purple_flaming_pressed_steel", "purple_flaming_pressed_steel_stairs", "purple_flaming_pressed_steel_slab",
                "purple_flaming_pressed_steel_vertical_slab", "purple_flaming_pressed_steel_wall", "purple_flaming_steel_casing", "purple_flaming_steel_grate", "purple_flaming_steel_pillar", "purple_flaming_bolted_steel_pillar", "magenta_flaming_steel_block", "magenta_flaming_steel_block_stairs",
                "magenta_flaming_steel_block_slab", "magenta_flaming_steel_block_vertical_slab", "magenta_flaming_steel_block_wall", "magenta_flaming_cut_steel", "magenta_flaming_cut_steel_stairs", "magenta_flaming_cut_steel_slab", "magenta_flaming_cut_steel_vertical_slab", "magenta_flaming_cut_steel_wall",
                "magenta_flaming_polished_steel", "magenta_flaming_polished_steel_stairs", "magenta_flaming_polished_steel_slab", "magenta_flaming_polished_steel_vertical_slab", "magenta_flaming_polished_steel_wall", "magenta_flaming_pressed_steel", "magenta_flaming_pressed_steel_stairs", "magenta_flaming_pressed_steel_slab",
                "magenta_flaming_pressed_steel_vertical_slab", "magenta_flaming_pressed_steel_wall", "magenta_flaming_steel_casing", "magenta_flaming_steel_grate", "magenta_flaming_steel_pillar", "magenta_flaming_bolted_steel_pillar", "pink_flaming_steel_block", "pink_flaming_steel_block_stairs",
                "pink_flaming_steel_block_slab", "pink_flaming_steel_block_vertical_slab", "pink_flaming_steel_block_wall", "pink_flaming_cut_steel", "pink_flaming_cut_steel_stairs", "pink_flaming_cut_steel_slab", "pink_flaming_cut_steel_vertical_slab", "pink_flaming_cut_steel_wall",
                "pink_flaming_polished_steel", "pink_flaming_polished_steel_stairs", "pink_flaming_polished_steel_slab", "pink_flaming_polished_steel_vertical_slab", "pink_flaming_polished_steel_wall", "pink_flaming_pressed_steel", "pink_flaming_pressed_steel_stairs", "pink_flaming_pressed_steel_slab",
                "pink_flaming_pressed_steel_vertical_slab", "pink_flaming_pressed_steel_wall", "pink_flaming_steel_casing", "pink_flaming_steel_grate", "pink_flaming_steel_pillar", "pink_flaming_bolted_steel_pillar", "black_factory_mesh", "black_factory_mesh_stairs",
                "black_factory_mesh_slab", "black_factory_mesh_vertical_slab", "black_factory_mesh_wall", "blue_factory_mesh", "blue_factory_mesh_stairs", "blue_factory_mesh_slab", "blue_factory_mesh_vertical_slab", "blue_factory_mesh_wall",
                "brown_factory_mesh", "brown_factory_mesh_stairs", "brown_factory_mesh_slab", "brown_factory_mesh_vertical_slab", "brown_factory_mesh_wall", "gray_factory_mesh", "gray_factory_mesh_stairs", "gray_factory_mesh_slab",
                "gray_factory_mesh_vertical_slab", "gray_factory_mesh_wall", "green_factory_mesh", "green_factory_mesh_stairs", "green_factory_mesh_slab", "green_factory_mesh_vertical_slab", "green_factory_mesh_wall", "light_gray_factory_mesh",
                "light_gray_factory_mesh_stairs", "light_gray_factory_mesh_slab", "light_gray_factory_mesh_vertical_slab", "light_gray_factory_mesh_wall", "lime_factory_mesh", "lime_factory_mesh_stairs", "lime_factory_mesh_slab", "lime_factory_mesh_vertical_slab",
                "lime_factory_mesh_wall", "orange_factory_mesh", "orange_factory_mesh_stairs", "orange_factory_mesh_slab", "orange_factory_mesh_vertical_slab", "orange_factory_mesh_wall", "red_factory_mesh", "red_factory_mesh_stairs",
                "red_factory_mesh_slab", "red_factory_mesh_vertical_slab", "red_factory_mesh_wall", "yellow_factory_mesh", "yellow_factory_mesh_stairs", "yellow_factory_mesh_slab", "yellow_factory_mesh_vertical_slab", "yellow_factory_mesh_wall",
                "caution_factory", "caution_factory_stairs", "caution_factory_slab", "caution_factory_vertical_slab", "framed_caution", "framed_caution_stairs", "framed_caution_slab", "framed_caution_vertical_slab",
                "caution_black", "caution_black_stairs", "caution_black_slab", "caution_black_vertical_slab", "caution_white", "caution_white_stairs", "caution_white_slab", "caution_white_vertical_slab",
                "caution_red", "caution_red_stairs", "caution_red_slab", "caution_red_vertical_slab", "caution_blue", "caution_blue_stairs", "caution_blue_slab", "caution_blue_vertical_slab",
                "caution_yellow", "caution_yellow_stairs", "caution_yellow_slab", "caution_yellow_vertical_slab", "caution_lime", "caution_lime_stairs", "caution_lime_slab", "caution_lime_vertical_slab",
                "caution_pink", "caution_pink_stairs", "caution_pink_slab", "caution_pink_vertical_slab", "caution_candy", "caution_candy_stairs", "caution_candy_slab", "caution_candy_vertical_slab",
                "caution_cottoncandy", "caution_cottoncandy_stairs", "caution_cottoncandy_slab", "caution_cottoncandy_vertical_slab", "caution_mintcandy", "caution_mintcandy_stairs", "caution_mintcandy_slab", "caution_mintcandy_vertical_slab",
                "caution_citruscandy", "caution_citruscandy_stairs", "caution_citruscandy_slab", "caution_citruscandy_vertical_slab", "white_tiles", "white_tiles_stairs", "white_tiles_slab", "white_tiles_vertical_slab",
                "white_tiles_wall", "light_gray_tiles", "light_gray_tiles_stairs", "light_gray_tiles_slab", "light_gray_tiles_vertical_slab", "light_gray_tiles_wall", "gray_tiles", "gray_tiles_stairs",
                "gray_tiles_slab", "gray_tiles_vertical_slab", "gray_tiles_wall", "black_tiles", "black_tiles_stairs", "black_tiles_slab", "black_tiles_vertical_slab", "black_tiles_wall",
                "brown_tiles", "brown_tiles_stairs", "brown_tiles_slab", "brown_tiles_vertical_slab", "brown_tiles_wall", "red_tiles", "red_tiles_stairs", "red_tiles_slab",
                "red_tiles_vertical_slab", "red_tiles_wall", "orange_tiles", "orange_tiles_stairs", "orange_tiles_slab", "orange_tiles_vertical_slab", "orange_tiles_wall", "yellow_tiles",
                "yellow_tiles_stairs", "yellow_tiles_slab", "yellow_tiles_vertical_slab", "yellow_tiles_wall", "lime_tiles", "lime_tiles_stairs", "lime_tiles_slab", "lime_tiles_vertical_slab",
                "lime_tiles_wall", "green_tiles", "green_tiles_stairs", "green_tiles_slab", "green_tiles_vertical_slab", "green_tiles_wall", "cyan_tiles", "cyan_tiles_stairs",
                "cyan_tiles_slab", "cyan_tiles_vertical_slab", "cyan_tiles_wall", "light_blue_tiles", "light_blue_tiles_stairs", "light_blue_tiles_slab", "light_blue_tiles_vertical_slab", "light_blue_tiles_wall",
                "blue_tiles", "blue_tiles_stairs", "blue_tiles_slab", "blue_tiles_vertical_slab", "blue_tiles_wall", "purple_tiles", "purple_tiles_stairs", "purple_tiles_slab",
                "purple_tiles_vertical_slab", "purple_tiles_wall", "magenta_tiles", "magenta_tiles_stairs", "magenta_tiles_slab", "magenta_tiles_vertical_slab", "magenta_tiles_wall", "pink_tiles",
                "pink_tiles_stairs", "pink_tiles_slab", "pink_tiles_vertical_slab", "pink_tiles_wall", "white_stained_bricks", "white_stained_bricks_stairs", "white_stained_bricks_slab", "white_stained_bricks_vertical_slab",
                "white_stained_bricks_wall", "white_stained_brick_tiles", "white_stained_brick_tiles_stairs", "white_stained_brick_tiles_slab", "white_stained_brick_tiles_vertical_slab", "white_stained_brick_tiles_wall", "light_gray_stained_bricks", "light_gray_stained_bricks_stairs",
                "light_gray_stained_bricks_slab", "light_gray_stained_bricks_vertical_slab", "light_gray_stained_bricks_wall", "light_gray_stained_brick_tiles", "light_gray_stained_brick_tiles_stairs", "light_gray_stained_brick_tiles_slab", "light_gray_stained_brick_tiles_vertical_slab", "light_gray_stained_brick_tiles_wall",
                "gray_stained_bricks", "gray_stained_bricks_stairs", "gray_stained_bricks_slab", "gray_stained_bricks_vertical_slab", "gray_stained_bricks_wall", "gray_stained_brick_tiles", "gray_stained_brick_tiles_stairs", "gray_stained_brick_tiles_slab",
                "gray_stained_brick_tiles_vertical_slab", "gray_stained_brick_tiles_wall", "black_stained_bricks", "black_stained_bricks_stairs", "black_stained_bricks_slab", "black_stained_bricks_vertical_slab", "black_stained_bricks_wall", "black_stained_brick_tiles",
                "black_stained_brick_tiles_stairs", "black_stained_brick_tiles_slab", "black_stained_brick_tiles_vertical_slab", "black_stained_brick_tiles_wall", "brown_stained_bricks", "brown_stained_bricks_stairs", "brown_stained_bricks_slab", "brown_stained_bricks_vertical_slab",
                "brown_stained_bricks_wall", "brown_stained_brick_tiles", "brown_stained_brick_tiles_stairs", "brown_stained_brick_tiles_slab", "brown_stained_brick_tiles_vertical_slab", "brown_stained_brick_tiles_wall", "red_stained_bricks", "red_stained_bricks_stairs",
                "red_stained_bricks_slab", "red_stained_bricks_vertical_slab", "red_stained_bricks_wall", "red_stained_brick_tiles", "red_stained_brick_tiles_stairs", "red_stained_brick_tiles_slab", "red_stained_brick_tiles_vertical_slab", "red_stained_brick_tiles_wall",
                "orange_stained_bricks", "orange_stained_bricks_stairs", "orange_stained_bricks_slab", "orange_stained_bricks_vertical_slab", "orange_stained_bricks_wall", "orange_stained_brick_tiles", "orange_stained_brick_tiles_stairs", "orange_stained_brick_tiles_slab",
                "orange_stained_brick_tiles_vertical_slab", "orange_stained_brick_tiles_wall", "yellow_stained_bricks", "yellow_stained_bricks_stairs", "yellow_stained_bricks_slab", "yellow_stained_bricks_vertical_slab", "yellow_stained_bricks_wall", "yellow_stained_brick_tiles",
                "yellow_stained_brick_tiles_stairs", "yellow_stained_brick_tiles_slab", "yellow_stained_brick_tiles_vertical_slab", "yellow_stained_brick_tiles_wall", "lime_stained_bricks", "lime_stained_bricks_stairs", "lime_stained_bricks_slab", "lime_stained_bricks_vertical_slab",
                "lime_stained_bricks_wall", "lime_stained_brick_tiles", "lime_stained_brick_tiles_stairs", "lime_stained_brick_tiles_slab", "lime_stained_brick_tiles_vertical_slab", "lime_stained_brick_tiles_wall", "green_stained_bricks", "green_stained_bricks_stairs",
                "green_stained_bricks_slab", "green_stained_bricks_vertical_slab", "green_stained_bricks_wall", "green_stained_brick_tiles", "green_stained_brick_tiles_stairs", "green_stained_brick_tiles_slab", "green_stained_brick_tiles_vertical_slab", "green_stained_brick_tiles_wall",
                "cyan_stained_bricks", "cyan_stained_bricks_stairs", "cyan_stained_bricks_slab", "cyan_stained_bricks_vertical_slab", "cyan_stained_bricks_wall", "cyan_stained_brick_tiles", "cyan_stained_brick_tiles_stairs", "cyan_stained_brick_tiles_slab",
                "cyan_stained_brick_tiles_vertical_slab", "cyan_stained_brick_tiles_wall", "light_blue_stained_bricks", "light_blue_stained_bricks_stairs", "light_blue_stained_bricks_slab", "light_blue_stained_bricks_vertical_slab", "light_blue_stained_bricks_wall", "light_blue_stained_brick_tiles",
                "light_blue_stained_brick_tiles_stairs", "light_blue_stained_brick_tiles_slab", "light_blue_stained_brick_tiles_vertical_slab", "light_blue_stained_brick_tiles_wall", "blue_stained_bricks", "blue_stained_bricks_stairs", "blue_stained_bricks_slab", "blue_stained_bricks_vertical_slab",
                "blue_stained_bricks_wall", "blue_stained_brick_tiles", "blue_stained_brick_tiles_stairs", "blue_stained_brick_tiles_slab", "blue_stained_brick_tiles_vertical_slab", "blue_stained_brick_tiles_wall", "purple_stained_bricks", "purple_stained_bricks_stairs",
                "purple_stained_bricks_slab", "purple_stained_bricks_vertical_slab", "purple_stained_bricks_wall", "purple_stained_brick_tiles", "purple_stained_brick_tiles_stairs", "purple_stained_brick_tiles_slab", "purple_stained_brick_tiles_vertical_slab", "purple_stained_brick_tiles_wall",
                "magenta_stained_bricks", "magenta_stained_bricks_stairs", "magenta_stained_bricks_slab", "magenta_stained_bricks_vertical_slab", "magenta_stained_bricks_wall", "magenta_stained_brick_tiles", "magenta_stained_brick_tiles_stairs", "magenta_stained_brick_tiles_slab",
                "magenta_stained_brick_tiles_vertical_slab", "magenta_stained_brick_tiles_wall", "pink_stained_bricks", "pink_stained_bricks_stairs", "pink_stained_bricks_slab", "pink_stained_bricks_vertical_slab", "pink_stained_bricks_wall", "pink_stained_brick_tiles",
                "pink_stained_brick_tiles_stairs", "pink_stained_brick_tiles_slab", "pink_stained_brick_tiles_vertical_slab", "pink_stained_brick_tiles_wall", "white_concrete_stairs", "white_concrete_slab", "white_concrete_vertical_slab", "white_concrete_wall",
                "light_gray_concrete_stairs", "light_gray_concrete_slab", "light_gray_concrete_vertical_slab", "light_gray_concrete_wall", "gray_concrete_stairs", "gray_concrete_slab", "gray_concrete_vertical_slab", "gray_concrete_wall",
                "black_concrete_stairs", "black_concrete_slab", "black_concrete_vertical_slab", "black_concrete_wall", "brown_concrete_stairs", "brown_concrete_slab", "brown_concrete_vertical_slab", "brown_concrete_wall",
                "red_concrete_stairs", "red_concrete_slab", "red_concrete_vertical_slab", "red_concrete_wall", "orange_concrete_stairs", "orange_concrete_slab", "orange_concrete_vertical_slab", "orange_concrete_wall",
                "yellow_concrete_stairs", "yellow_concrete_slab", "yellow_concrete_vertical_slab", "yellow_concrete_wall", "lime_concrete_stairs", "lime_concrete_slab", "lime_concrete_vertical_slab", "lime_concrete_wall",
                "green_concrete_stairs", "green_concrete_slab", "green_concrete_vertical_slab", "green_concrete_wall", "cyan_concrete_stairs", "cyan_concrete_slab", "cyan_concrete_vertical_slab", "cyan_concrete_wall",
                "light_blue_concrete_stairs", "light_blue_concrete_slab", "light_blue_concrete_vertical_slab", "light_blue_concrete_wall", "blue_concrete_stairs", "blue_concrete_slab", "blue_concrete_vertical_slab", "blue_concrete_wall",
                "purple_concrete_stairs", "purple_concrete_slab", "purple_concrete_vertical_slab", "purple_concrete_wall", "magenta_concrete_stairs", "magenta_concrete_slab", "magenta_concrete_vertical_slab", "magenta_concrete_wall",
                "pink_concrete_stairs", "pink_concrete_slab", "pink_concrete_vertical_slab", "pink_concrete_wall", "polished_white_concrete", "polished_white_concrete_stairs", "polished_white_concrete_slab", "polished_white_concrete_vertical_slab",
                "polished_white_concrete_wall", "polished_light_gray_concrete", "polished_light_gray_concrete_stairs", "polished_light_gray_concrete_slab", "polished_light_gray_concrete_vertical_slab", "polished_light_gray_concrete_wall", "polished_gray_concrete", "polished_gray_concrete_stairs",
                "polished_gray_concrete_slab", "polished_gray_concrete_vertical_slab", "polished_gray_concrete_wall", "polished_black_concrete", "polished_black_concrete_stairs", "polished_black_concrete_slab", "polished_black_concrete_vertical_slab", "polished_black_concrete_wall",
                "polished_brown_concrete", "polished_brown_concrete_stairs", "polished_brown_concrete_slab", "polished_brown_concrete_vertical_slab", "polished_brown_concrete_wall", "polished_red_concrete", "polished_red_concrete_stairs", "polished_red_concrete_slab",
                "polished_red_concrete_vertical_slab", "polished_red_concrete_wall", "polished_orange_concrete", "polished_orange_concrete_stairs", "polished_orange_concrete_slab", "polished_orange_concrete_vertical_slab", "polished_orange_concrete_wall", "polished_yellow_concrete",
                "polished_yellow_concrete_stairs", "polished_yellow_concrete_slab", "polished_yellow_concrete_vertical_slab", "polished_yellow_concrete_wall", "polished_lime_concrete", "polished_lime_concrete_stairs", "polished_lime_concrete_slab", "polished_lime_concrete_vertical_slab",
                "polished_lime_concrete_wall", "polished_green_concrete", "polished_green_concrete_stairs", "polished_green_concrete_slab", "polished_green_concrete_vertical_slab", "polished_green_concrete_wall", "polished_cyan_concrete", "polished_cyan_concrete_stairs",
                "polished_cyan_concrete_slab", "polished_cyan_concrete_vertical_slab", "polished_cyan_concrete_wall", "polished_light_blue_concrete", "polished_light_blue_concrete_stairs", "polished_light_blue_concrete_slab", "polished_light_blue_concrete_vertical_slab", "polished_light_blue_concrete_wall",
                "polished_blue_concrete", "polished_blue_concrete_stairs", "polished_blue_concrete_slab", "polished_blue_concrete_vertical_slab", "polished_blue_concrete_wall", "polished_purple_concrete", "polished_purple_concrete_stairs", "polished_purple_concrete_slab",
                "polished_purple_concrete_vertical_slab", "polished_purple_concrete_wall", "polished_magenta_concrete", "polished_magenta_concrete_stairs", "polished_magenta_concrete_slab", "polished_magenta_concrete_vertical_slab", "polished_magenta_concrete_wall", "polished_pink_concrete",
                "polished_pink_concrete_stairs", "polished_pink_concrete_slab", "polished_pink_concrete_vertical_slab", "polished_pink_concrete_wall", "terracotta_slab", "terracotta_stairs", "terracotta_vertical_slab", "white_terracotta_slab",
                "white_terracotta_stairs", "white_terracotta_vertical_slab", "orange_terracotta_slab", "orange_terracotta_stairs", "orange_terracotta_vertical_slab", "magenta_terracotta_slab", "magenta_terracotta_stairs", "magenta_terracotta_vertical_slab",
                "light_blue_terracotta_slab", "light_blue_terracotta_stairs", "light_blue_terracotta_vertical_slab", "yellow_terracotta_slab", "yellow_terracotta_stairs", "yellow_terracotta_vertical_slab", "lime_terracotta_slab", "lime_terracotta_stairs",
                "lime_terracotta_vertical_slab", "pink_terracotta_slab", "pink_terracotta_stairs", "pink_terracotta_vertical_slab", "gray_terracotta_slab", "gray_terracotta_stairs", "gray_terracotta_vertical_slab", "light_gray_terracotta_slab",
                "light_gray_terracotta_stairs", "light_gray_terracotta_vertical_slab", "cyan_terracotta_slab", "cyan_terracotta_stairs", "cyan_terracotta_vertical_slab", "purple_terracotta_slab", "purple_terracotta_stairs", "purple_terracotta_vertical_slab",
                "blue_terracotta_slab", "blue_terracotta_stairs", "blue_terracotta_vertical_slab", "brown_terracotta_slab", "brown_terracotta_stairs", "brown_terracotta_vertical_slab", "green_terracotta_slab", "green_terracotta_stairs",
                "green_terracotta_vertical_slab", "red_terracotta_slab", "red_terracotta_stairs", "red_terracotta_vertical_slab", "black_terracotta_slab", "black_terracotta_stairs", "black_terracotta_vertical_slab", "white_carpet_layers",
                "white_layered_wool", "white_layered_wool_stairs", "white_layered_wool_slab", "white_layered_wool_vertical_slab", "white_layered_wool_wall", "white_layered_wool_carpet", "white_layered_wool_layers", "white_wool_stairs",
                "white_wool_slab", "white_wool_vertical_slab", "white_wool_wall", "light_gray_carpet_layers", "light_gray_layered_wool", "light_gray_layered_wool_stairs", "light_gray_layered_wool_slab", "light_gray_layered_wool_vertical_slab",
                "light_gray_layered_wool_wall", "light_gray_layered_wool_carpet", "light_gray_layered_wool_layers", "light_gray_wool_stairs", "light_gray_wool_slab", "light_gray_wool_vertical_slab", "light_gray_wool_wall", "gray_carpet_layers",
                "gray_layered_wool", "gray_layered_wool_stairs", "gray_layered_wool_slab", "gray_layered_wool_vertical_slab", "gray_layered_wool_wall", "gray_layered_wool_carpet", "gray_layered_wool_layers", "gray_wool_stairs",
                "gray_wool_slab", "gray_wool_vertical_slab", "gray_wool_wall", "black_carpet_layers", "black_layered_wool", "black_layered_wool_stairs", "black_layered_wool_slab", "black_layered_wool_vertical_slab",
                "black_layered_wool_wall", "black_layered_wool_carpet", "black_layered_wool_layers", "black_wool_stairs", "black_wool_slab", "black_wool_vertical_slab", "black_wool_wall", "brown_carpet_layers",
                "brown_layered_wool", "brown_layered_wool_stairs", "brown_layered_wool_slab", "brown_layered_wool_vertical_slab", "brown_layered_wool_wall", "brown_layered_wool_carpet", "brown_layered_wool_layers", "brown_wool_stairs",
                "brown_wool_slab", "brown_wool_vertical_slab", "brown_wool_wall", "red_carpet_layers", "red_layered_wool", "red_layered_wool_stairs", "red_layered_wool_slab", "red_layered_wool_vertical_slab",
                "red_layered_wool_wall", "red_layered_wool_carpet", "red_layered_wool_layers", "red_wool_stairs", "red_wool_slab", "red_wool_vertical_slab", "red_wool_wall", "orange_carpet_layers",
                "orange_layered_wool", "orange_layered_wool_stairs", "orange_layered_wool_slab", "orange_layered_wool_vertical_slab", "orange_layered_wool_wall", "orange_layered_wool_carpet", "orange_layered_wool_layers", "orange_wool_stairs",
                "orange_wool_slab", "orange_wool_vertical_slab", "orange_wool_wall", "yellow_carpet_layers", "yellow_layered_wool", "yellow_layered_wool_stairs", "yellow_layered_wool_slab", "yellow_layered_wool_vertical_slab",
                "yellow_layered_wool_wall", "yellow_layered_wool_carpet", "yellow_layered_wool_layers", "yellow_wool_stairs", "yellow_wool_slab", "yellow_wool_vertical_slab", "yellow_wool_wall", "lime_carpet_layers",
                "lime_layered_wool", "lime_layered_wool_stairs", "lime_layered_wool_slab", "lime_layered_wool_vertical_slab", "lime_layered_wool_wall", "lime_layered_wool_carpet", "lime_layered_wool_layers", "lime_wool_stairs",
                "lime_wool_slab", "lime_wool_vertical_slab", "lime_wool_wall", "green_carpet_layers", "green_layered_wool", "green_layered_wool_stairs", "green_layered_wool_slab", "green_layered_wool_vertical_slab",
                "green_layered_wool_wall", "green_layered_wool_carpet", "green_layered_wool_layers", "green_wool_stairs", "green_wool_slab", "green_wool_vertical_slab", "green_wool_wall", "cyan_carpet_layers",
                "cyan_layered_wool", "cyan_layered_wool_stairs", "cyan_layered_wool_slab", "cyan_layered_wool_vertical_slab", "cyan_layered_wool_wall", "cyan_layered_wool_carpet", "cyan_layered_wool_layers", "cyan_wool_stairs",
                "cyan_wool_slab", "cyan_wool_vertical_slab", "cyan_wool_wall", "light_blue_carpet_layers", "light_blue_layered_wool", "light_blue_layered_wool_stairs", "light_blue_layered_wool_slab", "light_blue_layered_wool_vertical_slab",
                "light_blue_layered_wool_wall", "light_blue_layered_wool_carpet", "light_blue_layered_wool_layers", "light_blue_wool_stairs", "light_blue_wool_slab", "light_blue_wool_vertical_slab", "light_blue_wool_wall", "blue_carpet_layers",
                "blue_layered_wool", "blue_layered_wool_stairs", "blue_layered_wool_slab", "blue_layered_wool_vertical_slab", "blue_layered_wool_wall", "blue_layered_wool_carpet", "blue_layered_wool_layers", "blue_wool_stairs",
                "blue_wool_slab", "blue_wool_vertical_slab", "blue_wool_wall", "purple_carpet_layers", "purple_layered_wool", "purple_layered_wool_stairs", "purple_layered_wool_slab", "purple_layered_wool_vertical_slab",
                "purple_layered_wool_wall", "purple_layered_wool_carpet", "purple_layered_wool_layers", "purple_wool_stairs", "purple_wool_slab", "purple_wool_vertical_slab", "purple_wool_wall", "magenta_carpet_layers",
                "magenta_layered_wool", "magenta_layered_wool_stairs", "magenta_layered_wool_slab", "magenta_layered_wool_vertical_slab", "magenta_layered_wool_wall", "magenta_layered_wool_carpet", "magenta_layered_wool_layers", "magenta_wool_stairs",
                "magenta_wool_slab", "magenta_wool_vertical_slab", "magenta_wool_wall", "pink_carpet_layers", "pink_layered_wool", "pink_layered_wool_stairs", "pink_layered_wool_slab", "pink_layered_wool_vertical_slab",
                "pink_layered_wool_wall", "pink_layered_wool_carpet", "pink_layered_wool_layers", "pink_wool_stairs", "pink_wool_slab", "pink_wool_vertical_slab", "pink_wool_wall", "white_cushion",
                "orange_cushion", "magenta_cushion", "light_blue_cushion", "yellow_cushion", "lime_cushion", "pink_cushion", "gray_cushion", "light_gray_cushion",
                "cyan_cushion", "purple_cushion", "blue_cushion", "brown_cushion", "green_cushion", "red_cushion", "black_cushion", "white_wallpaper",
                "white_wallpaper_slab", "white_wallpaper_vertical_slab", "white_wallpaper_flat", "light_gray_wallpaper", "light_gray_wallpaper_slab", "light_gray_wallpaper_vertical_slab", "light_gray_wallpaper_flat", "gray_wallpaper",
                "gray_wallpaper_slab", "gray_wallpaper_vertical_slab", "gray_wallpaper_flat", "black_wallpaper", "black_wallpaper_slab", "black_wallpaper_vertical_slab", "black_wallpaper_flat", "brown_wallpaper",
                "brown_wallpaper_slab", "brown_wallpaper_vertical_slab", "brown_wallpaper_flat", "red_wallpaper", "red_wallpaper_slab", "red_wallpaper_vertical_slab", "red_wallpaper_flat", "orange_wallpaper",
                "orange_wallpaper_slab", "orange_wallpaper_vertical_slab", "orange_wallpaper_flat", "yellow_wallpaper", "yellow_wallpaper_slab", "yellow_wallpaper_vertical_slab", "yellow_wallpaper_flat", "lime_wallpaper",
                "lime_wallpaper_slab", "lime_wallpaper_vertical_slab", "lime_wallpaper_flat", "green_wallpaper", "green_wallpaper_slab", "green_wallpaper_vertical_slab", "green_wallpaper_flat", "cyan_wallpaper",
                "cyan_wallpaper_slab", "cyan_wallpaper_vertical_slab", "cyan_wallpaper_flat", "light_blue_wallpaper", "light_blue_wallpaper_slab", "light_blue_wallpaper_vertical_slab", "light_blue_wallpaper_flat", "blue_wallpaper",
                "blue_wallpaper_slab", "blue_wallpaper_vertical_slab", "blue_wallpaper_flat", "purple_wallpaper", "purple_wallpaper_slab", "purple_wallpaper_vertical_slab", "purple_wallpaper_flat", "magenta_wallpaper",
                "magenta_wallpaper_slab", "magenta_wallpaper_vertical_slab", "magenta_wallpaper_flat", "pink_wallpaper", "pink_wallpaper_slab", "pink_wallpaper_vertical_slab", "pink_wallpaper_flat", "spool",
                "glowing_spool", "white_spool", "light_gray_spool", "gray_spool", "black_spool", "brown_spool", "red_spool", "orange_spool",
                "yellow_spool", "lime_spool", "green_spool", "cyan_spool", "light_blue_spool", "blue_spool", "purple_spool", "magenta_spool",
                "pink_spool", "glow_ink_sack", "white_dye_sack", "light_gray_dye_sack", "gray_dye_sack", "black_dye_sack", "brown_dye_sack", "red_dye_sack",
                "orange_dye_sack", "yellow_dye_sack", "lime_dye_sack", "green_dye_sack", "cyan_dye_sack", "light_blue_dye_sack", "blue_dye_sack", "purple_dye_sack",
                "magenta_dye_sack", "pink_dye_sack", "big_book", "glowing_big_book", "white_big_book", "light_gray_big_book", "gray_big_book", "black_big_book",
                "brown_big_book", "red_big_book", "orange_big_book", "yellow_big_book", "lime_big_book", "green_big_book", "cyan_big_book", "light_blue_big_book",
                "blue_big_book", "purple_big_book", "magenta_big_book", "pink_big_book", "white_sand", "white_sandstone", "white_sandstone_stairs", "white_sandstone_slab",
                "white_sandstone_vertical_slab", "white_sandstone_wall", "white_smooth_sandstone", "white_smooth_sandstone_stairs", "white_smooth_sandstone_slab", "white_smooth_sandstone_vertical_slab", "white_smooth_sandstone_wall", "black_sand",
                "black_sandstone", "black_sandstone_stairs", "black_sandstone_slab", "black_sandstone_vertical_slab", "black_sandstone_wall", "black_smooth_sandstone", "black_smooth_sandstone_stairs", "black_smooth_sandstone_slab",
                "black_smooth_sandstone_vertical_slab", "black_smooth_sandstone_wall", "red_sand", "red_sandstone", "red_sandstone_stairs", "red_sandstone_slab", "red_sandstone_vertical_slab", "red_sandstone_wall",
                "red_smooth_sandstone", "red_smooth_sandstone_stairs", "red_smooth_sandstone_slab", "red_smooth_sandstone_vertical_slab", "red_smooth_sandstone_wall", "orange_sand", "orange_sandstone", "orange_sandstone_stairs",
                "orange_sandstone_slab", "orange_sandstone_vertical_slab", "orange_sandstone_wall", "orange_smooth_sandstone", "orange_smooth_sandstone_stairs", "orange_smooth_sandstone_slab", "orange_smooth_sandstone_vertical_slab", "orange_smooth_sandstone_wall",
                "yellow_sand", "yellow_sandstone", "yellow_sandstone_stairs", "yellow_sandstone_slab", "yellow_sandstone_vertical_slab", "yellow_sandstone_wall", "yellow_smooth_sandstone", "yellow_smooth_sandstone_stairs",
                "yellow_smooth_sandstone_slab", "yellow_smooth_sandstone_vertical_slab", "yellow_smooth_sandstone_wall", "green_sand", "green_sandstone", "green_sandstone_stairs", "green_sandstone_slab", "green_sandstone_vertical_slab",
                "green_sandstone_wall", "green_smooth_sandstone", "green_smooth_sandstone_stairs", "green_smooth_sandstone_slab", "green_smooth_sandstone_vertical_slab", "green_smooth_sandstone_wall", "blue_sand", "blue_sandstone",
                "blue_sandstone_stairs", "blue_sandstone_slab", "blue_sandstone_vertical_slab", "blue_sandstone_wall", "blue_smooth_sandstone", "blue_smooth_sandstone_stairs", "blue_smooth_sandstone_slab", "blue_smooth_sandstone_vertical_slab",
                "blue_smooth_sandstone_wall", "pink_sand", "pink_sandstone", "pink_sandstone_stairs", "pink_sandstone_slab", "pink_sandstone_vertical_slab", "pink_sandstone_wall", "pink_smooth_sandstone",
                "pink_smooth_sandstone_stairs", "pink_smooth_sandstone_slab", "pink_smooth_sandstone_vertical_slab", "pink_smooth_sandstone_wall", "glass_slab", "glass_vertical_slab", "glass_stairs", "tinted_glass_slab",
                "tinted_glass_vertical_slab", "tinted_glass_stairs", "white_stained_glass_slab", "white_stained_glass_vertical_slab", "white_stained_glass_stairs", "light_gray_stained_glass_slab", "light_gray_stained_glass_vertical_slab", "light_gray_stained_glass_stairs",
                "gray_stained_glass_slab", "gray_stained_glass_vertical_slab", "gray_stained_glass_stairs", "black_stained_glass_slab", "black_stained_glass_vertical_slab", "black_stained_glass_stairs", "brown_stained_glass_slab", "brown_stained_glass_vertical_slab",
                "brown_stained_glass_stairs", "red_stained_glass_slab", "red_stained_glass_vertical_slab", "red_stained_glass_stairs", "orange_stained_glass_slab", "orange_stained_glass_vertical_slab", "orange_stained_glass_stairs", "yellow_stained_glass_slab",
                "yellow_stained_glass_vertical_slab", "yellow_stained_glass_stairs", "lime_stained_glass_slab", "lime_stained_glass_vertical_slab", "lime_stained_glass_stairs", "green_stained_glass_slab", "green_stained_glass_vertical_slab", "green_stained_glass_stairs",
                "cyan_stained_glass_slab", "cyan_stained_glass_vertical_slab", "cyan_stained_glass_stairs", "light_blue_stained_glass_slab", "light_blue_stained_glass_vertical_slab", "light_blue_stained_glass_stairs", "blue_stained_glass_slab", "blue_stained_glass_vertical_slab",
                "blue_stained_glass_stairs", "purple_stained_glass_slab", "purple_stained_glass_vertical_slab", "purple_stained_glass_stairs", "magenta_stained_glass_slab", "magenta_stained_glass_vertical_slab", "magenta_stained_glass_stairs", "pink_stained_glass_slab",
                "pink_stained_glass_vertical_slab", "pink_stained_glass_stairs", "factory_white_glass", "factory_white_glass_slab", "factory_white_glass_vertical_slab", "factory_white_glass_stairs", "factory_white_glass_pane", "factory_light_gray_glass",
                "factory_light_gray_glass_slab", "factory_light_gray_glass_vertical_slab", "factory_light_gray_glass_stairs", "factory_light_gray_glass_pane", "factory_gray_glass", "factory_gray_glass_slab", "factory_gray_glass_vertical_slab", "factory_gray_glass_stairs",
                "factory_gray_glass_pane", "factory_black_glass", "factory_black_glass_slab", "factory_black_glass_vertical_slab", "factory_black_glass_stairs", "factory_black_glass_pane", "factory_brown_glass", "factory_brown_glass_slab",
                "factory_brown_glass_vertical_slab", "factory_brown_glass_stairs", "factory_brown_glass_pane", "factory_red_glass", "factory_red_glass_slab", "factory_red_glass_vertical_slab", "factory_red_glass_stairs", "factory_red_glass_pane",
                "factory_orange_glass", "factory_orange_glass_slab", "factory_orange_glass_vertical_slab", "factory_orange_glass_stairs", "factory_orange_glass_pane", "factory_yellow_glass", "factory_yellow_glass_slab", "factory_yellow_glass_vertical_slab",
                "factory_yellow_glass_stairs", "factory_yellow_glass_pane", "factory_lime_glass", "factory_lime_glass_slab", "factory_lime_glass_vertical_slab", "factory_lime_glass_stairs", "factory_lime_glass_pane", "factory_green_glass",
                "factory_green_glass_slab", "factory_green_glass_vertical_slab", "factory_green_glass_stairs", "factory_green_glass_pane", "factory_cyan_glass", "factory_cyan_glass_slab", "factory_cyan_glass_vertical_slab", "factory_cyan_glass_stairs",
                "factory_cyan_glass_pane", "factory_light_blue_glass", "factory_light_blue_glass_slab", "factory_light_blue_glass_vertical_slab", "factory_light_blue_glass_stairs", "factory_light_blue_glass_pane", "factory_blue_glass", "factory_blue_glass_slab",
                "factory_blue_glass_vertical_slab", "factory_blue_glass_stairs", "factory_blue_glass_pane", "factory_purple_glass", "factory_purple_glass_slab", "factory_purple_glass_vertical_slab", "factory_purple_glass_stairs", "factory_purple_glass_pane",
                "factory_magenta_glass", "factory_magenta_glass_slab", "factory_magenta_glass_vertical_slab", "factory_magenta_glass_stairs", "factory_magenta_glass_pane", "factory_pink_glass", "factory_pink_glass_slab", "factory_pink_glass_vertical_slab",
                "factory_pink_glass_stairs", "factory_pink_glass_pane", "white_mosaic_glass", "white_mosaic_glass_slab", "white_mosaic_glass_vertical_slab", "white_mosaic_glass_stairs", "white_mosaic_glass_pane", "light_gray_mosaic_glass",
                "light_gray_mosaic_glass_slab", "light_gray_mosaic_glass_vertical_slab", "light_gray_mosaic_glass_stairs", "light_gray_mosaic_glass_pane", "gray_mosaic_glass", "gray_mosaic_glass_slab", "gray_mosaic_glass_vertical_slab", "gray_mosaic_glass_stairs",
                "gray_mosaic_glass_pane", "black_mosaic_glass", "black_mosaic_glass_slab", "black_mosaic_glass_vertical_slab", "black_mosaic_glass_stairs", "black_mosaic_glass_pane", "brown_mosaic_glass", "brown_mosaic_glass_slab",
                "brown_mosaic_glass_vertical_slab", "brown_mosaic_glass_stairs", "brown_mosaic_glass_pane", "red_mosaic_glass", "red_mosaic_glass_slab", "red_mosaic_glass_vertical_slab", "red_mosaic_glass_stairs", "red_mosaic_glass_pane",
                "orange_mosaic_glass", "orange_mosaic_glass_slab", "orange_mosaic_glass_vertical_slab", "orange_mosaic_glass_stairs", "orange_mosaic_glass_pane", "yellow_mosaic_glass", "yellow_mosaic_glass_slab", "yellow_mosaic_glass_vertical_slab",
                "yellow_mosaic_glass_stairs", "yellow_mosaic_glass_pane", "lime_mosaic_glass", "lime_mosaic_glass_slab", "lime_mosaic_glass_vertical_slab", "lime_mosaic_glass_stairs", "lime_mosaic_glass_pane", "green_mosaic_glass",
                "green_mosaic_glass_slab", "green_mosaic_glass_vertical_slab", "green_mosaic_glass_stairs", "green_mosaic_glass_pane", "cyan_mosaic_glass", "cyan_mosaic_glass_slab", "cyan_mosaic_glass_vertical_slab", "cyan_mosaic_glass_stairs",
                "cyan_mosaic_glass_pane", "light_blue_mosaic_glass", "light_blue_mosaic_glass_slab", "light_blue_mosaic_glass_vertical_slab", "light_blue_mosaic_glass_stairs", "light_blue_mosaic_glass_pane", "blue_mosaic_glass", "blue_mosaic_glass_slab",
                "blue_mosaic_glass_vertical_slab", "blue_mosaic_glass_stairs", "blue_mosaic_glass_pane", "purple_mosaic_glass", "purple_mosaic_glass_slab", "purple_mosaic_glass_vertical_slab", "purple_mosaic_glass_stairs", "purple_mosaic_glass_pane",
                "magenta_mosaic_glass", "magenta_mosaic_glass_slab", "magenta_mosaic_glass_vertical_slab", "magenta_mosaic_glass_stairs", "magenta_mosaic_glass_pane", "pink_mosaic_glass", "pink_mosaic_glass_slab", "pink_mosaic_glass_vertical_slab",
                "pink_mosaic_glass_stairs", "pink_mosaic_glass_pane", "white_glazed_glass", "white_glazed_glass_slab", "white_glazed_glass_vertical_slab", "white_glazed_glass_stairs", "white_glazed_glass_pane", "light_gray_glazed_glass",
                "light_gray_glazed_glass_slab", "light_gray_glazed_glass_vertical_slab", "light_gray_glazed_glass_stairs", "light_gray_glazed_glass_pane", "gray_glazed_glass", "gray_glazed_glass_slab", "gray_glazed_glass_vertical_slab", "gray_glazed_glass_stairs",
                "gray_glazed_glass_pane", "black_glazed_glass", "black_glazed_glass_slab", "black_glazed_glass_vertical_slab", "black_glazed_glass_stairs", "black_glazed_glass_pane", "brown_glazed_glass", "brown_glazed_glass_slab",
                "brown_glazed_glass_vertical_slab", "brown_glazed_glass_stairs", "brown_glazed_glass_pane", "red_glazed_glass", "red_glazed_glass_slab", "red_glazed_glass_vertical_slab", "red_glazed_glass_stairs", "red_glazed_glass_pane",
                "orange_glazed_glass", "orange_glazed_glass_slab", "orange_glazed_glass_vertical_slab", "orange_glazed_glass_stairs", "orange_glazed_glass_pane", "yellow_glazed_glass", "yellow_glazed_glass_slab", "yellow_glazed_glass_vertical_slab",
                "yellow_glazed_glass_stairs", "yellow_glazed_glass_pane", "lime_glazed_glass", "lime_glazed_glass_slab", "lime_glazed_glass_vertical_slab", "lime_glazed_glass_stairs", "lime_glazed_glass_pane", "green_glazed_glass",
                "green_glazed_glass_slab", "green_glazed_glass_vertical_slab", "green_glazed_glass_stairs", "green_glazed_glass_pane", "cyan_glazed_glass", "cyan_glazed_glass_slab", "cyan_glazed_glass_vertical_slab", "cyan_glazed_glass_stairs",
                "cyan_glazed_glass_pane", "light_blue_glazed_glass", "light_blue_glazed_glass_slab", "light_blue_glazed_glass_vertical_slab", "light_blue_glazed_glass_stairs", "light_blue_glazed_glass_pane", "blue_glazed_glass", "blue_glazed_glass_slab",
                "blue_glazed_glass_vertical_slab", "blue_glazed_glass_stairs", "blue_glazed_glass_pane", "purple_glazed_glass", "purple_glazed_glass_slab", "purple_glazed_glass_vertical_slab", "purple_glazed_glass_stairs", "purple_glazed_glass_pane",
                "magenta_glazed_glass", "magenta_glazed_glass_slab", "magenta_glazed_glass_vertical_slab", "magenta_glazed_glass_stairs", "magenta_glazed_glass_pane", "pink_glazed_glass", "pink_glazed_glass_slab", "pink_glazed_glass_vertical_slab",
                "pink_glazed_glass_stairs", "pink_glazed_glass_pane", "white_ornament", "light_gray_ornament", "gray_ornament", "black_ornament", "brown_ornament", "red_ornament",
                "orange_ornament", "yellow_ornament", "lime_ornament", "green_ornament", "cyan_ornament", "light_blue_ornament", "blue_ornament", "purple_ornament",
                "magenta_ornament", "pink_ornament", "glass_ornament", "tinted_glass_ornament", "big_ornament_template", "big_white_ornament", "big_light_gray_ornament", "big_gray_ornament",
                "big_black_ornament", "big_brown_ornament", "big_red_ornament", "big_orange_ornament", "big_yellow_ornament", "big_lime_ornament", "big_green_ornament", "big_cyan_ornament",
                "big_light_blue_ornament", "big_blue_ornament", "big_purple_ornament", "big_magenta_ornament", "big_pink_ornament", "big_glass_ornament", "big_tinted_glass_ornament", "gold_ornament_trophy", "glow_star",
                "white_star", "light_gray_star", "gray_star", "black_star", "brown_star", "red_star", "orange_star", "yellow_star",
                "lime_star", "green_star", "cyan_star", "light_blue_star", "blue_star", "purple_star", "magenta_star", "pink_star",
                "festive_star", "festive_star_pattern", "star_trophy", "white_string_light", "light_gray_string_light", "gray_string_light", "black_string_light", "brown_string_light", "red_string_light",
                "orange_string_light", "yellow_string_light", "lime_string_light", "green_string_light", "cyan_string_light", "light_blue_string_light", "blue_string_light", "purple_string_light",
                "magenta_string_light", "pink_string_light", "multicolor_string_light", "glow_string_light", "iron_saw", "diamond_saw", "netherite_saw", "cube_string_light_template", "tiny_cube_string_light_template", "pointed_string_light_template", "medium_pointed_string_light_template", "tiny_pointed_string_light_template", "classic_star_template", "star_no_base_template", "string_light_trophy", "glow_lights", "multicolor_glow_lights", "white_glow_lights", "light_gray_glow_lights", "gray_glow_lights", "black_glow_lights", "brown_glow_lights", "red_glow_lights", "orange_glow_lights", "yellow_glow_lights", "lime_glow_lights", "green_glow_lights", "cyan_glow_lights", "light_blue_glow_lights", "blue_glow_lights", "purple_glow_lights", "magenta_glow_lights", "pink_glow_lights", "stringlight_frame", "stringlight_frame_pattern", "glass_jar",
                "white_glass_jar", "light_gray_glass_jar", "gray_glass_jar", "black_glass_jar", "brown_glass_jar", "red_glass_jar", "orange_glass_jar", "yellow_glass_jar",
                "lime_glass_jar", "green_glass_jar", "cyan_glass_jar", "light_blue_glass_jar", "blue_glass_jar", "purple_glass_jar", "magenta_glass_jar", "pink_glass_jar",
                "tinted_glass_jar", "golden_jar", "golden_jar_pattern", "golden_jar_trophy", "festive_lamp", "white_redstone_lamp", "light_gray_redstone_lamp", "gray_redstone_lamp", "black_redstone_lamp",
                "brown_redstone_lamp", "red_redstone_lamp", "orange_redstone_lamp", "yellow_redstone_lamp", "lime_redstone_lamp", "green_redstone_lamp", "cyan_redstone_lamp", "light_blue_redstone_lamp",
                "blue_redstone_lamp", "purple_redstone_lamp", "magenta_redstone_lamp", "pink_redstone_lamp", "gleaming_froglight", "ivory_froglight", "ashen_froglight", "onyx_froglight",
                "dusky_froglight", "scarlet_froglight", "russet_froglight", "ochre_froglight", "verdant_froglight", "veridian_froglight", "tidal_froglight", "cerulean_froglight",
                "azure_froglight", "iridescent_froglight", "pearlescent_froglight", "coraline_froglight", "firelight_trophy", "big_candle", "big_white_candle", "big_light_gray_candle", "big_gray_candle",
                "big_black_candle", "big_brown_candle", "big_red_candle", "big_orange_candle", "big_yellow_candle", "big_lime_candle", "big_green_candle", "big_cyan_candle",
                "big_light_blue_candle", "big_blue_candle", "big_purple_candle", "big_magenta_candle", "big_pink_candle", "big_amethyst_candle", "big_sculk_candle", "white_item_frame",
                "light_gray_item_frame", "gray_item_frame", "black_item_frame", "brown_item_frame", "red_item_frame", "orange_item_frame", "yellow_item_frame", "lime_item_frame",
                "green_item_frame", "cyan_item_frame", "light_blue_item_frame", "blue_item_frame", "purple_item_frame", "magenta_item_frame", "pink_item_frame", "invisible_item_frame",
                "festive_stocking", "white_festive_stocking", "light_gray_festive_stocking", "gray_festive_stocking", "black_festive_stocking", "brown_festive_stocking", "red_festive_stocking", "orange_festive_stocking",
                "yellow_festive_stocking", "lime_festive_stocking", "green_festive_stocking", "cyan_festive_stocking", "light_blue_festive_stocking", "blue_festive_stocking", "purple_festive_stocking", "magenta_festive_stocking",
                "pink_festive_stocking", "emerald_stocking_trophy", "decorated_pot", "trapped_decorated_pot", "white_decorated_pot", "white_trapped_decorated_pot", "light_gray_decorated_pot", "light_gray_trapped_decorated_pot", "gray_decorated_pot",
                "gray_trapped_decorated_pot", "black_decorated_pot", "black_trapped_decorated_pot", "brown_decorated_pot", "brown_trapped_decorated_pot", "red_decorated_pot", "red_trapped_decorated_pot", "orange_decorated_pot",
                "orange_trapped_decorated_pot", "yellow_decorated_pot", "yellow_trapped_decorated_pot", "lime_decorated_pot", "lime_trapped_decorated_pot", "green_decorated_pot", "green_trapped_decorated_pot", "cyan_decorated_pot",
                "cyan_trapped_decorated_pot", "light_blue_decorated_pot", "light_blue_trapped_decorated_pot", "blue_decorated_pot", "blue_trapped_decorated_pot", "purple_decorated_pot", "purple_trapped_decorated_pot", "magenta_decorated_pot",
                "magenta_trapped_decorated_pot", "pink_decorated_pot", "pink_trapped_decorated_pot", "stone_pillar", "mossy_pillar", "granite_pillar", "diorite_pillar", "andesite_pillar",
                "deepslate_pillar", "calcite_pillar", "tuff_pillar", "dripstone_pillar", "sulfur_pillar", "cinnabar_pillar", "packed_mud_pillar", "netherrack_pillar",
                "obsidian_pillar", "blackstone_pillar", "basalt_pillar", "quartz_pillar", "blue_ice_pillar", "amethyst_pillar", "copper_pillar", "exposed_copper_pillar",
                "weathered_copper_pillar", "oxidized_copper_pillar", "prismarine_pillar", "dark_prismarine_pillar", "sculk_pillar", "ashenking_gold_pillar", "ashenking_diamond_pillar", "ashenking_emerald_pillar",
                "ashenking_netherite_pillar", "stone_pillar_trophy", "gold_pillar_trophy", "emerald_pillar_trophy", "diamond_pillar_trophy", "netherite_pillar_trophy", "ancient_ashen_scroll", "wrench", "iron_hammer", "diamond_hammer", "netherite_hammer", "diamond_hammer_trophy", "gold_buildscape_trophy", "emerald_buildscape_trophy", "diamond_buildscape_trophy", "netherite_buildscape_trophy", "copper_biome_brush", "diamond_biome_brush",
                "netherite_biome_brush", "festive_glint_shard", "muff_block", "builders_workbench", "builders_pouch", "cascade_block", "cascade_block_no_mist", "bottle_of_mist",
                "smoke_vent", "confetti", "customizable_confetti", "music_disc_celebration", "music_disc_snowfall", "music_disc_builder", "experience_bucket", "wandering_homemaker_spawn_egg", "festive_wandering_homemaker_spawn_egg",
                "bamboo_block", "bamboo_block_stairs", "bamboo_block_slab", "bamboo_block_vertical_slab", "bamboo_block_wall", "stripped_bamboo_block", "stripped_bamboo_block_stairs", "stripped_bamboo_block_slab",
                "stripped_bamboo_block_vertical_slab", "stripped_bamboo_block_wall", "bamboo_shelf", "stripped_bamboo_shelf", "bamboo_wood", "stripped_bamboo_wood", "bamboo_block_button", "bamboo_block_pressure_plate",
                "stripped_bamboo_block_button", "stripped_bamboo_block_pressure_plate", "bamboo_block_fence", "bamboo_block_fence_gate", "stripped_bamboo_block_fence", "stripped_bamboo_block_fence_gate", "bamboo_ladder", "stripped_bamboo_ladder",
                "bamboo_door", "bamboo_trapdoor", "bamboo_sign", "mangrove_log", "hollow_mangrove_log", "mangrove_log_stairs", "mangrove_log_slab", "mangrove_log_vertical_slab",
                "stripped_mangrove_log", "stripped_hollow_mangrove_log", "stripped_mangrove_log_stairs", "stripped_mangrove_log_slab", "stripped_mangrove_log_vertical_slab", "mangrove_shelf", "mangrove_wood", "stripped_mangrove_wood",
                "mangrove_wood_wall", "stripped_mangrove_wood_wall", "mangrove_planks", "mangrove_stairs", "mangrove_slab", "mangrove_vertical_slab", "mangrove_button", "mangrove_pressure_plate",
                "mangrove_fence", "mangrove_fence_gate", "mangrove_ladder", "mangrove_door", "mangrove_trapdoor", "mangrove_boat", "mangrove_sign", "mangrove_leaves",
                "mangrove_propagule", "mangrove_roots", "muddy_mangrove_roots", "mud", "mud_stairs", "mud_slab", "mud_vertical_slab", "packed_mud",
                "packed_mud_stairs", "packed_mud_slab", "packed_mud_vertical_slab", "packed_mud_wall", "mud_bricks", "mud_brick_stairs", "mud_brick_slab", "mud_brick_vertical_slab",
                "mud_brick_wall", "pale_oak_log", "hollow_pale_oak_log", "pale_oak_log_slab", "pale_oak_log_vertical_slab", "stripped_pale_oak_log", "stripped_hollow_pale_oak_log", "stripped_pale_oak_log_slab",
                "stripped_pale_oak_log_vertical_slab", "pale_oak_shelf", "pale_oak_wood", "pale_oak_wood_slab", "pale_oak_wood_vertical_slab", "pale_oak_wood_wall", "stripped_pale_oak_wood", "stripped_pale_oak_wood_slab",
                "stripped_pale_oak_wood_vertical_slab", "stripped_pale_oak_wood_wall", "pale_oak_planks", "pale_oak_stairs", "pale_oak_slab", "pale_oak_vertical_slab", "pale_oak_button", "pale_oak_pressure_plate",
                "pale_oak_fence", "pale_oak_fence_gate", "pale_oak_ladder", "pale_oak_door", "pale_oak_trapdoor", "pale_oak_leaves", "pale_oak_sapling", "cherry_log",
                "hollow_cherry_log", "cherry_log_slab", "cherry_log_vertical_slab", "stripped_cherry_log", "stripped_hollow_cherry_log", "stripped_cherry_log_slab", "stripped_cherry_log_vertical_slab", "cherry_shelf",
                "cherry_wood", "cherry_wood_slab", "cherry_wood_vertical_slab", "cherry_wood_wall", "stripped_cherry_wood", "stripped_cherry_wood_slab", "stripped_cherry_wood_vertical_slab", "stripped_cherry_wood_wall",
                "cherry_planks", "cherry_stairs", "cherry_slab", "cherry_vertical_slab", "cherry_button", "cherry_pressure_plate", "cherry_fence", "cherry_fence_gate",
                "cherry_ladder", "cherry_door", "cherry_trapdoor", "cherry_leaves", "cherry_sapling", "pale_moss_block", "pale_moss_block_slab", "pale_moss_block_vertical_slab",
                "pale_moss_block_stairs", "pale_moss_layers", "pale_moss_carpet", "pale_moss_overlay", "pale_hanging_moss", "creaking_heart", "resin_clump", "resin_block",
                "resin_block_slab", "resin_block_stairs", "resin_block_vertical_slab", "resin_bricks", "resin_brick_slab", "resin_brick_stairs", "resin_brick_wall", "resin_brick_vertical_slab",
                "chiseled_resin_bricks", "poplar_log", "hollow_poplar_log", "poplar_log_stairs", "poplar_log_slab", "poplar_log_vertical_slab", "poplar_log_wall", "stripped_poplar_log",
                "stripped_hollow_poplar_log", "stripped_poplar_log_stairs", "stripped_poplar_log_slab", "stripped_poplar_log_vertical_slab", "stripped_poplar_log_wall", "poplar_shelf", "poplar_wood", "poplar_wood_stairs",
                "poplar_wood_slab", "poplar_wood_vertical_slab", "stripped_poplar_wood", "stripped_poplar_wood_stairs", "stripped_poplar_wood_slab", "stripped_poplar_wood_vertical_slab", "poplar_planks", "poplar_stairs",
                "poplar_slab", "poplar_vertical_slab", "poplar_button", "poplar_pressure_plate", "poplar_fence", "poplar_fence_gate", "poplar_ladder", "poplar_door",
                "poplar_trapdoor", "poplar_boat", "orange_poplar_leaves", "red_poplar_leaves", "yellow_poplar_leaves", "poplar_sapling", "ashpen_log", "hollow_ashpen_log",
                "ashpen_log_stairs", "ashpen_log_slab", "ashpen_log_vertical_slab", "stripped_ashpen_log", "stripped_hollow_ashpen_log", "stripped_ashpen_log_stairs", "stripped_ashpen_log_slab", "stripped_ashpen_log_vertical_slab",
                "ashpen_wood", "ashpen_wood_stairs", "ashpen_wood_slab", "ashpen_wood_vertical_slab", "ashpen_wood_wall", "stripped_ashpen_wood", "stripped_ashpen_wood_stairs", "stripped_ashpen_wood_slab",
                "stripped_ashpen_wood_vertical_slab", "stripped_ashpen_wood_wall", "ashpen_white_planks", "ashpen_white_stairs", "ashpen_white_slab", "ashpen_white_vertical_slab", "ashpen_white_button", "ashpen_white_pressure_plate",
                "ashpen_white_fence", "ashpen_white_fence_gate", "ashpen_white_ladder", "ashpen_light_gray_planks", "ashpen_light_gray_stairs", "ashpen_light_gray_slab", "ashpen_light_gray_vertical_slab", "ashpen_light_gray_button",
                "ashpen_light_gray_pressure_plate", "ashpen_light_gray_fence", "ashpen_light_gray_fence_gate", "ashpen_light_gray_ladder", "ashpen_gray_planks", "ashpen_gray_stairs", "ashpen_gray_slab", "ashpen_gray_vertical_slab",
                "ashpen_gray_button", "ashpen_gray_pressure_plate", "ashpen_gray_fence", "ashpen_gray_fence_gate", "ashpen_gray_ladder", "ashpen_black_planks", "ashpen_black_stairs", "ashpen_black_slab",
                "ashpen_black_vertical_slab", "ashpen_black_button", "ashpen_black_pressure_plate", "ashpen_black_fence", "ashpen_black_fence_gate", "ashpen_black_ladder", "ashpen_brown_planks", "ashpen_brown_stairs",
                "ashpen_brown_slab", "ashpen_brown_vertical_slab", "ashpen_brown_button", "ashpen_brown_pressure_plate", "ashpen_brown_fence", "ashpen_brown_fence_gate", "ashpen_brown_ladder", "ashpen_red_planks",
                "ashpen_red_stairs", "ashpen_red_slab", "ashpen_red_vertical_slab", "ashpen_red_button", "ashpen_red_pressure_plate", "ashpen_red_fence", "ashpen_red_fence_gate", "ashpen_red_ladder",
                "ashpen_orange_planks", "ashpen_orange_stairs", "ashpen_orange_slab", "ashpen_orange_vertical_slab", "ashpen_orange_button", "ashpen_orange_pressure_plate", "ashpen_orange_fence", "ashpen_orange_fence_gate",
                "ashpen_orange_ladder", "ashpen_yellow_planks", "ashpen_yellow_stairs", "ashpen_yellow_slab", "ashpen_yellow_vertical_slab", "ashpen_yellow_button", "ashpen_yellow_pressure_plate", "ashpen_yellow_fence",
                "ashpen_yellow_fence_gate", "ashpen_yellow_ladder", "ashpen_lime_planks", "ashpen_lime_stairs", "ashpen_lime_slab", "ashpen_lime_vertical_slab", "ashpen_lime_button", "ashpen_lime_pressure_plate",
                "ashpen_lime_fence", "ashpen_lime_fence_gate", "ashpen_lime_ladder", "ashpen_green_planks", "ashpen_green_stairs", "ashpen_green_slab", "ashpen_green_vertical_slab", "ashpen_green_button",
                "ashpen_green_pressure_plate", "ashpen_green_fence", "ashpen_green_fence_gate", "ashpen_green_ladder", "ashpen_cyan_planks", "ashpen_cyan_stairs", "ashpen_cyan_slab", "ashpen_cyan_vertical_slab",
                "ashpen_cyan_button", "ashpen_cyan_pressure_plate", "ashpen_cyan_fence", "ashpen_cyan_fence_gate", "ashpen_cyan_ladder", "ashpen_light_blue_planks", "ashpen_light_blue_stairs", "ashpen_light_blue_slab",
                "ashpen_light_blue_vertical_slab", "ashpen_light_blue_button", "ashpen_light_blue_pressure_plate", "ashpen_light_blue_fence", "ashpen_light_blue_fence_gate", "ashpen_light_blue_ladder", "ashpen_blue_planks", "ashpen_blue_stairs",
                "ashpen_blue_slab", "ashpen_blue_vertical_slab", "ashpen_blue_button", "ashpen_blue_pressure_plate", "ashpen_blue_fence", "ashpen_blue_fence_gate", "ashpen_blue_ladder", "ashpen_purple_planks",
                "ashpen_purple_stairs", "ashpen_purple_slab", "ashpen_purple_vertical_slab", "ashpen_purple_button", "ashpen_purple_pressure_plate", "ashpen_purple_fence", "ashpen_purple_fence_gate", "ashpen_purple_ladder",
                "ashpen_magenta_planks", "ashpen_magenta_stairs", "ashpen_magenta_slab", "ashpen_magenta_vertical_slab", "ashpen_magenta_button", "ashpen_magenta_pressure_plate", "ashpen_magenta_fence", "ashpen_magenta_fence_gate",
                "ashpen_magenta_ladder", "ashpen_pink_planks", "ashpen_pink_stairs", "ashpen_pink_slab", "ashpen_pink_vertical_slab", "ashpen_pink_button", "ashpen_pink_pressure_plate", "ashpen_pink_fence",
                "ashpen_pink_fence_gate", "ashpen_pink_ladder", "hollow_oak_log", "oak_log_stairs", "oak_log_slab", "oak_log_vertical_slab", "stripped_hollow_oak_log", "stripped_oak_log_stairs",
                "stripped_oak_log_slab", "stripped_oak_log_vertical_slab", "oak_shelf", "oak_wood_stairs", "oak_wood_slab", "oak_wood_vertical_slab", "oak_wood_wall", "stripped_oak_wood_stairs",
                "stripped_oak_wood_slab", "stripped_oak_wood_vertical_slab", "stripped_oak_wood_wall", "oak_ladder", "hollow_spruce_log", "spruce_log_stairs", "spruce_log_slab", "spruce_log_vertical_slab",
                "stripped_hollow_spruce_log", "stripped_spruce_log_stairs", "stripped_spruce_log_slab", "stripped_spruce_log_vertical_slab", "spruce_shelf", "spruce_wood_stairs", "spruce_wood_slab", "spruce_wood_vertical_slab",
                "spruce_wood_wall", "stripped_spruce_wood_stairs", "stripped_spruce_wood_slab", "stripped_spruce_wood_vertical_slab", "stripped_spruce_wood_wall", "spruce_ladder", "hollow_birch_log", "birch_log_stairs",
                "birch_log_slab", "birch_log_vertical_slab", "stripped_hollow_birch_log", "stripped_birch_log_stairs", "stripped_birch_log_slab", "stripped_birch_log_vertical_slab", "birch_shelf", "birch_wood_stairs",
                "birch_wood_slab", "birch_wood_vertical_slab", "birch_wood_wall", "stripped_birch_wood_stairs", "stripped_birch_wood_slab", "stripped_birch_wood_vertical_slab", "stripped_birch_wood_wall", "birch_ladder",
                "hollow_jungle_log", "jungle_log_stairs", "jungle_log_slab", "jungle_log_vertical_slab", "stripped_hollow_jungle_log", "stripped_jungle_log_stairs", "stripped_jungle_log_slab", "stripped_jungle_log_vertical_slab",
                "jungle_shelf", "jungle_wood_stairs", "jungle_wood_slab", "jungle_wood_vertical_slab", "jungle_wood_wall", "stripped_jungle_wood_stairs", "stripped_jungle_wood_slab", "stripped_jungle_wood_vertical_slab",
                "stripped_jungle_wood_wall", "jungle_ladder", "hollow_acacia_log", "acacia_log_stairs", "acacia_log_slab", "acacia_log_vertical_slab", "stripped_hollow_acacia_log", "stripped_acacia_log_stairs",
                "stripped_acacia_log_slab", "stripped_acacia_log_vertical_slab", "acacia_shelf", "acacia_wood_stairs", "acacia_wood_slab", "acacia_wood_vertical_slab", "acacia_wood_wall", "stripped_acacia_wood_stairs",
                "stripped_acacia_wood_slab", "stripped_acacia_wood_vertical_slab", "stripped_acacia_wood_wall", "acacia_ladder", "hollow_dark_oak_log", "dark_oak_log_stairs", "dark_oak_log_slab", "dark_oak_log_vertical_slab",
                "stripped_hollow_dark_oak_log", "stripped_dark_oak_log_stairs", "stripped_dark_oak_log_slab", "stripped_dark_oak_log_vertical_slab", "dark_oak_shelf", "dark_oak_wood_stairs", "dark_oak_wood_slab", "dark_oak_wood_vertical_slab",
                "dark_oak_wood_wall", "stripped_dark_oak_wood_stairs", "stripped_dark_oak_wood_slab", "stripped_dark_oak_wood_vertical_slab", "stripped_dark_oak_wood_wall", "dark_oak_ladder", "hollow_crimson_stem", "crimson_stem_stairs",
                "crimson_stem_slab", "crimson_stem_vertical_slab", "stripped_hollow_crimson_stem", "stripped_crimson_stem_stairs", "stripped_crimson_stem_slab", "stripped_crimson_stem_vertical_slab", "crimson_shelf", "crimson_hyphae_stairs",
                "crimson_hyphae_slab", "crimson_hyphae_vertical_slab", "stripped_crimson_hyphae_stairs", "stripped_crimson_hyphae_slab", "stripped_crimson_hyphae_vertical_slab", "crimson_ladder", "hollow_warped_stem", "warped_stem_stairs",
                "warped_stem_slab", "warped_stem_vertical_slab", "stripped_hollow_warped_stem", "stripped_warped_stem_stairs", "stripped_warped_stem_slab", "stripped_warped_stem_vertical_slab", "warped_shelf", "warped_hyphae_stairs",
                "warped_hyphae_slab", "warped_hyphae_vertical_slab", "stripped_warped_hyphae_stairs", "stripped_warped_hyphae_slab", "stripped_warped_hyphae_vertical_slab", "warped_ladder", "cardboard_block", "cardboard_stairs",
                "cardboard_slab", "cardboard_vertical_slab", "cardboard_wall", "cardboard_trapdoor", "cardboard_button", "cardboard_pressure_plate", "smooth_cardboard_block", "smooth_cardboard_stairs",
                "smooth_cardboard_slab", "smooth_cardboard_vertical_slab", "smooth_cardboard_wall", "bundled_cardboard", "bundled_cardboard_stairs", "bundled_cardboard_slab", "bundled_cardboard_vertical_slab", "bundled_cardboard_wall",
                "pressed_cardboard", "pressed_cardboard_stairs", "pressed_cardboard_slab", "pressed_cardboard_vertical_slab", "pressed_cardboard_wall", "thick_cardboard_block", "thick_cardboard_stairs", "thick_cardboard_slab",
                "thick_cardboard_vertical_slab", "thick_cardboard_wall", "stripped_cardboard_block", "stripped_cardboard_stairs", "stripped_cardboard_slab", "stripped_cardboard_vertical_slab", "stripped_cardboard_wall", "stripped_cardboard_trapdoor",
                "stripped_cardboard_button", "stripped_cardboard_pressure_plate", "stripped_smooth_cardboard_block", "stripped_smooth_cardboard_stairs", "stripped_smooth_cardboard_slab", "stripped_smooth_cardboard_vertical_slab", "stripped_smooth_cardboard_wall", "stripped_bundled_cardboard",
                "stripped_bundled_cardboard_stairs", "stripped_bundled_cardboard_slab", "stripped_bundled_cardboard_vertical_slab", "stripped_bundled_cardboard_wall", "stripped_pressed_cardboard", "stripped_pressed_cardboard_stairs", "stripped_pressed_cardboard_slab", "stripped_pressed_cardboard_vertical_slab",
                "stripped_pressed_cardboard_wall", "stripped_thick_cardboard_block", "stripped_thick_cardboard_stairs", "stripped_thick_cardboard_slab", "stripped_thick_cardboard_vertical_slab", "stripped_thick_cardboard_wall", "tinted_cardboard_block", "tinted_cardboard_stairs",
                "tinted_cardboard_slab", "tinted_cardboard_vertical_slab", "tinted_cardboard_wall", "tinted_cardboard_trapdoor", "tinted_cardboard_button", "tinted_cardboard_pressure_plate", "tinted_smooth_cardboard_block", "tinted_smooth_cardboard_stairs",
                "tinted_smooth_cardboard_slab", "tinted_smooth_cardboard_vertical_slab", "tinted_smooth_cardboard_wall", "tinted_bundled_cardboard", "tinted_bundled_cardboard_stairs", "tinted_bundled_cardboard_slab", "tinted_bundled_cardboard_vertical_slab", "tinted_bundled_cardboard_wall",
                "tinted_pressed_cardboard", "tinted_pressed_cardboard_stairs", "tinted_pressed_cardboard_slab", "tinted_pressed_cardboard_vertical_slab", "tinted_pressed_cardboard_wall", "tinted_thick_cardboard_block", "tinted_thick_cardboard_stairs", "tinted_thick_cardboard_slab",
                "tinted_thick_cardboard_vertical_slab", "tinted_thick_cardboard_wall", "washed_cardboard_block", "washed_cardboard_stairs", "washed_cardboard_slab", "washed_cardboard_vertical_slab", "washed_cardboard_wall", "washed_cardboard_trapdoor",
                "washed_cardboard_button", "washed_cardboard_pressure_plate", "washed_smooth_cardboard_block", "washed_smooth_cardboard_stairs", "washed_smooth_cardboard_slab", "washed_smooth_cardboard_vertical_slab", "washed_smooth_cardboard_wall", "washed_bundled_cardboard",
                "washed_bundled_cardboard_stairs", "washed_bundled_cardboard_slab", "washed_bundled_cardboard_vertical_slab", "washed_bundled_cardboard_wall", "washed_pressed_cardboard", "washed_pressed_cardboard_stairs", "washed_pressed_cardboard_slab", "washed_pressed_cardboard_vertical_slab",
                "washed_pressed_cardboard_wall", "washed_thick_cardboard_block", "washed_thick_cardboard_stairs", "washed_thick_cardboard_slab", "washed_thick_cardboard_vertical_slab", "washed_thick_cardboard_wall", "burnt_cardboard_block", "burnt_cardboard_stairs",
                "burnt_cardboard_slab", "burnt_cardboard_vertical_slab", "burnt_cardboard_wall", "burnt_cardboard_trapdoor", "burnt_cardboard_button", "burnt_cardboard_pressure_plate", "burnt_smooth_cardboard_block", "burnt_smooth_cardboard_stairs",
                "burnt_smooth_cardboard_slab", "burnt_smooth_cardboard_vertical_slab", "burnt_smooth_cardboard_wall", "burnt_bundled_cardboard", "burnt_bundled_cardboard_stairs", "burnt_bundled_cardboard_slab", "burnt_bundled_cardboard_vertical_slab", "burnt_bundled_cardboard_wall",
                "burnt_pressed_cardboard", "burnt_pressed_cardboard_stairs", "burnt_pressed_cardboard_slab", "burnt_pressed_cardboard_vertical_slab", "burnt_pressed_cardboard_wall", "burnt_thick_cardboard_block", "burnt_thick_cardboard_stairs", "burnt_thick_cardboard_slab",
                "burnt_thick_cardboard_vertical_slab", "burnt_thick_cardboard_wall", "bush", "red_bush", "firefly_bush", "dry_grass", "tall_dry_grass", "frost_rose",
                "snowy_short_grass", "snowy_tall_grass", "snowy_fern", "snowy_large_fern", "snowy_bush", "snowy_leaves", "snowy_oak_leaves", "snowy_spruce_leaves", "snowy_birch_leaves",
                "snowy_jungle_leaves", "snowy_acacia_leaves", "snowy_dark_oak_leaves", "snowy_mangrove_leaves", "snowy_azalea_leaves", "snowy_flowering_azalea_leaves", "snowy_cherry_leaves", "snowy_pale_oak_leaves",
                "snowy_orange_poplar_leaves", "snowy_red_poplar_leaves", "snowy_yellow_poplar_leaves", "oak_leaf_layers", "spruce_leaf_layers", "birch_leaf_layers", "jungle_leaf_layers", "acacia_leaf_layers",
                "dark_oak_leaf_layers", "azalea_leaf_layers", "flowering_azalea_leaf_layers", "mangrove_leaf_layers", "orange_poplar_leaf_layers", "red_poplar_leaf_layers", "yellow_poplar_leaf_layers", "cherry_leaf_layers",
                "pale_oak_leaf_layers", "oak_leaf_hedge", "spruce_leaf_hedge", "birch_leaf_hedge", "jungle_leaf_hedge", "acacia_leaf_hedge", "dark_oak_leaf_hedge", "azalea_leaf_hedge",
                "flowering_azalea_leaf_hedge", "mangrove_leaf_hedge", "orange_poplar_leaf_hedge", "red_poplar_leaf_hedge", "yellow_poplar_leaf_hedge", "cherry_leaf_hedge", "pale_oak_leaf_hedge", "snowy_oak_leaf_layers",
                "snowy_spruce_leaf_layers", "snowy_birch_leaf_layers", "snowy_jungle_leaf_layers", "snowy_acacia_leaf_layers", "snowy_dark_oak_leaf_layers", "snowy_mangrove_leaf_layers", "snowy_azalea_leaf_layers", "snowy_flowering_azalea_leaf_layers",
                "snowy_cherry_leaf_layers", "snowy_pale_oak_leaf_layers", "snowy_orange_poplar_leaf_layers", "snowy_red_poplar_leaf_layers", "snowy_yellow_poplar_leaf_layers", "snowy_oak_leaf_hedge", "snowy_spruce_leaf_hedge", "snowy_birch_leaf_hedge",
                "snowy_jungle_leaf_hedge", "snowy_acacia_leaf_hedge", "snowy_dark_oak_leaf_hedge", "snowy_mangrove_leaf_hedge", "snowy_azalea_leaf_hedge", "snowy_flowering_azalea_leaf_hedge", "snowy_cherry_leaf_hedge", "snowy_pale_oak_leaf_hedge",
                "snowy_orange_poplar_leaf_hedge", "snowy_red_poplar_leaf_hedge", "snowy_yellow_poplar_leaf_hedge", "red_rose_vines", "black_rose_vines", "blue_rose_vines", "white_rose_vines", "red_monets",
                "blue_monets", "purple_monets", "light_blue_monets", "pink_monets", "yellow_monets", "white_haze_bush", "light_gray_haze_bush", "gray_haze_bush",
                "black_haze_bush", "brown_haze_bush", "red_haze_bush", "orange_haze_bush", "yellow_haze_bush", "lime_haze_bush", "green_haze_bush", "cyan_haze_bush",
                "light_blue_haze_bush", "blue_haze_bush", "purple_haze_bush", "magenta_haze_bush", "pink_haze_bush", "red_spore_blossom", "cyan_spore_blossom", "blue_spore_blossom",
                "purple_spore_blossom", "orange_spore_blossom", "red_petal", "blue_petal", "orange_petal", "pink_petal", "purple_petal", "wildflowers",
                "clover", "leaf_litter", "closed_eyeblossom", "open_eyeblossom", "golden_dandelion", "cactus_flower", "brown_mushroom_shelves", "red_mushroom_shelves",
                "straw_bed", "hay_bale_stairs", "hay_bale_slab", "hay_bale_vertical_slab", "stone_wall", "smooth_stone_stairs", "quartz_pillar_stairs", "quartz_pillar_slab",
                "quartz_pillar_vertical_slab", "quartz_pillar_wall", "quartz_block_wall", "smooth_quartz_wall", "quartz_bricks_stairs", "quartz_bricks_slab", "quartz_bricks_vertical_slab", "quartz_bricks_wall",
                "calcite_stairs", "calcite_slab", "calcite_vertical_slab", "calcite_wall", "bone_block_stairs", "bone_block_slab", "bone_block_vertical_slab", "bone_block_wall",
                "stacked_bone_block", "stacked_bone_stairs", "stacked_bone_slab", "stacked_bone_vertical_slab", "stacked_bone_wall", "polished_bone_block", "polished_bone_stairs", "polished_bone_slab",
                "polished_bone_vertical_slab", "polished_bone_wall", "bone_bricks", "bone_brick_stairs", "bone_brick_slab", "bone_brick_vertical_slab", "bone_brick_wall", "chiseled_bone_block",
                "bone_pillar", "bone_dice", "mossy_calcite", "mossy_calcite_stairs", "mossy_calcite_slab", "mossy_calcite_vertical_slab", "mossy_calcite_wall", "tuff_stairs",
                "tuff_slab", "tuff_vertical_slab", "tuff_wall", "polished_tuff", "polished_tuff_stairs", "polished_tuff_slab", "polished_tuff_vertical_slab", "polished_tuff_wall",
                "chiseled_tuff", "tuff_bricks", "tuff_brick_stairs", "tuff_brick_slab", "tuff_brick_vertical_slab", "tuff_brick_wall", "chiseled_tuff_bricks", "bit_chiseled_tuff",
                "bit_chiseled_tuff_bricks", "bit_polished_tuff", "bit_polished_tuff_stairs", "bit_polished_tuff_slab", "bit_polished_tuff_vertical_slab", "bit_polished_tuff_wall", "bit_tuff_bricks", "bit_tuff_bricks_stairs",
                "bit_tuff_bricks_slab", "bit_tuff_bricks_vertical_slab", "bit_tuff_bricks_wall", "sulfur", "sulfur_slab", "sulfur_vertical_slab", "sulfur_stairs", "sulfur_wall",
                "polished_sulfur", "polished_sulfur_slab", "polished_sulfur_vertical_slab", "polished_sulfur_stairs", "polished_sulfur_wall", "sulfur_bricks", "sulfur_bricks_slab", "sulfur_bricks_vertical_slab",
                "sulfur_bricks_stairs", "sulfur_bricks_wall", "chiseled_sulfur", "potent_sulfur", "sulfur_spike", "cinnabar", "cinnabar_slab", "cinnabar_vertical_slab",
                "cinnabar_stairs", "cinnabar_wall", "polished_cinnabar", "polished_cinnabar_slab", "polished_cinnabar_vertical_slab", "polished_cinnabar_stairs", "polished_cinnabar_wall", "cinnabar_bricks",
                "cinnabar_bricks_slab", "cinnabar_bricks_vertical_slab", "cinnabar_bricks_stairs", "cinnabar_bricks_wall", "chiseled_cinnabar", "dripstone_block_stairs", "dripstone_block_slab", "dripstone_block_vertical_slab",
                "dripstone_block_wall", "amethyst_block_stairs", "amethyst_block_slab", "amethyst_block_vertical_slab", "polished_basalt_stairs", "polished_basalt_slab", "polished_basalt_vertical_slab", "polished_basalt_wall",
                "smooth_basalt_stairs", "smooth_basalt_slab", "smooth_basalt_vertical_slab", "prismarine_bricks_wall", "dark_prismarine_wall", "sandstone_vertical_slab", "cut_sandstone_stairs", "cut_sandstone_vertical_slab",
                "smooth_sandstone_vertical_slab", "smooth_sandstone_wall", "cut_red_sandstone_stairs", "cut_red_sandstone_vertical_slab", "smooth_red_sandstone_vertical_slab", "end_stone_stairs", "end_stone_slab", "end_stone_vertical_slab",
                "end_stone_wall", "end_stone_brick_vertical_slab", "purpur_vertical_slab", "obsidian_stairs", "obsidian_slab", "obsidian_vertical_slab", "crying_obsidian_stairs", "crying_obsidian_slab",
                "crying_obsidian_vertical_slab", "bedrock_stairs", "bedrock_slab", "bedrock_wall", "bedrock_pane", "snow_stairs", "snow_slab", "snow_vertical_slab",
                "snow_overlay", "snowy_grass_block", "snowy_grass_block_stairs", "snowy_grass_block_slab", "snowy_grass_block_vertical_slab", "snow_bricks", "snow_bricks_stairs", "snow_bricks_slab",
                "snow_bricks_vertical_slab", "snow_bricks_wall", "icicle", "icicle_block", "packed_icicle_block", "ice_crystal", "aurorite_crystal",
                "polished_packed_ice", "polished_packed_ice_stairs", "polished_packed_ice_slab", "polished_packed_ice_vertical_slab", "polished_packed_ice_wall",
                "packed_ice_bricks", "packed_ice_bricks_stairs", "packed_ice_bricks_slab", "packed_ice_bricks_vertical_slab", "packed_ice_bricks_wall",
                "packed_ice_tiles", "packed_ice_tiles_stairs", "packed_ice_tiles_slab", "packed_ice_tiles_vertical_slab", "packed_ice_tiles_wall",
                "chiseled_packed_ice", "chiseled_packed_ice_bricks", "packed_ice_pillar",
                "polished_blue_ice", "polished_blue_ice_stairs", "polished_blue_ice_slab", "polished_blue_ice_vertical_slab", "polished_blue_ice_wall",
                "blue_ice_bricks", "blue_ice_bricks_stairs", "blue_ice_bricks_slab", "blue_ice_bricks_vertical_slab", "blue_ice_bricks_wall",
                "blue_ice_tiles", "blue_ice_tiles_stairs", "blue_ice_tiles_slab", "blue_ice_tiles_vertical_slab", "blue_ice_tiles_wall",
                "chiseled_blue_ice", "chiseled_blue_ice_bricks", "blue_ice_pillar_block",
                "peppermint_cloud", "peppermint_cloud_stairs", "peppermint_cloud_slab", "peppermint_cloud_wall",
                "peppermint_ember", "peppermint_ember_stairs", "peppermint_ember_slab", "peppermint_ember_wall",
                "peppermint_rasp", "peppermint_rasp_stairs", "peppermint_rasp_slab", "peppermint_rasp_wall",
                "peppermint_ice", "peppermint_ice_stairs", "peppermint_ice_slab", "peppermint_ice_wall",
                "peppermint_citrine", "peppermint_citrine_stairs", "peppermint_citrine_slab", "peppermint_citrine_wall",
                "peppermint_lime", "peppermint_lime_stairs", "peppermint_lime_slab", "peppermint_lime_wall",
                "peppermint_blush", "peppermint_blush_stairs", "peppermint_blush_slab", "peppermint_blush_wall",
                "peppermint_pearl", "peppermint_pearl_stairs", "peppermint_pearl_slab", "peppermint_pearl_wall",
                "peppermint_silver", "peppermint_silver_stairs", "peppermint_silver_slab", "peppermint_silver_wall",
                "peppermint_glacier", "peppermint_glacier_stairs", "peppermint_glacier_slab", "peppermint_glacier_wall",
                "peppermint_grape", "peppermint_grape_stairs", "peppermint_grape_slab", "peppermint_grape_wall",
                "peppermint_polar", "peppermint_polar_stairs", "peppermint_polar_slab", "peppermint_polar_wall",
                "peppermint_choco", "peppermint_choco_stairs", "peppermint_choco_slab", "peppermint_choco_wall",
                "peppermint_mint", "peppermint_mint_stairs", "peppermint_mint_slab", "peppermint_mint_wall",
                "peppermint_red", "peppermint_red_stairs", "peppermint_red_slab", "peppermint_red_wall",
                "peppermint_cola", "peppermint_cola_stairs", "peppermint_cola_slab", "peppermint_cola_wall",
                "dirt_stairs", "dirt_slab",
                "dirt_vertical_slab", "podzol_stairs", "podzol_slab", "podzol_vertical_slab", "mycelium_stairs", "mycelium_slab", "mycelium_vertical_slab", "moss_block_slab",
                "moss_block_vertical_slab", "moss_block_stairs", "moss_layers", "moss_overlay", "red_moss_block", "red_moss_block_slab", "red_moss_block_vertical_slab", "red_moss_block_stairs",
                "red_moss_layers", "red_moss_carpet", "red_moss_overlay", "orange_moss_block", "orange_moss_block_slab", "orange_moss_block_vertical_slab", "orange_moss_block_stairs", "orange_moss_layers",
                "orange_moss_carpet", "orange_moss_overlay", "yellow_moss_block", "yellow_moss_block_slab", "yellow_moss_block_vertical_slab", "yellow_moss_block_stairs", "yellow_moss_layers", "yellow_moss_carpet",
                "yellow_moss_overlay", "sculk", "sculk_stairs", "sculk_slab", "sculk_vertical_slab", "sculk_wall", "sculk_vein", "sculk_catalyst",
                "sculk_shrieker", "sculk_sensor");
    }

    private static List<String> loadOrderedItemIds() {
        if (Services.isVersionCluster("minecraft1182")) return withVerticalStairs(legacyItemOrder());
        List<String> list = new ArrayList<>(3200);
        try (InputStream in = ModCreativeTabs.class.getResourceAsStream("/data/buildscape/creative_tab_order.json")) {
            if (in != null) {
                try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    JsonElement root = JsonParser.parseReader(reader);
                    if (root != null && root.isJsonArray()) {
                        flattenJsonArray(root.getAsJsonArray(), list);
                    }
                }
            }
        } catch (Exception e) {
            BuildscapeCommon.LOGGER.warn("Failed to read creative tab item list", e);
        }
        List<String> haze = List.of("white", "light_gray", "gray", "black", "brown", "red", "orange", "yellow",
                "lime", "green", "cyan", "light_blue", "blue", "purple", "magenta", "pink");
        list.removeIf(id -> id.endsWith("_haze_bush") || id.equals("ice_crystal") || id.equals("aurorite_crystal"));
        int hazeIndex = list.indexOf("yellow_monets") + 1;
        for (String color : haze) list.add(hazeIndex++, color + "_haze_bush");
        int crystalIndex = list.indexOf("packed_icicle_block") + 1;
        list.add(crystalIndex++, "ice_crystal");
        list.add(crystalIndex, "aurorite_crystal");
        List<String> bulbs = List.of("glass", "glow", "white", "light_gray", "gray", "black", "brown", "red",
                "orange", "yellow", "lime", "green", "cyan", "light_blue", "blue", "purple", "magenta", "pink");
        int ornamentAnchor = list.indexOf("gold_ornament_trophy");
        int bulbIndex = ornamentAnchor >= 0 ? ornamentAnchor + 1 : list.size();
        for (String v : bulbs) {
            list.add(bulbIndex++, v + "_bulb");
            list.add(bulbIndex++, "inverted_" + v + "_bulb");
        }
        int jarAnchor = list.indexOf("golden_jar");
        if (jarAnchor >= 0) {
            list.add(jarAnchor + 1, "classic_creeper_jar");
        } else {
            list.add("classic_creeper_jar");
        }
        list.add("decor_test_1");
        list.add("decor_test_2");
        list.add("decor_test_3");
        return withVerticalStairs(list);
    }

    private static void flattenJsonArray(JsonArray array, List<String> out) {
        for (JsonElement element : array) {
            if (element.isJsonArray()) {
                flattenJsonArray(element.getAsJsonArray(), out);
            } else if (element.isJsonPrimitive()) {
                String clean = element.getAsString().trim();
                if (!clean.isEmpty()) {
                    out.add(clean);
                }
            }
        }
    }

    private static List<String> withVerticalStairs(List<String> source) {
        java.util.Set<String> sourceSet = new java.util.HashSet<>(source);
        List<String> out = new ArrayList<>(source.size() + 450);
        for (String id : source) {
            out.add(id);
            if (id.endsWith("_stairs")) {
                String vId = id.substring(0, id.length() - "_stairs".length()) + "_vertical_stairs";
                if (!sourceSet.contains(vId)) {
                    out.add(vId);
                }
            } else if (id.endsWith("_vertical_slab")) {
                String base = id.substring(0, id.length() - "_vertical_slab".length());
                String vId = base + "_vertical_stairs";
                if (!sourceSet.contains(base + "_stairs") && !sourceSet.contains(vId)) {
                    out.add(vId);
                }
            }
        }
        return out;
    }
}
