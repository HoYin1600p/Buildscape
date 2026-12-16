package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.rewards.RewardRegistry;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityPickupMixin {

    @Shadow public abstract ItemStack getItem();

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void buildscape$blockLockedRewardPickup(Player player, CallbackInfo ci) {
        ItemStack stack = this.getItem();
        if (!stack.isEmpty()
                && RewardRegistry.getByItemStack(stack) != null
                && !PlayerUnlockManager.canCraftItem(player, stack)) {
            ci.cancel();
        }
    }
}
