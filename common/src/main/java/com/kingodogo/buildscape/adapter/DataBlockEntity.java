package com.kingodogo.buildscape.block.entity;

import com.kingodogo.buildscape.adapter.ValueInputData;
import com.kingodogo.buildscape.adapter.ValueOutputData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
public abstract class DataBlockEntity extends BlockEntity implements IDataSerializable {
    protected DataBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }
    protected boolean syncCustomData() { return true; }
    protected void writeUpdateData(IBlockEntityWriteData output) { writeData(output); }

    @Override public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider lookup) {
        return syncCustomData() ? saveCustomOnly(lookup) : super.getUpdateTag(lookup);
    }

    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return syncCustomData() ? net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this) : super.getUpdatePacket();
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        readData(new ValueInputData(input, input.getIntOr("DataVersion", 0)));
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("DataVersion", net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version());
        writeData(new ValueOutputData(output));
    }
}
