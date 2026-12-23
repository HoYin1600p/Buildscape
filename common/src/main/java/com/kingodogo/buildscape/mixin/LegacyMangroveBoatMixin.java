package com.kingodogo.buildscape.mixin;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityType.class)
public abstract class LegacyMangroveBoatMixin {
    // The retired boat saved an oak Type, which the minecraft:boat replacement would otherwise keep.
    @Inject(method = "create(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;", at = @At("HEAD"))
    private static void buildscape$keepMangroveBoatType(CompoundTag tag, Level level, CallbackInfoReturnable<Optional<Entity>> cir) {
        if ("buildscape:mangrove_boat".equals(tag.getString("id"))) {
            tag.putString("id", "minecraft:boat");
            tag.putString("Type", "mangrove");
        }
    }
}
