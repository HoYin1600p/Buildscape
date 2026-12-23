package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.AbstractMap;
import java.util.List;
import java.util.Map;
public class PillarBlock extends Block implements EntityBlock, SimpleWaterloggedBlock, ICommonInteractable, ICommonNeighborAware, ICommonRemoval, ICommonShapeUpdate {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final EnumProperty<PillarPart> PART = EnumProperty.create("part", PillarPart.class);

    private static final ThreadLocal<Float> PLACING_PLAYER_YAW = new ThreadLocal<>();

    private static final VoxelShape SHAPE_SINGLE = Shapes.or(
            Block.box(2, 0, 2, 14, 2, 14),
            Block.box(3, 2, 3, 13, 14, 13),
            Block.box(0, 14, 0, 16, 16, 16)
    );
    private static final VoxelShape SHAPE_BOTTOM = Shapes.or(
            Block.box(2, 0, 2, 14, 2, 14),
            Block.box(3, 2, 3, 13, 16, 13)
    );
    private static final VoxelShape SHAPE_MIDDLE = Block.box(3, 0, 3, 13, 16, 13);
    private static final VoxelShape SHAPE_TOP = Shapes.or(
            Block.box(3, 0, 3, 13, 14, 13),
            Block.box(0, 14, 0, 16, 16, 16)
    );

    public PillarBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(PART, PillarPart.SINGLE)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (PillarBlockEntity.isStackablePillar(this) && player != null && !canJoinColumns(level, pos, player)) {
            if (!level.isClientSide()) {
                PLACING_PLAYER_YAW.remove();
            }
            return null;
        }
        BlockPos abovePos = pos.above();
        BlockPos belowPos = pos.below();
        BlockState above = level.isLoaded(abovePos) ? level.getBlockState(abovePos) : null;
        BlockState below = level.isLoaded(belowPos) ? level.getBlockState(belowPos) : null;

        boolean hasAbove = above != null && above.getBlock() instanceof PillarBlock && !(above.getBlock() instanceof AshenKingPillarBlock);
        boolean hasBelow = below != null && below.getBlock() instanceof PillarBlock && !(below.getBlock() instanceof AshenKingPillarBlock);

        if (!level.isClientSide()) {
            if (player != null) {
                float playerYaw = player.getYRot();
                float facingYaw = (playerYaw + 180.0f) % 360.0f;
                if (facingYaw < 0.0f) {
                    facingYaw += 360.0f;
                }
                PLACING_PLAYER_YAW.set(facingYaw);
            } else {
                PLACING_PLAYER_YAW.remove();
            }
        }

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

