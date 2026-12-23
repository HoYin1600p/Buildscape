package com.kingodogo.buildscape.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** ForgeRegistry#addAlias is package-private in Forge 1.19.2. */
@Mixin(value = ForgeRegistry.class, remap = false)
public interface ForgeRegistryAliasAccessor {
    @Invoker("addAlias")
    void buildscape$addAlias(ResourceLocation from, ResourceLocation to);
}
