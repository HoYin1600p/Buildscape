package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Upper half for candled 2-tier and 3-tier stacked cakes across all 17 vanilla candle colors.
 */
public class StackedCandleCakeBlock extends Block
        implements ICommonInteractable, ICommonShapeUpdate, ICommonAnalogOutput {

    public static final IntegerProperty TIER = IntegerProperty.create("tier", 2, 3);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public static final int LIGHT_LEVEL = 3;

    private static final VoxelShape TIER_2_SHAPE = Block.box(7.0D, 0.0D, 7.0D, 9.0D, 6.0D, 9.0D);
    private static final VoxelShape TIER_3_SHAPE = Shapes.or(
            Block.box(5.0D, 0.0D, 5.0D, 11.0D, 8.0D, 11.0D),
            Block.box(7.0D, 8.0D, 7.0D, 9.0D, 14.0D, 9.0D)
    );

    private static volatile Map<Item, StackedCandleCakeBlock> byCandleItem;

    private final String candleId;
    private Item resolvedCandleItem;

    public StackedCandleCakeBlock(String candleId, BlockBehaviour.Properties properties) {
        super(properties);
        this.candleId = candleId;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(TIER, 2)
                .setValue(LIT, false));
    }

    /** Extracts the vanilla candle path from a registered ID such as {@code white_candle_stacked_cake}. */
    public static String candleIdFromBlockId(String blockId) {
        if (blockId != null && blockId.endsWith("_stacked_cake")) {
            return blockId.substring(0, blockId.length() - "_stacked_cake".length());
        }
        return "candle";
    }

    public static StackedCandleCakeBlock forCandleItem(Item item) {
        if (item == null || item == Items.AIR) {
            return null;
        }
        Map<Item, StackedCandleCakeBlock> map = byCandleItem;
        if (map == null) {
            Map<Item, StackedCandleCakeBlock> built = new HashMap<>();
            for (var supplier : ModBlocks.STACKED_CANDLE_CAKES.values()) {
                Block b = ModBlocks.get(supplier);
                if (b instanceof StackedCandleCakeBlock cakeCandle) {
                    Item candle = cakeCandle.getCandleItem();
                    if (candle != Items.AIR) {
                        built.put(candle, cakeCandle);
                    }
                }
            }
            byCandleItem = built;
            map = built;
        }
        return map.get(item);
    }

    public Item getCandleItem() {
        if (resolvedCandleItem == null) {
            resolvedCandleItem = Services.PLATFORM.getItem(new CommonId("minecraft", candleId));
        }
        return resolvedCandleItem;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIER, LIT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(TIER) == 2 ? TIER_2_SHAPE : TIER_3_SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Block stackedCake = ModBlocks.get(ModBlocks.STACKED_CAKE);
        if (stackedCake == null) {
            return false;
        }
        BlockState below = level.getBlockState(pos.below());
        if (!below.is(stackedCake)) {
            return false;
        }
        StackedCakeBlock.Part belowPart = below.getValue(StackedCakeBlock.PART);
        int tier = state.getValue(TIER);
        return (tier == 2 && belowPart == StackedCakeBlock.Part.DOUBLE_CANDLED)
                || (tier == 3 && belowPart == StackedCakeBlock.Part.TRIPLE_LOWER);
    }

    @Override
    public BlockState onUpdateShape(
            BlockState state,
            Direction direction,
            BlockState neighborState,
            LevelReader level,
            BlockPos pos,
            BlockPos neighborPos) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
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
        ItemStack held = player.getItemInHand(hand);
        boolean lit = state.getValue(LIT);

        if (held.is(Items.FLINT_AND_STEEL) || held.is(Items.FIRE_CHARGE)) {
            if (lit || !player.mayBuild()) {
                return InteractionResult.PASS;
            }
            if (!StackedCakeBlock.canModify(level, player, pos)) {
                return InteractionResult.CONSUME;
            }
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(LIT, true), 11);
                if (held.is(Items.FLINT_AND_STEEL)) {
                    Services.PLATFORM.playFlintAndSteelSound(level, pos);
                    Services.PLATFORM.hurtAndBreak(held, 1, player, hand);
                } else {
                    level.playSound(
                            null,
                            pos,
                            SoundEvents.FIRECHARGE_USE,
                            SoundSource.BLOCKS,
                            1.0F,
                            (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.2F + 1.0F);
                    StackedCakeBlock.consumeItem(player, held);
                }
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }

        if (held.isEmpty() && lit && player.mayBuild() && isCandleHit(state, pos, hit)) {
            if (!StackedCakeBlock.canModify(level, player, pos)) {
                return InteractionResult.CONSUME;
            }
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(LIT, false), 11);
                Services.PLATFORM.playCandleExtinguishSound(level, pos);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            } else {
                double yOffset = state.getValue(TIER) == 2 ? 0.4375D : 0.9375D;
                level.addParticle(
                        ParticleTypes.SMOKE,
                        pos.getX() + 0.5D,
                        pos.getY() + yOffset,
                        pos.getZ() + 0.5D,
                        0.0D,
                        0.08D,
                        0.0D);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }

        return StackedCakeBlock.eatCandledTop(level, pos, state, this, player);
    }

    private static boolean isCandleHit(BlockState state, BlockPos pos, BlockHitResult hit) {
        if (state.getValue(TIER) == 2) {
            return hit == null || hit.getLocation().y >= (double) pos.getY() - 1.0E-4D;
        }
        return hit != null && (hit.getLocation().y - (double) pos.getY()) > 0.5D;
    }

    public void onProjectileLighting(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (!level.isClientSide() && projectile != null && projectile.isOnFire() && !state.getValue(LIT)) {
            level.setBlock(hit.getBlockPos(), state.setValue(LIT, true), 11);
        }
    }

    public void onAnimateTick(
            BlockState state,
            Level level,
            BlockPos pos,
            DoubleSupplier randomFloat) {
        if (!state.getValue(LIT)) {
            return;
        }
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + (state.getValue(TIER) == 2 ? 0.5D : 1.0D);
        double z = pos.getZ() + 0.5D;
        float roll = (float) randomFloat.getAsDouble();
        if (roll < 0.3F) {
            level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0D, 0.0D, 0.0D);
            if (roll < 0.17F) {
                Services.PLATFORM.playCandleAmbientLocalSound(
                        level,
                        x,
                        y,
                        z,
                        1.0F + (float) randomFloat.getAsDouble(),
                        (float) randomFloat.getAsDouble() * 0.7F + 0.3F);
            }
        }
        level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0.0D, 0.0D, 0.0D);
    }

    @Override
    public int getAnalogOutput(BlockState state, Level level, BlockPos pos) {
        return CakeBlock.FULL_CAKE_SIGNAL;
    }
}
