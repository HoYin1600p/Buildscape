package com.kingodogo.buildscape.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/** 1.20.4 indexes recipes by type in the nested 'recipes' map (the byType multimap arrived in 1.20.5). */
@Mixin(RecipeManager.class)
public interface RecipeManagerAccessor {
    @Accessor("recipes")
    Map<RecipeType<?>, Map<ResourceLocation, RecipeHolder<?>>> buildscape$getRecipes();

    @Accessor("recipes")
    void buildscape$setRecipes(Map<RecipeType<?>, Map<ResourceLocation, RecipeHolder<?>>> recipes);

    @Accessor("byName")
    Map<ResourceLocation, RecipeHolder<?>> buildscape$getByName();

    @Accessor("byName")
    void buildscape$setByName(Map<ResourceLocation, RecipeHolder<?>> recipes);
}
