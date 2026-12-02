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
import net.minecraft.world.level.EmptyBlockGetter;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Optional;

/**
 * Quadrant flower cluster holding up to 4 different single flowers in one block space.
 * Set {@link #FEATURE_ENABLED} to {@code false} to disable the feature and hide its UI toggle.
 */
public class FlowerClusterBlock extends Block implements EntityBlock, ICommonInteractable, ICommonShapeUpdate, ICommonRemoval {

    public static final boolean FEATURE_ENABLED = true;

    private static final VoxelShape DEFAULT_FLOWER_SHAPE = Block.box(5.0D, 0.0D, 5.0D, 11.0D, 10.0D, 11.0D);
    private static final double[][] QUAD_OFFSETS = {
            {-0.25D, -0.25D},
            {0.25D, -0.25D},
            {-0.25D, 0.25D},
            {0.25D, 0.25D}
    };

    public FlowerClusterBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return Services.PLATFORM.getEntityBlockRenderShape();
    }

    private static VoxelShape getSlotShape(BlockGetter level, BlockPos pos, ItemStack stack, int slot) {
        VoxelShape base = DEFAULT_FLOWER_SHAPE;
        if (stack != null && !stack.isEmpty() && stack.getItem() instanceof BlockItem bi) {
            BlockGetter getter = level != null ? level : EmptyBlockGetter.INSTANCE;
            BlockPos shapePos = pos != null ? pos : BlockPos.ZERO;
            VoxelShape flowerShape = bi.getBlock().defaultBlockState().getShape(getter, shapePos, CollisionContext.empty());
            if (!flowerShape.isEmpty()) {
                base = flowerShape;
            }
        }
        return base.move(QUAD_OFFSETS[slot][0], 0.0D, QUAD_OFFSETS[slot][1]);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level != null && pos != null && level.getBlockEntity(pos) instanceof FlowerClusterBlockEntity be) {
            if (context instanceof EntityCollisionContext ec && ec.getEntity() instanceof Player player) {
                int targetSlot = findTargetedSlot(level, pos, player, be);
                if (targetSlot >= 0) {
                    return getSlotShape(level, pos, be.getSlots()[targetSlot], targetSlot);
                }
            }
            VoxelShape combined = Shapes.empty();
            ItemStack[] slots = be.getSlots();
            for (int i = 0; i < Math.min(slots.length, QUAD_OFFSETS.length); i++) {
                if (!slots[i].isEmpty()) {
                    combined = Shapes.or(combined, getSlotShape(level, pos, slots[i], i));
                }
            }
            if (!combined.isEmpty()) {
                return combined;
            }
        }
        return DEFAULT_FLOWER_SHAPE.move(QUAD_OFFSETS[0][0], 0.0D, QUAD_OFFSETS[0][1]);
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

    public static boolean tryBreakSingleQuadrant(Level level, BlockPos pos, Player player) {
        if (level == null || pos == null || player == null) return false;
        if (!(level.getBlockEntity(pos) instanceof FlowerClusterBlockEntity be)) return false;
        if (be.getFlowerCount() <= 1) return false;

        int targetSlot = findTargetedSlot(level, pos, player, be);
        if (targetSlot < 0) return false;

        ItemStack removed = be.removeFlower(targetSlot);
        if (removed.isEmpty()) return false;

        if (!level.isClientSide()) {
            if (!player.getAbilities().instabuild) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, removed);
            }
            if (removed.getItem() instanceof BlockItem bi) {
                level.levelEvent(2001, pos, Block.getId(bi.getBlock().defaultBlockState()));
            }
            level.playSound(null, pos, ModSounds.FLOWER_BED_SOUNDS().getBreakSound(), SoundSource.BLOCKS, 0.8f, 1.0f);
        }
        return true;
    }

    private static int findTargetedSlot(BlockGetter level, BlockPos pos, Player player, FlowerClusterBlockEntity be) {
        Vec3 start = player.getEyePosition(1.0F);
        Vec3 end = start.add(player.getViewVector(1.0F).scale(8.0D));
        ItemStack[] slots = be.getSlots();
        int bestSlot = -1;
        double bestDistSq = Double.MAX_VALUE;
        for (int i = 0; i < Math.min(slots.length, QUAD_OFFSETS.length); i++) {
            if (slots[i].isEmpty()) continue;
            AABB box = getSlotShape(level, pos, slots[i], i).bounds().move(pos);
            Optional<Vec3> hit = box.clip(start, end);
            if (hit.isPresent()) {
                double d2 = hit.get().distanceToSqr(start);
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    bestSlot = i;
                }
            }
        }
        return bestSlot;
    }

    public static boolean isSingleFlower(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BlockItem bi)) {
            return false;
        }
        return bi.getBlock() instanceof FlowerBlock;
    }

    public static InteractionResult tryStackFlower(Level level, BlockPos pos, BlockState state,
                                                   Player player, InteractionHand hand) {
        return tryStackFlower(level, pos, state, player, hand, null);
    }

    public static InteractionResult tryStackFlower(Level level, BlockPos pos, BlockState state,
                                                   Player player, InteractionHand hand, Direction face) {
        if (!FEATURE_ENABLED || !ModGameRules.isFlowerStackingEnabled()
                || player == null || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!isSingleFlower(held)) {
            return InteractionResult.PASS;
        }
        BlockPos targetPos = pos;
        BlockState targetState = state;
        if (!(targetState.getBlock() instanceof FlowerClusterBlock) && !(targetState.getBlock() instanceof FlowerBlock)) {
            if (face == null) {
                return InteractionResult.PASS;
            }
            targetPos = pos.relative(face);
            targetState = level.getBlockState(targetPos);
        }
        if (targetState.getBlock() instanceof FlowerClusterBlock cluster) {
            return cluster.onInteract(level, targetPos, targetState, player, hand, null);
        }
        if (!(targetState.getBlock() instanceof FlowerBlock)) {
            return InteractionResult.PASS;
        }
        Block clusterBlock = ModBlocks.get(ModBlocks.FLOWER_CLUSTER);
        if (clusterBlock == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack existing = new ItemStack(targetState.getBlock().asItem());
            level.setBlock(targetPos, clusterBlock.defaultBlockState(), 3);
            if (level.getBlockEntity(targetPos) instanceof FlowerClusterBlockEntity be) {
                be.addFlower(existing);
                be.addFlower(held);
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            level.playSound(null, targetPos, ModSounds.FLOWER_BED_SOUNDS().getPlaceSound(), SoundSource.BLOCKS, 0.8f, 1.1f);
        }
        return Services.PLATFORM.sidedSuccess(level.isClientSide());
    }
}
