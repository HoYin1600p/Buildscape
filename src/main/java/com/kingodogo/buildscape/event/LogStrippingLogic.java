package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.block.HollowLogBlockEntity;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
public final class LogStrippingLogic {

    private LogStrippingLogic() {}
    public static InteractionResult handleAxeStrip(Player player, Level level, InteractionHand hand, BlockPos pos) {
        if (player == null || level == null || pos == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!Services.PLATFORM.isAxeItem(held)) return InteractionResult.PASS;

        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        CommonId blockId = Services.PLATFORM.getBlockId(block);
        if (blockId == null || !"buildscape".equals(blockId.getNamespace())) return InteractionResult.PASS;

        String path = blockId.getPath();
        String strippedPath = null;
        if (path.startsWith("hollow_")) {
            strippedPath = "stripped_hollow_" + path.substring("hollow_".length());
        } else if (!path.startsWith("stripped_")) {
            strippedPath = "stripped_" + path;
        }

        if (strippedPath == null) return InteractionResult.PASS;

        Block targetBlock = Services.PLATFORM.getBlock(CommonId.of(blockId.getNamespace(), strippedPath));
        if (targetBlock == null || targetBlock == Blocks.AIR || targetBlock == block) {
            return InteractionResult.PASS;
        }

        BlockState nextState = copyStateProperties(state, targetBlock.defaultBlockState());

        if (!level.isClientSide()) {
            BlockState glassNeg = null;
            BlockState glassPos = null;
            BlockState deco = null;
            ItemStack decoItem = ItemStack.EMPTY;
            ItemStack displayItem = ItemStack.EMPTY;
            String fluid = null;
            int lavaTicks = 0;
            java.util.UUID lavaPlacedBy = null;
            java.util.UUID glassPlacedBy = null;
            com.kingodogo.buildscape.block.hollow.HollowLogArmorStandData savedStand = null;
            com.kingodogo.buildscape.block.hollow.HollowLogRenderConfig savedConfig = null;
            if (level.getBlockEntity(pos) instanceof HollowLogBlockEntity oldBe) {
                glassNeg = oldBe.getGlassCoverNeg();
                glassPos = oldBe.getGlassCoverPos();
                deco = oldBe.getDecorationState();
                decoItem = oldBe.getDecorationItem().copy();
                displayItem = oldBe.getDisplayItem().copy();
                fluid = oldBe.getFluidType();
                lavaTicks = oldBe.getLavaTicks();
                lavaPlacedBy = oldBe.getLavaPlacedByPlayer();
                glassPlacedBy = oldBe.getGlassPlacedByPlayer();
                if (oldBe.getArmorStandData().isPresent()) {
                    savedStand = new com.kingodogo.buildscape.block.hollow.HollowLogArmorStandData();
                    savedStand.copyFrom(oldBe.getArmorStandData());
                }
                if (!oldBe.getRenderConfig().isDefault()) {
                    savedConfig = new com.kingodogo.buildscape.block.hollow.HollowLogRenderConfig();
                    savedConfig.copyFrom(oldBe.getRenderConfig());
                }
                oldBe.setGlassCoverNeg(null);
                oldBe.setGlassCoverPos(null);
                oldBe.clearAllDecorations();
            }

            boolean hasAnyDeco = (deco != null && !deco.isAir()) || savedStand != null || !displayItem.isEmpty();
            if (nextState.hasProperty(com.kingodogo.buildscape.block.HollowLogBlock.HAS_DECORATION)) {
                nextState = nextState.setValue(com.kingodogo.buildscape.block.HollowLogBlock.HAS_DECORATION, hasAnyDeco);
            }
            level.setBlock(pos, nextState, 11);

            if (level.getBlockEntity(pos) instanceof HollowLogBlockEntity newBe) {
                if (glassNeg != null) newBe.setGlassCoverNeg(glassNeg);
                if (glassPos != null) newBe.setGlassCoverPos(glassPos);
                if (deco != null) newBe.setDecorationState(deco);
                if (!decoItem.isEmpty()) newBe.setDecorationItem(decoItem);
                if (!displayItem.isEmpty()) newBe.setDisplayItem(displayItem);
                if (savedStand != null) newBe.getArmorStandData().copyFrom(savedStand);
                if (savedConfig != null) newBe.getRenderConfig().copyFrom(savedConfig);
                if (fluid != null) newBe.setFluidType(fluid);
                newBe.setLavaTicks(lavaTicks);
                newBe.setLavaPlacedByPlayer(lavaPlacedBy);
                newBe.setGlassPlacedByPlayer(glassPlacedBy);
                newBe.setChanged();
                newBe.syncToClient();
            }

            Services.PLATFORM.playAxeStrip(level, pos);
            if (!player.getAbilities().instabuild) {
                Services.PLATFORM.hurtAndBreak(held, 1, player, hand);
            }
        }

        return InteractionResult.SUCCESS;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BlockState copyStateProperties(BlockState from, BlockState to) {
        for (Property prop : from.getProperties()) {
            if (to.hasProperty(prop)) {
                to = to.setValue(prop, from.getValue(prop));
            }
        }
        return to;
    }
}
