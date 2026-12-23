package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.dispenser.BuildscapeDispenseBehaviors;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(DispenserBlock.class)
public abstract class DispenserBlockMixin {
    private static final Identifier BOTTLE_OF_MIST = Identifier.fromNamespaceAndPath("buildscape", "bottle_of_mist");
    private static final Identifier CONFETTI = Identifier.fromNamespaceAndPath("buildscape", "confetti");
    private static final Identifier CUSTOMIZABLE_CONFETTI = Identifier.fromNamespaceAndPath("buildscape", "customizable_confetti");

    @Inject(method = "getDispenseMethods", at = @At("HEAD"), cancellable = true)
    private void buildscape$customDispenseMethods(ServerLevel level, ItemStack stack,
                                                  CallbackInfoReturnable<List<DispenseBehavior>> cir) {
        if (stack.isEmpty()) {
            return;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (BOTTLE_OF_MIST.equals(id)) {
            cir.setReturnValue(List.of(BuildscapeDispenseBehaviors.MIST));
        } else if (CONFETTI.equals(id) || CUSTOMIZABLE_CONFETTI.equals(id)) {
            cir.setReturnValue(List.of(BuildscapeDispenseBehaviors.CONFETTI));
        }
    }
}
