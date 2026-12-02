package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.sound.ModSounds;
import com.kingodogo.buildscape.world.ModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Quadrant flower cluster holding up to 4 different single flowers in one block space.
 * Set {@link #FEATURE_ENABLED} to {@code false} to disable the feature and hide its UI toggle.
 */
public class FlowerClusterBlock extends Block implements EntityBlock, ICommonInteractable, ICommonShapeUpdate, ICommonRemoval {

    public static final boolean FEATURE_ENABLED = true;

    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 12.0D, 16.0D);

    public FlowerClusterBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return Services.PLATFORM.getEntityBlockRenderShape();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return !below.isAir() && !below.is(Blocks.BARRIER);
    }

    @Override
    public BlockState onUpdateShape(BlockState state, Direction direction, BlockState neighborState,
                                    LevelReader level, BlockPos pos, BlockPos neighborPos) {
        return !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlowerClusterBlockEntity(pos, state);
    }

    @Override
    public InteractionResult onInteract(Level level, BlockPos pos, BlockState state, Player player,
                                        InteractionHand hand, BlockHitResult hit) {
        if (!FEATURE_ENABLED || !ModGameRules.isFlowerStackingEnabled() || player == null) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!isSingleFlower(held)) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(pos) instanceof FlowerClusterBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (!be.addFlower(held)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && !player.getAbilities().instabuild) {
            held.shrink(1);
        }
        level.playSound(null, pos, ModSounds.FLOWER_BED_SOUNDS().getPlaceSound(), SoundSource.BLOCKS, 0.8f, 1.1f);
        return Services.PLATFORM.sidedSuccess(level.isClientSide());
    }

    @Override
    public void onBlockRemoved(Level level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof FlowerClusterBlockEntity be) {
            ItemStack[] slots = be.getSlots();
            for (int i = 0; i < slots.length; i++) {
                if (!slots[i].isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, slots[i].copy());
                    slots[i] = ItemStack.EMPTY;
                }
            }
        }
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            onBlockRemoved(level, pos, state);
        }
    }

    public static boolean isSingleFlower(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BlockItem bi)) {
            return false;
        }
        return bi.getBlock() instanceof FlowerBlock;
    }

    public static InteractionResult tryStackFlower(Level level, BlockPos pos, BlockState state,
                                                   Player player, InteractionHand hand) {
        if (!FEATURE_ENABLED || !ModGameRules.isFlowerStackingEnabled()
                || player == null || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!isSingleFlower(held)) {
            return InteractionResult.PASS;
        }
        if (state.getBlock() instanceof FlowerClusterBlock cluster) {
            return cluster.onInteract(level, pos, state, player, hand, null);
        }
        if (!(state.getBlock() instanceof FlowerBlock)) {
            return InteractionResult.PASS;
        }
        Block clusterBlock = ModBlocks.get(ModBlocks.FLOWER_CLUSTER);
        if (clusterBlock == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack existing = new ItemStack(state.getBlock().asItem());
            level.setBlock(pos, clusterBlock.defaultBlockState(), 3);
            if (level.getBlockEntity(pos) instanceof FlowerClusterBlockEntity be) {
                be.addFlower(existing);
                be.addFlower(held);
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            level.playSound(null, pos, ModSounds.FLOWER_BED_SOUNDS().getPlaceSound(), SoundSource.BLOCKS, 0.8f, 1.1f);
        }
        return Services.PLATFORM.sidedSuccess(level.isClientSide());
    }
}
