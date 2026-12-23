package com.kingodogo.buildscape.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MossOverlayBlock extends Block implements ICommonShapeUpdate {

    public MossOverlayBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(OverlaySupport.DROP_Y, 0)
                .setValue(OverlaySupport.NORTH, true)
                .setValue(OverlaySupport.EAST, true)
                .setValue(OverlaySupport.SOUTH, true)
                .setValue(OverlaySupport.WEST, true)
                .setValue(OverlaySupport.FLUSH, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OverlaySupport.DROP_Y,
                OverlaySupport.NORTH, OverlaySupport.EAST, OverlaySupport.SOUTH, OverlaySupport.WEST,
                OverlaySupport.FLUSH);
    }

    @Override
    public VoxelShape getShape(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CollisionContext context
    ) {
        return OverlaySupport.shapeFor(state);
    }

    @Override
    public VoxelShape getCollisionShape(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CollisionContext context
    ) {
        return Shapes.empty();
    }

    @Override
    public VoxelShape getVisualShape(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CollisionContext context
    ) {
        return OverlaySupport.shapeFor(state);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState blockBelow = level.getBlockState(pos.below());
        return !blockBelow.isAir() && !blockBelow.is(Blocks.BARRIER)
                && !OverlaySupport.isOverlayBlock(blockBelow);
    }

    @Override
    public BlockState onUpdateShape(
            BlockState state,
            Direction direction,
            BlockState neighborState,
            LevelReader level,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        return !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState()
                : OverlaySupport.resolve(state, level, pos);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state != null) {
            BlockPos placePos = context.getClickedPos();
            BlockState clickedState = context.getLevel().getBlockState(placePos);
            if (!clickedState.canBeReplaced(context)
                    || OverlaySupport.isOverlayBlock(clickedState)) {
                return null;
            }
            boolean flush = !context.getClickedFace().getAxis().isHorizontal();
            state = state.setValue(OverlaySupport.FLUSH, flush);
            if (this.canSurvive(state, context.getLevel(), placePos)) {
                return OverlaySupport.resolve(state, context.getLevel(), placePos);
            }
        }
        return null;
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return false;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return OverlaySupport.transformSides(state, rotation::rotate);
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return OverlaySupport.transformSides(state, mirror::mirror);
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }
}
