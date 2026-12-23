package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.ComponentHelper;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
public abstract class SmokeVentBlock extends BaseEntityBlock implements ICommonNeighborAware, ICommonAnalogOutput, ICommonInteractable, ICommonShapeUpdate {
    public static final EnumProperty<PillarPart> PART = EnumProperty.create("part", PillarPart.class);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public static final double SMOKE_SPAWN_BASE = 9.0 / 16.0;

    /** Columns whose POWERED values are being written, so only that stack's resulting neighbour updates are ignored. */
    private static final ThreadLocal<Set<Long>> SYNCING_COLUMNS = ThreadLocal.withInitial(HashSet::new);

    private static final VoxelShape SHAPE_SINGLE = Shapes.or(
            Block.box(4, 0, 4, 12, 7, 12),
            Block.box(3, 7, 3, 13, 9, 13)
    );
    private static final VoxelShape SHAPE_TOP = Shapes.or(
            Block.box(4, 0, 4, 12, 7, 12),
            Block.box(3, 7, 3, 13, 9, 13)
    );
    private static final VoxelShape SHAPE_MIDDLE = Block.box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape SHAPE_BOTTOM = Block.box(4, 0, 4, 12, 16, 12);

    public SmokeVentBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PART, PillarPart.SINGLE).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, POWERED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmokeVentBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (context.getPlayer() != null && !canJoinStacks(level, pos, context.getPlayer())) {
            return null;
        }
        boolean hasAbove = level.getBlockState(pos.above()).getBlock() instanceof SmokeVentBlock;
        boolean hasBelow = level.getBlockState(pos.below()).getBlock() instanceof SmokeVentBlock;

        PillarPart part;
        if (hasAbove && hasBelow) {
            part = PillarPart.MIDDLE;
        } else if (hasBelow) {
            part = PillarPart.TOP;
        } else if (hasAbove) {
            part = PillarPart.BOTTOM;
        } else {
            part = PillarPart.SINGLE;
        }

        boolean powered = level.hasNeighborSignal(pos);
        return this.defaultBlockState().setValue(PART, part).setValue(POWERED, powered);
    }

    /** A new vent shares color and on/off state with the stacks it joins, so every vent in them must be changeable. */
    private static boolean canJoinStacks(Level level, BlockPos pos, Player player) {
        for (Direction direction : new Direction[]{Direction.UP, Direction.DOWN}) {
            for (BlockPos p = pos.relative(direction);
                    level.getBlockState(p).getBlock() instanceof SmokeVentBlock;
                    p = p.relative(direction)) {
                if (!level.isLoaded(p) || !level.mayInteract(player, p)
                        || player instanceof ServerPlayer serverPlayer
                        && !Services.PLATFORM.canRotateBlock(serverPlayer, p)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static BlockState calculatePart(BlockState state, BlockGetter level, BlockPos pos) {
        boolean hasAbove = level.getBlockState(pos.above()).getBlock() instanceof SmokeVentBlock;
        boolean hasBelow = level.getBlockState(pos.below()).getBlock() instanceof SmokeVentBlock;

        PillarPart newPart;
        if (hasAbove && hasBelow) {
            newPart = PillarPart.MIDDLE;
        } else if (hasBelow) {
            newPart = PillarPart.TOP;
        } else if (hasAbove) {
            newPart = PillarPart.BOTTOM;
        } else {
            newPart = PillarPart.SINGLE;
        }

        return state.setValue(PART, newPart);
    }

    @Override
    public BlockState onUpdateShape(BlockState state, Direction direction, BlockState neighborState, net.minecraft.world.level.LevelReader level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.UP || direction == Direction.DOWN) {
            return calculatePart(state, level, pos);
        }
        return state;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!level.isClientSide()) {
            boolean placed = !oldState.is(state.getBlock());
            if (placed) {
                adoptStackActive(level, pos);
            }
            boolean powered = hasRedstonePowerInStack(level, pos);
            // Power anywhere in the joined stack turns all of it on, not only power at the new vent.
            if (placed && powered) {
                applyActiveToStack(level, pos, true);
                updateStackOutput(level, pos);
            }
            // The new vent can already match while the vents it joined do not.
            if (placed || powered != state.getValue(POWERED)) {
                setPoweredAndSync(level, pos, powered);
            }
        }
    }

    @Override
    public void onNeighborUpdate(Level level, BlockPos pos, BlockState state, Block neighborBlock, BlockPos fromPos, boolean isMoving) {
        // fromPos is not read: some versions pass null or the block's own position.
        if (SYNCING_COLUMNS.get().contains(columnKey(pos))) return;

        BlockState updated = calculatePart(state, level, pos);
        if (updated != state) {
            level.setBlock(pos, updated, 2);
            state = updated;
        }
        if (!level.isClientSide()) {
            boolean powered = hasRedstonePowerInStack(level, pos);
            boolean wasPowered = state.getValue(POWERED);
            if (powered == wasPowered) return;

            setPoweredAndSync(level, pos, powered);
            applyActiveToStack(level, pos, powered);
            updateStackOutput(level, pos);

            Services.PLATFORM.playButtonClick(level, pos, powered ? 1.2f : 0.8f);
        }
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutput(BlockState state, Level level, BlockPos pos) {
        BlockPos top = findTopBlock(level, pos);
        BlockEntity be = level.getBlockEntity(top);
        if (be instanceof SmokeVentBlockEntity ventBE) {
            return ventBE.isActive() ? 15 : 0;
        }
        return 0;
    }
    private void setPoweredAndSync(Level level, BlockPos pos, boolean powered) {
        BlockPos current = findBottomBlock(level, pos);
        Set<Long> syncing = SYNCING_COLUMNS.get();
        long column = columnKey(pos);
        boolean added = syncing.add(column);
        try {
            while (level.getBlockState(current).getBlock() instanceof SmokeVentBlock) {
                BlockState bs = level.getBlockState(current);
                if (bs.getValue(POWERED) != powered) {
                    level.setBlock(current, bs.setValue(POWERED, powered), 3);
                }
                current = current.above();
            }
        } finally {
            if (added) {
                syncing.remove(column);
                if (syncing.isEmpty()) SYNCING_COLUMNS.remove();
            }
        }
    }

    private static long columnKey(BlockPos pos) {
        return BlockPos.asLong(pos.getX(), 0, pos.getZ());
    }
    private boolean hasRedstonePowerInStack(Level level, BlockPos pos) {
        BlockPos current = findBottomBlock(level, pos);
        while (level.getBlockState(current).getBlock() instanceof SmokeVentBlock) {
            if (level.hasNeighborSignal(current)) return true;
            current = current.above();
        }
        return false;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PART)) {
            case TOP -> SHAPE_TOP;
            case MIDDLE -> SHAPE_MIDDLE;
            case BOTTOM -> SHAPE_BOTTOM;
            default -> SHAPE_SINGLE;
        };
    }

    @Override
    public InteractionResult onInteract(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        return handleVentInteraction(held, state, level, pos, player, hand, hit);
    }
    private InteractionResult handleVentInteraction(ItemStack handStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack heldItem = handStack.isEmpty() ? player.getItemInHand(hand) : handStack;
        Map.Entry<String, String> dyeInfo = heldItem.isEmpty() ? null : getDyeColorAndName(heldItem);
        boolean clearsColor = player.isShiftKeyDown() && heldItem.is(Items.WATER_BUCKET);
        if (!heldItem.isEmpty() && dyeInfo == null && !clearsColor) {
            return InteractionResult.PASS;
        }
        // The empty-hand toggle stays open in Adventure mode, like a lever; color changes do not.
        if (!heldItem.isEmpty() && !player.mayBuild()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!canModifyStack(level, pos, player)) {
            return InteractionResult.CONSUME;
        }

        if (dyeInfo != null) {
            String dyeColor = dyeInfo.getKey();
            String dyeName = dyeInfo.getValue();

            applyColorToStack(level, pos, dyeColor);

            if (!player.getAbilities().instabuild) {
                heldItem.shrink(1);
            }

            Services.PLATFORM.playDyeUse(level, pos);
            Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.literal("Smoke color: " + dyeName).withStyle(ChatFormatting.GRAY));

            return InteractionResult.SUCCESS;
        }
        if (heldItem.isEmpty()) {
            boolean newActive = !getStackActive(level, pos);
            applyActiveToStack(level, pos, newActive);

            Services.PLATFORM.playButtonClick(level, pos, newActive ? 1.2f : 0.8f);

            BlockPos current = findBottomBlock(level, pos);
            while (level.getBlockState(current).getBlock() instanceof SmokeVentBlock) {
                level.updateNeighbourForOutputSignal(current, this);
                level.updateNeighborsAt(current, this);
                current = current.above();
            }

            Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.literal(newActive ? "Smoke Vent: On" : "Smoke Vent: Off")
                    .withStyle(newActive ? ChatFormatting.GREEN : ChatFormatting.RED));

            return InteractionResult.SUCCESS;
        }
        applyColorToStack(level, pos, null);

        Services.PLATFORM.playBucketEmpty(level, pos);
        Services.PLATFORM.sendActionBarMessage(player, ComponentHelper.literal("Smoke color cleared").withStyle(ChatFormatting.GRAY));

        return InteractionResult.SUCCESS;
    }

    /** A stack can reach past a protection boundary, so every vent has to be changeable before any is changed. */
    private boolean canModifyStack(Level level, BlockPos pos, Player player) {
        for (BlockPos p = findBottomBlock(level, pos); level.getBlockState(p).getBlock() instanceof SmokeVentBlock; p = p.above()) {
            if (!level.isLoaded(p) || !level.mayInteract(player, p)
                    || !p.equals(pos) && player instanceof ServerPlayer serverPlayer
                    && !Services.PLATFORM.canRotateBlock(serverPlayer, p)) {
                return false;
            }
        }
        return true;
    }

    public void onAnimateTick(BlockState state, Level level, BlockPos pos) {
        PillarPart part = state.getValue(PART);
        if (part != PillarPart.TOP && part != PillarPart.SINGLE) {
            return;
        }

        BlockEntity activeBe = level.getBlockEntity(pos);
        if (activeBe instanceof SmokeVentBlockEntity ventBE && !ventBE.isActive()) {
            return;
        }

        java.util.concurrent.ThreadLocalRandom random = java.util.concurrent.ThreadLocalRandom.current();
        if (random.nextFloat() < 0.1F) {
            return;
        }

        double x = (double) pos.getX() + 0.5 + random.nextDouble() / 3.0 * (random.nextBoolean() ? 1 : -1);
        double y = (double) pos.getY() + SMOKE_SPAWN_BASE + random.nextDouble() * (2.0 - SMOKE_SPAWN_BASE);
        double z = (double) pos.getZ() + 0.5 + random.nextDouble() / 3.0 * (random.nextBoolean() ? 1 : -1);

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof SmokeVentBlockEntity ventBE && ventBE.getSmokeColor() != null) {
            com.kingodogo.buildscape.particle.SmokeColorRegistry.registerColorForPosition(x, y, z, ventBE.getSmokeColor());
            level.addAlwaysVisibleParticle(com.kingodogo.buildscape.particle.ModParticles.COLORED_SMOKE.get(), true, x, y, z, 0.0, 0.07, 0.0);
        } else {
            level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x, y, z, 0.0, 0.07, 0.0);
        }
    }

    private boolean getStackActive(Level level, BlockPos pos) {
        BlockPos top = findTopBlock(level, pos);
        BlockEntity be = level.getBlockEntity(top);
        if (be instanceof SmokeVentBlockEntity ventBE) {
            return ventBE.isActive();
        }
        return true;
    }

    private void applyActiveToStack(Level level, BlockPos pos, boolean active) {
        BlockPos bottom = findBottomBlock(level, pos);
        BlockPos current = bottom;
        while (level.getBlockState(current).getBlock() instanceof SmokeVentBlock) {
            BlockEntity be = level.getBlockEntity(current);
            if (be instanceof SmokeVentBlockEntity ventBE) {
                ventBE.setActive(active);
            }
            current = current.above();
        }
    }

    /** A newly placed vent takes over the on/off state of the stack it joins; the part above holds the top. */
    private void adoptStackActive(Level level, BlockPos pos) {
        for (BlockPos neighbor : new BlockPos[]{pos.above(), pos.below()}) {
            if (level.getBlockState(neighbor).getBlock() instanceof SmokeVentBlock
                    && level.getBlockEntity(neighbor) instanceof SmokeVentBlockEntity joined) {
                applyActiveToStack(level, pos, joined.isActive());
                break;
            }
        }
        adoptStackColor(level, pos);
    }

    private void adoptStackColor(Level level, BlockPos pos) {
        for (BlockPos neighbor : new BlockPos[]{pos.above(), pos.below()}) {
            if (level.getBlockState(neighbor).getBlock() instanceof SmokeVentBlock
                    && level.getBlockEntity(neighbor) instanceof SmokeVentBlockEntity joined
                    && joined.getSmokeColor() != null) {
                applyColorToStack(level, pos, joined.getSmokeColor());
                return;
            }
        }
    }

    private void updateStackOutput(Level level, BlockPos pos) {
        BlockPos current = findBottomBlock(level, pos);
        while (level.getBlockState(current).getBlock() instanceof SmokeVentBlock) {
            level.updateNeighbourForOutputSignal(current, this);
            current = current.above();
        }
    }

    private void applyColorToStack(Level level, BlockPos pos, String color) {
        BlockPos bottom = findBottomBlock(level, pos);
        BlockPos current = bottom;
        while (level.getBlockState(current).getBlock() instanceof SmokeVentBlock) {
            BlockEntity be = level.getBlockEntity(current);
            if (be instanceof SmokeVentBlockEntity ventBE) {
                ventBE.setSmokeColor(color);
            }
            current = current.above();
        }
    }

    private BlockPos findTopBlock(Level level, BlockPos pos) {
        BlockPos current = pos;
        while (level.getBlockState(current.above()).getBlock() instanceof SmokeVentBlock) {
            current = current.above();
        }
        return current;
    }

    private BlockPos findBottomBlock(Level level, BlockPos pos) {
        BlockPos current = pos;
        while (level.getBlockState(current.below()).getBlock() instanceof SmokeVentBlock) {
            current = current.below();
        }
        return current;
    }

    private Map.Entry<String, String> getDyeColorAndName(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;

        DyeColor color = com.kingodogo.buildscape.platform.Services.PLATFORM.getDyeColor(stack);
        if (color == null) return null;

        // Reference smoke colours: fixed per dye, not the vanilla firework colours.
        return switch (color) {
            case WHITE -> Map.entry("#E8FEFD", "White");
            case ORANGE -> Map.entry("#FF5C00", "Orange");
            case MAGENTA -> Map.entry("#FF00FF", "Magenta");
            case LIGHT_BLUE -> Map.entry("#3CDFFF", "Light Blue");
            case YELLOW -> Map.entry("#FFFF00", "Yellow");
            case LIME -> Map.entry("#BFFE00", "Lime");
            case PINK -> Map.entry("#F686B7", "Pink");
            case GRAY -> Map.entry("#232526", "Gray");
            case LIGHT_GRAY -> Map.entry("#B1B8C5", "Light Gray");
            case CYAN -> Map.entry("#00FFFF", "Cyan");
            case PURPLE -> Map.entry("#AB87FF", "Purple");
            case BLUE -> Map.entry("#1919EA", "Blue");
            case BROWN -> Map.entry("#411900", "Brown");
            case GREEN -> Map.entry("#39FF14", "Green");
            case RED -> Map.entry("#FF0000", "Red");
            case BLACK -> Map.entry("#07010C", "Black");
        };
    }
}
