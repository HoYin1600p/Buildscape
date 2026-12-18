package com.kingodogo.buildscape.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Internal stair/vertical-stair overlay block paired with each flat overlay block
 * to keep total BlockStates small while preserving identical stair visuals.
 */
public class ShapedOverlayBlock extends Block implements ICommonShapeUpdate {

    private final String parentOverlayId;

    public ShapedOverlayBlock(BlockBehaviour.Properties properties, String parentOverlayId) {
        super(properties);
        this.parentOverlayId = parentOverlayId;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(OverlaySupport.SHAPED_SUPPORT, OverlaySupport.ShapedSupportType.STAIRS)
                .setValue(OverlaySupport.FACING, Direction.NORTH));
    }

    public String getParentOverlayId() {
        return parentOverlayId;
    }

    @Override
    public Item asItem() {
        Block parent = OverlaySupport.getFlatBlockById(parentOverlayId);
        return parent != null ? parent.asItem() : Items.AIR;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OverlaySupport.SHAPED_SUPPORT, OverlaySupport.FACING);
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
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if ("snow_overlay".equals(parentOverlayId)) {
            if (context != null && context.getItemInHand().getItem() instanceof net.minecraft.world.item.BlockItem bi
                    && (bi.getBlock() instanceof MossOverlayBlock || bi.getBlock() instanceof SnowOverlayBlock)) {
                return false;
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }
}
