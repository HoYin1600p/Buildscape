package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin {

    @Shadow @Final private ResultContainer resultSlots;
    @Shadow @Final private Player owner;

    @Inject(method = "slotsChanged", at = @At("TAIL"))
    private void buildscape$clearLockedInventoryResult(Container container, CallbackInfo ci) {
        ItemStack result = this.resultSlots.getItem(0);
        if (!result.isEmpty() && !PlayerUnlockManager.canCraftItem(this.owner, result)) {
            this.resultSlots.setItem(0, ItemStack.EMPTY);
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void buildscape$blockLockedInventoryQuickMove(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index == 0) {
            ItemStack result = this.resultSlots.getItem(0);
            if (!result.isEmpty() && !PlayerUnlockManager.canCraftItem(player, result)) {
                this.resultSlots.setItem(0, ItemStack.EMPTY);
                cir.setReturnValue(ItemStack.EMPTY);
            }
        }
    }
}
