package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.block.hollow.HollowLogDisplayHandler;
import com.kingodogo.buildscape.pipe.transport.HollowPipeTransportManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;
public class HollowLogBlock extends RotatedPillarBlock implements EntityBlock, SimpleWaterloggedBlock, ICommonNeighborAware, ICommonInteractable, ICommonPlayerDestroy {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Shared with HollowPipeBlock: property lookups are by instance, and the shared fluid code reads this one on logs too. */
    public static final BooleanProperty LAVA_LOGGED = HollowPipeBlock.LAVA_LOGGED;
    public static final BooleanProperty HAS_GLASS_NEG = BooleanProperty.create("glass_neg");
    public static final BooleanProperty HAS_GLASS_POS = BooleanProperty.create("glass_pos");
    public static final BooleanProperty HAS_DECORATION = BooleanProperty.create("decoration");
    /** Toggled when a transform swaps the ends of a double-glazed log, which the two glass flags cannot show. */
    public static final BooleanProperty GLASS_FLIPPED = BooleanProperty.create("glass_flipped");

    private static final VoxelShape Y_SHAPE = Shapes.join(
            Shapes.block(),
            Block.box(2, 0, 2, 14, 16, 14),
            BooleanOp.ONLY_FIRST
    );
    private static final VoxelShape X_SHAPE = Shapes.join(
            Shapes.block(),
            Block.box(0, 2, 2, 16, 14, 14),
            BooleanOp.ONLY_FIRST
    );
    private static final VoxelShape Z_SHAPE = Shapes.join(
            Shapes.block(),
            Block.box(2, 2, 0, 14, 14, 16),
            BooleanOp.ONLY_FIRST
    );

