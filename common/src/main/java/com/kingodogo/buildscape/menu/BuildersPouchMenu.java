package com.kingodogo.buildscape.menu;

import com.kingodogo.buildscape.item.BuildersPouchInventory;
import com.kingodogo.buildscape.item.BuildersPouchItem;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.util.GhostFilterMenu;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.List;

public class BuildersPouchMenu extends AbstractContainerMenu implements GhostFilterMenu {
    private static final int POUCH_SLOTS = BuildersPouchItem.SLOT_COUNT;
    private static final int HAND_DATA_INDEX = POUCH_SLOTS;

    private static final int POUCH_X = 14;
    private static final int POUCH_Y = 21;
    private static final int INV_X = 14;
    private static final int INV_Y = 52;
    private static final int HOTBAR_Y = 110;

    private final Player owner;
    private final BuildersPouchInventory pouchInventory;
    private final ContainerData filterData;
    private InteractionHand hand;
    private ItemStack originalStack;
    private final int originalHotbarSlot;

    public BuildersPouchMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, inferHand(playerInventory.player));
    }

    public BuildersPouchMenu(int id, Inventory playerInventory, InteractionHand hand) {
        super(ModMenuTypes.BUILDERS_POUCH_MENU, id);
        this.owner = playerInventory.player;
        this.hand = hand;
        ItemStack pouch = playerInventory.player.getItemInHand(hand);
        this.originalStack = pouch;
        this.originalHotbarSlot = Services.PLATFORM.getSelectedSlot(playerInventory);
        this.pouchInventory = new BuildersPouchInventory(pouch,
                !Services.PLATFORM.getEntityLevel(playerInventory.player).isClientSide());
        List<String> filters = BuildersPouchItem.getFilters(pouch);

        if (Services.PLATFORM.getEntityLevel(playerInventory.player).isClientSide()) {
            this.filterData = new SimpleContainerData(POUCH_SLOTS + 1);
            this.filterData.set(HAND_DATA_INDEX, hand.ordinal());
        } else {
            this.filterData = new ContainerData() {
                @Override
                public int get(int index) {
                    if (index == HAND_DATA_INDEX) return hand.ordinal();
                    if (index < 0 || index >= filters.size() || filters.get(index).isEmpty()) return 0;
                    String filterStr = filters.get(index);
                    CommonId id = CommonId.tryParse(filterStr);
                    if (id == null) return 0;
                    Item item = Services.PLATFORM.getItem(id);
                    if (item == null || item == Items.AIR) return 0;
                    return Services.PLATFORM.getItemRawId(item) + 1;
                }

                @Override
                public void set(int index, int value) {
                }

                @Override
                public int getCount() {
                    return POUCH_SLOTS + 1;
                }
            };
        }
        addDataSlots(filterData);

        for (int col = 0; col < POUCH_SLOTS; col++) {
            final int pouchSlot = col;
            addSlot(new Slot(pouchInventory, col, POUCH_X + col * 18, POUCH_Y, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    Item filter = BuildersPouchMenu.this.buildscape$getFilterItem(pouchSlot);
                    return BuildersPouchMenu.this.stillValid(playerInventory.player)
                            && filter != null && stack.getItem() == filter && !(stack.getItem() instanceof BuildersPouchItem);
                }

                @Override
                public boolean mayPickup(Player player) {
                    return BuildersPouchMenu.this.stillValid(player) && super.mayPickup(player);
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18, Slot.Section.INVENTORY) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return !isOpenPouchStack(playerInventory.player, stack);
                    }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            final int hotbarSlot = col;
            addSlot(new Slot(playerInventory, col, INV_X + col * 18, HOTBAR_Y, Slot.Section.HOTBAR) {
                private boolean isOpenPouchSlot() {
                    return BuildersPouchMenu.this.activeHand() == InteractionHand.MAIN_HAND
                            && BuildersPouchMenu.this.originalHotbarSlot == hotbarSlot;
                }

                @Override
                public boolean mayPickup(Player player) {
                    return !isOpenPouchSlot();
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !isOpenPouchSlot() && !isOpenPouchStack(playerInventory.player, stack);
                }
            });
        }
    }

    private static InteractionHand inferHand(Player player) {
        boolean main = player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof BuildersPouchItem;
        boolean off = player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof BuildersPouchItem;
        return !main && off ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    @Override
    public void setData(int id, int value) {
        super.setData(id, value);
        if (id == HAND_DATA_INDEX && Services.PLATFORM.getEntityLevel(owner).isClientSide()) {
            InteractionHand synced = value == InteractionHand.OFF_HAND.ordinal()
                    ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (synced != this.hand) {
                this.hand = synced;
                ItemStack realPouch = owner.getItemInHand(synced);
                this.originalStack = realPouch;
                this.pouchInventory.rebind(realPouch);
            }
        }
    }

    private InteractionHand activeHand() {
        return filterData.get(HAND_DATA_INDEX) == InteractionHand.OFF_HAND.ordinal()
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    private boolean isOpenPouchStack(Player player, ItemStack stack) {
        return !stack.isEmpty() && stack == player.getItemInHand(activeHand());
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (input == ContainerInput.SWAP && activeHand() == InteractionHand.MAIN_HAND && button == originalHotbarSlot) {
            return;
        }
        if (input == ContainerInput.SWAP && slotId >= 0 && slotId < slots.size()) {
            Slot target = slots.get(slotId);
            if (target.container == player.getInventory()
                    && activeHand() == InteractionHand.MAIN_HAND
                    && target.getContainerSlot() == originalHotbarSlot) {
                return;
            }
        }
        super.clicked(slotId, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack source = slot.getItem();
        ItemStack original = source.copy();
        boolean moved = index < POUCH_SLOTS
                ? moveItemStackTo(source, POUCH_SLOTS, slots.size(), true)
                : moveItemStackTo(source, 0, POUCH_SLOTS, false);
        if (!moved) return ItemStack.EMPTY;

        if (source.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, source);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        ItemStack held = player.getItemInHand(activeHand());
        return pouchInventory.stillValid(player)
                && !held.isEmpty()
                && held.getItem() instanceof BuildersPouchItem
                && (held == originalStack || Services.PLATFORM.getEntityLevel(player).isClientSide());
    }

    @Nullable
    @Override
    public Item buildscape$getFilterItem(int menuSlot) {
        if (menuSlot < 0 || menuSlot >= POUCH_SLOTS) return null;
        int rawId = (filterData.get(menuSlot) & 0xFFFF) - 1;
        if (rawId < 0) return null;
        Item item = Services.PLATFORM.getItemByRawId(rawId);
        return (item == null || item == Items.AIR) ? null : item;
    }

    @Override
    public int buildscape$getFilterSlotCount() {
        return POUCH_SLOTS;
    }
}
