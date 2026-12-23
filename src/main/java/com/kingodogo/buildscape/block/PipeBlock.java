package com.kingodogo.buildscape.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
public class PipeBlock extends RotatedPillarBlock implements ICommonNeighborAware, ICommonRemoval, ICommonShapeUpdate {
    public static final BooleanProperty CONNECTED_NEG = BooleanProperty.create("connected_neg");
    public static final BooleanProperty CONNECTED_POS = BooleanProperty.create("connected_pos");

    public PipeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(AXIS, Direction.Axis.Y)
                .setValue(CONNECTED_NEG, false)
                .setValue(CONNECTED_POS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CONNECTED_NEG, CONNECTED_POS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state != null) {
            return updateConnections(context.getLevel(), context.getClickedPos(), state);
        }
        return null;
    }

    @Override
    public void onNeighborUpdate(Level level, BlockPos pos, BlockState state, Block block, BlockPos neighborPos, boolean isMoving) {
        BlockState updated = updateConnections(level, pos, state);
        if (updated != state) {
            level.setBlock(pos, updated, 2);
        }
    }

    @Override
    public BlockState onUpdateShape(BlockState state, Direction direction, BlockState neighborState, net.minecraft.world.level.LevelReader level, BlockPos pos, BlockPos neighborPos) {
        return updateConnections(level, pos, state);
    }

    public BlockState updateConnections(BlockGetter level, BlockPos pos, BlockState state) {
        Direction.Axis axis = state.getValue(AXIS);
        Direction negDir;
        Direction posDir;
        switch (axis) {
            case X:
                negDir = Direction.WEST;
                posDir = Direction.EAST;
                break;
            case Z:
                negDir = Direction.NORTH;
                posDir = Direction.SOUTH;
                break;
            default:
                negDir = Direction.DOWN;
                posDir = Direction.UP;
                break;
        }

        boolean connectNeg = connectsTo(level, pos.relative(negDir), state, CONNECTED_NEG);
        boolean connectPos = connectsTo(level, pos.relative(posDir), state, CONNECTED_POS);

        return state.setValue(CONNECTED_NEG, connectNeg).setValue(CONNECTED_POS, connectPos);
    }

    private boolean connectsTo(BlockGetter level, BlockPos neighborPos, BlockState state, BooleanProperty side) {
        // An unloaded neighbour cannot be read without loading it, so the existing connection is kept.
        if (level instanceof net.minecraft.world.level.LevelReader reader && !reader.hasChunkAt(neighborPos)) {
            return state.getValue(side);
        }
        return canConnect(state, level.getBlockState(neighborPos));
    }

    protected boolean canConnect(BlockState state, BlockState neighbor) {
        if (neighbor.getBlock() instanceof PipeBlock) {
            return neighbor.getValue(AXIS) == state.getValue(AXIS);
        }
        if (neighbor.getBlock() instanceof HollowPipeBlock) {
            return true;
        }
        return false;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            notifyNeighbors(level, pos);
        }
    }

    @Override
    public void onBlockRemoved(Level level, BlockPos pos, BlockState state) {
        if (!level.isClientSide()) {
            notifyNeighbors(level, pos);
        }
    }

    private void notifyNeighbors(Level level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = pos.relative(dir);
            if (!level.isLoaded(neighborPos)) continue;
            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborState.getBlock() instanceof HollowPipeBlock hollowPipe) {
                BlockState updated = hollowPipe.updateConnections(level, neighborPos, neighborState);
                if (updated != neighborState) {
                    level.setBlock(neighborPos, updated, 3);
                }
            } else if (neighborState.getBlock() instanceof PipeBlock pipeBlock) {
                BlockState updated = pipeBlock.updateConnections(level, neighborPos, neighborState);
                if (updated != neighborState) {
                    level.setBlock(neighborPos, updated, 3);
                }
            }
        }
    }
}
