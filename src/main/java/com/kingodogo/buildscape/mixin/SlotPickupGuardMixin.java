package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.event.ModCommonEvents;
import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.rewards.RewardRegistry;
import net.minecraft.server.level.ServerPlayer;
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
        ItemStack stack = this.getItem();
        if (stack.isEmpty() || RewardRegistry.getByItemStack(stack) == null) {
            return;
        }
        net.minecraft.world.level.Level level = player != null
                ? com.kingodogo.buildscape.platform.Services.PLATFORM.getEntityLevel(player) : null;
        if (level != null && level.isClientSide()) {
            PlayerUnlockManager.checkForRemoteUpdatesIfStale();
        }
        boolean isResult = (Object) this instanceof ResultSlot || this.container instanceof ResultContainer;
        boolean isExternalContainer = player != null && this.container != player.getInventory();
        if ((isResult || isExternalContainer) && !PlayerUnlockManager.canCraftItem(player, stack)) {
            cir.setReturnValue(false);
            if (isExternalContainer && player instanceof ServerPlayer serverPlayer) {
                ModCommonEvents.sendLockedRewardActionBar(serverPlayer, stack);
            }
        }
    }
}
