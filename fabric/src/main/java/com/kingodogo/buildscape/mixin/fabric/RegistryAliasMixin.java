package com.kingodogo.buildscape.mixin.fabric;

import com.kingodogo.buildscape.registry.RegistryAliasAccess;
import net.minecraft.core.MappedRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * Registry aliases for Fabric API versions without FabricRegistry#addAlias. Lookups by an aliased id are
 * redirected to the id it stands for, so saved worlds keep resolving retired Buildscape ids.
 */
@Mixin(MappedRegistry.class)
public abstract class RegistryAliasMixin<T> implements RegistryAliasAccess {
    @Unique
    private final Map<ResourceLocation, ResourceLocation> buildscape$aliases = new ConcurrentHashMap<>();

    @Override
    public void buildscape$addAlias(ResourceLocation old, ResourceLocation target) {
        if (old == null || target == null || old.equals(target)) return;
        // Aliases are installed on the registration thread; the concurrent map keeps later lookups safe.
        buildscape$aliases.put(old, buildscape$aliases.getOrDefault(target, target));
    }

    @ModifyVariable(method = {
            "get(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/Object;",
            "containsKey(Lnet/minecraft/resources/ResourceLocation;)Z",
            "getHolder(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;"
    }, at = @At("HEAD"), argsOnly = true)
    private ResourceLocation buildscape$aliasId(ResourceLocation original) {
        if (original == null || buildscape$aliases.isEmpty()) return original;
        return buildscape$aliases.getOrDefault(original, original);
    }

    @ModifyVariable(method = {
            "get(Lnet/minecraft/resources/ResourceKey;)Ljava/lang/Object;",
            "getHolder(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;",
            "containsKey(Lnet/minecraft/resources/ResourceKey;)Z"
    }, at = @At("HEAD"), argsOnly = true)
    private ResourceKey<T> buildscape$aliasKey(ResourceKey<T> original) {
        if (original == null || buildscape$aliases.isEmpty()) return original;
        ResourceLocation aliased = buildscape$aliases.get(original.location());
        return aliased == null ? original : ResourceKey.create(ResourceKey.createRegistryKey(original.registry()), aliased);
    }
}
