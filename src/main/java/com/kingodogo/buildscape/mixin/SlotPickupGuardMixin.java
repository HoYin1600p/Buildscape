package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public abstract class SlotPickupGuardMixin {

    @Shadow @Final public Container container;

    @Shadow public abstract ItemStack getItem();

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void buildscape$guardLockedCraftingPickup(Player player, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ResultSlot || this.container instanceof ResultContainer) {
            ItemStack stack = this.getItem();
            if (!stack.isEmpty() && !PlayerUnlockManager.canCraftItem(player, stack)) {
                cir.setReturnValue(false);
            }
        }
    }
}
