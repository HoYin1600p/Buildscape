package com.kingodogo.buildscape.block.hollow;

import com.kingodogo.buildscape.block.CloverBlock;
import com.kingodogo.buildscape.block.HollowLogBlock;
import com.kingodogo.buildscape.block.HollowLogBlockEntity;
import com.kingodogo.buildscape.block.HollowPipeBlock;
import com.kingodogo.buildscape.block.PetalBlock;
import com.kingodogo.buildscape.block.PottedHazeBushBlock;
import com.kingodogo.buildscape.item.WrenchItem;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BaseCoralPlantTypeBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ConduitBlock;
import net.minecraft.world.level.block.CoralBlock;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Modular placement, customization, and rendering profile registry for Hollow Log displays.
 */
public final class HollowLogDisplayHandler {

    private HollowLogDisplayHandler() {}

    public static float snapYaw45(float rawYaw) {
        return Math.round(rawYaw / 45.0F) * 45.0F;
    }

    public static boolean isCompatibleDisplayItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(Items.ARMOR_STAND) || Services.PLATFORM.isSpawnEgg(stack);
    }

    public static boolean isCompatibleDecorationBlock(Block block) {
        if (block == null || block instanceof HollowLogBlock || block instanceof HollowPipeBlock) {
            return false;
        }
        if (HollowLogBlock.isValidFullBlockDecoration(block)) {
            return true;
        }
        if (block instanceof FlowerPotBlock
                || block instanceof LanternBlock
                || block instanceof TorchBlock
                || block instanceof CandleBlock
                || block instanceof CakeBlock
                || block instanceof CampfireBlock
                || block instanceof BellBlock
                || block instanceof AbstractSkullBlock
                || block instanceof ChestBlock
                || block instanceof EnderChestBlock
                || block instanceof AbstractChestBlock<?>
                || block instanceof BarrelBlock
                || block instanceof AnvilBlock
                || block instanceof BrewingStandBlock
                || block instanceof EndRodBlock
                || block instanceof AmethystClusterBlock
                || block instanceof SeaPickleBlock
                || block instanceof TurtleEggBlock
                || block instanceof CloverBlock
                || block instanceof PetalBlock
                || block instanceof PottedHazeBushBlock
                || block instanceof PointedDripstoneBlock
                || block instanceof CactusBlock
                || block instanceof DragonEggBlock
                || block instanceof BaseCoralPlantTypeBlock
                || block instanceof CoralBlock
                || block instanceof SculkSensorBlock
                || block instanceof LightningRodBlock
                || block instanceof ConduitBlock
                || block instanceof SpawnerBlock) {
            return true;
        }
        CommonId id = Services.PLATFORM.getBlockId(block);
        if (id != null) {
            String path = id.getPath();
            return path.contains("decorated_pot")
                    || path.contains("enchanting_table")
                    || path.contains("chest")
                    || path.contains("barrel")
                    || path.contains("anvil")
                    || path.contains("shulker_box")
                    || path.contains("dripstone")
                    || path.contains("cactus")
                    || path.contains("egg")
                    || path.contains("coral")
                    || path.contains("sculk_")
                    || path.contains("lightning_rod")
                    || path.contains("conduit")
                    || path.contains("spawner");
        }
        return false;
    }

    public static BlockState createInitialDecorationState(Block block, Player player) {
        return createInitialDecorationState(block, player, Direction.UP, Direction.Axis.Y);
    }

    public static BlockState createInitialDecorationState(Block block, Player player, Direction clickedFace) {
        return createInitialDecorationState(block, player, clickedFace, Direction.Axis.Y);
    }

    public static BlockState createInitialDecorationState(Block block, Player player, Direction clickedFace, Direction.Axis logAxis) {
        BlockState state = block.defaultBlockState();
        if (player == null) return state;
        Direction horizontalFacing = player.getDirection().getOpposite();
        if (block instanceof AnvilBlock) {
            horizontalFacing = player.getDirection().getClockWise();
        }
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, horizontalFacing);
        } else if (state.hasProperty(BlockStateProperties.FACING)) {
            Direction facing;
            if (block instanceof AmethystClusterBlock) {
                Direction candidate = (clickedFace != null) ? clickedFace : Direction.UP;
                if (logAxis != null && candidate.getAxis() == logAxis) {
                    candidate = (logAxis == Direction.Axis.Y) ? Direction.NORTH : Direction.UP;
                }
                facing = candidate;
            } else if (block instanceof EndRodBlock) {
                facing = clickedFace != null ? clickedFace : Direction.UP;
            } else {
                facing = horizontalFacing;
            }
            state = state.setValue(BlockStateProperties.FACING, facing);
        } else if (block instanceof PointedDripstoneBlock && state.hasProperty(PointedDripstoneBlock.TIP_DIRECTION)) {
            Direction tip = (clickedFace == Direction.DOWN) ? Direction.DOWN : Direction.UP;
            state = state.setValue(PointedDripstoneBlock.TIP_DIRECTION, tip);
        }
        return state;
    }

    private static Direction cycleAllDirections(Direction current) {
        Direction[] order = {
                Direction.NORTH, Direction.EAST, Direction.SOUTH,
                Direction.WEST, Direction.UP, Direction.DOWN
        };
        for (int i = 0; i < order.length; i++) {
            if (order[i] == current) {
                return order[(i + 1) % order.length];
            }
        }
        return Direction.NORTH;
    }

    private static Direction cycleWallDirections(Direction current, Direction.Axis logAxis) {
        Direction[] order = switch (logAxis != null ? logAxis : Direction.Axis.Y) {
            case X -> new Direction[]{Direction.UP, Direction.SOUTH, Direction.DOWN, Direction.NORTH};
            case Z -> new Direction[]{Direction.UP, Direction.EAST, Direction.DOWN, Direction.WEST};
            default -> new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        };
        for (int i = 0; i < order.length; i++) {
            if (order[i] == current) {
                return order[(i + 1) % order.length];
            }
        }
        return order[0];
    }

    public static boolean isWallAmethyst(BlockState decoration) {
        return decoration != null && decoration.getBlock() instanceof AmethystClusterBlock
                && decoration.hasProperty(BlockStateProperties.FACING);
    }

    public static void applyAmethystTransform(PoseStack poseStack, Direction facing, float scale) {
        float min = HollowLogRenderConfig.INTERIOR_MIN;
        float max = HollowLogRenderConfig.INTERIOR_MAX;
        float half = scale * 0.5F;
        switch (facing) {
            case UP -> poseStack.translate(0.5D - half, min, 0.5D - half);
            case DOWN -> poseStack.translate(0.5D - half, max - scale, 0.5D - half);
            case SOUTH -> poseStack.translate(0.5D - half, 0.5D - half, min);
            case NORTH -> poseStack.translate(0.5D - half, 0.5D - half, max - scale);
            case EAST -> poseStack.translate(min, 0.5D - half, 0.5D - half);
            case WEST -> poseStack.translate(max - scale, 0.5D - half, 0.5D - half);
        }
        poseStack.scale(scale, scale, scale);
    }

    public static InteractionResult tryCustomizeDecoration(Level level, BlockPos pos, Player player,
                                                         InteractionHand hand, HollowLogBlockEntity hollowBe) {
        return tryCustomizeDecoration(level, pos, player, hand, hollowBe, Direction.Axis.Y);
    }

    /**
     * Allows in-place customization of non-ArmorStand Hollow Log decorations
     * (Wrench rotation, lighting, and alignment).
     */
    public static InteractionResult tryCustomizeDecoration(Level level, BlockPos pos, Player player,
                                                         InteractionHand hand, HollowLogBlockEntity hollowBe,
                                                         Direction.Axis logAxis) {
        if (player == null || hollowBe == null) return InteractionResult.PASS;
        HollowLogRenderConfig config = hollowBe.getRenderConfig();
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;

        if (held.getItem() instanceof WrenchItem) {
            if (!level.isClientSide()) {
                BlockState dec = hollowBe.getDecorationState();
                if (!dec.isAir() && dec.getBlock() instanceof AmethystClusterBlock
                        && dec.hasProperty(BlockStateProperties.FACING)) {
                    Direction next = cycleWallDirections(dec.getValue(BlockStateProperties.FACING), logAxis);
                    hollowBe.setDecorationState(dec.setValue(BlockStateProperties.FACING, next));
                } else if (!dec.isAir() && dec.hasProperty(BlockStateProperties.FACING)) {
                    Direction next = cycleAllDirections(dec.getValue(BlockStateProperties.FACING));
                    hollowBe.setDecorationState(dec.setValue(BlockStateProperties.FACING, next));
                } else if (!dec.isAir() && HollowLogBlock.isValidFullBlockDecoration(dec.getBlock())) {
                    if (dec.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                        Direction next = dec.getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise();
                        hollowBe.setDecorationState(dec.setValue(BlockStateProperties.HORIZONTAL_FACING, next));
                    } else if (dec.hasProperty(BlockStateProperties.AXIS)) {
                        Direction.Axis cur = dec.getValue(BlockStateProperties.AXIS);
                        Direction.Axis next = switch (cur) {
                            case Y -> Direction.Axis.X;
                            case X -> Direction.Axis.Z;
                            case Z -> Direction.Axis.Y;
                        };
                        hollowBe.setDecorationState(dec.setValue(BlockStateProperties.AXIS, next));
                    } else {
                        return InteractionResult.PASS;
                    }
                } else {
                    config.rotateY(45.0F);
                }
                Services.PLATFORM.playStonePlace(level, pos);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }
        if (held.is(Items.GLOW_INK_SAC)) {
            if (!level.isClientSide()) {
                config.toggleFullBright();
                if (!player.getAbilities().instabuild) held.shrink(1);
                Services.PLATFORM.playStonePlace(level, pos);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }
        if (held.is(Items.FEATHER)) {
            if (!level.isClientSide()) {
                config.cycleAlignment();
                Services.PLATFORM.playStonePlace(level, pos);
            }
            return Services.PLATFORM.sidedSuccess(level.isClientSide());
        }
        return InteractionResult.PASS;
    }

    public static float defaultScaleForBlock(BlockState decoration) {
        if (decoration == null || decoration.isAir()) return 0.55F;
        Block block = decoration.getBlock();
        if (block instanceof HollowLogBlock) return 1.0F;
        if (HollowLogBlock.isValidFullBlockDecoration(block)) return 0.75F;
        if (block instanceof FlowerPotBlock) return 0.65F;
        if (block instanceof CampfireBlock || block instanceof CactusBlock
                || block instanceof DragonEggBlock
                || block instanceof SculkSensorBlock || block instanceof ConduitBlock
                || block instanceof SpawnerBlock) return 0.45F;
        if (block instanceof PointedDripstoneBlock || block instanceof BaseCoralPlantTypeBlock
                || block instanceof CoralBlock) return 0.50F;
        if (block instanceof AbstractChestBlock<?> || block instanceof EnderChestBlock
                || block instanceof BarrelBlock || block instanceof AnvilBlock) {
            return 0.38F;
        }
        CommonId id = Services.PLATFORM.getBlockId(block);
        if (id != null) {
            String path = id.getPath();
            if (path.contains("sniffer_egg") || path.contains("sculk_shrieker") || path.contains("sculk_catalyst")) {
                return 0.45F;
            }
            if (path.contains("chest") || path.contains("barrel") || path.contains("anvil")
                    || path.contains("enchanting_table") || path.contains("shulker_box")) {
                return 0.38F;
            }
            if (path.contains("decorated_pot")) {
                return 0.42F;
            }
        }
        return 0.55F;
    }

    public static float maxScaleForEntity(net.minecraft.world.entity.Entity entity) {
        if (entity == null) return 0.36F;
        float w = Math.max(entity.getBbWidth(), 0.25F);
        float h = Math.max(entity.getBbHeight(), 0.25F);
        return Math.min(0.45F, Math.min(0.66F / w, 0.70F / h));
    }

    public static float defaultScaleForEntity(net.minecraft.world.entity.Entity entity) {
        if (entity == null) return 0.35F;
        float maxDim = Math.max(entity.getBbWidth(), entity.getBbHeight());
        if (maxDim <= 0.01F) return 0.35F;
        return Math.min(maxScaleForEntity(entity), 0.58F / maxDim);
    }

    public static float resolveEntityScale(net.minecraft.world.entity.Entity entity, float cfgScale) {
        float max = maxScaleForEntity(entity);
        if (cfgScale > 0.01F && cfgScale < 0.30F) return max * 0.55F;
        if (cfgScale <= 0.01F) return max * 0.78F;
        return max;
    }

    public static float clampEntityScale(net.minecraft.world.entity.Entity entity, float requestedScale) {
        float effective = requestedScale > 0.0F ? requestedScale : defaultScaleForEntity(entity);
        return Math.min(effective, maxScaleForEntity(entity));
    }

    public static int resolveInteriorLight(Level level, BlockPos pos, BlockState logState, int fallbackLight) {
        if (level == null || pos == null) return fallbackLight;
        int base = Services.PLATFORM.getLightColor(level, pos);
        int bestBlock = (base >> 4) & 0xF;
        int bestSky = (base >> 20) & 0xF;
        for (Direction dir : Direction.values()) {
            if (!HollowLogBlock.isOpenEnd(logState, dir)) continue;
            int nLight = Services.PLATFORM.getLightColor(level, pos.relative(dir));
            bestBlock = Math.max(bestBlock, (nLight >> 4) & 0xF);
            bestSky = Math.max(bestSky, (nLight >> 20) & 0xF);
        }
        return (bestSky << 20) | (bestBlock << 4);
    }

    public static float defaultBaseYForBlock(BlockState decoration) {
        if (decoration == null || decoration.isAir()) return HollowLogRenderConfig.INTERIOR_MIN;
        if (decoration.getBlock() instanceof HollowLogBlock) return 0.0F;
        return HollowLogRenderConfig.INTERIOR_MIN;
    }
}
