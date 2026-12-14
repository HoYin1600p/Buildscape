package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Modular Item -> RGB Color mapping for Customizable Confetti.
 * Add or swap dye/nugget/custom item hex codes here without touching recipe or particle logic.
 */
public final class ConfettiColorRegistry {

    public record ColorEntry(int rgb, String displayName) {}

    private static final Map<String, ColorEntry> ITEM_COLORS = new LinkedHashMap<>();
    private static final Map<Integer, String> RGB_NAMES = new LinkedHashMap<>();

    static {
        // 16 Vanilla Dyes (matching PillarBlock.java hex codes)
        register("minecraft:white_dye", 0xE8FEFD, "White");
        register("minecraft:orange_dye", 0xFF5C00, "Orange");
        register("minecraft:magenta_dye", 0xFF00FF, "Magenta");
        register("minecraft:light_blue_dye", 0x3CDFFF, "Light Blue");
        register("minecraft:yellow_dye", 0xFFFF00, "Yellow");
        register("minecraft:lime_dye", 0xBFFE00, "Lime");
        register("minecraft:pink_dye", 0xF686B7, "Pink");
        register("minecraft:gray_dye", 0x232526, "Gray");
        register("minecraft:light_gray_dye", 0xB1B8C5, "Light Gray");
        register("minecraft:cyan_dye", 0x00FFFF, "Cyan");
        register("minecraft:purple_dye", 0xAB87FF, "Purple");
        register("minecraft:blue_dye", 0x1919EA, "Blue");
        register("minecraft:brown_dye", 0x411900, "Brown");
        register("minecraft:green_dye", 0x39FF14, "Green");
        register("minecraft:red_dye", 0xFF0000, "Red");
        register("minecraft:black_dye", 0x07010C, "Black");

        // Special Metallic Nuggets
        register("minecraft:gold_nugget", 0xFFD700, "Gold");
        register("minecraft:iron_nugget", 0xC0C0C0, "Silver");
        register("minecraft:copper_nugget", 0xCD7F32, "Bronze");
        register("buildscape:copper_nugget", 0xCD7F32, "Bronze");
    }

    private ConfettiColorRegistry() {}

    public static void register(String itemId, int rgb, String displayName) {
        if (itemId == null || itemId.isEmpty() || displayName == null) {
            return;
        }
        int masked = rgb & 0xFFFFFF;
        ITEM_COLORS.put(itemId, new ColorEntry(masked, displayName));
        RGB_NAMES.putIfAbsent(masked, displayName);
    }

    public static ColorEntry getEntry(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        CommonId id = Services.PLATFORM.getItemId(stack.getItem());
        return id != null ? ITEM_COLORS.get(id.toString()) : null;
    }

    public static Integer getColor(ItemStack stack) {
        ColorEntry entry = getEntry(stack);
        return entry != null ? entry.rgb() : null;
    }

    public static String getDisplayName(int rgb) {
        int masked = rgb & 0xFFFFFF;
        String name = RGB_NAMES.get(masked);
        return name != null ? name : String.format("#%06X", masked);
    }

    public static Map<String, ColorEntry> getAll() {
        return Collections.unmodifiableMap(ITEM_COLORS);
    }
}
