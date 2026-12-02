package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.block.entity.DataBlockEntity;
import com.kingodogo.buildscape.block.entity.IBlockEntityReadData;
import com.kingodogo.buildscape.block.entity.IBlockEntityWriteData;
import com.kingodogo.buildscape.block.entity.IDataSerializable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stores up to 4 quadrant flower stacks for {@link FlowerClusterBlock}.
 */
public class FlowerClusterBlockEntity extends DataBlockEntity implements IDataSerializable {

    public static final int MAX_SLOTS = 4;
    private final ItemStack[] slots = {
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
    };

    public FlowerClusterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLOWER_CLUSTER_TYPE, pos, state);
    }

    @Override
    protected boolean syncCustomData() {
        return true;
    }

    public ItemStack[] getSlots() {
        return slots;
    }

    public int getFlowerCount() {
        int count = 0;
        for (ItemStack slot : slots) {
            if (!slot.isEmpty()) count++;
        }
        return count;
    }

    public ItemStack removeFlower(int index) {
        if (index < 0 || index >= MAX_SLOTS || slots[index].isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = slots[index].copy();
        slots[index] = ItemStack.EMPTY;
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 3);
        }
        return removed;
    }

    public boolean addFlower(ItemStack source) {
        if (source == null || source.isEmpty()) {
            return false;
        }
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (slots[i].isEmpty()) {
                ItemStack single = source.copy();
                single.setCount(1);
                slots[i] = single;
                setChanged();
                if (level != null && !level.isClientSide()) {
                    BlockState state = getBlockState();
                    level.sendBlockUpdated(worldPosition, state, state, 3);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public void writeData(IBlockEntityWriteData data) {
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (!slots[i].isEmpty()) {
                data.putItem("Slot" + i, slots[i]);
            }
        }
    }

    @Override
    public void readData(IBlockEntityReadData data) {
        for (int i = 0; i < MAX_SLOTS; i++) {
            slots[i] = data.getItemOrEmpty("Slot" + i);
        }
        if (level != null && level.isClientSide()) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 8);
        }
    }
}