    public HollowLogBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(AXIS, Direction.Axis.Y)
                .setValue(WATERLOGGED, false)
                .setValue(LAVA_LOGGED, false)
                .setValue(HAS_GLASS_NEG, false)
                .setValue(HAS_GLASS_POS, false)
                .setValue(HAS_DECORATION, false)
                .setValue(GLASS_FLIPPED, false));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HollowLogBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return type == ModBlockEntities.HOLLOW_LOG_TYPE
                ? (lvl, pos, st, be) -> HollowLogBlockEntity.serverTick(lvl, pos, st, (HollowLogBlockEntity) be)
                : null;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entityContext) {
            Entity entity = entityContext.getEntity();
            if (entity instanceof LivingEntity living) {
                if (isHollowLogHolding(living.getMainHandItem()) || isHollowLogHolding(living.getOffhandItem())
                        || isValidDecorationHolding(living.getMainHandItem(), state.getValue(AXIS), state)
                        || isValidDecorationHolding(living.getOffhandItem(), state.getValue(AXIS), state)) {
                    return Shapes.block();
                }
            }
        }
        return getActualShape(state);
    }

    public static boolean isOpenEnd(BlockState state, Direction dir) {
        if (dir == null || !(state.getBlock() instanceof HollowLogBlock)) return false;
        Direction.Axis axis = state.getValue(AXIS);
        if (dir.getAxis() != axis) return false;
        boolean isNeg = (dir == Direction.WEST || dir == Direction.NORTH || dir == Direction.DOWN);
        return isNeg ? !state.getValue(HAS_GLASS_NEG) : !state.getValue(HAS_GLASS_POS);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getActualShape(state);
    }

    private VoxelShape getActualShape(BlockState state) {
        Direction.Axis axis = state.getValue(AXIS);
        VoxelShape base = switch (axis) {
            case X -> X_SHAPE;
            case Z -> Z_SHAPE;
            default -> Y_SHAPE;
        };
        if (state.getValue(HAS_GLASS_NEG)) {
            base = Shapes.or(base, getGlassShape(axis, false));
        }
        if (state.getValue(HAS_GLASS_POS)) {
            base = Shapes.or(base, getGlassShape(axis, true));
        }
        if (state.getValue(HAS_DECORATION)) {
            base = Shapes.or(base, Block.box(2, 2, 2, 14, 14, 14));
        }
        return base;
    }

    private VoxelShape getGlassShape(Direction.Axis axis, boolean isPos) {
        return switch (axis) {
            case X -> isPos ? Block.box(14, 0, 0, 16, 16, 16) : Block.box(0, 0, 0, 2, 16, 16);
            case Z -> isPos ? Block.box(0, 0, 14, 16, 16, 16) : Block.box(0, 0, 0, 16, 16, 2);
            default -> isPos ? Block.box(0, 14, 0, 16, 16, 16) : Block.box(0, 0, 0, 16, 2, 16);
        };
    }

    private static boolean isHollowLogHolding(ItemStack stack) {
        if (stack != null && !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem) {
            Block block = blockItem.getBlock();
            return block instanceof HollowLogBlock || block instanceof HollowPipeBlock;
        }
        return false;
    }

    private static boolean isValidDecorationHolding(ItemStack stack, Direction.Axis axis, BlockState logState) {
        if (stack == null || stack.isEmpty()) return false;
        Item item = stack.getItem();

        boolean hasGlassNeg = logState.getValue(HAS_GLASS_NEG);
        boolean isPotAllowed = isPotAllowed(axis, hasGlassNeg);
        boolean hasDecoration = logState.getValue(HAS_DECORATION);

        if (item == Items.FLOWER_POT && isPotAllowed && !hasDecoration) return true;
        if (isFullGlassBlock(stack)) return true;
        if (HollowLogDisplayHandler.isCompatibleDisplayItem(stack) && isPotAllowed && !hasDecoration) return true;

        if (hasDecoration) {
            return getPottedBlockState(item) != null
                    || Services.PLATFORM.isArmor(stack)
                    || Services.PLATFORM.isElytra(stack)
                    || item == Items.SHEARS
                    || stack.getItem() instanceof com.kingodogo.buildscape.item.WrenchItem
                    || item == Items.GLOW_INK_SAC
                    || item == Items.FEATHER;
        }

        if (item instanceof BlockItem blockItem) {
            Block block = blockItem.getBlock();
            return HollowLogDisplayHandler.isCompatibleDecorationBlock(block)
                    && (isPotAllowed || isValidFullBlockDecoration(block));
        }
        return false;
    }

    public static boolean tryRemoveArmorStandOnLeftClick(Level level, BlockPos pos, Player player) {
        if (level == null || pos == null || player == null || !player.isShiftKeyDown() || !player.mayBuild()) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof HollowLogBlock)) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof HollowLogBlockEntity hollowBe)
                || !hollowBe.getArmorStandData().isPresent()) {
            return false;
        }
        if (!level.isClientSide()) {
            if (player instanceof net.minecraft.server.level.ServerPlayer sp
                    && !Services.PLATFORM.canPlayerBreakBlock(sp, pos)) {
                return false;
            }
            List<ItemStack> drops = hollowBe.getArmorStandData().getDrops();
            // Still handled, so the click does not fall through to breaking the log and spilling the reward.
            if (refusesLockedRetrieval(player, drops)) return true;
            hollowBe.getArmorStandData().clear();
            for (ItemStack drop : drops) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
            }
            hollowBe.getRenderConfig().reset();
            hollowBe.syncDecorationChange();
            if (state.hasProperty(HAS_DECORATION) && state.getValue(HAS_DECORATION)) {
                level.setBlock(pos, state.setValue(HAS_DECORATION, false), 3);
            }
            Services.PLATFORM.playGrassBreak(level, pos);
        }
        return true;
    }

    @Override
    public InteractionResult onInteract(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        return handleInteraction(state, level, pos, player, hand, hit, held);
    }

    private static boolean refusesLockedRetrieval(Player player, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (com.kingodogo.buildscape.rewards.PlayerUnlockManager.refuseLockedRetrieval(player, stack)) {
                return true;
            }
        }
        return false;
    }

    private InteractionResult handleInteraction(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit, ItemStack held) {
        if (!player.mayBuild()) {
            return InteractionResult.PASS;
        }
        BlockEntity be = level.getBlockEntity(pos);
        HollowLogBlockEntity hollowBe = (be instanceof HollowLogBlockEntity) ? (HollowLogBlockEntity) be : null;

        Direction hitFace = hit.getDirection();
        Direction.Axis axis = state.getValue(AXIS);

        boolean targetPos;
        if (hitFace.getAxis() == axis) {
            targetPos = (hitFace.getAxisDirection() == Direction.AxisDirection.POSITIVE);
        } else {
            double hitCoord = switch (axis) {
                case X -> hit.getLocation().x - pos.getX();
                case Z -> hit.getLocation().z - pos.getZ();
                default -> hit.getLocation().y - pos.getY();
            };
            targetPos = (hitCoord >= 0.5);
        }

        boolean hasFluid = HollowPipeBlock.getContainedFluid(state, hollowBe) != Fluids.EMPTY;
        boolean hasDecoration = state.getValue(HAS_DECORATION);

        if (isFullGlassBlock(held)) {
            BooleanProperty glassProp = targetPos ? HAS_GLASS_POS : HAS_GLASS_NEG;
            if (!state.getValue(glassProp)) {
                if (!level.isClientSide()) {
                    state = state.setValue(glassProp, true);
                    level.setBlock(pos, state, 3);
                    if (hollowBe != null && held.getItem() instanceof BlockItem blockItem) {
                        BlockState glassState = blockItem.getBlock().defaultBlockState();
                        if (targetPos) hollowBe.setGlassCoverPos(glassState);
                        else hollowBe.setGlassCoverNeg(glassState);
                        hollowBe.setGlassPlacedByPlayer(player.getUUID());
                        hollowBe.setChanged();
                    }
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                    Services.PLATFORM.playGlassPlace(level, pos);
                    HollowPipeTransportManager.markDirty(level, pos);
                }
                return InteractionResult.SUCCESS;
            }
        }

        if (!hasDecoration) {
            Fluid sourceFluid = HollowPipeBlock.getSourceFluid(state, hollowBe);
            Fluid containedFluid = HollowPipeBlock.getContainedFluid(state, hollowBe);

            boolean isEmptyBucket = held.is(Items.BUCKET)
                    || (held.getItem() instanceof BucketItem && Services.PLATFORM.getBucketFluid(held.getItem()) == Fluids.EMPTY);

            if (isEmptyBucket && sourceFluid != Fluids.EMPTY) {
                if (!level.isClientSide()) {
                    if (hollowBe != null) {
                        hollowBe.setFluidType("none");
                        hollowBe.setLavaTicks(0);
                        hollowBe.setChanged();
                    }
                    state = state.setValue(WATERLOGGED, false).setValue(LAVA_LOGGED, false);
                    level.setBlock(pos, state, 3);

                    ItemStack filledBucket = HollowPipeBlock.getFilledBucketForFluid(sourceFluid);
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                        if (held.isEmpty()) {
                            player.setItemInHand(hand, filledBucket);
                        } else if (!player.getInventory().add(filledBucket)) {
                            Services.PLATFORM.dropPlayerItem(player, filledBucket, false);
                        }
                    }
                    Services.PLATFORM.playBucketFillFluid(level, pos, sourceFluid == Fluids.LAVA);
                    HollowPipeTransportManager.onBucketUsed(level, pos, state);
                }
                return InteractionResult.SUCCESS;
            }

            Fluid fluidInBucket = HollowPipeBlock.getFluidFromItem(held);
            if (fluidInBucket != Fluids.EMPTY) {
                if (containedFluid != Fluids.EMPTY) {
                    return InteractionResult.SUCCESS;
                }
                if (!level.isClientSide()) {
                    boolean isWater = (fluidInBucket == Fluids.WATER);
                    boolean isLava = (fluidInBucket == Fluids.LAVA);
                    boolean evaporates = HollowPipeBlock.waterEvaporates(level, pos, fluidInBucket);
                    if (!evaporates) {
                        if (hollowBe != null) {
                            String fKey = isWater ? "water" : (isLava ? "lava" : String.valueOf(Services.PLATFORM.getFluidId(fluidInBucket)));
                            hollowBe.setFluidType(fKey);
                            if (isLava) {
                                hollowBe.setLavaTicks(100 + level.getRandom().nextInt(71901));
                                hollowBe.setLavaPlacedByPlayer(player.getUUID());
                            } else {
                                hollowBe.setLavaTicks(0);
                            }
                            hollowBe.setChanged();
                        }
                        state = state.setValue(WATERLOGGED, isWater).setValue(LAVA_LOGGED, isLava);
                        level.setBlock(pos, state, 3);
                        HollowPipeTransportManager.onBucketUsed(level, pos, state);
                        scheduleFluidTick(level, pos, state);
                    }

                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                        ItemStack emptyContainer = new ItemStack(Items.BUCKET);
                        if (held.isEmpty()) {
                            player.setItemInHand(hand, emptyContainer);
                        } else if (!player.getInventory().add(emptyContainer)) {
                            Services.PLATFORM.dropPlayerItem(player, emptyContainer, false);
                        }
                    }
                    if (evaporates) {
                        HollowPipeBlock.playWaterEvaporation(level, pos);
                    } else {
                        Services.PLATFORM.playBucketEmptyFluid(level, pos, fluidInBucket == Fluids.LAVA);
                    }
                }
                return InteractionResult.SUCCESS;
            }
        }

        if (hasDecoration && hollowBe != null && hollowBe.getArmorStandData().isPresent()) {
            InteractionResult standResult = hollowBe.getArmorStandData().interact(
                    level, pos, player, hand, hollowBe.getRenderConfig());
            if (standResult != InteractionResult.PASS) {
                if (!level.isClientSide()) {
                    hollowBe.syncDecorationChange();
                }
                return standResult;
            }
        }

        if (hasDecoration && hollowBe != null && hollowBe.getDecorationState().is(Blocks.FLOWER_POT)) {
            BlockState pottedState = getPottedBlockState(held.getItem());
            if (pottedState != null) {
                if (pottedState.hasProperty(HazeBushBlock.HAS_HAZE)) {
                    pottedState = pottedState.setValue(HazeBushBlock.HAS_HAZE,
                            !com.kingodogo.buildscape.item.HazeBushItem.isDrained(held));
                }
                if (!level.isClientSide()) {
                    hollowBe.setDecorationState(pottedState);
                    hollowBe.setChanged();
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                    Services.PLATFORM.playGrassPlace(level, pos);
                }
                return InteractionResult.SUCCESS;
            }
        }

        if (hasDecoration && hollowBe != null && !hollowBe.getDecorationState().isAir() && !player.isShiftKeyDown()) {
            BlockState decState = hollowBe.getDecorationState();
            if (decState.getBlock() instanceof SeaPickleBlock
                    && held.getItem() instanceof BlockItem bi && bi.getBlock() instanceof SeaPickleBlock
                    && decState.hasProperty(SeaPickleBlock.PICKLES)) {
                int count = decState.getValue(SeaPickleBlock.PICKLES);
                if (count < 4) {
                    if (!level.isClientSide()) {
                        hollowBe.setDecorationState(decState.setValue(SeaPickleBlock.PICKLES, count + 1));
                        hollowBe.syncDecorationChange();
                        if (!player.getAbilities().instabuild) held.shrink(1);
                        Services.PLATFORM.playGrassPlace(level, pos);
                    }
                    return Services.PLATFORM.sidedSuccess(level.isClientSide());
                }
            }
            if (decState.getBlock() instanceof PetalBlock
                    && held.getItem() instanceof BlockItem bi && bi.getBlock() == decState.getBlock()
                    && decState.hasProperty(PetalBlock.FLOWER_AMOUNT)) {
                int count = decState.getValue(PetalBlock.FLOWER_AMOUNT);
                if (count < 4) {
                    if (!level.isClientSide()) {
                        hollowBe.setDecorationState(decState.setValue(PetalBlock.FLOWER_AMOUNT, count + 1));
                        hollowBe.syncDecorationChange();
                        if (!player.getAbilities().instabuild) held.shrink(1);
                        Services.PLATFORM.playGrassPlace(level, pos);
                    }
                    return Services.PLATFORM.sidedSuccess(level.isClientSide());
                }
            }
        }

        if (hasDecoration && hollowBe != null && hollowBe.hasAnyDecoration() && !player.isShiftKeyDown()) {
            InteractionResult customResult = HollowLogDisplayHandler.tryCustomizeDecoration(
                    level, pos, player, hand, hollowBe, axis);
            if (customResult != InteractionResult.PASS) {
                if (!level.isClientSide()) {
                    hollowBe.syncDecorationChange();
                }
                return customResult;
            }
        }

        if (!hasFluid && !hasDecoration) {
            boolean isPotAllowed = isPotAllowed(axis, state.getValue(HAS_GLASS_NEG));

            if (held.is(Items.ARMOR_STAND) && isPotAllowed) {
                if (!level.isClientSide()) {
                    state = state.setValue(HAS_DECORATION, true);
                    level.setBlock(pos, state, 3);
                    if (hollowBe != null) {
                        hollowBe.getArmorStandData().place(HollowLogDisplayHandler.snapYaw45(player.getYRot() + 180.0F));
                        hollowBe.syncDecorationChange();
                    }
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                    Services.PLATFORM.playStonePlace(level, pos);
                }
                return Services.PLATFORM.sidedSuccess(level.isClientSide());
            }

            if (Services.PLATFORM.isSpawnEgg(held) && isPotAllowed) {
                if (!level.isClientSide()) {
                    state = state.setValue(HAS_DECORATION, true);
                    level.setBlock(pos, state, 3);
                    if (hollowBe != null) {
                        hollowBe.setDisplayItem(held);
                    }
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                    Services.PLATFORM.playStonePlace(level, pos);
                }
                return Services.PLATFORM.sidedSuccess(level.isClientSide());
            }

            if (held.is(Items.FLOWER_POT) && isPotAllowed) {
                if (!level.isClientSide()) {
                    state = state.setValue(HAS_DECORATION, true);
                    level.setBlock(pos, state, 3);
                    if (hollowBe != null) {
                        hollowBe.setDecorationState(Blocks.FLOWER_POT.defaultBlockState());
                        hollowBe.setChanged();
                    }
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                    Services.PLATFORM.playStonePlace(level, pos);
                }
                return InteractionResult.SUCCESS;
            }

            if (held.getItem() instanceof BlockItem blockItem) {
                Block block = blockItem.getBlock();
                boolean isFullBlock = isValidFullBlockDecoration(block);
                boolean isCompatible = HollowLogDisplayHandler.isCompatibleDecorationBlock(block)
                        && (isPotAllowed || isFullBlock);

                if (isCompatible) {
                    if (!level.isClientSide()) {
                        BlockState stateToStore = HollowLogDisplayHandler.createInitialDecorationState(block, player, hitFace, axis);
                        state = state.setValue(HAS_DECORATION, true);
                        level.setBlock(pos, state, 3);
                        if (hollowBe != null) {
                            hollowBe.setDecorationState(stateToStore);
                            hollowBe.setDecorationItem(held);
                            hollowBe.setChanged();
                        }
                        if (!player.getAbilities().instabuild) {
                            held.shrink(1);
                        }
                        Services.PLATFORM.playStonePlace(level, pos);
                    }
                    return InteractionResult.SUCCESS;
                }
            }
        }

        if (held.isEmpty() || player.isShiftKeyDown()) {
            BooleanProperty glassProp = targetPos ? HAS_GLASS_POS : HAS_GLASS_NEG;
            boolean hasTargetGlass = state.getValue(glassProp) || (hollowBe != null && (targetPos ? !hollowBe.getGlassCoverPos().isAir() : !hollowBe.getGlassCoverNeg().isAir()));
            boolean hasAnyDecoration = state.getValue(HAS_DECORATION) || (hollowBe != null && hollowBe.hasAnyDecoration());

            if (hasTargetGlass) {
                if (!level.isClientSide()) {
                    ItemStack cover = ItemStack.EMPTY;
                    if (hollowBe != null) {
                        BlockState glassState = targetPos ? hollowBe.getGlassCoverPos() : hollowBe.getGlassCoverNeg();
                        cover = new ItemStack(glassState.isAir() ? Blocks.GLASS : glassState.getBlock());
                        if (com.kingodogo.buildscape.rewards.PlayerUnlockManager.refuseLockedRetrieval(player, cover)) {
                            return InteractionResult.CONSUME;
                        }
                    }
                    state = state.setValue(glassProp, false);
                    level.setBlock(pos, state, 3);
                    if (hollowBe != null) {
                        if (targetPos) hollowBe.setGlassCoverPos(Blocks.AIR.defaultBlockState());
                        else hollowBe.setGlassCoverNeg(Blocks.AIR.defaultBlockState());
                        hollowBe.setChanged();
                        Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, cover);
                    }
                    Services.PLATFORM.playGlassBreak(level, pos);
                    HollowPipeTransportManager.markDirty(level, pos);
                    scheduleFluidTick(level, pos, state);
                }
                return InteractionResult.SUCCESS;
            } else if (hasAnyDecoration) {
                if (!level.isClientSide()) {
                    List<ItemStack> drops = new ArrayList<>();
                    if (hollowBe != null) {
                        drops.addAll(getDecorationDrops(hollowBe.getDecorationState(), hollowBe.getDecorationItem()));
                        drops.addAll(hollowBe.getArmorStandData().getDrops());
                        if (!hollowBe.getDisplayItem().isEmpty()) {
                            drops.add(hollowBe.getDisplayItem().copy());
                        }
                        if (refusesLockedRetrieval(player, drops)) {
                            return InteractionResult.CONSUME;
                        }
                    }
                    state = state.setValue(HAS_DECORATION, false);
                    level.setBlock(pos, state, 3);
                    if (hollowBe != null) {
                        hollowBe.clearAllDecorations();
                        for (ItemStack drop : drops) {
                            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
                        }
                    }
                    Services.PLATFORM.playGrassBreak(level, pos);
                }
                return InteractionResult.SUCCESS;
            }
        }

        return InteractionResult.PASS;
    }

    public static List<ItemStack> getDecorationDrops(BlockState decState) {
        return getDecorationDrops(decState, ItemStack.EMPTY);
    }

    public static List<ItemStack> getDecorationDrops(BlockState decState, ItemStack decItem) {
        if (decState == null || decState.isAir()) return Collections.emptyList();
        if (decState.getBlock() instanceof SeaPickleBlock && decState.hasProperty(SeaPickleBlock.PICKLES)) {
            return List.of(new ItemStack(decState.getBlock(), decState.getValue(SeaPickleBlock.PICKLES)));
        }
        if (decState.hasProperty(PetalBlock.FLOWER_AMOUNT)) {
            return List.of(new ItemStack(decState.getBlock(), decState.getValue(PetalBlock.FLOWER_AMOUNT)));
        }
        if (decState.getBlock() instanceof FlowerPotBlock potBlock) {
            if (potBlock instanceof PottedHazeBushBlock haze) {
                return List.of(new ItemStack(Items.FLOWER_POT), haze.plantStack(decState));
            }
            if (potBlock == Blocks.FLOWER_POT) {
                return List.of(new ItemStack(Items.FLOWER_POT));
            } else {
                Block content = Services.PLATFORM.getFlowerPotPlant(potBlock);
                ItemStack plantDrop = (content != null && content != Blocks.AIR) ? new ItemStack(content) : ItemStack.EMPTY;
                if (!plantDrop.isEmpty()) {
                    return List.of(new ItemStack(Items.FLOWER_POT), plantDrop);
                } else {
                    return List.of(new ItemStack(potBlock.asItem()));
                }
            }
        }
        if (decItem != null && !decItem.isEmpty()) {
            ItemStack copy = decItem.copy();
            copy.setCount(1);
            return List.of(copy);
        }
        return List.of(new ItemStack(decState.getBlock()));
    }

    public static boolean isPotAllowed(Direction.Axis axis, boolean hasBottomGlass) {
        return axis != Direction.Axis.Y || hasBottomGlass;
    }

    public static boolean isFullGlassBlock(ItemStack stack) {
        if (stack != null && !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem) {
            Block block = blockItem.getBlock();

            if (block instanceof net.minecraft.world.level.block.StainedGlassPaneBlock
                    || block == Blocks.GLASS_PANE) {
                return true;
            }

            CommonId rl = Services.PLATFORM.getBlockId(block);
            if (rl != null && rl.getPath().contains("glass")) {
                String path = rl.getPath();
                if (!path.contains("fence") && !path.contains("slab")
                        && !path.contains("stair") && !path.contains("wall") && !path.contains("jar")
                        && !path.contains("door")) {
                    return true;
                }
            }

            try {
                if (!Block.isShapeFullBlock(block.defaultBlockState().getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO))) {
                    return false;
                }
            } catch (Exception ignored) {
                return false;
            }

            if (block == Blocks.GLASS
                    || block instanceof net.minecraft.world.level.block.StainedGlassBlock
                    || block instanceof net.minecraft.world.level.block.TintedGlassBlock
                    || Services.PLATFORM.isGlassBlock(block) || Services.PLATFORM.isGlassBaseBlock(block)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidFullBlockDecoration(Block block) {
        if (block == null || block instanceof EntityBlock || block instanceof HollowLogBlock || block instanceof HollowPipeBlock) {
            return false;
        }

        CommonId rl = Services.PLATFORM.getBlockId(block);
        if (rl != null) {
            String path = rl.getPath();
            if (path.contains("glass") || path.contains("chain") || path.contains("shelf") || path.contains("jar")
                    || path.contains("slab") || path.contains("stair") || path.contains("wall")
                    || path.contains("fence") || path.contains("door") || path.contains("torch")
                    || path.contains("ladder") || path.contains("lantern") || path.contains("carpet")) {
                return false;
            }
        }

        try {
            BlockState defaultState = block.defaultBlockState();
            if (!Block.isShapeFullBlock(defaultState.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO))) {
                return false;
            }
        } catch (Exception ignored) {
            // The reference rejects blocks whose shape cannot be queried without a world.
            return false;
        }

        return true;
    }

    public static BlockState getPottedBlockState(Item item) {
        if (item instanceof com.kingodogo.buildscape.item.HazeBushItem haze
                && haze.getBlock() instanceof HazeBushBlock bush) {
            Block pot = ModBlocks.get(ModBlocks.POTTED_COLORED_HAZE_BUSHES.get(bush.getColor()));
            return pot == null ? null : pot.defaultBlockState();
        }
        if (item == Items.POPPY) return Blocks.POTTED_POPPY.defaultBlockState();
        if (item == Items.DANDELION) return Blocks.POTTED_DANDELION.defaultBlockState();
        if (item == Items.BLUE_ORCHID) return Blocks.POTTED_BLUE_ORCHID.defaultBlockState();
        if (item == Items.ALLIUM) return Blocks.POTTED_ALLIUM.defaultBlockState();
        if (item == Items.AZURE_BLUET) return Blocks.POTTED_AZURE_BLUET.defaultBlockState();
        if (item == Items.RED_TULIP) return Blocks.POTTED_RED_TULIP.defaultBlockState();
        if (item == Items.ORANGE_TULIP) return Blocks.POTTED_ORANGE_TULIP.defaultBlockState();
        if (item == Items.WHITE_TULIP) return Blocks.POTTED_WHITE_TULIP.defaultBlockState();
        if (item == Items.PINK_TULIP) return Blocks.POTTED_PINK_TULIP.defaultBlockState();
        if (item == Items.OXEYE_DAISY) return Blocks.POTTED_OXEYE_DAISY.defaultBlockState();
        if (item == Items.CORNFLOWER) return Blocks.POTTED_CORNFLOWER.defaultBlockState();
        if (item == Items.LILY_OF_THE_VALLEY) return Blocks.POTTED_LILY_OF_THE_VALLEY.defaultBlockState();
        if (item == Items.WITHER_ROSE) return Blocks.POTTED_WITHER_ROSE.defaultBlockState();
        if (item == Items.RED_MUSHROOM) return Blocks.POTTED_RED_MUSHROOM.defaultBlockState();
        if (item == Items.BROWN_MUSHROOM) return Blocks.POTTED_BROWN_MUSHROOM.defaultBlockState();
        if (item == Items.DEAD_BUSH) return Blocks.POTTED_DEAD_BUSH.defaultBlockState();
        if (item == Items.CACTUS) return Blocks.POTTED_CACTUS.defaultBlockState();
        if (item == Items.BAMBOO) return Blocks.POTTED_BAMBOO.defaultBlockState();
        if (item == Items.OAK_SAPLING) return Blocks.POTTED_OAK_SAPLING.defaultBlockState();
        if (item == Items.SPRUCE_SAPLING) return Blocks.POTTED_SPRUCE_SAPLING.defaultBlockState();
        if (item == Items.BIRCH_SAPLING) return Blocks.POTTED_BIRCH_SAPLING.defaultBlockState();
        if (item == Items.JUNGLE_SAPLING) return Blocks.POTTED_JUNGLE_SAPLING.defaultBlockState();
        if (item == Items.ACACIA_SAPLING) return Blocks.POTTED_ACACIA_SAPLING.defaultBlockState();
        if (item == Items.DARK_OAK_SAPLING) return Blocks.POTTED_DARK_OAK_SAPLING.defaultBlockState();
        if (item == Items.CRIMSON_FUNGUS) return Blocks.POTTED_CRIMSON_FUNGUS.defaultBlockState();
        if (item == Items.WARPED_FUNGUS) return Blocks.POTTED_WARPED_FUNGUS.defaultBlockState();
        if (item == Items.CRIMSON_ROOTS) return Blocks.POTTED_CRIMSON_ROOTS.defaultBlockState();
        if (item == Items.WARPED_ROOTS) return Blocks.POTTED_WARPED_ROOTS.defaultBlockState();
        if (item == Items.AZALEA) return Blocks.POTTED_AZALEA.defaultBlockState();
        if (item == Items.FLOWERING_AZALEA) return Blocks.POTTED_FLOWERING_AZALEA.defaultBlockState();
        if (item == Items.FERN) return Blocks.POTTED_FERN.defaultBlockState();
        return null;
    }

    @Override
    public void onPlayerDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        onBlockRemoved(level, pos, state);
    }

    /** Drops the stored covers and decoration, notifies transport and restores a source fluid. Runs when the log is removed or replaced. */
    public void onBlockRemoved(Level level, BlockPos pos, BlockState state) {
        BlockEntity be = level.getBlockEntity(pos);
        Fluid sourceFluid = HollowPipeBlock.getSourceFluid(state, be);
        if (!level.isClientSide()) {
            if (be instanceof HollowLogBlockEntity hollowBe) {
                for (ItemStack drop : hollowBe.takeStoredContents()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
                }
            }
            HollowPipeTransportManager.onBlockRemoved(level, pos, state);
            if (sourceFluid != null && sourceFluid != Fluids.EMPTY
                    && !HollowPipeBlock.waterEvaporates(level, pos, sourceFluid)) {
                BlockState fluidBlock = sourceFluid.defaultFluidState().createLegacyBlock();
                if (!fluidBlock.isAir() && level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, fluidBlock, 3);
                    level.scheduleTick(pos, sourceFluid, sourceFluid.getTickDelay(level));
                }
            }
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluidstate = context.getLevel().getFluidState(context.getClickedPos());
        Direction.Axis axis = context.getClickedFace().getAxis();

        Fluid fluidInWorld = (fluidstate != null && fluidstate.isSource()) ? fluidstate.getType() : Fluids.EMPTY;
        // Only the server consumes the recorded fluid, so a client thread must never hold one.
        if (!context.getLevel().isClientSide()) {
            if (fluidInWorld != Fluids.EMPTY) {
                HollowPipeBlock.PLACED_FLUID.set(fluidInWorld);
            } else {
                HollowPipeBlock.PLACED_FLUID.remove();
            }
        }

        boolean isWater = (fluidInWorld == Fluids.WATER);
        boolean isLava = (fluidInWorld == Fluids.LAVA);

        return this.defaultBlockState()
                .setValue(AXIS, axis)
                .setValue(WATERLOGGED, isWater)
                .setValue(LAVA_LOGGED, isLava)
                .setValue(HAS_GLASS_NEG, false)
                .setValue(HAS_GLASS_POS, false)
                .setValue(HAS_DECORATION, false);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            BlockEntity be = level.getBlockEntity(pos);
            Fluid worldFluid = HollowPipeBlock.PLACED_FLUID.get();
            HollowPipeBlock.PLACED_FLUID.remove();
            // A fluid left over from a failed placement does not match the state placed now.
            if (worldFluid != null && ((worldFluid == Fluids.WATER) != state.getValue(WATERLOGGED)
                    || (worldFluid == Fluids.LAVA) != state.getValue(LAVA_LOGGED))) {
                worldFluid = null;
            }

            if (be instanceof HollowLogBlockEntity hollowBe) {
                if (worldFluid != null && worldFluid != Fluids.EMPTY) {
                    if (worldFluid == Fluids.WATER) {
                        hollowBe.setFluidType("water");
                    } else if (worldFluid == Fluids.LAVA) {
                        hollowBe.setFluidType("lava");
                        if (placer instanceof Player player) {
                            hollowBe.setLavaPlacedByPlayer(player.getUUID());
                        }
                        hollowBe.setLavaTicks(100 + level.getRandom().nextInt(71901));
                    } else {
                        String fKey = String.valueOf(Services.PLATFORM.getFluidId(worldFluid));
                        hollowBe.setFluidType(fKey);
                        hollowBe.setLavaTicks(0);
                    }
                    hollowBe.setChanged();
                } else if (state.getValue(LAVA_LOGGED)) {
                    hollowBe.setFluidType("lava");
                    if (placer instanceof Player player) {
                        hollowBe.setLavaPlacedByPlayer(player.getUUID());
                    }
                    hollowBe.setLavaTicks(100 + level.getRandom().nextInt(71901));
                    hollowBe.setChanged();
                } else if (state.getValue(WATERLOGGED)) {
                    hollowBe.setFluidType("water");
                    hollowBe.setChanged();
                }

                boolean hasDec = hollowBe.hasAnyDecoration();
                boolean hasNeg = !hollowBe.getGlassCoverNeg().isAir();
                boolean hasPos = !hollowBe.getGlassCoverPos().isAir();

                if (hasDec != state.getValue(HAS_DECORATION) || hasNeg != state.getValue(HAS_GLASS_NEG) || hasPos != state.getValue(HAS_GLASS_POS)) {
                    BlockState updated = state
                            .setValue(HAS_DECORATION, hasDec)
                            .setValue(HAS_GLASS_NEG, hasNeg)
                            .setValue(HAS_GLASS_POS, hasPos);
                    level.setBlock(pos, updated, 3);
                }
            }
            HollowPipeTransportManager.onBlockPlaced(level, pos, state);
            scheduleFluidTick(level, pos, state);
        }
    }

    @Override
    public void onNeighborUpdate(Level level, BlockPos pos, BlockState state, Block neighborBlock, BlockPos neighborPos, boolean isMoving) {
        if (!level.isClientSide()) {
            HollowPipeTransportManager.onNeighborChanged(level, pos, state, neighborPos);
            scheduleFluidTick(level, pos, state);
        }
    }

    public void tickFluidOutflow(net.minecraft.server.level.ServerLevel level, BlockPos pos, BlockState state) {
        BlockEntity be = level.getBlockEntity(pos);
        Fluid fluid = HollowPipeBlock.getContainedFluid(state, be);
        if (fluid == Fluids.EMPTY || HollowPipeBlock.waterEvaporates(level, pos, fluid)) return;
        int delay = Math.max(1, fluid.getTickDelay(level));
        if (level.getGameTime() % delay != 0) return;
        for (Direction dir : Direction.values()) {
            if (dir == Direction.UP || !isOpenEnd(state, dir)) continue;
            int amount = (dir == Direction.DOWN) ? 8 : 7;
            HollowPipeBlock.spreadToWorldBlock(level, pos.relative(dir), fluid, amount, dir == Direction.DOWN);
        }
    }

    private void scheduleFluidTick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide()) return;
        Fluid fluid = HollowPipeBlock.getContainedFluid(state, level.getBlockEntity(pos));
        if (fluid != Fluids.EMPTY) {
            level.scheduleTick(pos, this, fluid.getTickDelay(level));
        }
    }

    public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        if (fluid != Fluids.WATER || state.getValue(WATERLOGGED) || state.getValue(LAVA_LOGGED)
                || state.getValue(HAS_DECORATION)) {
            return false;
        }
        // Stored fluids such as experience have no block state of their own and must not be overwritten.
        if (HollowPipeBlock.getContainedFluid(state, level.getBlockEntity(pos)) != Fluids.EMPTY) {
            return false;
        }
        return !(level instanceof Level lvl && HollowPipeBlock.waterEvaporates(lvl, pos, fluid));
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
        if (fluidState.isSource() && canPlaceLiquid(level, pos, state, fluidState.getType())) {
            if (!level.isClientSide()) {
                BlockState newState = state.setValue(WATERLOGGED, true);
                level.setBlock(pos, newState, 3);
                level.scheduleTick(pos, fluidState.getType(), fluidState.getType().getTickDelay(level));
                level.scheduleTick(pos, this, fluidState.getType().getTickDelay(level));
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof HollowLogBlockEntity hollowBe) {
                    hollowBe.setFluidType("water");
                    hollowBe.setChanged();
                }
                if (level instanceof Level lvl) {
                    HollowPipeTransportManager.onBucketUsed(lvl, pos, newState);
                }
            }
            return true;
        }
        return false;
    }

    public ItemStack pickupBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        BlockEntity be = level.getBlockEntity(pos);
        HollowLogBlockEntity hollowBe = be instanceof HollowLogBlockEntity h ? h : null;
        Fluid sourceFluid = HollowPipeBlock.getSourceFluid(state, be);
        if (sourceFluid != Fluids.EMPTY) {
            if (hollowBe != null) {
                hollowBe.setFluidType("none");
                hollowBe.setLavaTicks(0);
                hollowBe.setChanged();
            }
            level.setBlock(pos, state.setValue(WATERLOGGED, false).setValue(LAVA_LOGGED, false), 3);
            if (level instanceof Level lvl) {
                HollowPipeTransportManager.onBucketUsed(lvl, pos, state);
            }
            return HollowPipeBlock.getFilledBucketForFluid(sourceFluid);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return Fluids.EMPTY.defaultFluidState();
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return carryGlass(state, super.rotate(state, rotation), rotation::rotate);
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return carryGlass(state, state, mirror::mirror);
    }

    /** Swaps the end flags when the transform turns the negative end of a horizontal log into the positive one. */
    private static BlockState carryGlass(BlockState before, BlockState after, UnaryOperator<Direction> transform) {
        Direction.Axis axis = before.getValue(AXIS);
        if (axis == Direction.Axis.Y) return after;
        Direction negativeEnd = axis == Direction.Axis.X ? Direction.WEST : Direction.NORTH;
        if (transform.apply(negativeEnd).getAxisDirection() == Direction.AxisDirection.NEGATIVE) return after;
        BlockState carried = after.setValue(HAS_GLASS_NEG, before.getValue(HAS_GLASS_POS))
                .setValue(HAS_GLASS_POS, before.getValue(HAS_GLASS_NEG));
        return before.getValue(HAS_GLASS_NEG) && before.getValue(HAS_GLASS_POS)
                ? carried.setValue(GLASS_FLIPPED, !before.getValue(GLASS_FLIPPED))
                : carried;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATERLOGGED, LAVA_LOGGED, HAS_GLASS_NEG, HAS_GLASS_POS, HAS_DECORATION, GLASS_FLIPPED);
    }
}
