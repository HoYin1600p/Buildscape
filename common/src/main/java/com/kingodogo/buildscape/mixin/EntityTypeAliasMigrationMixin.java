package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.EntityTypeAliasMigration;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Resolves retired {@code buildscape:*} entity IDs to their vanilla replacements during load. */
@Mixin(EntityType.class)
public abstract class EntityTypeAliasMigrationMixin {
    @Inject(method = "by(Lnet/minecraft/world/level/storage/ValueInput;)Ljava/util/Optional;", at = @At("HEAD"), cancellable = true)
    private static void buildscape$resolveRetiredEntityAlias(
            ValueInput input,
            CallbackInfoReturnable<Optional<EntityType<?>>> cir
    ) {
        Optional<EntityType<?>> aliased = EntityTypeAliasMigration.resolveAlias(input);
        if (aliased.isPresent()) {
            cir.setReturnValue(aliased);
        }
    }
}
