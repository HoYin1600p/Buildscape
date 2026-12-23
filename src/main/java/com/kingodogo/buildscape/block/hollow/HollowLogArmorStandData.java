package com.kingodogo.buildscape.block.hollow;

import com.kingodogo.buildscape.block.entity.IBlockEntityReadData;
import com.kingodogo.buildscape.block.entity.IBlockEntityWriteData;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive Armor Stand state stored inside a Hollow Log.
 * Supports equipping/swapping armor, mainhand/offhand items, poses, arms, and rotation
 * without removing the stand from the log.
 */
public class HollowLogArmorStandData {

    public static final int SLOT_COUNT = 6;
    public static final int POSE_COUNT = 5;

    private static final EquipmentSlot[] SLOT_ORDER = {
            EquipmentSlot.MAINHAND,
            EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private boolean present = false;
    private final ItemStack[] slots = {
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
    };
    private boolean showArms = true;
    private boolean noBasePlate = false;
    private float yaw = 0.0F;
    private int posePreset = 0;

    public boolean isPresent() { return present; }

    public void place(float yaw) {
        this.present = true;
        this.showArms = true;
        this.noBasePlate = false;
        this.yaw = yaw;
        this.posePreset = 0;
        clearSlots();
    }

    public void clear() {
        this.present = false;
        this.showArms = true;
        this.noBasePlate = false;
        this.yaw = 0.0F;
        this.posePreset = 0;
        clearSlots();
    }

    private void clearSlots() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = ItemStack.EMPTY;
        }
    }

    public boolean isShowArms() { return showArms; }
    public boolean isNoBasePlate() { return noBasePlate; }
    public float getYaw() { return yaw; }
    public int getPosePreset() { return posePreset; }

    public ItemStack getSlot(EquipmentSlot slot) {
        return slots[indexFor(slot)];
    }

    public ItemStack[] getAllSlots() {
        return slots;
    }

    public List<ItemStack> getDrops() {
        List<ItemStack> drops = new ArrayList<>();
        if (!present) return drops;
        drops.add(new ItemStack(Items.ARMOR_STAND));
        for (ItemStack stack : slots) {
            if (!stack.isEmpty()) {
                drops.add(stack.copy());
            }
        }
        return drops;
    }

    public InteractionResult interact(Level level, BlockPos pos, Player player,
                                      InteractionHand hand, HollowLogRenderConfig config) {
        if (!present || player == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);

        // Shift + empty hand cycles the Armor Stand pose (sneak + left-click removes the stand).
        if (held.isEmpty() && player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                posePreset = (posePreset + 1) % POSE_COUNT;
                Services.PLATFORM.playStonePlace(level, pos);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }

        // Customization tools (work without removing the Armor Stand).
        if (held.is(Items.SHEARS)) {
            if (!level.isClientSide()) {
                showArms = !showArms;
                Services.PLATFORM.playStonePlace(level, pos);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }
        if (held.getItem() instanceof com.kingodogo.buildscape.item.WrenchItem) {
            if (!level.isClientSide()) {
                yaw = (yaw + 45.0F) % 360.0F;
                Services.PLATFORM.playStonePlace(level, pos);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }
        if (held.is(Items.GLOW_INK_SAC) && config != null) {
            if (!level.isClientSide()) {
                config.toggleFullBright();
                if (!player.getAbilities().instabuild) held.shrink(1);
                Services.PLATFORM.playStonePlace(level, pos);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }
        if (held.is(Items.FEATHER) && config != null) {
            if (!level.isClientSide()) {
                config.cycleAlignment();
                Services.PLATFORM.playStonePlace(level, pos);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }

        // Empty hand (non-sneaking): retrieve the most recently occupied slot.
        if (held.isEmpty()) {
            for (EquipmentSlot slot : SLOT_ORDER) {
                int idx = indexFor(slot);
                if (!slots[idx].isEmpty()) {
                    if (!level.isClientSide()) {
                        if (com.kingodogo.buildscape.rewards.PlayerUnlockManager.refuseLockedRetrieval(
                                player, slots[idx])) {
                            return InteractionResult.CONSUME;
                        }
                        ItemStack removed = slots[idx].copy();
                        slots[idx] = ItemStack.EMPTY;
                        player.setItemInHand(hand, removed);
                        Services.PLATFORM.playGrassBreak(level, pos);
                    }
                    return Services.PLATFORM.sidedSuccess(level.isClientSide());
                }
            }
            return InteractionResult.PASS;
        }

        // Equip or swap armor, heads, elytra, shields, or hand items.
        EquipmentSlot targetSlot = resolveTargetSlot(held);
        int idx = indexFor(targetSlot);
        if (idx < 0) {
            targetSlot = EquipmentSlot.MAINHAND;
            idx = 0;
        }
        if (!level.isClientSide()) {
            // A swap hands the previous item back, so it is a retrieval too.
            if (com.kingodogo.buildscape.rewards.PlayerUnlockManager.refuseLockedRetrieval(player, slots[idx])) {
                return InteractionResult.CONSUME;
            }
            ItemStack previous = slots[idx].copy();
            ItemStack equipped = held.copy();
            equipped.setCount(1);
            slots[idx] = equipped;

            if (!player.getAbilities().instabuild) {
                held.shrink(1);
                if (!previous.isEmpty()) {
                    if (held.isEmpty()) {
                        player.setItemInHand(hand, previous);
                    } else if (!player.getInventory().add(previous)) {
                        net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, previous);
                    }
                }
            } else if (!previous.isEmpty() && !ItemStack.matches(previous, equipped)) {
                // Creative keeps the held stack, and adding to a full creative inventory would void the old one.
                if (player.getInventory().getFreeSlot() < 0 || !player.getInventory().add(previous)) {
                    Services.PLATFORM.dropPlayerItem(player, previous, false);
                }
            }
            Services.PLATFORM.playStonePlace(level, pos);
        }
        return Services.PLATFORM.sidedSuccess(level.isClientSide());
    }

    private EquipmentSlot resolveTargetSlot(ItemStack held) {
        if (Services.PLATFORM.isElytra(held)) return EquipmentSlot.CHEST;
        if (Services.PLATFORM.isArmor(held)) {
            EquipmentSlot eq = Services.PLATFORM.getEquipmentSlot(held);
            if (eq != null && eq != EquipmentSlot.MAINHAND && eq != EquipmentSlot.OFFHAND) {
                return eq;
            }
        }
        if (held.getItem() instanceof BlockItem bi) {
            if (bi.getBlock() instanceof AbstractSkullBlock || bi.getBlock() == Blocks.CARVED_PUMPKIN) {
                return EquipmentSlot.HEAD;
            }
        }
        if (held.is(Items.SHIELD) || (!slots[indexFor(EquipmentSlot.MAINHAND)].isEmpty()
                && slots[indexFor(EquipmentSlot.OFFHAND)].isEmpty())) {
            return EquipmentSlot.OFFHAND;
        }
        return EquipmentSlot.MAINHAND;
    }

    public int stateHash() {
        int h = Boolean.hashCode(present);
        h = 31 * h + Boolean.hashCode(showArms);
        h = 31 * h + Boolean.hashCode(noBasePlate);
        h = 31 * h + Float.hashCode(yaw);
        h = 31 * h + posePreset;
        for (ItemStack stack : slots) {
            h = 31 * h + (stack.isEmpty() ? 0 : (stack.getItem().hashCode() * 31 + stack.getCount()));
        }
        return h;
    }

    public void writeData(IBlockEntityWriteData data) {
        if (!present) return;
        data.putBoolean("Present", true);
        data.putBoolean("ShowArms", showArms);
        data.putBoolean("NoBasePlate", noBasePlate);
        data.putFloat("Yaw", yaw);
        data.putInt("PosePreset", posePreset);
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!slots[i].isEmpty()) {
                data.putItem("Slot" + i, slots[i]);
            }
        }
    }

    public void readData(IBlockEntityReadData data) {
        present = data.getBooleanOr("Present", false);
        if (!present) {
            clear();
            return;
        }
        showArms = data.getBooleanOr("ShowArms", true);
        noBasePlate = data.getBooleanOr("NoBasePlate", false);
        yaw = data.getFloatOr("Yaw", 0.0F);
        posePreset = data.getIntOr("PosePreset", 0);
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = data.getItemOrEmpty("Slot" + i);
        }
    }

    public void copyFrom(HollowLogArmorStandData other) {
        if (other == null || !other.present) {
            clear();
            return;
        }
        this.present = true;
        this.showArms = other.showArms;
        this.noBasePlate = other.noBasePlate;
        this.yaw = other.yaw;
        this.posePreset = other.posePreset;
        for (int i = 0; i < SLOT_COUNT; i++) {
            this.slots[i] = other.slots[i].copy();
        }
    }

    public static int indexFor(EquipmentSlot slot) {
        return switch (slot) {
            case MAINHAND -> 0;
            case OFFHAND -> 1;
            case FEET -> 2;
            case LEGS -> 3;
            case CHEST -> 4;
            case HEAD -> 5;
            default -> -1;
        };
    }
}
