package com.kingodogo.buildscape.client.renderer;

import com.kingodogo.buildscape.block.HollowLogBlock;
import com.kingodogo.buildscape.block.HollowLogBlockEntity;
import com.kingodogo.buildscape.block.HollowPipeBlock;
import com.kingodogo.buildscape.fluid.ModFluids;
import com.kingodogo.buildscape.pipe.transport.BubbleColumnState;
import com.kingodogo.buildscape.pipe.transport.PipeFlowState;
import com.kingodogo.buildscape.pipe.transport.PipeFluidTransport;
import com.kingodogo.buildscape.pipe.transport.WorldPipeTopologyAccess;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;

public final class PipeWaterSurface {
    private PipeWaterSurface() {}

    public record Heights(float inlet, float outlet) {
        public float center() {
            return (inlet + outlet) * 0.5F;
        }
    }

    public record SpillOutlet(Direction direction, double height) {}

    public static Heights flowing(BlockState state, PipeFlowState flow) {
        return flowing(state.getValue(HollowPipeBlock.WATERLOGGED), state.getValue(HollowPipeBlock.DOWN), flow);
    }

    public static Heights flowing(boolean source, boolean downwardChannel, PipeFlowState flow) {
        if (source) {
            float sourceHeight = HollowPipeBlock.WATER_SOURCE_VISUAL_HEIGHT;
            return new Heights(sourceHeight, (flow == null || flow.getFlowDirections().size() != 1)
                    ? sourceHeight : (sourceHeight + flowHeight(1)) * 0.5F);
        }
        float floor = downwardChannel ? 0.0F : 0.125F;
        int distance = Math.min(7, Math.max(1, flow != null ? flow.getDistance() : 0));
        float current = flowHeight(distance);
        return new Heights(Math.max(floor, (flowHeight(distance - 1) + current) * 0.5F),
                Math.max(floor, (current + Math.max(floor, flowHeight(distance + 1))) * 0.5F));
    }

    private static float flowHeight(int distance) {
        return distance <= 0 ? HollowPipeBlock.WATER_SOURCE_VISUAL_HEIGHT
                : Math.max(0.125F, Math.max(1, 8 - Math.min(7, distance)) / 9.0F);
    }

