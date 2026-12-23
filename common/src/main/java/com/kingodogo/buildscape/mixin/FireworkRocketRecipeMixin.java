package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.recipe.FireworkRocketShapeCarryover;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.FireworkRocketRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(FireworkRocketRecipe.class)
public abstract class FireworkRocketRecipeMixin {

    @Inject(method = "assemble(Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"))
    private void buildscape$carryCustomShapes(CraftingContainer input, HolderLookup.Provider registries,
            CallbackInfoReturnable<ItemStack> cir) {
        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < input.getContainerSize(); i++) inputs.add(input.getItem(i));
        FireworkRocketShapeCarryover.carryOver(inputs, cir.getReturnValue());
    }
}
