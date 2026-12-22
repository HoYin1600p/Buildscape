package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.firework.CustomFireworkShapeRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.FireworkRocketRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FireworkRocketRecipe.class)
public abstract class FireworkRocketRecipeMixin {

    @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"))
    private void buildscape$carryCustomStarShapes(CraftingInput input, CallbackInfoReturnable<ItemStack> cir) {
        applyCustomShapes(input, cir.getReturnValue());
    }

    public static void applyCustomShapes(CraftingInput input, ItemStack result) {
        if (input == null || result == null || result.isEmpty()) {
            return;
        }
        ListTag explosions = new ListTag();
        boolean hasCustomShape = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack slot = input.getItem(i);
            if (slot.isEmpty()) {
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
