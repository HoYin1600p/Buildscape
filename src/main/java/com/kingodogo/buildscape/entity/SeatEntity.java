package com.kingodogo.buildscape.entity;

import com.kingodogo.buildscape.block.CushionBlock;
import com.kingodogo.buildscape.block.LogSlabBlock;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public interface SeatEntity {
    static void createSeat(Level level, double x, double y, double z, Player player) {
        if (!level.isClientSide()) {
            Entity seat = Services.PLATFORM.createSeatEntity(level, x, y, z);
            if (seat != null) {
                level.addFreshEntity(seat);
                player.startRiding(seat);
            }
        }
    }

    static boolean isSeatSupported(Level level, Entity seat) {
        if (level == null || seat == null) {
            return false;
        }
        BlockPos seatPos = new BlockPos((int) Math.floor(seat.getX()), (int) Math.floor(seat.getY() + 0.1),
                (int) Math.floor(seat.getZ()));
        Block block = level.getBlockState(seatPos).getBlock();
        if (block instanceof CushionBlock || block instanceof LogSlabBlock) {
            return true;
        }
        return !level.getEntitiesOfClass(Entity.class, seat.getBoundingBox().inflate(0.35D),
                e -> e instanceof CushionEntity).isEmpty();
    }
}
