package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin {

    @Shadow @Final private Player player;

    @Inject(method = "slotsChanged", at = @At("TAIL"))
    private void buildscape$clearLockedResult(Container container, CallbackInfo ci) {
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        if (self.slots.isEmpty()) return;
        Slot resultSlot = self.getSlot(0);
        ItemStack result = resultSlot.getItem();
        if (!result.isEmpty() && !PlayerUnlockManager.canCraftItem(this.player, result)) {
            resultSlot.container.setItem(0, ItemStack.EMPTY);
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void buildscape$blockLockedQuickMove(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index == 0) {
            AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
            if (self.slots.isEmpty()) return;
            Slot resultSlot = self.getSlot(0);
            ItemStack result = resultSlot.getItem();
            if (!result.isEmpty() && !PlayerUnlockManager.canCraftItem(player, result)) {
                resultSlot.container.setItem(0, ItemStack.EMPTY);
                cir.setReturnValue(ItemStack.EMPTY);
            }
        }
    }
}
