package com.kingodogo.buildscape.recipe;

import com.kingodogo.buildscape.firework.CustomFireworkShapeRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.crafting.CraftingInput;

/**
 * Copies custom firework star shapes into crafted firework rockets while keeping colours and
 * effects synchronized with the vanilla {@link DataComponents#FIREWORK_EXPLOSION} component.
 */
public final class FireworkRocketShapeCarryover {
    private FireworkRocketShapeCarryover() {}

    public static void applyCustomShapes(CraftingInput input, ItemStack result) {
        if (input == null || result == null || result.isEmpty()) {
            return;
        }
        ListTag explosions = new ListTag();
        boolean hasCustomShape = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack slot = input.getItem(i);
            if (slot.isEmpty() || !slot.is(net.minecraft.world.item.Items.FIREWORK_STAR)) {
                continue;
            }
            FireworkExplosion nativeExplosion = slot.get(DataComponents.FIREWORK_EXPLOSION);
            if (nativeExplosion == null) {
                continue;
            }
            byte customType = 0;
            CustomData customData = slot.get(DataComponents.CUSTOM_DATA);
            if (customData != null) {
                var explosionTagOpt = customData.copyTag().getCompound("Explosion");
                if (explosionTagOpt.isPresent()) {
                    byte type = explosionTagOpt.get().getByteOr("Type", (byte) 0);
                    if (CustomFireworkShapeRegistry.isCustomShape(type)) {
                        customType = type;
                        hasCustomShape = true;
                    }
                }
            }
            CompoundTag entry = new CompoundTag();
            entry.putByte("Type", customType);
            if (CustomFireworkShapeRegistry.isCustomShape(customType)) {
                entry.putIntArray("Colors", nativeExplosion.colors().toIntArray());
                entry.putIntArray("FadeColors", nativeExplosion.fadeColors().toIntArray());
                entry.putBoolean("Trail", nativeExplosion.hasTrail());
                entry.putBoolean("Flicker", nativeExplosion.hasTwinkle());
            }
            explosions.add(entry);
        }
        if (!hasCustomShape) {
            return;
        }
        Fireworks fireworks = result.get(DataComponents.FIREWORKS);
        int flight = fireworks != null ? fireworks.flightDuration() : 0;
        byte clampedFlight = (byte) Math.max(0, Math.min(3, flight));
        CustomData.update(DataComponents.CUSTOM_DATA, result, root -> {
            CompoundTag fireworksTag = new CompoundTag();
            fireworksTag.putByte("Flight", clampedFlight);
            fireworksTag.put("Explosions", explosions);
            root.put("Fireworks", fireworksTag);
        });
    }
}
