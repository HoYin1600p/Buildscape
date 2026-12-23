package com.kingodogo.buildscape.adapter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Fill and empty transfers for the experience cauldron. */
public final class ExperienceCauldronInteractions {
    public static final CauldronInteraction.InteractionMap INTERACTIONS =
            CauldronInteraction.newInteractionMap("buildscape_experience");

    private ExperienceCauldronInteractions() {}

    public static void register(Item xpBucket) {
        INTERACTIONS.map().put(Items.BUCKET, (state, level, pos, player, hand, stack) -> {
            if (state.getValue(LayeredCauldronBlock.LEVEL) != 3) return InteractionResult.PASS;
            return transfer(level, pos, player, hand, stack, Blocks.CAULDRON.defaultBlockState(),
                    xpBucket, SoundEvents.BUCKET_FILL, Stats.USE_CAULDRON);
        });
        INTERACTIONS.map().put(Items.GLASS_BOTTLE, (state, level, pos, player, hand, stack) -> {
            int fill = state.getValue(LayeredCauldronBlock.LEVEL);
            BlockState next = fill > 1 ? state.setValue(LayeredCauldronBlock.LEVEL, fill - 1)
                    : Blocks.CAULDRON.defaultBlockState();
            return transfer(level, pos, player, hand, stack, next,
                    Items.EXPERIENCE_BOTTLE, SoundEvents.BOTTLE_FILL, Stats.USE_CAULDRON);
        });
        INTERACTIONS.map().put(xpBucket, (state, level, pos, player, hand, stack) -> {
            if (state.getValue(LayeredCauldronBlock.LEVEL) >= 3) return InteractionResult.PASS;
            return transfer(level, pos, player, hand, stack, state.setValue(LayeredCauldronBlock.LEVEL, 3),
                    Items.BUCKET, SoundEvents.BUCKET_EMPTY, Stats.FILL_CAULDRON);
        });
        INTERACTIONS.map().put(Items.EXPERIENCE_BOTTLE, (state, level, pos, player, hand, stack) -> {
            int fill = state.getValue(LayeredCauldronBlock.LEVEL);
            // A full cauldron still consumes the click so the bottle is not thrown.
            if (fill >= 3) return InteractionResult.sidedSuccess(level.isClientSide());
            return transfer(level, pos, player, hand, stack, state.setValue(LayeredCauldronBlock.LEVEL, fill + 1),
                    Items.GLASS_BOTTLE, SoundEvents.BOTTLE_EMPTY, Stats.FILL_CAULDRON);
        });
    }

    private static InteractionResult transfer(Level level, BlockPos pos, Player player, InteractionHand hand,
            ItemStack stack, BlockState next, Item result, SoundEvent sound, ResourceLocation stat) {
        if (!level.isClientSide()) {
            player.awardStat(stat);
            level.setBlockAndUpdate(pos, next);
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
                ItemStack returned = new ItemStack(result);
                if (stack.isEmpty()) player.setItemInHand(hand, returned);
                else if (!player.getInventory().add(returned)) player.drop(returned, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
