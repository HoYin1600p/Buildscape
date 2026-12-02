package com.kingodogo.buildscape.block.hollow;

import com.kingodogo.buildscape.block.CloverBlock;
import com.kingodogo.buildscape.block.FlowerClusterBlock;
import com.kingodogo.buildscape.block.HollowLogBlock;
import com.kingodogo.buildscape.block.HollowPipeBlock;
import com.kingodogo.buildscape.block.PetalBlock;
import com.kingodogo.buildscape.block.PottedHazeBushBlock;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.level.block.state.BlockState;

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
                || block instanceof BarrelBlock
                || block instanceof AnvilBlock
                || block instanceof BrewingStandBlock
                || block instanceof EndRodBlock
                || block instanceof AmethystClusterBlock
                || block instanceof SeaPickleBlock
                || block instanceof TurtleEggBlock
                || block instanceof FlowerClusterBlock
                || block instanceof CloverBlock
                || block instanceof PetalBlock
                || block instanceof PottedHazeBushBlock) {
            return true;
        }
        CommonId id = Services.PLATFORM.getBlockId(block);
        if (id != null) {
            String path = id.getPath();
            return path.contains("decorated_pot") || path.contains("enchanting_table");
        }
        return false;
    }

    /**
     * Allows in-place customization of non-ArmorStand Hollow Log decorations
     * (rotation, scale preset, alignment, and full-bright lighting override).
     */
    public static InteractionResult tryCustomizeDecoration(Level level, BlockPos pos, Player player,
                                                         InteractionHand hand, HollowLogRenderConfig config) {
        if (player == null || config == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;

        if (held.is(Items.STICK) || held.is(Items.COMPASS)) {
            if (!level.isClientSide()) {
                config.rotateY(45.0F);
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
        if (held.is(Items.AMETHYST_SHARD)) {
            if (!level.isClientSide()) {
                config.cycleScalePreset();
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
        if (decoration == null || decoration.isAir()) return 0.75F;
        Block block = decoration.getBlock();
        if (block instanceof FlowerPotBlock) return 0.75F;
        if (block instanceof HollowLogBlock) return 1.0F;
        return 0.75F;
    }

    public static float defaultBaseYForBlock(BlockState decoration) {
        if (decoration == null || decoration.isAir()) return HollowLogRenderConfig.INTERIOR_MIN;
        if (decoration.getBlock() instanceof HollowLogBlock) return 0.0F;
        return HollowLogRenderConfig.INTERIOR_MIN;
    }
}
