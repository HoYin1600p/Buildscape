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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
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
        STAIRS("stairs"),
        STAIRS_INNER("stairs_inner"),
        STAIRS_OUTER("stairs_outer"),
        VERTICAL_STAIRS("vertical_stairs");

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
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty FLUSH = BooleanProperty.create("flush");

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
    private static final VoxelShape SHAPE_STAIRS_INNER_NORTH = Shapes.or(
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 8.0D),
            Block.box(0.0D, 0.0D, 8.0D, 8.0D, 1.0D, 16.0D),
            Block.box(8.0D, -8.0D, 8.0D, 16.0D, -7.0D, 16.0D)
    );
    private static final VoxelShape SHAPE_STAIRS_INNER_EAST = Shapes.or(
            Block.box(8.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D),
            Block.box(0.0D, 0.0D, 0.0D, 8.0D, 1.0D, 8.0D),
            Block.box(0.0D, -8.0D, 8.0D, 8.0D, -7.0D, 16.0D)
    );
    private static final VoxelShape SHAPE_STAIRS_INNER_SOUTH = Shapes.or(
            Block.box(0.0D, 0.0D, 8.0D, 16.0D, 1.0D, 16.0D),
            Block.box(8.0D, 0.0D, 0.0D, 16.0D, 1.0D, 8.0D),
            Block.box(0.0D, -8.0D, 0.0D, 8.0D, -7.0D, 8.0D)
    );
    private static final VoxelShape SHAPE_STAIRS_INNER_WEST = Shapes.or(
            Block.box(0.0D, 0.0D, 0.0D, 8.0D, 1.0D, 16.0D),
            Block.box(8.0D, 0.0D, 8.0D, 16.0D, 1.0D, 16.0D),
            Block.box(8.0D, -8.0D, 0.0D, 16.0D, -7.0D, 8.0D)
    );
    private static final VoxelShape SHAPE_STAIRS_OUTER_NORTH = Shapes.or(
            Block.box(0.0D, 0.0D, 0.0D, 8.0D, 1.0D, 8.0D),
            Block.box(0.0D, -8.0D, 8.0D, 16.0D, -7.0D, 16.0D),
            Block.box(8.0D, -8.0D, 0.0D, 16.0D, -7.0D, 8.0D)
    );
    private static final VoxelShape SHAPE_STAIRS_OUTER_EAST = Shapes.or(
            Block.box(8.0D, 0.0D, 0.0D, 16.0D, 1.0D, 8.0D),
            Block.box(0.0D, -8.0D, 0.0D, 8.0D, -7.0D, 16.0D),
            Block.box(8.0D, -8.0D, 8.0D, 16.0D, -7.0D, 16.0D)
    );
    private static final VoxelShape SHAPE_STAIRS_OUTER_SOUTH = Shapes.or(
            Block.box(8.0D, 0.0D, 8.0D, 16.0D, 1.0D, 16.0D),
            Block.box(0.0D, -8.0D, 0.0D, 16.0D, -7.0D, 8.0D),
            Block.box(0.0D, -8.0D, 8.0D, 8.0D, -7.0D, 16.0D)
    );
    private static final VoxelShape SHAPE_STAIRS_OUTER_WEST = Shapes.or(
            Block.box(0.0D, 0.0D, 8.0D, 8.0D, 1.0D, 16.0D),
            Block.box(8.0D, -8.0D, 0.0D, 16.0D, -7.0D, 16.0D),
            Block.box(0.0D, -8.0D, 0.0D, 8.0D, -7.0D, 8.0D)
    );
    private static final VoxelShape SHAPE_VERTICAL_STAIRS_NORTH = Shapes.or(
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 8.0D),
            Block.box(0.0D, 0.0D, 8.0D, 8.0D, 1.0D, 16.0D)
    );
    private static final VoxelShape SHAPE_VERTICAL_STAIRS_EAST = Shapes.or(
            Block.box(8.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D),
            Block.box(0.0D, 0.0D, 0.0D, 8.0D, 1.0D, 8.0D)
    );
    private static final VoxelShape SHAPE_VERTICAL_STAIRS_SOUTH = Shapes.or(
            Block.box(0.0D, 0.0D, 8.0D, 16.0D, 1.0D, 16.0D),
            Block.box(8.0D, 0.0D, 0.0D, 16.0D, 1.0D, 8.0D)
    );
    private static final VoxelShape SHAPE_VERTICAL_STAIRS_WEST = Shapes.or(
            Block.box(0.0D, 0.0D, 0.0D, 8.0D, 1.0D, 16.0D),
            Block.box(8.0D, 0.0D, 8.0D, 16.0D, 1.0D, 16.0D)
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
        if (support == SupportType.STAIRS_INNER) {
            return switch (state.getValue(FACING)) {
                case EAST -> SHAPE_STAIRS_INNER_EAST;
                case SOUTH -> SHAPE_STAIRS_INNER_SOUTH;
                case WEST -> SHAPE_STAIRS_INNER_WEST;
                default -> SHAPE_STAIRS_INNER_NORTH;
            };
        }
        if (support == SupportType.STAIRS_OUTER) {
            return switch (state.getValue(FACING)) {
                case EAST -> SHAPE_STAIRS_OUTER_EAST;
                case SOUTH -> SHAPE_STAIRS_OUTER_SOUTH;
                case WEST -> SHAPE_STAIRS_OUTER_WEST;
                default -> SHAPE_STAIRS_OUTER_NORTH;
            };
        }
        if (support == SupportType.VERTICAL_STAIRS) {
            return switch (state.getValue(FACING)) {
                case EAST -> SHAPE_VERTICAL_STAIRS_EAST;
                case SOUTH -> SHAPE_VERTICAL_STAIRS_SOUTH;
                case WEST -> SHAPE_VERTICAL_STAIRS_WEST;
                default -> SHAPE_VERTICAL_STAIRS_NORTH;
            };
        }
        return DROPPED_FULL_SHAPES[dropY];
    }

    private static boolean isOverlayBlock(BlockState s) {
        return s.getBlock() instanceof MossOverlayBlock || s.getBlock() instanceof SnowOverlayBlock;
    }

    private static boolean isSideOpen(BlockGetter level, BlockPos pos, SupportType support, int dropY, Direction dir) {
        BlockPos adjPos = pos.relative(dir);
        BlockState adj = level.getBlockState(adjPos);
        if (adj.isFaceSturdy(level, adjPos, dir.getOpposite())) {
            return false;
        }
        if (isOverlayBlock(adj)) {
            SupportType adjSupport = adj.hasProperty(SUPPORT) ? adj.getValue(SUPPORT) : SupportType.FULL;
            int adjDrop = adj.hasProperty(DROP_Y) ? adj.getValue(DROP_Y) : 0;
            if (support == SupportType.FULL && dropY == 0) {
                if ((adjSupport == SupportType.FULL && adjDrop == 0) || adjSupport == SupportType.VERTICAL_STAIRS) {
                    return false;
                }
            } else if (support == SupportType.SLAB) {
                if (adjSupport == SupportType.SLAB && adjDrop == dropY) {
                    return false;
                }
                if (adjSupport == SupportType.FULL && adjDrop == 0) {
                    return false;
                }
            }
        }
        return true;
    }

    private static BlockState withSides(BlockState state, BlockGetter level, BlockPos pos, SupportType support, int dropY) {
        if (level == null || pos == null) {
            return state.setValue(NORTH, true).setValue(EAST, true).setValue(SOUTH, true).setValue(WEST, true);
        }
        return state
                .setValue(NORTH, isSideOpen(level, pos, support, dropY, Direction.NORTH))
                .setValue(EAST, isSideOpen(level, pos, support, dropY, Direction.EAST))
                .setValue(SOUTH, isSideOpen(level, pos, support, dropY, Direction.SOUTH))
                .setValue(WEST, isSideOpen(level, pos, support, dropY, Direction.WEST));
    }

    public static double getVisualOffsetY(BlockState state) {
        if (state == null || !state.hasProperty(DROP_Y)) return 0.0D;
        int dropY = state.getValue(DROP_Y);
        if (dropY <= 0) return 0.0D;
        SupportType support = state.getValue(SUPPORT);
        if (support == SupportType.FULL) return -dropY / 16.0D;
        if (support == SupportType.SLAB) return (dropY - 8) / 16.0D;
        return 0.0D;
    }

    public static net.minecraft.world.item.context.BlockPlaceContext adjustPlacementContext(
            net.minecraft.world.item.context.BlockPlaceContext context) {
        if (context == null || !context.getClickedFace().getAxis().isHorizontal()) {
            return context;
        }
        Direction face = context.getClickedFace();
        BlockPos hitBlockPos = context.replacingClickedOnBlock()
                ? context.getClickedPos()
                : context.getClickedPos().relative(face.getOpposite());
        double localY = context.getClickLocation().y - hitBlockPos.getY();
        if (localY > 0.5D) {
            BlockPos abovePos = context.getClickedPos().above();
            BlockState aboveBelow = context.getLevel().getBlockState(abovePos.below());
            if (!aboveBelow.isAir() && !aboveBelow.is(net.minecraft.world.level.block.Blocks.BARRIER)
                    && !(aboveBelow.getBlock() instanceof MossOverlayBlock)
                    && !(aboveBelow.getBlock() instanceof SnowOverlayBlock)) {
                net.minecraft.world.item.context.BlockPlaceContext aboveContext =
                        net.minecraft.world.item.context.BlockPlaceContext.at(context, abovePos, face);
                if (aboveContext.canPlace()) {
                    return aboveContext;
                }
            }
        }
        return context;
    }

    public static BlockState resolve(BlockState state, BlockGetter level, BlockPos pos) {
        boolean flush = !state.hasProperty(FLUSH) || state.getValue(FLUSH);
        if (!flush || level == null || pos == null || !com.kingodogo.buildscape.world.ModGameRules.isFlushOverlaysEnabled()) {
            return withSides(state.setValue(SUPPORT, SupportType.FULL).setValue(FACING, Direction.NORTH).setValue(DROP_Y, 0), level, pos, SupportType.FULL, 0);
        }
        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);

        if (below.getBlock() instanceof VerticalStairBlock && below.hasProperty(VerticalStairBlock.FACING)) {
            Direction dir = below.getValue(VerticalStairBlock.FACING);
            if (dir.getAxis().isHorizontal()) {
                return withSides(state.setValue(SUPPORT, SupportType.VERTICAL_STAIRS).setValue(FACING, dir).setValue(DROP_Y, 0), level, pos, SupportType.VERTICAL_STAIRS, 0);
            }
        }

        if (below.getBlock() instanceof StairBlock && below.hasProperty(StairBlock.HALF)
                && below.getValue(StairBlock.HALF) == Half.BOTTOM && below.hasProperty(StairBlock.FACING)) {
            Direction dir = below.getValue(StairBlock.FACING);
            if (dir.getAxis().isHorizontal()) {
                StairsShape shape = below.hasProperty(StairBlock.SHAPE) ? below.getValue(StairBlock.SHAPE) : StairsShape.STRAIGHT;
                SupportType type = switch (shape) {
                    case INNER_LEFT, INNER_RIGHT -> SupportType.STAIRS_INNER;
                    case OUTER_LEFT, OUTER_RIGHT -> SupportType.STAIRS_OUTER;
                    default -> SupportType.STAIRS;
                };
                Direction facing = (shape == StairsShape.INNER_RIGHT || shape == StairsShape.OUTER_RIGHT)
                        ? dir.getClockWise() : dir;
                return withSides(state.setValue(SUPPORT, type).setValue(FACING, facing).setValue(DROP_Y, 0), level, pos, type, 0);
            }
        }

        if (below.getBlock() instanceof SlabBlock && below.hasProperty(SlabBlock.TYPE)
                && below.getValue(SlabBlock.TYPE) == SlabType.BOTTOM) {
            return withSides(state.setValue(SUPPORT, SupportType.SLAB).setValue(FACING, Direction.NORTH).setValue(DROP_Y, 0), level, pos, SupportType.SLAB, 0);
        }

        if (below.getBlock() instanceof CushionBlock
                || below.getBlock() instanceof MossOverlayBlock
                || below.getBlock() instanceof SnowOverlayBlock) {
            return withSides(state.setValue(SUPPORT, SupportType.FULL).setValue(FACING, Direction.NORTH).setValue(DROP_Y, 0), level, pos, SupportType.FULL, 0);
        }

        if (!(below.getBlock() instanceof StairBlock)) {
            VoxelShape belowShape = below.getShape(level, belowPos);
            if (belowShape.isEmpty()) {
                belowShape = below.getCollisionShape(level, belowPos);
            }
            if (!belowShape.isEmpty()) {
                net.minecraft.world.phys.AABB bounds = belowShape.bounds();
                boolean fullFootprint = bounds.minX <= 0.01D && bounds.maxX >= 0.99D
                        && bounds.minZ <= 0.01D && bounds.maxZ >= 0.99D;
                double maxY = belowShape.max(Direction.Axis.Y);
                if (fullFootprint && maxY > 0.01D && maxY < 0.999D) {
                    int heightPx = Math.max(1, Math.min(15, (int) Math.round(maxY * 16.0D)));
                    if (heightPx >= 14) {
                        int drop = 16 - heightPx;
                        return withSides(state.setValue(SUPPORT, SupportType.FULL).setValue(FACING, Direction.NORTH).setValue(DROP_Y, drop), level, pos, SupportType.FULL, drop);
                    }
                    int dropProp = (heightPx == 8) ? 0 : heightPx;
                    return withSides(state.setValue(SUPPORT, SupportType.SLAB).setValue(FACING, Direction.NORTH).setValue(DROP_Y, dropProp), level, pos, SupportType.SLAB, dropProp);
                }
            }
        }

        return withSides(state.setValue(SUPPORT, SupportType.FULL).setValue(FACING, Direction.NORTH).setValue(DROP_Y, 0), level, pos, SupportType.FULL, 0);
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
