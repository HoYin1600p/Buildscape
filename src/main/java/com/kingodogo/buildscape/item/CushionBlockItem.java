package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.block.CushionBlock;
import com.kingodogo.buildscape.block.CushionSurface;
import com.kingodogo.buildscape.entity.CushionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class CushionBlockItem extends BlockItem {

    private final DyeColor color;

    public CushionBlockItem(Block block, Properties properties, DyeColor color) {
        super(block, properties);
        this.color = color;
    }

    public DyeColor getColor() {
        return color;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!com.kingodogo.buildscape.world.ModGameRules.isCushionEntitiesEnabled()
                || (context.getPlayer() != null && context.getPlayer().isShiftKeyDown())) {
            return super.useOn(context);
        }

        if (context.getClickedFace() == net.minecraft.core.Direction.DOWN) {
            return InteractionResult.FAIL;
        }

        Level level = context.getLevel();
        BlockPos supportPos = context.getClickedPos();
        BlockState support = level.getBlockState(supportPos);
        if (support.getBlock() instanceof CushionBlock) {
            return InteractionResult.FAIL;
        }
        double localX = context.getClickLocation().x - supportPos.getX();
        double localZ = context.getClickLocation().z - supportPos.getZ();
        double supportHeight = CushionSurface.topAt(support.getShape(level, supportPos), localX, localZ);
        Player player = context.getPlayer();

        // mayUseItemAt tests the block behind the given position, so step out to make it test the support.
        BlockPos usePos = supportPos.relative(context.getClickedFace());
        if (Double.isNaN(supportHeight) || (player != null && !player.mayUseItemAt(usePos, context.getClickedFace(), context.getItemInHand()))) {
            return super.useOn(context);
        }

        BlockPos targetPos = supportHeight >= 0.999D ? supportPos.above() : supportPos;
        if (!ColoredItemFrameItem.canSpawnAt(level, player, targetPos, usePos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        BlockState targetState = level.getBlockState(targetPos);
        if (targetState.getBlock() instanceof CushionBlock
                || (!targetState.isAir() && targetState.isCollisionShapeFullBlock(level, targetPos))) {
            return InteractionResult.FAIL;
        }
        if (!level.getEntitiesOfClass(Entity.class, new net.minecraft.world.phys.AABB(targetPos), e -> e instanceof CushionEntity).isEmpty()) {
            return InteractionResult.FAIL;
        }

        // The server owns both the spawn and the item cost, so a failed spawn costs nothing.
        if (!level.isClientSide()) {
            Entity entity = CushionEntity.create(level, supportPos, localX, localZ, supportHeight, this.color);
            if (entity == null || !level.addFreshEntity(entity)) {
                return InteractionResult.FAIL;
            }
            if (player == null || !player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }
        return com.kingodogo.buildscape.platform.Services.PLATFORM.sidedSuccess(level.isClientSide());
    }
}
