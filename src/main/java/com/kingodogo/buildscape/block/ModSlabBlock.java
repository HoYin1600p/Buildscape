package com.kingodogo.buildscape.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
public class ModSlabBlock extends SlabBlock {
    // Vanilla's own half-slab shapes are renamed and private on newer versions.
    private static final VoxelShape BOTTOM_HALF = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D);
    private static final VoxelShape TOP_HALF = Block.box(0.0D, 8.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    private final Block baseBlock;
    public ModSlabBlock(Block baseBlock, BlockBehaviour.Properties properties) {
        super(properties);
        this.baseBlock = baseBlock;
    }
    public ModSlabBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.baseBlock = null;
    }
    public Block getBaseBlock() {
        return this.baseBlock;
    }
    private boolean isGlassLike() {
        return com.kingodogo.buildscape.platform.Services.PLATFORM.isGlassBlock(this.baseBlock) && !this.isTintedGlassLike();
    }
    private boolean isTintedGlassLike() {
        return this.baseBlock == Blocks.TINTED_GLASS;
    }

    public boolean isRegularGlassLike() { return isGlassLike(); }
    public boolean isTintedBase() { return isTintedGlassLike(); }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return !this.isGlassLike() && super.useShapeForLightOcclusion(state);
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacentBlockState, Direction side) {
        return (this.isGlassLike() && adjacentBlockState.is(this)
                && VerticalSlabBlock.coversFace(shapeFor(state), shapeFor(adjacentBlockState), side))
                || super.skipRendering(state, adjacentBlockState, side);
    }

    private static VoxelShape shapeFor(BlockState state) {
        SlabType type = state.getValue(TYPE);
        if (type == SlabType.DOUBLE) {
            return Shapes.block();
        }
        return type == SlabType.TOP ? TOP_HALF : BOTTOM_HALF;
    }
}
