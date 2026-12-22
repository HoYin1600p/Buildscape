package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.recipe.FireworkRocketShapeCarryover;
import net.minecraft.world.item.ItemStack;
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
        FireworkRocketShapeCarryover.applyCustomShapes(input, cir.getReturnValue());
    }
}