        FluidState fluidState = context.getLevel().getFluidState(pos);
        return this.defaultBlockState()
                .setValue(PART, part)
                .setValue(WATERLOGGED, fluidState.isSourceOfType(Fluids.WATER));
    }

    /**
     * A pillar placed here reshapes the columns it joins, moves or ejects their displayed items and merges their
     * records, so the player must be able to change every pillar in them.
     */
    public static boolean canJoinColumns(Level level, BlockPos pos, Player player) {
        for (Direction direction : new Direction[]{Direction.UP, Direction.DOWN}) {
            for (BlockPos p = pos.relative(direction); !level.isOutsideBuildHeight(p); p = p.relative(direction)) {
                if (!level.isLoaded(p)) return false;
                if (!PillarBlockEntity.isStackablePillar(level.getBlockState(p).getBlock())) break;
                if (!level.mayInteract(player, p)
                        || player instanceof ServerPlayer serverPlayer
                        && !Services.PLATFORM.canRotateBlock(serverPlayer, p)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);

        if (!level.isClientSide()) {
            Float storedYaw = null;
            if (!oldState.is(state.getBlock())) {
                storedYaw = PLACING_PLAYER_YAW.get();
                PLACING_PLAYER_YAW.remove();
                ejectNeighborDisplayItem(level, pos, state);
            }
            enforceSingleItemPerStack(level, pos);
            syncNewPillarWithStack(level, pos);

            if (storedYaw != null && level.getBlockEntity(pos) instanceof PillarBlockEntity pillarBE) {
                pillarBE.setFacingYaw(storedYaw);
            }

            BlockPos above = pos.above();
            BlockPos below = pos.below();
            if (level.getBlockState(above).getBlock() instanceof PillarBlock) {
                level.sendBlockUpdated(above, level.getBlockState(above), level.getBlockState(above), 3);
            }
            if (level.getBlockState(below).getBlock() instanceof PillarBlock) {
                level.sendBlockUpdated(below, level.getBlockState(below), level.getBlockState(below), 3);
            }
        }
    }

    private void syncNewPillarWithStack(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof PillarBlockEntity newPillarBE)
                || !PillarBlockEntity.isStackablePillar(level.getBlockState(pos).getBlock())) {
            return;
        }

        BlockPos bottom = findBottomBlock(level, pos);
        BlockPos top = findTopBlock(level, pos);
        if (bottom.equals(top)) return;

        // The part above takes priority, then the part below.
        List<PillarBlockEntity> others = new java.util.ArrayList<>();
        for (BlockPos p = pos.above(); p.getY() <= top.getY(); p = p.above()) {
            if (level.getBlockEntity(p) instanceof PillarBlockEntity part) others.add(part);
        }
        for (BlockPos p = pos.below(); p.getY() >= bottom.getY(); p = p.below()) {
            if (level.getBlockEntity(p) instanceof PillarBlockEntity part) others.add(part);
        }

        PillarIdManager manager = PillarIdManager.get(level);
        PillarBlockEntity colored = null;
        java.util.Set<String> ids = new java.util.LinkedHashSet<>();
        for (PillarBlockEntity part : others) {
            if (colored == null && part.hasCustomColors() && part.getPillarId() != null) colored = part;
            // Only records sitting in this column are merged; a copied ID may belong to a pillar elsewhere.
            if (manager.isRecordedInColumn(level, part.getPillarId(), pos, bottom.getY(), top.getY())) {
                ids.add(part.getPillarId());
            }
        }

        String survivorId = null;
        int best = -1;
        for (String id : ids) {
            PillarIdManager.PillarData data = manager.getPillarData(id);
            if (data == null) continue;
            int rank = data.hasColors() ? 2
                    : com.kingodogo.buildscape.network.UpdateConfigPacket.hasOverrides(data) ? 1 : 0;
            if (rank > best) {
                best = rank;
                survivorId = id;
            }
        }

        if (survivorId == null) {
            if (colored != null) newPillarBE.forceSetColors(colored.getParticleColors(), colored.getPillarId());
            return;
        }

        PillarIdManager.PillarData survivor = manager.getPillarData(survivorId);
        if (!survivor.hasColors() && colored != null) {
            for (String color : colored.getParticleColors()) survivor.addColor(color);
        }
        for (String id : ids) {
            if (!id.equals(survivorId)) manager.removePillarRecordOnly(id);
        }
        manager.movePillarPosition(level, survivor, survivor.getBlockPos(), bottom);
        newPillarBE.applyManagerDataToStack(survivor);
        if (level.getBlockEntity(top) instanceof PillarBlockEntity topPart) {
            ItemStack displayed = topPart.getDisplayedItem();
            manager.updateDisplayedItem(survivorId,
                    displayed.isEmpty() ? null : Services.PLATFORM.getItemId(displayed.getItem()).toString());
        }
    }

    @Override
    public void onBlockRemoved(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide()) return;
        if (level.getBlockEntity(pos) instanceof PillarBlockEntity droppingBE && droppingBE.hasDisplayItem()) {
            ItemStack displayed = droppingBE.getDisplayedItem().copy();
            if (!displayed.isEmpty()) {
                ItemEntity itemEntity = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, displayed);
                itemEntity.setDefaultPickUpDelay();
                level.addFreshEntity(itemEntity);
            }
        }

        BlockEntity be = level.getBlockEntity(pos);
        String pillarIdToPreserve = null;
        List<String> colorsToPreserve = null;
        if (be instanceof PillarBlockEntity pillarBE) {
            pillarIdToPreserve = pillarBE.getPillarId();
            colorsToPreserve = pillarBE.getParticleColors();
            pillarBE.clearLocalStateOnly();
        }

        List<BlockPos> lower = new java.util.ArrayList<>();
        List<BlockPos> upper = new java.util.ArrayList<>();
        if (PillarBlockEntity.isStackablePillar(state.getBlock())) {
            for (BlockPos p = pos.below(); PillarBlockEntity.isStackablePillar(level.getBlockState(p).getBlock()); p = p.below()) {
                lower.add(0, p);
            }
            for (BlockPos p = pos.above(); PillarBlockEntity.isStackablePillar(level.getBlockState(p).getBlock()); p = p.above()) {
                upper.add(p);
            }
        }
        int minY = pos.getY() - lower.size();
        int maxY = pos.getY() + upper.size();

        PillarIdManager manager = PillarIdManager.get(level);
        boolean hasId = pillarIdToPreserve != null && !pillarIdToPreserve.isEmpty();
        boolean hasColors = colorsToPreserve != null && !colorsToPreserve.isEmpty();
        boolean ownsRecord = hasId && manager.isRecordedInColumn(level, pillarIdToPreserve, pos, minY, maxY);
        List<BlockPos> kept = lower.isEmpty() ? upper : lower;

        if (!kept.isEmpty()) {
            boolean idUsedByRemaining = false;
            for (BlockPos current : kept) {
                if (level.getBlockEntity(current) instanceof PillarBlockEntity part) {
                    if (hasId && hasColors) {
                        part.forceSetColors(colorsToPreserve, pillarIdToPreserve);
                    }
                    if (hasId && pillarIdToPreserve.equals(part.getPillarId())) {
                        idUsedByRemaining = true;
                    }
                }
            }
            if (ownsRecord) {
                if (idUsedByRemaining) {
                    PillarIdManager.PillarData data = manager.getPillarData(pillarIdToPreserve);
                    if (data != null) {
                        manager.movePillarPosition(level, data, data.getBlockPos(), kept.get(0));
                    }
                } else {
                    manager.removePillarRecordOnly(pillarIdToPreserve);
                }
            }
            // Breaking a middle block leaves two stacks, which must not keep sharing one ID.
            // A foreign or stale ID must not be cloned onto the upper stack.
            if (ownsRecord && !lower.isEmpty() && !upper.isEmpty()) {
                String upperId = manager.splitPillarRecord(level, pillarIdToPreserve, upper);
                for (BlockPos current : upper) {
                    if (upperId != null && level.getBlockEntity(current) instanceof PillarBlockEntity part) {
                        if (hasColors) {
                            part.forceSetColors(colorsToPreserve, upperId);
                        } else {
                            part.setPillarId(upperId);
                            level.sendBlockUpdated(current, level.getBlockState(current), level.getBlockState(current), 3);
                        }
                    }
                }
            }
            manager.removePillarPositionOnly(level, pos);
            recordSegmentDisplay(level, manager, lower);
            recordSegmentDisplay(level, manager, upper);
        } else {
            if (ownsRecord) {
                manager.removePillar(pillarIdToPreserve);
            }
            PillarIdManager.PillarData indexed = manager.getPillarDataByPosition(level, pos);
            if (indexed != null && manager.isRecordedInColumn(level, indexed.id, pos, minY, maxY)) {
                manager.removePillarByPosition(level, pos);
            } else {
                manager.removePillarPositionOnly(level, pos);
            }
        }

        BlockPos above = pos.above();
        BlockPos below = pos.below();
        BlockState aboveState = level.getBlockState(above);
        BlockState belowState = level.getBlockState(below);
        if (aboveState.getBlock() instanceof PillarBlock) {
            level.sendBlockUpdated(above, aboveState, aboveState, 3);
        }
        if (belowState.getBlock() instanceof PillarBlock) {
            level.sendBlockUpdated(below, belowState, belowState, 3);
        }
    }

    /** The record of a remaining segment (bottom first) shows what that segment's top block still holds. */
    private static void recordSegmentDisplay(Level level, PillarIdManager manager, List<BlockPos> segment) {
        if (segment.isEmpty()) return;
        PillarIdManager.PillarData data = manager.getPillarDataByPosition(level, segment.get(0));
        if (data != null && level.getBlockEntity(segment.get(segment.size() - 1)) instanceof PillarBlockEntity top) {
            ItemStack displayed = top.getDisplayedItem();
            manager.updateDisplayedItem(data.id,
                    displayed.isEmpty() ? null : Services.PLATFORM.getItemId(displayed.getItem()).toString());
        }
    }

    @Override
    public void onNeighborUpdate(Level level, BlockPos pos, BlockState state, Block block, BlockPos fromPos, boolean isMoving) {
        if (!level.isClientSide()) {
            BlockState below = level.getBlockState(pos.below());
            BlockState above = level.getBlockState(pos.above());
            boolean hasAbove = above.getBlock() instanceof PillarBlock && !(above.getBlock() instanceof AshenKingPillarBlock);
            boolean hasBelow = below.getBlock() instanceof PillarBlock && !(below.getBlock() instanceof AshenKingPillarBlock);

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

            if (state.getValue(PART) != newPart) {
                level.setBlock(pos, state.setValue(PART, newPart), 3);
            }

            enforceSingleItemPerStack(level, pos);
        }
    }

    @Override
    public BlockState onUpdateShape(BlockState state, Direction direction, BlockState neighborState, LevelReader level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.UP || direction == Direction.DOWN) {
            // The shape-update argument is authoritative, including during replacement/removal.
            BlockState below = direction == Direction.DOWN ? neighborState : level.getBlockState(pos.below());
            BlockState above = direction == Direction.UP ? neighborState : level.getBlockState(pos.above());
            boolean hasAbove = above.getBlock() instanceof PillarBlock && !(above.getBlock() instanceof AshenKingPillarBlock);
            boolean hasBelow = below.getBlock() instanceof PillarBlock && !(below.getBlock() instanceof AshenKingPillarBlock);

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
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            adoptPlacedColumnRecord(level, pos);

            CompoundTag customTag = Services.PLATFORM.getCustomData(stack, false);
            if (customTag != null && level.getBlockEntity(pos) instanceof PillarBlockEntity pillarBE) {
                String itemName = Services.PLATFORM.getTagString(customTag, "ITEM", null);
                if (itemName != null && !itemName.isEmpty()) {
                    CommonId itemId = CommonId.tryParse(itemName);
                    Item item = itemId == null ? null : Services.PLATFORM.getItem(itemId);
                    if (item != null && item != Items.AIR) {
                        pillarBE.setDisplayedItem(new ItemStack(item));
                    }
                }
                String pattern = Services.PLATFORM.getTagString(customTag, "PATTERN", null);
                if (pattern != null && !pattern.isEmpty()) {
                    pillarBE.setParticlePattern(pattern);
                }
                pillarBE.setChanged();
                level.sendBlockUpdated(pos, state, state, 3);
            }
        }
    }

    /**
     * A Ctrl+picked stack restores its source pillar's ID and colors after onPlace has already joined the column.
     * The column's record owns the block; a record with nothing of its own takes the stack's appearance.
     */
    private static void adoptPlacedColumnRecord(Level level, BlockPos pos) {
        PillarIdManager manager = PillarIdManager.get(level);
        PillarIdManager.PillarData data = manager.getOrCreatePillarData(level, pos);
        if (!(level.getBlockEntity(pos) instanceof PillarBlockEntity placed) || data.id.equals(placed.getPillarId())) {
            return;
        }
        if (!com.kingodogo.buildscape.network.UpdateConfigPacket.hasOverrides(data)) {
            String savedType = data.pillarType;
            Float savedYaw = data.itemYaw;
            boolean isRootPos = pos.equals(data.getBlockPos());
            manager.syncPatternSettingsFromNBT(placed, data);
            if (!isRootPos) {
                data.pillarType = savedType;
                data.itemYaw = savedYaw;
            }
            if (placed.hasCustomColors()) {
                for (String color : placed.getParticleColors()) data.addColor(color);
            }
            manager.requestSave();
        }
        placed.applyManagerDataToStack(data);
    }

    private static void ejectNeighborDisplayItem(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof AshenKingPillarBlock) return;
        PillarPart part = state.getValue(PART);
        BlockPos neighborPos;
        if (part == PillarPart.TOP) {
            neighborPos = pos.below();
        } else if (part == PillarPart.BOTTOM) {
            neighborPos = pos.above();
        } else {
            return;
        }

        if (!level.isLoaded(neighborPos) || level.getBlockState(neighborPos).getBlock() instanceof AshenKingPillarBlock) {
            return;
        }

        if (level.getBlockEntity(neighborPos) instanceof PillarBlockEntity be && be.hasDisplayItem()) {
            ItemStack item = be.getDisplayedItem().copy();
            be.setDisplayedItem(ItemStack.EMPTY);
            ItemEntity itemEntity = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, item);
            itemEntity.setDefaultPickUpDelay();
            level.addFreshEntity(itemEntity);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PART)) {
            case SINGLE -> SHAPE_SINGLE;
            case BOTTOM -> SHAPE_BOTTOM;
            case MIDDLE -> SHAPE_MIDDLE;
            case TOP -> SHAPE_TOP;
        };
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PillarBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return type == ModBlockEntities.PILLAR_TYPE
                    ? (lvl, pos, st, be) -> PillarBlockEntity.clientTick(lvl, pos, st, (PillarBlockEntity) be)
                    : null;
        }
        return type == ModBlockEntities.PILLAR_TYPE
                ? (lvl, pos, st, be) -> PillarBlockEntity.serverTick(lvl, pos, st, (PillarBlockEntity) be)
                : null;
    }

    @Override
    public InteractionResult onInteract(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack heldItem = player.getItemInHand(hand);
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof PillarBlockEntity pillarBE) || !player.mayBuild()) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            if (!heldItem.isEmpty() && getDyeColorAndName(heldItem) != null
                    && stackHasAnyItem(level, pos) && !pillarBE.canAddMoreColors()) {
                return InteractionResult.CONSUME;
            }
            return wouldInteract(level, pos, pillarBE, player, heldItem)
                    ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        if (!heldItem.isEmpty()) {
            Map.Entry<String, String> dyeInfo = getDyeColorAndName(heldItem);
            if (dyeInfo != null) {
                if (stackHasAnyItem(level, pos)) {
                    String dyeColor = dyeInfo.getKey();
                    String dyeName = dyeInfo.getValue();

                    if (!pillarBE.canAddMoreColors()) {
                        Services.PLATFORM.sendActionBarMessage(
                                player,
                                ComponentHelper.literal("Pillar already has " + PillarBlockEntity.MAX_DYE_COLORS + " colors! Break and replace to reset.")
                                        .withStyle(ChatFormatting.RED)
                        );
                        return InteractionResult.CONSUME;
                    }

                    if (!canModifyColumn(level, pos, player)) {
                        return InteractionResult.CONSUME;
                    }

                    boolean added = pillarBE.addParticleColor(dyeColor);
                    if (!added) {
                        return InteractionResult.PASS;
                    }

                    if (!player.getAbilities().instabuild) {
                        heldItem.shrink(1);
                    }

                    Services.PLATFORM.playDyeUse(level, pos);

                    String pillarId = pillarBE.getPillarId();
                    int colorCount = pillarBE.getDyeColorCount();
                    String progressText = " (" + colorCount + "/" + PillarBlockEntity.MAX_DYE_COLORS + ")";
                    Component message;
                    if (pillarId != null) {
                        message = ComponentHelper.literal("[" + pillarId + "] Dyed " + dyeName + progressText);
                    } else {
                        message = ComponentHelper.literal("Pillar Dyed " + dyeName + progressText);
                    }

                    Services.PLATFORM.sendActionBarMessage(player, message);
                    return InteractionResult.SUCCESS;
                }
            }
        }

        if (!heldItem.isEmpty() && heldItem.getItem() instanceof com.kingodogo.buildscape.item.WrenchItem) {
            InteractionResult wrenchResult = handleWrenchInteract(level, pos, pillarBE, player);
            if (wrenchResult != null) {
                return wrenchResult;
            }
        }

        if (player.isShiftKeyDown()) {
            if (!canModifyColumn(level, pos, player)) {
                return InteractionResult.CONSUME;
            }
            pillarBE.cycleParticlePattern();
            String pattern = pillarBE.getParticlePattern();
            if (pattern == null) {
                pattern = "default";
            }
            ChatFormatting color = getPatternColor(pattern);
            Services.PLATFORM.sendActionBarMessage(
                    player,
                    ComponentHelper.literal(pattern).withStyle(color)
            );
            Services.PLATFORM.playButtonClick(level, pos);
            return InteractionResult.SUCCESS;
        }

        BlockPos topBlockPos = findTopBlock(level, pos);
        if (!topBlockPos.equals(pos)) {
            return handleTopBlockInteract(level, pos, topBlockPos, player, hand, heldItem);
        }

        if (heldItem.isEmpty()) {
            InteractionResult retrieved = tryRetrieveOrDropItem(pillarBE, level, pos, pos, player);
            if (retrieved != null) {
                return retrieved;
            }
        }

        return handleItemInteraction(pillarBE, level, pos, player, hand);
    }

    /** Dye and pattern changes rewrite the whole stack, which can reach past a protection boundary. */
    private boolean canModifyColumn(Level level, BlockPos pos, Player player) {
        int topY = findTopBlock(level, pos).getY();
        for (BlockPos p = findBottomBlock(level, pos); p.getY() <= topY; p = p.above()) {
            if (!level.isLoaded(p) || !level.mayInteract(player, p)
                    || (!p.equals(pos) && player instanceof ServerPlayer serverPlayer
                            && !Services.PLATFORM.canRotateBlock(serverPlayer, p))) {
                return false;
            }
        }
        return true;
    }

    private boolean canModifyTargetBlock(Level level, BlockPos targetPos, BlockPos originPos, Player player) {
        return level.isLoaded(targetPos)
                && level.mayInteract(player, targetPos)
                && (targetPos.equals(originPos)
                        || !(player instanceof ServerPlayer serverPlayer)
                        || com.kingodogo.buildscape.platform.Services.PLATFORM.canRotateBlock(serverPlayer, targetPos));
    }

    private InteractionResult handleWrenchInteract(Level level, BlockPos pos, PillarBlockEntity pillarBE, Player player) {
        BlockPos targetPos = findTopBlock(level, pos);
        if (!canModifyTargetBlock(level, targetPos, pos, player)) {
            return InteractionResult.CONSUME;
        }
        BlockEntity targetEntity = level.getBlockEntity(targetPos);
        PillarBlockEntity targetBE = (targetEntity instanceof PillarBlockEntity topBE && topBE.hasDisplayItem())
                ? topBE
                : pillarBE;
        ItemStack displayed = targetBE.getDisplayedItem();
        if (!displayed.isEmpty() && Services.PLATFORM.isSpawnEgg(displayed)) {
            targetBE.rotateFacing();
            float facingYaw = targetBE.getFacingYaw();
            String direction = getDirectionName(facingYaw);
            Services.PLATFORM.sendActionBarMessage(
                    player,
                    ComponentHelper.literal("Mob facing: " + direction).withStyle(ChatFormatting.GREEN)
            );
            Services.PLATFORM.playButtonClick(level, pos);
            return InteractionResult.SUCCESS;
        }
        return null;
    }

    private InteractionResult handleTopBlockInteract(Level level, BlockPos pos, BlockPos topBlockPos,
            Player player, InteractionHand hand, ItemStack heldItem) {
        if (!canModifyTargetBlock(level, topBlockPos, pos, player)) {
            return InteractionResult.CONSUME;
        }
        BlockEntity topEntity = level.getBlockEntity(topBlockPos);
        if (topEntity instanceof PillarBlockEntity topPillarBE) {
            if (heldItem.isEmpty()) {
                InteractionResult retrieved = tryRetrieveOrDropItem(topPillarBE, level, topBlockPos, pos, player);
                if (retrieved != null) {
                    return retrieved;
                }
            }
            return handleItemInteraction(topPillarBE, level, topBlockPos, player, hand);
        }
        return InteractionResult.PASS;
    }

    private InteractionResult tryRetrieveOrDropItem(PillarBlockEntity targetBE, Level level,
            BlockPos targetPos, BlockPos dropPos, Player player) {
        if (!targetBE.hasDisplayItem()) {
            return null;
        }
        ItemStack displayedItem = targetBE.getDisplayedItem();
        if (displayedItem.isEmpty()) {
            return null;
        }
        if (com.kingodogo.buildscape.rewards.PlayerUnlockManager.refuseLockedRetrieval(player, displayedItem)) {
            return InteractionResult.CONSUME;
        }
        targetBE.setDisplayedItem(ItemStack.EMPTY);
        BlockState targetState = level.getBlockState(targetPos);
        level.sendBlockUpdated(targetPos, targetState, targetState, 3);
        ItemEntity itemEntity = new ItemEntity(level, dropPos.getX() + 0.5D, dropPos.getY() + 1.0D,
                dropPos.getZ() + 0.5D, displayedItem.copy());
        itemEntity.setDefaultPickUpDelay();
        level.addFreshEntity(itemEntity);
        Services.PLATFORM.playItemFrameRemove(level, dropPos);
        return InteractionResult.SUCCESS;
    }

    /** Client mirror of the server branches in onInteract: true when the server would act on the click. */
    private boolean wouldInteract(Level level, BlockPos pos, PillarBlockEntity pillarBE, Player player, ItemStack heldItem) {
        if (player.isShiftKeyDown()) return true;
        if (!heldItem.isEmpty()) {
            if (getDyeColorAndName(heldItem) != null && stackHasAnyItem(level, pos) && pillarBE.canAddMoreColors()) return true;
            if (heldItem.getItem() instanceof com.kingodogo.buildscape.item.WrenchItem) {
                PillarBlockEntity target = level.getBlockEntity(findTopBlock(level, pos)) instanceof PillarBlockEntity top
                        && top.hasDisplayItem() ? top : pillarBE;
                ItemStack displayed = target.getDisplayedItem();
                if (!displayed.isEmpty() && Services.PLATFORM.isSpawnEgg(displayed)) return true;
            }
        }
        if (!(level.getBlockEntity(findTopBlock(level, pos)) instanceof PillarBlockEntity topBE)) return false;
        return heldItem.isEmpty() ? topBE.hasDisplayItem() : !stackHasAnyItem(level, pos);
    }

    private InteractionResult handleItemInteraction(PillarBlockEntity be, Level level, BlockPos pos, Player player, InteractionHand hand) {
        ItemStack heldItem = player.getItemInHand(hand);

        if (!heldItem.isEmpty() && stackHasAnyItem(level, pos)) {
            return InteractionResult.PASS;
        }

        if (!heldItem.isEmpty()) {
            ItemStack displayItem = heldItem.copy();
            displayItem.setCount(1);

            float playerYaw = player.getYRot();
            float facingYaw = (playerYaw + 180.0f) % 360.0f;
            if (facingYaw < 0.0f) {
                facingYaw += 360.0f;
            }
            be.setDisplayedItem(displayItem, facingYaw);

            if (player instanceof ServerPlayer serverPlayer) {
                Services.PLATFORM.awardAdvancement(serverPlayer, new CommonId("buildscape", "pedestal"), "insert_item");
                com.kingodogo.buildscape.event.AdvancementMilestoneLogic.onPillarItemInserted(serverPlayer);
            }

            if (!player.getAbilities().instabuild) {
                heldItem.shrink(1);
            }

            enforceSingleItemPerStack(level, pos);
            Services.PLATFORM.playItemFrameAdd(level, pos);
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    private boolean stackHasAnyItem(Level level, BlockPos pos) {
        if (!PillarBlockEntity.isStackablePillar(level.getBlockState(pos).getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            return be instanceof PillarBlockEntity pillarBE && pillarBE.hasDisplayItem();
        }
        BlockPos bottom = findBottomBlock(level, pos);
        BlockPos current = bottom;
        while (PillarBlockEntity.isStackablePillar(level.getBlockState(current).getBlock())) {
            BlockEntity be = level.getBlockEntity(current);
            if (be instanceof PillarBlockEntity pillarBE && pillarBE.hasDisplayItem()) {
                return true;
            }
            current = current.above();
        }
        return false;
    }

    public void reconcileStackDisplays(Level level, BlockPos pos) {
        enforceSingleItemPerStack(level, pos);
    }

    private void enforceSingleItemPerStack(Level level, BlockPos anyPosInStack) {
        if (level.isClientSide()) return;
        if (!PillarBlockEntity.isStackablePillar(level.getBlockState(anyPosInStack).getBlock())) return;
        BlockPos top = findTopBlock(level, anyPosInStack);
        BlockPos bottom = findBottomBlock(level, anyPosInStack);
        if (!(level.getBlockEntity(top) instanceof PillarBlockEntity topBE)) return;
        ItemStack retained = topBE.getDisplayedItem().copy();
        boolean movedUp = false;
        BlockPos current = bottom;
        while (PillarBlockEntity.isStackablePillar(level.getBlockState(current).getBlock())) {
            if (!current.equals(top) && level.getBlockEntity(current) instanceof PillarBlockEntity pillarBE
                    && pillarBE.hasDisplayItem()) {
                ItemStack displaced = pillarBE.getDisplayedItem().copy();
                pillarBE.setDisplayedItem(ItemStack.EMPTY);
                if (retained.isEmpty()) {
                    retained = displaced;
                    movedUp = true;
                } else {
                    net.minecraft.world.Containers.dropItemStack(level, current.getX() + 0.5, current.getY() + 0.5, current.getZ() + 0.5, displaced);
                }
            }
            current = current.above();
        }
        if (movedUp) {
            topBE.setDisplayedItem(retained);
        }
    }

    private BlockPos findBottomBlock(Level level, BlockPos pos) {
        BlockPos current = pos;
        if (level.getBlockState(pos).getBlock() instanceof AshenKingPillarBlock) return pos;
        while (level.getBlockState(current.below()).getBlock() instanceof PillarBlock &&
                !(level.getBlockState(current.below()).getBlock() instanceof AshenKingPillarBlock)) {
            current = current.below();
        }
        return current;
    }

    private BlockPos findTopBlock(Level level, BlockPos pos) {
        BlockPos current = pos;
        if (level.getBlockState(pos).getBlock() instanceof AshenKingPillarBlock) return pos;
        while (level.getBlockState(current.above()).getBlock() instanceof PillarBlock &&
                !(level.getBlockState(current.above()).getBlock() instanceof AshenKingPillarBlock)) {
            current = current.above();
        }
        return current;
    }
    public static Map.Entry<String, String> getDyeColorAndName(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }

        net.minecraft.world.item.DyeColor dye = Services.PLATFORM.getDyeColor(stack);
        if (dye == null) {
            return null;
        }

        return switch (dye) {
            case WHITE -> new AbstractMap.SimpleEntry<>("#E8FEFD", "White");
            case ORANGE -> new AbstractMap.SimpleEntry<>("#FF5C00", "Orange");
            case MAGENTA -> new AbstractMap.SimpleEntry<>("#FF00FF", "Magenta");
            case LIGHT_BLUE -> new AbstractMap.SimpleEntry<>("#3CDFFF", "Light Blue");
            case YELLOW -> new AbstractMap.SimpleEntry<>("#FFFF00", "Yellow");
            case LIME -> new AbstractMap.SimpleEntry<>("#BFFE00", "Lime");
            case PINK -> new AbstractMap.SimpleEntry<>("#F686B7", "Pink");
            case GRAY -> new AbstractMap.SimpleEntry<>("#232526", "Gray");
            case LIGHT_GRAY -> new AbstractMap.SimpleEntry<>("#B1B8C5", "Light Gray");
            case CYAN -> new AbstractMap.SimpleEntry<>("#00FFFF", "Cyan");
            case PURPLE -> new AbstractMap.SimpleEntry<>("#AB87FF", "Purple");
            case BLUE -> new AbstractMap.SimpleEntry<>("#1919EA", "Blue");
            case BROWN -> new AbstractMap.SimpleEntry<>("#411900", "Brown");
            case GREEN -> new AbstractMap.SimpleEntry<>("#39FF14", "Green");
            case RED -> new AbstractMap.SimpleEntry<>("#FF0000", "Red");
            case BLACK -> new AbstractMap.SimpleEntry<>("#07010C", "Black");
        };
    }

    private static String getDirectionName(float yaw) {
        yaw = yaw % 360.0f;
        if (yaw < 0.0f) {
            yaw += 360.0f;
        }

        if (yaw >= 315.0f || yaw < 45.0f) {
            return "South";
        } else if (yaw >= 45.0f && yaw < 135.0f) {
            return "West";
        } else if (yaw >= 135.0f && yaw < 225.0f) {
            return "North";
        } else {
            return "East";
        }
    }

    private static ChatFormatting getPatternColor(String pattern) {
        if (pattern == null) {
            return ChatFormatting.WHITE;
        }

        return switch (pattern) {
            case "default" -> ChatFormatting.WHITE;
            case "beam" -> ChatFormatting.AQUA;
            case "spiral" -> ChatFormatting.LIGHT_PURPLE;
            case "fountain" -> ChatFormatting.BLUE;
            case "pulse" -> ChatFormatting.RED;
            case "ring" -> ChatFormatting.GOLD;
            case "burst" -> ChatFormatting.YELLOW;
            default -> ChatFormatting.GRAY;
        };
    }


    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return false;
    }
}
