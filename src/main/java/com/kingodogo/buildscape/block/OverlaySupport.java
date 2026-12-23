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

    public enum ShapedSupportType implements StringRepresentable {
        STAIRS("stairs"),
        STAIRS_INNER("stairs_inner"),
        STAIRS_OUTER("stairs_outer"),
        VERTICAL_STAIRS("vertical_stairs");

        private final String name;

        ShapedSupportType(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<ShapedSupportType> SHAPED_SUPPORT =
            EnumProperty.create("support", ShapedSupportType.class);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty DROP_Y = IntegerProperty.create("drop_y", 0, 15);
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty FLUSH = BooleanProperty.create("flush");

    public static final VoxelShape SHAPE_FULL = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D);
    private static final VoxelShape[] DROPPED_FULL_SHAPES = new VoxelShape[16];

    static {
        for (int i = 0; i < 16; i++) {
            DROPPED_FULL_SHAPES[i] = SHAPE_FULL.move(0.0D, -i / 16.0D, 0.0D);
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

    /** Corner shapes are chiral, so a mirror also turns a facing that lies along the unflipped axis. */
    static Direction mirrorCorner(Direction facing, net.minecraft.world.level.block.Mirror mirror) {
        boolean alongZ = facing.getAxis() == Direction.Axis.Z;
        return switch (mirror) {
            case LEFT_RIGHT -> alongZ ? facing.getCounterClockWise() : facing.getClockWise();
            case FRONT_BACK -> alongZ ? facing.getClockWise() : facing.getCounterClockWise();
            default -> facing;
        };
    }

    /** Moves the four horizontal side flags the way {@code transform} moves their directions. */
    static BlockState transformSides(BlockState state, java.util.function.UnaryOperator<Direction> transform) {
        BlockState result = state;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            result = result.setValue(sideProperty(transform.apply(dir)), state.getValue(sideProperty(dir)));
        }
        return result;
    }

    private static BooleanProperty sideProperty(Direction dir) {
        return switch (dir) {
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    public static VoxelShape shapeFor(BlockState state) {
        if (state.hasProperty(SHAPED_SUPPORT)) {
            ShapedSupportType support = state.getValue(SHAPED_SUPPORT);
            Direction facing = state.hasProperty(FACING) ? state.getValue(FACING) : Direction.NORTH;
            return switch (support) {
                case STAIRS -> switch (facing) {
                    case EAST -> SHAPE_STAIRS_EAST;
                    case SOUTH -> SHAPE_STAIRS_SOUTH;
                    case WEST -> SHAPE_STAIRS_WEST;
                    default -> SHAPE_STAIRS_NORTH;
                };
                case STAIRS_INNER -> switch (facing) {
                    case EAST -> SHAPE_STAIRS_INNER_EAST;
                    case SOUTH -> SHAPE_STAIRS_INNER_SOUTH;
                    case WEST -> SHAPE_STAIRS_INNER_WEST;
                    default -> SHAPE_STAIRS_INNER_NORTH;
                };
                case STAIRS_OUTER -> switch (facing) {
                    case EAST -> SHAPE_STAIRS_OUTER_EAST;
                    case SOUTH -> SHAPE_STAIRS_OUTER_SOUTH;
                    case WEST -> SHAPE_STAIRS_OUTER_WEST;
                    default -> SHAPE_STAIRS_OUTER_NORTH;
                };
                case VERTICAL_STAIRS -> switch (facing) {
                    case EAST -> SHAPE_VERTICAL_STAIRS_EAST;
                    case SOUTH -> SHAPE_VERTICAL_STAIRS_SOUTH;
                    case WEST -> SHAPE_VERTICAL_STAIRS_WEST;
                    default -> SHAPE_VERTICAL_STAIRS_NORTH;
                };
            };
        }
        int dropY = state.hasProperty(DROP_Y) ? Math.max(0, Math.min(15, state.getValue(DROP_Y))) : 0;
        return DROPPED_FULL_SHAPES[dropY];
    }

    public static boolean isOverlayBlock(BlockState s) {
        if (s == null) return false;
        Block b = s.getBlock();
        return b instanceof MossOverlayBlock || b instanceof SnowOverlayBlock || b instanceof ShapedOverlayBlock;
    }

    public static Block getFlatBlockById(String id) {
        if (id == null) return null;
        return switch (id) {
            case "moss_overlay" -> ModBlocks.get(ModBlocks.MOSS_OVERLAY);
            case "snow_overlay" -> ModBlocks.get(ModBlocks.SNOW_OVERLAY);
            case "red_moss_overlay" -> ModBlocks.get(ModBlocks.RED_MOSS_OVERLAY);
            case "orange_moss_overlay" -> ModBlocks.get(ModBlocks.ORANGE_MOSS_OVERLAY);
            case "yellow_moss_overlay" -> ModBlocks.get(ModBlocks.YELLOW_MOSS_OVERLAY);
            case "pale_moss_overlay" -> ModBlocks.get(ModBlocks.PALE_MOSS_OVERLAY);
            default -> null;
        };
    }

    private static Block toFlatBlock(Block block) {
        if (block instanceof ShapedOverlayBlock shaped) {
            Block flat = getFlatBlockById(shaped.getParentOverlayId());
            if (flat != null) return flat;
        }
        return block;
    }

    private static Block toShapedBlock(Block block) {
        if (block instanceof ShapedOverlayBlock) {
            return block;
        }
        if (block == ModBlocks.get(ModBlocks.MOSS_OVERLAY)) return ModBlocks.get(ModBlocks.MOSS_OVERLAY_SHAPED);
        if (block == ModBlocks.get(ModBlocks.SNOW_OVERLAY)) return ModBlocks.get(ModBlocks.SNOW_OVERLAY_SHAPED);
        if (block == ModBlocks.get(ModBlocks.RED_MOSS_OVERLAY)) return ModBlocks.get(ModBlocks.RED_MOSS_OVERLAY_SHAPED);
        if (block == ModBlocks.get(ModBlocks.ORANGE_MOSS_OVERLAY)) return ModBlocks.get(ModBlocks.ORANGE_MOSS_OVERLAY_SHAPED);
        if (block == ModBlocks.get(ModBlocks.YELLOW_MOSS_OVERLAY)) return ModBlocks.get(ModBlocks.YELLOW_MOSS_OVERLAY_SHAPED);
        if (block == ModBlocks.get(ModBlocks.PALE_MOSS_OVERLAY)) return ModBlocks.get(ModBlocks.PALE_MOSS_OVERLAY_SHAPED);
        return null;
    }

    private static boolean isSideOpen(BlockGetter level, BlockPos pos, int dropY, Direction dir) {
        BlockPos adjPos = pos.relative(dir);
        if (level instanceof net.minecraft.world.level.Level world && !world.isLoaded(adjPos)) {
            return true;
        }
        BlockState adj = level.getBlockState(adjPos);
        if (adj.isFaceSturdy(level, adjPos, dir.getOpposite())) {
            return false;
        }
        if (isOverlayBlock(adj)) {
            if (adj.hasProperty(SHAPED_SUPPORT)) {
                return dropY != 0 || adj.getValue(SHAPED_SUPPORT) != ShapedSupportType.VERTICAL_STAIRS;
            }
            int adjDrop = adj.hasProperty(DROP_Y) ? adj.getValue(DROP_Y) : 0;
            if (dropY == 0) {
                return adjDrop != 0;
            }
            if (dropY == 8) {
                return adjDrop != 8 && adjDrop != 0;
            }
        }
        return true;
    }

    private static BlockState withSides(BlockState state, BlockGetter level, BlockPos pos, int dropY) {
        if (level == null || pos == null) {
            return state.setValue(NORTH, true).setValue(EAST, true).setValue(SOUTH, true).setValue(WEST, true);
        }
        return state
                .setValue(NORTH, isSideOpen(level, pos, dropY, Direction.NORTH))
                .setValue(EAST, isSideOpen(level, pos, dropY, Direction.EAST))
                .setValue(SOUTH, isSideOpen(level, pos, dropY, Direction.SOUTH))
                .setValue(WEST, isSideOpen(level, pos, dropY, Direction.WEST));
    }

    public static double getVisualOffsetY(BlockState state) {
        if (state == null || !state.hasProperty(DROP_Y)) return 0.0D;
        int dropY = state.getValue(DROP_Y);
        if (dropY <= 0 || dropY == 8) return 0.0D;
        if (dropY <= 2) return -dropY / 16.0D;
        return (8 - dropY) / 16.0D;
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
        Block flatBlock = toFlatBlock(state.getBlock());
        Block shapedBlock = toShapedBlock(state.getBlock());
        boolean flush = !state.hasProperty(FLUSH) || state.getValue(FLUSH);
        if (!flush || level == null || pos == null || !com.kingodogo.buildscape.world.ModGameRules.isFlushOverlaysEnabled()) {
            BlockState flatState = flatBlock.defaultBlockState()
                    .setValue(FLUSH, flush)
                    .setValue(DROP_Y, 0);
            return withSides(flatState, level, pos, 0);
        }
        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);

        if (shapedBlock != null && below.getBlock() instanceof VerticalStairBlock && below.hasProperty(VerticalStairBlock.FACING)) {
            Direction dir = below.getValue(VerticalStairBlock.FACING);
            if (dir.getAxis().isHorizontal()) {
                return shapedBlock.defaultBlockState()
                        .setValue(SHAPED_SUPPORT, ShapedSupportType.VERTICAL_STAIRS)
                        .setValue(FACING, dir);
            }
        }

        if (shapedBlock != null && below.getBlock() instanceof StairBlock && below.hasProperty(StairBlock.HALF)
                && below.getValue(StairBlock.HALF) == Half.BOTTOM && below.hasProperty(StairBlock.FACING)) {
            Direction dir = below.getValue(StairBlock.FACING);
            if (dir.getAxis().isHorizontal()) {
                StairsShape shape = below.hasProperty(StairBlock.SHAPE) ? below.getValue(StairBlock.SHAPE) : StairsShape.STRAIGHT;
                ShapedSupportType type = switch (shape) {
                    case INNER_LEFT, INNER_RIGHT -> ShapedSupportType.STAIRS_INNER;
                    case OUTER_LEFT, OUTER_RIGHT -> ShapedSupportType.STAIRS_OUTER;
                    default -> ShapedSupportType.STAIRS;
                };
                Direction facing = (shape == StairsShape.INNER_RIGHT || shape == StairsShape.OUTER_RIGHT)
                        ? dir.getClockWise() : dir;
                return shapedBlock.defaultBlockState()
                        .setValue(SHAPED_SUPPORT, type)
                        .setValue(FACING, facing);
            }
        }

        // Vertical slabs reuse BOTTOM for a side half, which is full height.
        if (below.getBlock() instanceof SlabBlock && !(below.getBlock() instanceof VerticalSlabBlock)
                && below.hasProperty(SlabBlock.TYPE) && below.getValue(SlabBlock.TYPE) == SlabType.BOTTOM) {
            BlockState flatState = flatBlock.defaultBlockState()
                    .setValue(FLUSH, true)
                    .setValue(DROP_Y, 8);
            return withSides(flatState, level, pos, 8);
        }

        if (isOverlayBlock(below)) {
            BlockState flatState = flatBlock.defaultBlockState()
                    .setValue(FLUSH, true)
                    .setValue(DROP_Y, 0);
            return withSides(flatState, level, pos, 0);
        }

        if (!(below.getBlock() instanceof StairBlock)) {
            VoxelShape belowShape = below.getShape(level, belowPos);
            if (belowShape.isEmpty()) {
                belowShape = below.getCollisionShape(level, belowPos);
            }
            if (!belowShape.isEmpty()) {
                double maxY = belowShape.max(Direction.Axis.Y);
                if (maxY > 0.01D && maxY < 0.999D) {
                    int heightPx = Math.max(1, Math.min(15, (int) Math.round(maxY * 16.0D)));
                    int dropY = 16 - heightPx;
                    BlockState flatState = flatBlock.defaultBlockState()
                            .setValue(FLUSH, true)
                            .setValue(DROP_Y, dropY);
                    return withSides(flatState, level, pos, dropY);
                }
            }
        }

        BlockState flatState = flatBlock.defaultBlockState()
                .setValue(FLUSH, true)
                .setValue(DROP_Y, 0);
        return withSides(flatState, level, pos, 0);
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
        if (!level.isLoaded(abovePos)) {
            return false;
        }
        BlockState aboveState = level.getBlockState(abovePos);
        if (!isOverlayBlock(aboveState)) {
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
            if (player instanceof net.minecraft.server.level.ServerPlayer sp
                    && (!level.mayInteract(sp, abovePos)
                            || !com.kingodogo.buildscape.platform.Services.PLATFORM.canPlayerBreakBlock(sp, abovePos))) {
                return false;
            }
            level.destroyBlock(abovePos, !player.getAbilities().instabuild, player);
        }
        return true;
    }
}
