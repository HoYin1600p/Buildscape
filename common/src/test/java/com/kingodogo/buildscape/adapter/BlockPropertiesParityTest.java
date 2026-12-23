package com.kingodogo.buildscape.adapter;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kingodogo.buildscape.block.BlockDefinition;
import com.kingodogo.buildscape.block.ModBlocks;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.registry.ContentRemovalPolicy;
import com.kingodogo.buildscape.trophy.Trophies;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class BlockPropertiesParityTest {
    // Vanilla changed nether planks from wood to nether_wood sounds after 1.18.2.
    // These four blocks deliberately copy their vanilla plank bases. Allow only
    // the five exact replacement sound IDs, never state or numeric differences.
    private static final String RUNTIME_MIXIN = "<provided by a mixin at runtime>";
    private static final Map<String, String> ALLOWED_DIFFERENCES = allowedDifferences();

    private static Map<String, String> allowedDifferences() {
        var differences = new TreeMap<String, String>();
        for (String id : new String[]{"crimson_shelf", "warped_shelf", "crimson_vertical_slab", "warped_vertical_slab"}) {
            for (String event : new String[]{"break", "fall", "hit", "place", "step"}) {
                differences.put("buildscape:" + id + " sound." + event, "minecraft:block.nether_wood." + event);
            }
        }
        // On 1.21.1 Buildscape's stripped_bamboo_block is replaced by vanilla's (1.21.1 removals), and the stairs copy
        // their base's blast resistance, so they follow vanilla's 3.0 instead of main's custom block's 2.0.
        differences.put("buildscape:stripped_bamboo_block_stairs explosionResistance", "3.0");
        // Release 4.1.3 corrects the sculk building variants after the main-branch snapshot.
        for (String id : new String[]{"sculk_slab", "sculk_stairs", "sculk_wall", "sculk_vertical_slab"}) {
            differences.put("buildscape:" + id + " destroyTime", "0.2");
            differences.put("buildscape:" + id + " explosionResistance", "0.2");
            differences.put("buildscape:" + id + " light", "0");
        }
        // Release 4.1 adds a glowing state to every jar on both versions.
        for (String id : new String[]{"glass_jar", "golden_jar", "tinted_glass_jar",
                "white_glass_jar", "orange_glass_jar", "magenta_glass_jar", "light_blue_glass_jar",
                "yellow_glass_jar", "lime_glass_jar", "pink_glass_jar", "gray_glass_jar",
                "light_gray_glass_jar", "cyan_glass_jar", "purple_glass_jar", "blue_glass_jar",
                "brown_glass_jar", "green_glass_jar", "red_glass_jar", "black_glass_jar"}) {
            differences.put("buildscape:" + id + " properties", "{glowing=[false, true], waterlogged=[false, true]}");
            differences.put("buildscape:" + id + " defaultState", "glowing=false,waterlogged=false");
        }
        // VineBlockMixin adds the 'sheared' property to vine-derived blocks at runtime; unit tests run without
        // mixins, so the glow lights' property set and default state are checked in game instead.
        for (String id : new String[]{"glow_lights", "multicolor_glow_lights"}) {
            differences.put("buildscape:" + id + " properties", RUNTIME_MIXIN);
            differences.put("buildscape:" + id + " defaultState", RUNTIME_MIXIN);
        }
        // Release 4.2.0 adds default string_color to ornaments, shape to stars and string lights, and overlay placement states.
        String[] dyeColors = new String[]{"black", "blue", "brown", "cyan", "gray", "green", "light_blue",
                "light_gray", "lime", "magenta", "orange", "pink", "purple", "red", "white", "yellow"};
        String ornamentProps = "{attachment=[ceiling, floor, wall], facing=[east, north, south, west], lit=[false, true], "
                + "string_color=[black, blue, brown, cyan, default, gray, green, light_blue, light_gray, lime, magenta, "
                + "orange, pink, purple, red, white, yellow], waterlogged=[false, true]}";
        differences.put("buildscape:glass_ornament properties", ornamentProps);
        differences.put("buildscape:tinted_glass_ornament properties", ornamentProps);
        for (String color : dyeColors) {
            differences.put("buildscape:" + color + "_ornament properties", ornamentProps);
        }
        String starProps = "{lit=[false, true], on_farmland=[false, true], shape=[classic, no_base], vertical_direction=[down, up], waterlogged=[false, true]}";
        String starDefault = "lit=false,on_farmland=false,shape=classic,vertical_direction=up,waterlogged=false";
        differences.put("buildscape:festive_star properties", starProps);
        differences.put("buildscape:festive_star defaultState", starDefault);
        differences.put("buildscape:glow_star properties", starProps);
        differences.put("buildscape:glow_star defaultState", starDefault);
        for (String color : dyeColors) {
            differences.put("buildscape:" + color + "_star properties", starProps);
            differences.put("buildscape:" + color + "_star defaultState", starDefault);
        }
        String stringLightProps = "{facing=[east, north, south, west], lit=[false, true], "
                + "shape=[cube, default, medium_pointed, pointed, tiny_cube, tiny_pointed], "
                + "string_color=[black, blue, brown, cyan, default, gray, green, light_blue, light_gray, lime, magenta, "
                + "orange, pink, purple, red, white, yellow], waterlogged=[false, true]}";
        String stringLightDefault = "facing=north,lit=false,shape=default,string_color=default,waterlogged=false";
        differences.put("buildscape:multicolor_string_light properties", stringLightProps);
        differences.put("buildscape:multicolor_string_light defaultState", stringLightDefault);
        for (String color : dyeColors) {
            differences.put("buildscape:" + color + "_string_light properties", stringLightProps);
            differences.put("buildscape:" + color + "_string_light defaultState", stringLightDefault);
        }
        String overlayProps = "{drop_y=[0, 1, 10, 11, 12, 13, 14, 15, 2, 3, 4, 5, 6, 7, 8, 9], east=[false, true], "
                + "flush=[false, true], north=[false, true], south=[false, true], west=[false, true]}";
        String overlayDefault = "drop_y=0,east=true,flush=true,north=true,south=true,west=true";
        for (String id : new String[]{"moss_overlay", "orange_moss_overlay", "pale_moss_overlay",
                "red_moss_overlay", "snow_overlay", "yellow_moss_overlay"}) {
            differences.put("buildscape:" + id + " properties", overlayProps);
            differences.put("buildscape:" + id + " defaultState", overlayDefault);
        }
        // Vanilla 1.21.4 added waterlogged to MultifaceBlock, which wallpaper_flat extends.
        String wallpaperFlatProps = "{down=[false, true], east=[false, true], north=[false, true], "
                + "south=[false, true], up=[false, true], waterlogged=[false, true], west=[false, true]}";
        String wallpaperFlatDefault = "down=false,east=false,north=false,south=false,up=false,waterlogged=false,west=false";
        for (String color : dyeColors) {
            differences.put("buildscape:" + color + "_wallpaper_flat properties", wallpaperFlatProps);
            differences.put("buildscape:" + color + "_wallpaper_flat defaultState", wallpaperFlatDefault);
        }
        // Hollow logs add glass_flipped so transforms can swap the two ends of a double-glazed log.
        String hollowLogProps = "{axis=[x, y, z], decoration=[false, true], glass_flipped=[false, true], "
                + "glass_neg=[false, true], glass_pos=[false, true], lava_logged=[false, true], waterlogged=[false, true]}";
        String hollowLogDefault = "axis=y,decoration=false,glass_flipped=false,glass_neg=false,glass_pos=false,"
                + "lava_logged=false,waterlogged=false";
        for (String wood : new String[]{"acacia_log", "ashpen_log", "birch_log", "cherry_log", "crimson_stem",
                "dark_oak_log", "jungle_log", "mangrove_log", "oak_log", "pale_oak_log", "poplar_log",
                "spruce_log", "warped_stem"}) {
            for (String prefix : new String[]{"hollow_", "stripped_hollow_"}) {
                differences.put("buildscape:" + prefix + wood + " properties", hollowLogProps);
                differences.put("buildscape:" + prefix + wood + " defaultState", hollowLogDefault);
            }
        }
        return Map.copyOf(differences);
    }
    @Test
    void everyBlockMatchesMain1182() throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        ModBlocks.init();
        Trophies.init();
        JsonObject reference;
        try (var input = getClass().getResourceAsStream("/main-1.18.2-blocks.json")) {
            assertNotNull(input, "Missing main block parity dump");
            reference = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        var failures = new ArrayList<String>();
        var factory = new BlockFactory();
        assertFalse(reference.entrySet().isEmpty(), "Empty block parity reference");
        var created = new TreeSet<String>();
        for (var entry : Services.REGISTRY.getRegisteredBlocks()) {
            try {
                Services.PLATFORM.wrapRegistryAction(() -> {
                    var trophy = Trophies.get(entry.getPath());
                    net.minecraft.world.level.block.Block block;
                    if (trophy != null) {
                        // Trophy queues supply real blocks, not BlockDefinitions. Resolve
                        // them through Trophies using the fixture's platform construction.
                        block = trophy.getBlock();
                    } else {
                        var definition = assertInstanceOf(BlockDefinition.class, entry.get(), entry.getId());
                        block = definition.getBlock();
                        if (block == null) block = factory.createBlock(definition);
                        definition.setBlock(block);
                    }
                    assertNotNull(block, entry.getId());
                    Services.PARITY_BLOCKS.put(entry.getPath(), block);
                });
                created.add(entry.getId());
            } catch (Throwable failure) {
                failures.add(entry.getId() + " construction: " + failure);
            }
        }
        for (var entry : reference.entrySet()) {
            String id = entry.getKey();
            if (ContentRemovalPolicy.removals(ContentRemovalPolicy.removalScope("minecraft1211")).stream().anyMatch(removal -> removal.block() && removal.id().equals(id))) continue;
            if (!created.contains(id)) {
                failures.add(id + " was not constructed");
                continue;
            }
            try {
                var block = Services.PARITY_BLOCKS.get(id.substring(id.indexOf(':') + 1));
                BlockState state = block.defaultBlockState();
                if (block instanceof com.kingodogo.buildscape.block.BigBookBlock) {
                    state.initCache();
                    assertTrue(state.getOcclusionShape().isEmpty(), id);
                    assertEquals(1.0F, state.getShadeBrightness(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), id);
                }
                if (id.equals("buildscape:sculk_slab") || id.equals("buildscape:sculk_stairs")
                        || id.equals("buildscape:sculk_wall") || id.equals("buildscape:sculk_vertical_slab")) {
                    assertEquals(net.minecraft.world.level.material.MapColor.COLOR_BLACK,
                            state.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), id);
                }
                JsonObject expected = entry.getValue().getAsJsonObject();
                var properties = new TreeMap<String, TreeSet<String>>();
                for (Property<?> property : block.getStateDefinition().getProperties()) {
                    properties.put(property.getName(), values(property));
                }
                var expectedProperties = new TreeMap<String, TreeSet<String>>();
                expected.getAsJsonObject("properties").entrySet().forEach(property -> {
                    var values = new TreeSet<String>();
                    property.getValue().getAsJsonArray().forEach(value -> values.add(value.getAsString()));
                    expectedProperties.put(property.getKey(), values);
                });
                compare(failures, id, "properties", expectedProperties, properties);
                var defaults = new TreeMap<String, String>();
                state.getProperties().forEach(property -> defaults.put(property.getName(), stateValue(state, property)));
                compare(failures, id, "defaultState", expected.get("defaultState").getAsString(),
                        String.join(",", defaults.entrySet().stream().map(value -> value.getKey() + "=" + value.getValue()).toList()));
                compare(failures, id, "destroyTime", expected.get("destroyTime").getAsFloat(), state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
                compare(failures, id, "explosionResistance", expected.get("explosionResistance").getAsFloat(), block.getExplosionResistance());
                compare(failures, id, "light", expected.get("light").getAsInt(), state.getLightEmission());
                var sound = state.getSoundType();
                var sounds = Map.of("break", sound.getBreakSound(), "fall", sound.getFallSound(), "hit", sound.getHitSound(),
                        "place", sound.getPlaceSound(), "step", sound.getStepSound());
                sounds.forEach((kind, event) -> compare(failures, id, "sound." + kind,
                        expected.getAsJsonObject("sound").get(kind).getAsString(), event.location().toString()));
            } catch (Throwable failure) {
                failures.add(id + " comparison: " + failure);
            }
        }
        assertTrue(failures.isEmpty(), () -> failures.size() + " block mismatches:\n" + String.join("\n", failures));
    }

    private static <T extends Comparable<T>> TreeSet<String> values(Property<T> property) {
        var result = new TreeSet<String>();
        property.getPossibleValues().forEach(value -> result.add(property.getName(value)));
        return result;
    }

    private static <T extends Comparable<T>> String stateValue(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private static void compare(ArrayList<String> failures, String id, String field, Object expected, Object actual) {
        String allowed = ALLOWED_DIFFERENCES.get(id + " " + field);
        if (!expected.equals(actual) && !RUNTIME_MIXIN.equals(allowed) && !String.valueOf(actual).equals(allowed)) {
            failures.add(id + " " + field + ": expected " + expected + ", actual " + actual);
        }
    }
}



