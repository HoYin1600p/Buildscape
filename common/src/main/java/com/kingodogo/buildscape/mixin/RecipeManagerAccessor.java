package com.kingodogo.buildscape.mixin;

import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.21.2+ keeps both recipe indexes (by type and by key) in one RecipeMap. */
@Mixin(RecipeManager.class)
public interface RecipeManagerAccessor {
    @Accessor("recipes")
    RecipeMap buildscape$getRecipes();

    @Accessor("recipes")
    void buildscape$setRecipes(RecipeMap recipes);
}
