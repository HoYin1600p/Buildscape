package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class LightBulbBlock extends Block implements SimpleWaterloggedBlock, ICommonInteractable, ICommonNeighborAware {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    protected static final VoxelShape SHAPE_UP = Block.box(5.5D, 0.0D, 5.5D, 10.5D, 8.5D, 10.5D);
    protected static final VoxelShape SHAPE_DOWN = Block.box(5.5D, 7.5D, 5.5D, 10.5D, 16.0D, 10.5D);
    protected static final VoxelShape SHAPE_NORTH = Block.box(5.5D, 5.5D, 7.5D, 10.5D, 10.5D, 16.0D);
    protected static final VoxelShape SHAPE_SOUTH = Block.box(5.5D, 5.5D, 0.0D, 10.5D, 10.5D, 8.5D);
    protected static final VoxelShape SHAPE_WEST = Block.box(7.5D, 5.5D, 5.5D, 16.0D, 10.5D, 10.5D);
    protected static final VoxelShape SHAPE_EAST = Block.box(0.0D, 5.5D, 5.5D, 8.5D, 10.5D, 10.5D);

    public LightBulbBlock(BlockBehaviour.Properties properties) {
        this(properties, false);
    }

    /**
     * @param inverted true for the inverted_* bulbs, whose blockstates show the dark model while LIT is true;
     *                 they emit light while LIT is false so the light matches the model.
     */
    public LightBulbBlock(BlockBehaviour.Properties properties, boolean inverted) {
        super(properties.lightLevel(state -> state.getValue(LIT) != inverted ? 15 : 0));
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(LIT, true)
                .setValue(POWERED, false)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, POWERED, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
        return this.defaultBlockState()
                .setValue(FACING, context.getClickedFace())
                .setValue(LIT, true)
                .setValue(POWERED, powered)
                .setValue(WATERLOGGED, fluid.isSource() && fluid.getType() == Fluids.WATER);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        switch (state.getValue(FACING)) {
            case DOWN:
                return SHAPE_DOWN;
            case NORTH:
                return SHAPE_NORTH;
            case SOUTH:
                return SHAPE_SOUTH;
            case WEST:
                return SHAPE_WEST;
            case EAST:
                return SHAPE_EAST;
            case UP:
            default:
                return SHAPE_UP;
        }
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Services.PLATFORM.getWaterSourceFluidState() : super.getFluidState(state);
    }

    @Override
    public InteractionResult onInteract(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player != null && !player.mayBuild()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            boolean wasLit = state.getValue(LIT);
            level.setBlock(pos, state.setValue(LIT, !wasLit), 3);
            Services.PLATFORM.playStoneButtonClick(level, pos, !wasLit);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onNeighborUpdate(Level level, BlockPos pos, BlockState state, Block neighborBlock, BlockPos neighborPos, boolean isMoving) {
        if (level.isClientSide()) {
            return;
        }
        boolean hasSignal = level.hasNeighborSignal(pos);
        boolean wasPowered = state.getValue(POWERED);
        if (hasSignal != wasPowered) {
            BlockState updated = state.setValue(POWERED, hasSignal);
            if (hasSignal) {
                boolean nextLit = !state.getValue(LIT);
                updated = updated.setValue(LIT, nextLit);
                Services.PLATFORM.playStoneButtonClick(level, pos, nextLit);
            }
            level.setBlock(pos, updated, 3);
        }
    }
}
