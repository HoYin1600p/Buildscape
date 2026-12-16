package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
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

    @Shadow @Final private ResultContainer resultSlots;
    @Shadow @Final private Player player;

    @Inject(method = "slotsChanged", at = @At("TAIL"))
    private void buildscape$clearLockedResult(Container container, CallbackInfo ci) {
        ItemStack result = this.resultSlots.getItem(0);
        if (!result.isEmpty() && !PlayerUnlockManager.canCraftItem(this.player, result)) {
            this.resultSlots.setItem(0, ItemStack.EMPTY);
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void buildscape$blockLockedQuickMove(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index == 0) {
            ItemStack result = this.resultSlots.getItem(0);
            if (!result.isEmpty() && !PlayerUnlockManager.canCraftItem(player, result)) {
                this.resultSlots.setItem(0, ItemStack.EMPTY);
                cir.setReturnValue(ItemStack.EMPTY);
            }
        }
    }
}
