package com.kingodogo.buildscape.mixin.forge;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraftforge.registries.ForgeRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Optional;

/**
 * Ensures Forge's {@code NamespacedWrapper.get(Identifier)} falls back to {@link ForgeRegistry}
 * aliases when a retired registry ID misses {@code holdersByName}.
 */
@Mixin(targets = "net.minecraftforge.registries.NamespacedWrapper", remap = false)
public abstract class ForgeNamespacedWrapperAliasMixin<T> {
    @Shadow
    private ForgeRegistry<T> delegate;

    @Shadow
    private Map<Identifier, Holder.Reference<T>> holdersByName;

    @Inject(method = "get(Lnet/minecraft/resources/Identifier;)Ljava/util/Optional;", at = @At("RETURN"), cancellable = true)
    private void buildscape$resolveAliasHolder(
            Identifier id,
            CallbackInfoReturnable<Optional<Holder.Reference<T>>> cir
    ) {
        if (cir.getReturnValue().isPresent() || id == null || this.delegate == null || this.holdersByName == null) {
            return;
        }
        T value = this.delegate.getRaw(id);
        if (value == null) {
            return;
        }
        Identifier canonical = this.delegate.getKey(value);
        if (canonical != null && !canonical.equals(id)) {
            Holder.Reference<T> holder = this.holdersByName.get(canonical);
            if (holder != null) {
                cir.setReturnValue(Optional.of(holder));
            }
        }
    }
}
