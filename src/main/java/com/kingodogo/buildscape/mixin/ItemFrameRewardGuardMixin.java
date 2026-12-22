package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.entity.ColoredItemFrameEntity;
import com.kingodogo.buildscape.event.ModCommonEvents;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.rewards.RewardRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class ItemFrameRewardGuardMixin {

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void buildscape$guardLockedRewardItemFrame(Entity target, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        // Breaking an armor stand drops everything it wears, so one locked reward protects the whole stand.
        if (target instanceof ArmorStand stand) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stored = stand.getItemBySlot(slot);
                if (stored.isEmpty() || RewardRegistry.getByItemStack(stored) == null) continue;
                if (Services.PLATFORM.getEntityLevel(stand).isClientSide()) {
                    PlayerUnlockManager.checkForRemoteUpdatesIfStale();
                }
                if (PlayerUnlockManager.refuseLockedRetrieval(self, stored)) {
                    ci.cancel();
                    return;
                }
            }
            return;
        }
        // Colored frames are not ItemFrame subclasses on every version.
        ItemStack framed;
        if (target instanceof ColoredItemFrameEntity coloredFrame) {
            framed = coloredFrame.getItem();
        } else if (target instanceof ItemFrame frame) {
            framed = frame.getItem();
        } else {
            return;
        }
        if (framed.isEmpty() || RewardRegistry.getByItemStack(framed) == null) {
            return;
        }
        if (!PlayerUnlockManager.canHoldOrPlaceDevItem(self, framed)) {
            ci.cancel();
            if (self instanceof ServerPlayer serverPlayer) {
                ModCommonEvents.sendLockedRewardActionBar(serverPlayer, framed);
            }
        }
    }
}
