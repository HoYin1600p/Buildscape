package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Customizable Confetti item storing up to {@value #MAX_COLORS} RGB integer colors.
 * Duplicate entries are preserved to naturally weight particle spawn probabilities.
 */
public class CustomizableConfettiItem extends ConfettiItem {

    public static final String KEY_COLORS = "ConfettiColors";
    public static final int MAX_COLORS = 5;
    public static final int DEFAULT_EMPTY_COLOR = 0xFFFFFF;

    public CustomizableConfettiItem(Item.Properties properties) {
        super(properties);
    }

    public static int[] getColors(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return new int[0];
        }
        CompoundTag tag = Services.PLATFORM.getCustomData(stack, false);
        if (tag == null) {
            return new int[0];
        }
        int[] raw = Services.PLATFORM.getTagIntArray(tag, KEY_COLORS);
        if (raw == null || raw.length == 0) {
            return new int[0];
        }
        int len = Math.min(MAX_COLORS, raw.length);
        int[] result = new int[len];
        for (int i = 0; i < len; i++) {
            result[i] = raw[i] & 0xFFFFFF;
        }
        return result;
    }

    public static void setColors(ItemStack stack, int[] colors) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        if (colors == null || colors.length == 0) {
            Services.PLATFORM.updateCustomData(stack, tag -> tag.remove(KEY_COLORS));
            return;
        }
        int len = Math.min(MAX_COLORS, colors.length);
        int[] trimmed = new int[len];
        for (int i = 0; i < len; i++) {
            trimmed[i] = colors[i] & 0xFFFFFF;
        }
        Services.PLATFORM.updateCustomData(stack, tag -> tag.putIntArray(KEY_COLORS, trimmed));
    }

    public static ItemStack createPreset(String displayName, int count, int... colors) {
        Item item = ModItems.CUSTOMIZABLE_CONFETTI.get().asItem();
        ItemStack stack = new ItemStack(item, Math.max(1, count));
        setColors(stack, colors);
        if (displayName != null && !displayName.isEmpty()) {
            Services.PLATFORM.setItemCustomName(stack, ComponentHelper.literal(displayName));
        }
        return stack;
    }

    public static void appendCustomizableConfettiTooltip(ItemStack stack, Consumer<Component> tooltip) {
        ConfettiItem.appendConfettiTooltip(stack, tooltip);
        int[] colors = getColors(stack);
        if (colors.length == 0) {
            MutableComponent emptyLine = ComponentHelper.literal("Colors (0/" + MAX_COLORS + "): ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(ComponentHelper.literal("\u25A0").withStyle(style -> style.withColor(DEFAULT_EMPTY_COLOR)));
            tooltip.accept(emptyLine);
            tooltip.accept(ComponentHelper.literal("Craft with dyes or metallic nuggets to customize").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        MutableComponent line = ComponentHelper.literal("Colors (" + colors.length + "/" + MAX_COLORS + "): ")
                .withStyle(ChatFormatting.GRAY);
        for (int i = 0; i < colors.length; i++) {
            if (i > 0) {
                line.append(ComponentHelper.literal(" "));
            }
            int rgb = colors[i] & 0xFFFFFF;
            line.append(ComponentHelper.literal("\u25A0").withStyle(style -> style.withColor(rgb)));
        }
        tooltip.accept(line);
    }

    public static boolean matchesCustomizeRecipe(List<ItemStack> inputs) {
        ItemStack confetti = ItemStack.EMPTY;
        int colorCount = 0;
        int gunpowderCount = 0;
        for (ItemStack stack : inputs) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof CustomizableConfettiItem) {
                if (!confetti.isEmpty()) {
                    return false;
                }
                confetti = stack;
            } else if (ConfettiColorRegistry.getColor(stack) != null) {
                colorCount++;
            } else if (stack.is(Items.GUNPOWDER)) {
                gunpowderCount++;
            } else {
                return false;
            }
        }
        if (confetti.isEmpty() || (colorCount == 0 && gunpowderCount == 0)) {
            return false;
        }
        int[] existing = getColors(confetti);
        if (gunpowderCount > 0) {
            // Gunpowder past the top level would be consumed for nothing.
            int level = getBurstLevel(confetti);
            if (level + gunpowderCount > 5 || level >= 5 && colorCount == 0) return false;
        }
        return existing.length + colorCount <= MAX_COLORS;
    }

    public static ItemStack assembleCustomizeRecipe(List<ItemStack> inputs) {
        ItemStack confetti = ItemStack.EMPTY;
        List<Integer> addedColors = new ArrayList<>();
        int gunpowderCount = 0;
        for (ItemStack stack : inputs) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof CustomizableConfettiItem) {
                confetti = stack;
            } else {
                Integer rgb = ConfettiColorRegistry.getColor(stack);
                if (rgb != null) {
                    addedColors.add(rgb);
                } else if (stack.is(Items.GUNPOWDER)) {
                    gunpowderCount++;
                }
            }
        }
        if (confetti.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = confetti.copy();
        result.setCount(1);

        if (!addedColors.isEmpty()) {
            int[] existing = getColors(confetti);
            int total = Math.min(MAX_COLORS, existing.length + addedColors.size());
            int[] merged = new int[total];
            System.arraycopy(existing, 0, merged, 0, Math.min(existing.length, total));
            int pos = Math.min(existing.length, total);
            for (int rgb : addedColors) {
                if (pos >= total) {
                    break;
                }
                merged[pos++] = rgb;
            }
            setColors(result, merged);
        }

        if (gunpowderCount > 0) {
            int next = Math.min(5, getBurstLevel(confetti) + gunpowderCount);
            Services.PLATFORM.updateCustomData(result, tag -> tag.putInt("BurstLevel", next));
        }

        return result;
    }

    private static int getBurstLevel(ItemStack confetti) {
        CompoundTag data = Services.PLATFORM.getCustomData(confetti, false);
        return data != null ? Math.max(1, Services.PLATFORM.getTagInt(data, "BurstLevel", 1)) : 1;
    }
}
