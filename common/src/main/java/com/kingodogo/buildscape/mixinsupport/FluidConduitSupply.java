package com.kingodogo.buildscape.mixinsupport;

import com.kingodogo.buildscape.block.HollowLogBlock;
import com.kingodogo.buildscape.block.HollowLogBlockEntity;
import com.kingodogo.buildscape.block.HollowPipeBlock;
import com.kingodogo.buildscape.pipe.transport.PipeOutletWater;
import com.kingodogo.buildscape.pipe.transport.WorldPipeTopologyAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

public final class FluidConduitSupply {
    private FluidConduitSupply() {
    }

    @FunctionalInterface
    public interface WallPasser {
        boolean canPass(Direction direction, BlockPos fromPos, BlockState fromState,
                        BlockPos toPos, BlockState toState);
    }

    public static FluidState augment(FlowingFluid flowingFluid, LevelReader level, BlockPos pos,
                                     BlockState state, FluidState vanilla, WallPasser wallPasser) {
        if (!WorldPipeTopologyAccess.isTransportFluid(flowingFluid)
                || state.getBlock() instanceof HollowPipeBlock || state.getBlock() instanceof HollowLogBlock
                || vanilla.isSource() || (!vanilla.isEmpty() && flowingFluid.isFalling(vanilla))) {
            return vanilla;
        }

        int amount = vanilla.getAmount();
        for (Direction direction : Direction.values()) {
            if (direction == Direction.DOWN) continue;
            BlockPos pipePos = pos.relative(direction);
            if (level.isOutsideBuildHeight(pipePos) || !level.hasChunkAt(pipePos)
                    || (level instanceof net.minecraft.world.level.Level lvl && !lvl.isLoaded(pipePos))) continue;
            BlockState pipe = level.getBlockState(pipePos);
            if (pipe.getBlock() instanceof HollowLogBlock) {
                Direction exit = direction.getOpposite();
                if (exit == Direction.UP || !HollowLogBlock.isOpenEnd(pipe, exit)) continue;
                Fluid suppliedFluid = HollowPipeBlock.getContainedFluid(pipe, level.getBlockEntity(pipePos));
                if (suppliedFluid == net.minecraft.world.level.material.Fluids.EMPTY) continue;
                if (!(flowingFluid == suppliedFluid) && !(com.kingodogo.buildscape.fluid.ModFluids.isExperience(flowingFluid) && com.kingodogo.buildscape.fluid.ModFluids.isExperience(suppliedFluid))) continue;
                if (!wallPasser.canPass(direction, pos, state, pipePos, pipe)) continue;
                if (direction == Direction.UP) return flowingFluid.getFlowing(8);
                amount = Math.max(amount, 7);
                continue;
            }
            if (!(pipe.getBlock() instanceof HollowPipeBlock)
                    || !(level.getBlockEntity(pipePos) instanceof HollowLogBlockEntity entity)) continue;
            var flow = entity.getPipeFlowState();
            if (flow == null || !flow.hasFluid()) continue;
            Fluid suppliedFluid = WorldPipeTopologyAccess.fluidById(flow.getFluidId());
            if (!(flowingFluid == suppliedFluid) && !(com.kingodogo.buildscape.fluid.ModFluids.isExperience(flowingFluid) && com.kingodogo.buildscape.fluid.ModFluids.isExperience(suppliedFluid))) continue;
            int supply = PipeOutletWater.amount(pipe, flow, direction.getOpposite());
            if (supply == 0 || !wallPasser.canPass(direction, pos, state, pipePos, pipe)) continue;
            if (direction == Direction.UP) return flowingFluid.getFlowing(8);
            amount = Math.max(amount, supply);
        }
        return amount > vanilla.getAmount() ? flowingFluid.getFlowing(amount) : vanilla;
    }
}
