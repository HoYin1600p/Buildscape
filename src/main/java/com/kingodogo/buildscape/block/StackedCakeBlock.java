package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Multi-tier stackable cake supporting 2-tier and 3-tier placements, per-tier eat stages,
 * and single centered candle placement on the active top tier.
 */
public class StackedCakeBlock extends Block
        implements ICommonInteractable, ICommonShapeUpdate, ICommonPlayerDestroy, ICommonRemoval, ICommonAnalogOutput {

    public enum Part implements StringRepresentable {
        DOUBLE("double"),
        DOUBLE_CANDLED("double_candled"),
        TRIPLE_LOWER("triple_lower"),
        TRIPLE_UPPER("triple_upper");

        private final String serializedName;

        Part(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }

        @Override
        public String toString() {
            return serializedName.toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final IntegerProperty BITES = BlockStateProperties.BITES;

    protected static final int FLAG_UPDATE_ALL = 3;
    protected static final int FLAG_SUPPRESS_DROPS_CLEANUP = 35;
    private static final CommonId WOOL_PLACE_SOUND = new CommonId("minecraft", "block.wool.place");

    private static final VoxelShape TIER_1_SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 8.0D, 15.0D);
    private static final double[] TIER_2_SLICE_X = {3.0D, 4.0D, 6.0D, 7.0D, 9.0D, 10.0D, 12.0D};
    private static final double[] TIER_3_SLICE_X = {5.0D, 6.0D, 7.0D, 8.0D, 9.0D, 9.5D, 10.0D};

    private static final VoxelShape[] DOUBLE_SHAPES = new VoxelShape[7];
    private static final VoxelShape[] TRIPLE_UPPER_SHAPES = new VoxelShape[7];

    static {
        for (int i = 0; i < 7; i++) {
            DOUBLE_SHAPES[i] = Shapes.or(
                    TIER_1_SHAPE,
                    Block.box(TIER_2_SLICE_X[i], 8.0D, 3.0D, 13.0D, 16.0D, 13.0D)
            );
            TRIPLE_UPPER_SHAPES[i] = Block.box(TIER_3_SLICE_X[i], 0.0D, 5.0D, 11.0D, 8.0D, 11.0D);
        }
    }

    public StackedCakeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(PART, Part.DOUBLE)
                .setValue(BITES, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, BITES);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Part part = state.getValue(PART);
        int bites = state.getValue(BITES);
        if (part == Part.TRIPLE_UPPER) {
            return TRIPLE_UPPER_SHAPES[bites];
        }
        if (part == Part.DOUBLE) {
            return DOUBLE_SHAPES[bites];
        }
        return DOUBLE_SHAPES[0];
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(PART) == Part.TRIPLE_UPPER) {
            BlockState below = level.getBlockState(pos.below());
            return below.is(this) && below.getValue(PART) == Part.TRIPLE_LOWER;
        }
        return Blocks.CAKE.defaultBlockState().canSurvive(level, pos);
    }

    @Override
    public BlockState onUpdateShape(
            BlockState state,
            Direction direction,
            BlockState neighborState,
            LevelReader level,
            BlockPos pos,
            BlockPos neighborPos) {
        Part part = state.getValue(PART);
        if (part == Part.TRIPLE_UPPER) {
            if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
                return Blocks.AIR.defaultBlockState();
            }
            return state;
        }

        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (direction == Direction.UP) {
            if (part == Part.DOUBLE_CANDLED) {
                boolean hasCandle = neighborState.getBlock() instanceof StackedCandleCakeBlock
                        && neighborState.getValue(StackedCandleCakeBlock.TIER) == 2;
                if (!hasCandle) {
                    return state.setValue(PART, Part.DOUBLE).setValue(BITES, 0);
                }
            } else if (part == Part.TRIPLE_LOWER) {
                boolean hasTop = (neighborState.is(this) && neighborState.getValue(PART) == Part.TRIPLE_UPPER)
                        || (neighborState.getBlock() instanceof StackedCandleCakeBlock
                                && neighborState.getValue(StackedCandleCakeBlock.TIER) == 3);
                if (!hasTop) {
                    return state.setValue(PART, Part.DOUBLE).setValue(BITES, 0);
                }
            }
        }
        return state;
    }

    @Override
    public InteractionResult onInteract(
            Level level,
            BlockPos pos,
            BlockState state,
            Player player,
            InteractionHand hand,
            BlockHitResult hit) {
        if (player == null || level == null) {
            return InteractionResult.PASS;
        }
        Part part = state.getValue(PART);
        int bites = state.getValue(BITES);
        ItemStack held = player.getItemInHand(hand);

        if (part == Part.TRIPLE_LOWER || part == Part.DOUBLE_CANDLED) {
            BlockPos above = pos.above();
            BlockState aboveState = level.getBlockState(above);
            Block partner = aboveState.getBlock();
            if (!(partner instanceof StackedCakeBlock || partner instanceof StackedCandleCakeBlock)) {
                return InteractionResult.PASS;
            }
            // Adventure players can only eat up there, which the rotation probe would refuse them.
            boolean allowed = player.mayBuild() ? canModify(level, player, above)
                    : level.isLoaded(above) && level.mayInteract(player, above);
            if (!allowed) {
                return InteractionResult.CONSUME;
            }
            return ((ICommonInteractable) partner).onInteract(level, above, aboveState, player, hand, hit);
        }

        // Adventure players skip the building branches but can still eat.
        if (player.mayBuild() && part == Part.DOUBLE && bites == 0 && !player.isSecondaryUseActive() && held.is(Items.CAKE)
                && com.kingodogo.buildscape.world.ModGameRules.isPlacedCakeStackingEnabled()) {
            BlockPos above = pos.above();
            if (level.isOutsideBuildHeight(above) || !level.getBlockState(above).isAir()) {
                return InteractionResult.PASS;
            }
            if (!canModify(level, player, above)) {
                return InteractionResult.CONSUME;
            }
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(PART, Part.TRIPLE_LOWER).setValue(BITES, 0), FLAG_UPDATE_ALL);
                level.setBlock(above, this.defaultBlockState().setValue(PART, Part.TRIPLE_UPPER).setValue(BITES, 0), FLAG_UPDATE_ALL);
                consumeItem(player, held);
                Services.PLATFORM.playBlockSound(level, above, WOOL_PLACE_SOUND);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, above);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }

        if (player.mayBuild() && (part == Part.DOUBLE || part == Part.TRIPLE_UPPER) && bites == 0
                && held.is(ItemTags.CANDLES)) {
            StackedCandleCakeBlock candleCake = StackedCandleCakeBlock.forCandleItem(held.getItem());
            if (candleCake != null) {
                return placeCandleOnTop(level, pos, state, part, candleCake, player, held);
            }
        }

        if (!player.canEat(false)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            applyEatEffect(level, pos, player);
            if (bites < 6) {
                level.setBlock(pos, state.setValue(BITES, bites + 1), FLAG_UPDATE_ALL);
            } else if (part == Part.TRIPLE_UPPER) {
                BlockPos below = pos.below();
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAG_UPDATE_ALL);
                BlockState belowState = level.getBlockState(below);
                if (belowState.is(this)) {
                    level.setBlock(below, this.defaultBlockState().setValue(PART, Part.DOUBLE).setValue(BITES, 0), FLAG_UPDATE_ALL);
                }
                level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
            } else {
                level.setBlock(pos, Blocks.CAKE.defaultBlockState(), FLAG_UPDATE_ALL);
                level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
            }
        }
        return Services.PLATFORM.sidedSuccess(level.isClientSide());
    }

    private InteractionResult placeCandleOnTop(
            Level level,
            BlockPos pos,
            BlockState state,
            Part part,
            StackedCandleCakeBlock candleCake,
            Player player,
            ItemStack held) {
        if (part == Part.DOUBLE) {
            BlockPos above = pos.above();
            if (level.isOutsideBuildHeight(above) || !level.getBlockState(above).isAir()) {
                return InteractionResult.PASS;
            }
            if (!canModify(level, player, above)) {
                return InteractionResult.CONSUME;
            }
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(PART, Part.DOUBLE_CANDLED).setValue(BITES, 0), FLAG_UPDATE_ALL);
                level.setBlock(
                        above,
                        candleCake.defaultBlockState()
                                .setValue(StackedCandleCakeBlock.TIER, 2)
                                .setValue(StackedCandleCakeBlock.LIT, false),
                        FLAG_UPDATE_ALL);
                consumeItem(player, held);
                level.playSound(null, above, SoundEvents.CAKE_ADD_CANDLE, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, above);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }

        if (!canModify(level, player, pos)) {
            return InteractionResult.CONSUME;
        }
        if (!level.isClientSide()) {
            level.setBlock(
                    pos,
                    candleCake.defaultBlockState()
                            .setValue(StackedCandleCakeBlock.TIER, 3)
                            .setValue(StackedCandleCakeBlock.LIT, false),
                    FLAG_UPDATE_ALL);
            consumeItem(player, held);
            level.playSound(null, pos, SoundEvents.CAKE_ADD_CANDLE, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return Services.PLATFORM.sidedSuccess(level.isClientSide());
    }

    /** The clicked block is already checked; the tier above can sit across a protection boundary. */
    static boolean canModify(Level level, Player player, BlockPos pos) {
        return level.isLoaded(pos) && level.mayInteract(player, pos)
                && (!(player instanceof ServerPlayer sp) || Services.PLATFORM.canRotateBlock(sp, pos));
    }

    @Override
    public void onPlayerDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.isClientSide() || player == null) {
            return;
        }
        clearPartnerAbove(level, pos, state, !player.isCreative());
    }

    @Override
    public void onBlockRemoved(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide()) {
            return;
        }
        clearPartnerAbove(level, pos, state, true);
    }

    private void clearPartnerAbove(Level level, BlockPos pos, BlockState state, boolean dropCandle) {
        Part part = state.getValue(PART);
        if (part != Part.DOUBLE_CANDLED && part != Part.TRIPLE_LOWER) {
            return;
        }
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        if (aboveState.getBlock() instanceof StackedCandleCakeBlock candleBlock) {
            if (dropCandle) {
                dropCandleItem(level, above, candleBlock);
            }
            level.setBlock(above, Blocks.AIR.defaultBlockState(), FLAG_SUPPRESS_DROPS_CLEANUP);
        } else if (aboveState.is(this) && aboveState.getValue(PART) == Part.TRIPLE_UPPER) {
            level.setBlock(above, Blocks.AIR.defaultBlockState(), FLAG_SUPPRESS_DROPS_CLEANUP);
        }
    }

    @Override
    public int getAnalogOutput(BlockState state, Level level, BlockPos pos) {
        Part part = state.getValue(PART);
        if (part == Part.DOUBLE || part == Part.TRIPLE_UPPER) {
            return CakeBlock.getOutputSignal(state.getValue(BITES));
        }
        return CakeBlock.FULL_CAKE_SIGNAL;
    }

    /** Upgrades an uneaten vanilla cake to a 2-tier stacked cake when clicked with a cake item. */
    public static InteractionResult tryStackVanillaCake(
            Level level,
            BlockPos pos,
            BlockState state,
            Player player,
            InteractionHand hand) {
        if (player == null || level == null || !state.is(Blocks.CAKE) || player.isSecondaryUseActive()
                || !com.kingodogo.buildscape.world.ModGameRules.isPlacedCakeStackingEnabled()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.CAKE) || state.getValue(CakeBlock.BITES) != 0) {
            return InteractionResult.PASS;
        }
        Block stackedCake = ModBlocks.get(ModBlocks.STACKED_CAKE);
        if (stackedCake == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(
                    pos,
                    stackedCake.defaultBlockState().setValue(PART, Part.DOUBLE).setValue(BITES, 0),
                    FLAG_UPDATE_ALL);
            consumeItem(player, held);
            Services.PLATFORM.playBlockSound(level, pos, WOOL_PLACE_SOUND);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return Services.PLATFORM.sidedSuccess(level.isClientSide());
    }

    /** Eats the top tier under a candle, drops the candle item, and updates the tier state to 1 bite taken. */
    static InteractionResult eatCandledTop(
            Level level,
            BlockPos candlePos,
            BlockState candleState,
            StackedCandleCakeBlock candleBlock,
            Player player) {
        if (!player.canEat(false)) {
            return InteractionResult.PASS;
        }
        Block stackedCake = ModBlocks.get(ModBlocks.STACKED_CAKE);
        if (stackedCake == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            applyEatEffect(level, candlePos, player);
            dropCandleItem(level, candlePos, candleBlock);
            int tier = candleState.getValue(StackedCandleCakeBlock.TIER);
            if (tier == 2) {
                BlockPos basePos = candlePos.below();
                level.setBlock(candlePos, Blocks.AIR.defaultBlockState(), FLAG_SUPPRESS_DROPS_CLEANUP);
                level.setBlock(
                        basePos,
                        stackedCake.defaultBlockState().setValue(PART, Part.DOUBLE).setValue(BITES, 1),
                        FLAG_UPDATE_ALL);
            } else {
                level.setBlock(
                        candlePos,
                        stackedCake.defaultBlockState().setValue(PART, Part.TRIPLE_UPPER).setValue(BITES, 1),
                        FLAG_UPDATE_ALL);
            }
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, candlePos);
        }
        return Services.PLATFORM.sidedSuccess(level.isClientSide());
    }

    static void applyEatEffect(Level level, BlockPos pos, Player player) {
        player.awardStat(Stats.EAT_CAKE_SLICE);
        player.getFoodData().eat(2, 0.1F);
        level.gameEvent(player, GameEvent.EAT, pos);
    }

    static void consumeItem(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }

    static void dropCandleItem(Level level, BlockPos pos, StackedCandleCakeBlock candleBlock) {
        var item = candleBlock.getCandleItem();
        if (item != null && item != Items.AIR) {
            popResource(level, pos, new ItemStack(item));
        }
    }
}
