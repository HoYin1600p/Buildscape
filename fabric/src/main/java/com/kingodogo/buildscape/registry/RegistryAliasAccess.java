package com.kingodogo.buildscape.registry;

import net.minecraft.resources.ResourceLocation;

/**
 * Implemented by MappedRegistry through a mixin on Fabric versions whose Fabric API has no registry alias support.
 * It lives outside the mixin package because mixin packages may only hold mixin classes.
 */
public interface RegistryAliasAccess {
    /** Makes lookups of {@code old} resolve to {@code target}; {@code old} must not be registered. */
    void buildscape$addAlias(ResourceLocation old, ResourceLocation target);
}
