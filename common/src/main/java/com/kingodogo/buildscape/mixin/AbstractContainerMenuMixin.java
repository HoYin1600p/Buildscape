package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.MixinFactory;
import com.kingodogo.buildscape.util.GhostFilterMenu;
import com.kingodogo.buildscape.util.StonecutterMenuExtension;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {

    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void onBeforeClicked(int slotId, int buttonId, ClickType clickType, Player player, CallbackInfo ci) {
        if (clickType == ClickType.QUICK_MOVE
                && com.kingodogo.buildscape.rewards.PlayerUnlockManager.shouldCancelQuickMove(
                        player, (AbstractContainerMenu) (Object) this, slotId)) {
            ci.cancel();
            return;
        }

        if ((Object) this instanceof ShulkerBoxMenu
                && (Object) this instanceof GhostFilterMenu filterMenu) {
            AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
            if (clickType == ClickType.QUICK_MOVE && slotId >= filterMenu.buildscape$getFilterSlotCount()
                    && slotId < menu.slots.size()) {
                Slot sourceSlot = menu.getSlot(slotId);
                ItemStack source = sourceSlot.getItem();
                if (!source.isEmpty() && sourceSlot.mayPickup(player) && buildscape$hasFilters(filterMenu)) {
                    buildscape$moveToFilteredSlots(menu, filterMenu, source);
                    if (source.isEmpty()) sourceSlot.set(ItemStack.EMPTY);
                    else sourceSlot.setChanged();
                    menu.broadcastChanges();
                    ci.cancel();
                    return;
                }
            }

            if (slotId >= 0 && slotId < filterMenu.buildscape$getFilterSlotCount()) {
                Item filter = filterMenu.buildscape$getFilterItem(slotId);
                if (filter != null && buildscape$wouldInsertMismatchedItem(menu, player, clickType, buttonId, filter)) {
                    ci.cancel();
                    return;
                }
            }
        }

        if ((Object) this instanceof StonecutterMenu menu
                && slotId == 1 && ((StonecutterMenuExtension) menu).buildscape$isCutAll()
                && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE
                || clickType == ClickType.THROW || clickType == ClickType.SWAP)) {
            ci.cancel();
            if (!player.level().isClientSide()) {
                // The shared facade takes no click arguments, so call the version adapter it loads.
                ((com.kingodogo.buildscape.adapter.MixinFactory) MixinFactory.get())
                        .handleStonecutterCutAll(menu, player, clickType, buttonId);
            }
        }
    }

    @Unique
    private static boolean buildscape$hasFilters(GhostFilterMenu menu) {
        for (int i = 0; i < menu.buildscape$getFilterSlotCount(); i++) {
            if (menu.buildscape$getFilterItem(i) != null) return true;
        }
        return false;
    }

    /** Merge into occupied slots before empty ones, preferring slots filtered to the moved item. */
    @Unique
    private static void buildscape$moveToFilteredSlots(AbstractContainerMenu menu, GhostFilterMenu filters, ItemStack source) {
        for (boolean emptyPass : new boolean[]{false, true}) {
            for (boolean filteredPass : new boolean[]{true, false}) {
                for (int i = 0; i < filters.buildscape$getFilterSlotCount() && !source.isEmpty(); i++) {
                    Item filter = filters.buildscape$getFilterItem(i);
                    if (filteredPass ? filter != source.getItem() : filter != null) continue;
                    Slot target = menu.getSlot(i);
                    if (target.getItem().isEmpty() == emptyPass) {
                        target.safeInsert(source);
                    }
                }
            }
        }
    }

    @Unique
    private static boolean buildscape$wouldInsertMismatchedItem(AbstractContainerMenu menu, Player player,
            ClickType clickType, int buttonId, Item filter) {
        if (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_CRAFT) {
            ItemStack carried = menu.getCarried();
            return !carried.isEmpty() && carried.getItem() != filter;
        }
        if (clickType == ClickType.SWAP && buttonId >= 0
                && buttonId < player.getInventory().getContainerSize()) {
            ItemStack swapped = player.getInventory().getItem(buttonId);
            return !swapped.isEmpty() && swapped.getItem() != filter;
        }
        return false;
    }
}
