package com.kingodogo.buildscape.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shared support-detection and shape helpers for surface overlay blocks (snow &amp; moss overlays)
 * so they sit flush on bottom slabs and adapt seamlessly to bottom stairs.
 */
public final class OverlaySupport {

    public enum SupportType implements StringRepresentable {
        FULL("full"),
        SLAB("slab"),
        STAIRS("stairs");

        private final String name;

        SupportType(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<SupportType> SUPPORT = EnumProperty.create("support", SupportType.class);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty DROP_Y = IntegerProperty.create("drop_y", 0, 15);

    public static final VoxelShape SHAPE_FULL = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D);
    public static final VoxelShape SHAPE_SLAB = Block.box(0.0D, -8.0D, 0.0D, 16.0D, -7.0D, 16.0D);
    private static final VoxelShape[] DROPPED_FULL_SHAPES = new VoxelShape[16];
    private static final VoxelShape[] SHIFTED_SLAB_SHAPES = new VoxelShape[16];

    static {
        for (int i = 0; i < 16; i++) {
            DROPPED_FULL_SHAPES[i] = SHAPE_FULL.move(0.0D, -i / 16.0D, 0.0D);
            SHIFTED_SLAB_SHAPES[i] = i == 0 ? SHAPE_SLAB : SHAPE_SLAB.move(0.0D, (i - 8) / 16.0D, 0.0D);
        }
    }

    private static final VoxelShape SHAPE_STAIRS_NORTH = Shapes.or(
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 8.0D),
            Block.box(0.0D, -8.0D, 8.0D, 16.0D, -7.0D, 16.0D)
    );
    private static final VoxelShape SHAPE_STAIRS_SOUTH = Shapes.or(
            Block.box(0.0D, 0.0D, 8.0D, 16.0D, 1.0D, 16.0D),
            Block.box(0.0D, -8.0D, 0.0D, 16.0D, -7.0D, 8.0D)
    );
    private static final VoxelShape SHAPE_STAIRS_EAST = Shapes.or(
            Block.box(8.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D),
            Block.box(0.0D, -8.0D, 0.0D, 8.0D, -7.0D, 16.0D)
    );
    private static final VoxelShape SHAPE_STAIRS_WEST = Shapes.or(
            Block.box(0.0D, 0.0D, 0.0D, 8.0D, 1.0D, 16.0D),
            Block.box(8.0D, -8.0D, 0.0D, 16.0D, -7.0D, 16.0D)
    );

    private OverlaySupport() {}

    public static VoxelShape shapeFor(BlockState state) {
        SupportType support = state.getValue(SUPPORT);
        int dropY = state.hasProperty(DROP_Y) ? Math.max(0, Math.min(15, state.getValue(DROP_Y))) : 0;
        if (support == SupportType.SLAB) {
            return SHIFTED_SLAB_SHAPES[dropY];
        }
        if (support == SupportType.STAIRS) {
            return switch (state.getValue(FACING)) {
                case EAST -> SHAPE_STAIRS_EAST;
                case SOUTH -> SHAPE_STAIRS_SOUTH;
                case WEST -> SHAPE_STAIRS_WEST;
                default -> SHAPE_STAIRS_NORTH;
            };
        }
        return DROPPED_FULL_SHAPES[dropY];
    }

    public static BlockState resolve(BlockState state, BlockGetter level, BlockPos pos) {
        if (level == null || pos == null || !com.kingodogo.buildscape.world.ModGameRules.isFlushOverlaysEnabled()) {
            return state.setValue(SUPPORT, SupportType.FULL).setValue(FACING, Direction.NORTH).setValue(DROP_Y, 0);
        }
        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);

        if (below.getBlock() instanceof StairBlock && below.hasProperty(StairBlock.HALF)
                && below.getValue(StairBlock.HALF) == Half.BOTTOM && below.hasProperty(StairBlock.FACING)) {
            Direction dir = below.getValue(StairBlock.FACING);
            if (dir.getAxis().isHorizontal()) {
                return state.setValue(SUPPORT, SupportType.STAIRS).setValue(FACING, dir).setValue(DROP_Y, 0);
            }
        }

        if (below.getBlock() instanceof SlabBlock && below.hasProperty(SlabBlock.TYPE)
                && below.getValue(SlabBlock.TYPE) == SlabType.BOTTOM) {
            return state.setValue(SUPPORT, SupportType.SLAB).setValue(FACING, Direction.NORTH).setValue(DROP_Y, 0);
        }

        if (!(below.getBlock() instanceof StairBlock) && !(below.getBlock() instanceof FlowerClusterBlock)) {
            VoxelShape belowShape = below.getShape(level, belowPos);
            if (belowShape.isEmpty()) {
                belowShape = below.getCollisionShape(level, belowPos);
            }
            if (!belowShape.isEmpty()) {
                double maxY = belowShape.max(Direction.Axis.Y);
                if (maxY > 0.01D && maxY < 0.999D) {
                    int heightPx = Math.max(1, Math.min(15, (int) Math.round(maxY * 16.0D)));
                    if (heightPx >= 14) {
                        return state.setValue(SUPPORT, SupportType.FULL).setValue(FACING, Direction.NORTH).setValue(DROP_Y, 16 - heightPx);
                    }
                    int dropProp = (heightPx == 8) ? 0 : heightPx;
                    return state.setValue(SUPPORT, SupportType.SLAB).setValue(FACING, Direction.NORTH).setValue(DROP_Y, dropProp);
                }
            }
        }

        return state.setValue(SUPPORT, SupportType.FULL).setValue(FACING, Direction.NORTH).setValue(DROP_Y, 0);
    }

    public static BlockState resolve(BlockState state, LevelReader level, BlockPos pos) {
        return resolve(state, (BlockGetter) level, pos);
    }

    public static boolean tryBreakOverlayAbove(net.minecraft.world.level.Level level, BlockPos pos,
                                               net.minecraft.world.entity.player.Player player) {
        if (level == null || pos == null || player == null) {
            return false;
        }
        BlockPos abovePos = pos.above();
        BlockState aboveState = level.getBlockState(abovePos);
        if (!(aboveState.getBlock() instanceof SnowOverlayBlock)
                && !(aboveState.getBlock() instanceof MossOverlayBlock)) {
            return false;
        }
        VoxelShape overlayShape = shapeFor(aboveState);
        if (overlayShape.isEmpty()) {
            return false;
        }
        net.minecraft.world.phys.Vec3 start = player.getEyePosition(1.0F);
        net.minecraft.world.phys.Vec3 end = start.add(player.getViewVector(1.0F).scale(8.0D));
        java.util.Optional<net.minecraft.world.phys.Vec3> overlayHit =
                overlayShape.bounds().move(abovePos).clip(start, end);
        if (overlayHit.isEmpty()) {
            return false;
        }
        double overlayDistSq = overlayHit.get().distanceToSqr(start);
        VoxelShape bottomShape = level.getBlockState(pos).getShape(level, pos);
        if (!bottomShape.isEmpty()) {
            java.util.Optional<net.minecraft.world.phys.Vec3> bottomHit =
                    bottomShape.bounds().move(pos).clip(start, end);
            if (bottomHit.isPresent() && bottomHit.get().distanceToSqr(start) + 1.0E-4D < overlayDistSq) {
                return false;
            }
        }
        if (!level.isClientSide()) {
            level.destroyBlock(abovePos, !player.getAbilities().instabuild, player);
        }
        return true;
    }
}
