package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.block.StrawBedBlock;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.Optional;
public final class StrawBedHandler {

    private StrawBedHandler() {}
    public static void onPlayerWakeUp(Player player) {
        Level level = Services.PLATFORM.getEntityLevel(player);
        if (level == null || level.isClientSide()) {
            return;
        }

        Optional<BlockPos> sleepPosOpt = player.getSleepingPos();
        sleepPosOpt.ifPresent(pos -> onPlayerWakeUp(player, pos));
    }

    public static void onPlayerWakeUp(Player player, BlockPos sleepPos) {
        Level level = Services.PLATFORM.getEntityLevel(player);
        if (level != null && !level.isClientSide() && level.isLoaded(sleepPos)) {
            BlockState state = level.getBlockState(sleepPos);

            if (state.getBlock() instanceof StrawBedBlock && canRemoveBed(level, player, sleepPos, state)) {
                level.destroyBlock(sleepPos, false);
            }
        }
    }

    /** Removing one half takes the other with it, so the sleeper needs build rights over both. */
    private static boolean canRemoveBed(Level level, Player player, BlockPos pos, BlockState state) {
        if (!player.mayBuild() || !canModify(level, player, pos)) {
            return false;
        }
        if (!state.hasProperty(StrawBedBlock.PART) || !state.hasProperty(StrawBedBlock.FACING)) {
            return true;
        }
        Direction facing = state.getValue(StrawBedBlock.FACING);
        BlockPos otherPos = pos.relative(state.getValue(StrawBedBlock.PART) == BedPart.HEAD
                ? facing.getOpposite() : facing);
        return canModify(level, player, otherPos);
    }

    private static boolean canModify(Level level, Player player, BlockPos pos) {
        return level.isLoaded(pos) && level.mayInteract(player, pos)
                && (!(player instanceof ServerPlayer sp) || Services.PLATFORM.canRotateBlock(sp, pos));
    }
    public static boolean shouldCancelSpawn(Player player, BlockPos newSpawn) {
        if (player != null && newSpawn != null) {
            Level level = Services.PLATFORM.getEntityLevel(player);
            if (level != null && level.isLoaded(newSpawn)) {
                BlockState state = level.getBlockState(newSpawn);
                if (state.getBlock() instanceof StrawBedBlock) {
                    return true;
                }
            }
        }
        return false;
    }
}