    public static List<SpillOutlet> findSpillOutlets(BlockGetter level, BlockPos pos, BlockState state, FluidState fluid, boolean falling) {
        if (!(state.getBlock() instanceof LiquidBlock) || !WorldPipeTopologyAccess.isTransportFluid(fluid.getType())
                || fluid.isSource()) {
            return List.of();
        }
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        if (falling && level.getBlockEntity(above) instanceof HollowLogBlockEntity aboveEntity) {
            Fluid aboveFluid = HollowPipeBlock.getContainedFluid(aboveState, aboveEntity);
            PipeFlowState aboveFlow = aboveEntity.getPipeFlowState();
            if (isMatchingFluid(aboveFluid, fluid.getType())) {
                if (PipeFluidTransport.isHollowPipe(aboveState)
                        && aboveFlow != null && aboveFlow.hasFluid()
                        && PipeFluidTransport.isOpenEndpoint(aboveState, Direction.DOWN)
                        && aboveFlow.hasFlowDirection(Direction.DOWN)) {
                    return List.of(new SpillOutlet(Direction.UP, 1.0));
                }
                if (aboveState.getBlock() instanceof HollowLogBlock
                        && HollowLogBlock.isOpenEnd(aboveState, Direction.DOWN)
                        && ((aboveFlow != null && aboveFlow.hasFlowDirection(Direction.DOWN))
                            || HollowPipeBlock.getSourceFluid(aboveState, aboveEntity) != Fluids.EMPTY)) {
                    return List.of(new SpillOutlet(Direction.UP, 1.0));
                }
            }
        }
        if (Services.PLATFORM.isSameFluid(level.getFluidState(above).getType(), fluid.getType())) {
            return List.of();
        }
        List<SpillOutlet> outlets = null;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos adjPos = pos.relative(direction);
            BlockState adj = level.getBlockState(adjPos);
            Direction exit = direction.getOpposite();
            if (!(level.getBlockEntity(adjPos) instanceof HollowLogBlockEntity entity)) {
                continue;
            }
            if (adj.getBlock() instanceof HollowPipeBlock) {
                if (!HollowPipeBlock.isOpenEndpoint(adj, exit)) continue;
                PipeFlowState flow = entity.getPipeFlowState();
                Fluid contained = flow != null && flow.hasFluid() ? WorldPipeTopologyAccess.fluidById(flow.getFluidId()) : Fluids.EMPTY;
                if (flow == null || !flow.hasFluid() || !isMatchingFluid(contained, fluid.getType())
                        || !flow.hasFlowDirection(exit) || flow.getDistance() >= 7
                        || flow.getInflowDirection() == Direction.UP
                        || (flow.hasFlowDirection(Direction.UP) && flow.getBubbleColumn() == BubbleColumnState.UP)) {
                    continue;
                }
                Heights heights = flowing(HollowPipeBlock.getSourceFluid(adj, entity) != Fluids.EMPTY,
                        adj.getValue(HollowPipeBlock.DOWN), flow);
                Direction.Axis axis = adj.getValue(HollowPipeBlock.AXIS);
                boolean vertical = adj.getValue(HollowPipeBlock.DOWN) || adj.getValue(HollowPipeBlock.UP);
                boolean straightX = (axis == Direction.Axis.X || adj.getValue(HollowPipeBlock.WEST)
                        || adj.getValue(HollowPipeBlock.EAST))
                        && !adj.getValue(HollowPipeBlock.NORTH) && !adj.getValue(HollowPipeBlock.SOUTH) && !vertical;
                boolean straightZ = (axis == Direction.Axis.Z || adj.getValue(HollowPipeBlock.NORTH)
                        || adj.getValue(HollowPipeBlock.SOUTH))
                        && !adj.getValue(HollowPipeBlock.WEST) && !adj.getValue(HollowPipeBlock.EAST) && !vertical;
                double height = straightX || straightZ ? heights.outlet() : heights.center();
                if (straightX && exit == Direction.WEST && flow.getInflowDirection() == Direction.WEST) height = heights.inlet();
                if (straightX && exit == Direction.EAST && flow.getInflowDirection() == Direction.EAST) height = heights.inlet();
                if (straightZ && exit == Direction.NORTH && flow.getInflowDirection() == Direction.NORTH) height = heights.inlet();
                if (straightZ && exit == Direction.SOUTH && flow.getInflowDirection() == Direction.SOUTH) height = heights.inlet();
                if (outlets == null) outlets = new ArrayList<>(2);
                outlets.add(new SpillOutlet(direction, height));
            } else if (adj.getBlock() instanceof HollowLogBlock) {
                if (!HollowLogBlock.isOpenEnd(adj, exit)) continue;
                Fluid contained = HollowPipeBlock.getContainedFluid(adj, entity);
                if (contained == Fluids.EMPTY || !isMatchingFluid(contained, fluid.getType())) continue;
                PipeFlowState flow = entity.getPipeFlowState();
                boolean directSource = HollowPipeBlock.getSourceFluid(adj, entity) != Fluids.EMPTY;
                boolean network = flow != null && flow.hasFluid();
                if (!directSource && (!network || !flow.hasFlowDirection(exit) || flow.getDistance() >= 7
                        || flow.getInflowDirection() == Direction.UP
                        || (flow.hasFlowDirection(Direction.UP) && flow.getBubbleColumn() == BubbleColumnState.UP))) {
                    continue;
                }
                Heights heights = network
                        ? flowing(directSource, adj.getValue(HollowLogBlock.AXIS) == Direction.Axis.Y, flow)
                        : new Heights(HollowPipeBlock.WATER_SOURCE_VISUAL_HEIGHT, HollowPipeBlock.WATER_SOURCE_VISUAL_HEIGHT);
                Direction inDir = flow == null ? null : flow.getInflowDirection();
                Direction.Axis axis = adj.getValue(HollowLogBlock.AXIS);
                double height;
                if (axis == Direction.Axis.X) {
                    boolean flowWtoE = inDir == Direction.WEST || (inDir == null && flow != null && flow.hasFlowDirection(Direction.EAST) && !flow.hasFlowDirection(Direction.WEST));
                    boolean flowEtoW = inDir == Direction.EAST || (inDir == null && flow != null && flow.hasFlowDirection(Direction.WEST) && !flow.hasFlowDirection(Direction.EAST));
                    height = (exit == Direction.EAST) ? (flowWtoE ? heights.outlet() : heights.inlet()) : (flowEtoW ? heights.outlet() : heights.inlet());
                } else if (axis == Direction.Axis.Z) {
                    boolean flowNtoS = inDir == Direction.NORTH || (inDir == null && flow != null && flow.hasFlowDirection(Direction.SOUTH) && !flow.hasFlowDirection(Direction.NORTH));
                    boolean flowStoN = inDir == Direction.SOUTH || (inDir == null && flow != null && flow.hasFlowDirection(Direction.NORTH) && !flow.hasFlowDirection(Direction.SOUTH));
                    height = (exit == Direction.SOUTH) ? (flowNtoS ? heights.outlet() : heights.inlet()) : (flowStoN ? heights.outlet() : heights.inlet());
                } else {
                    height = heights.inlet();
                }
                if (outlets == null) outlets = new ArrayList<>(2);
                outlets.add(new SpillOutlet(direction, height));
            }
        }
        return outlets == null ? List.of() : outlets;
    }

    private static boolean isMatchingFluid(Fluid a, Fluid b) {
        if (a == Fluids.EMPTY || b == Fluids.EMPTY) return false;
        return Services.PLATFORM.isSameFluid(a, b) || (ModFluids.isExperience(a) && ModFluids.isExperience(b));
    }
}
