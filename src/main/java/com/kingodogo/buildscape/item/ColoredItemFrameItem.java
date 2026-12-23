package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

public class ColoredItemFrameItem extends Item {

    private final String colorVariant;

    public ColoredItemFrameItem(Properties properties, String colorVariant) {
        super(properties);
        this.colorVariant = colorVariant;
    }

    public String getColorVariant() {
        return colorVariant;
    }

    public void appendColoredItemFrameTooltip(ItemStack stack, Consumer<Component> tooltip) {
        if ("invisible".equals(this.colorVariant)) {
            tooltip.accept(ComponentHelper.translatable("item.buildscape.invisible_item_frame.tooltip").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Build height, world protection and claim checks for the position an item spawns its entity in. */
    static boolean canSpawnAt(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player,
                              net.minecraft.core.BlockPos pos, net.minecraft.core.Direction face, ItemStack stack) {
        return canSpawnAt(level, player, pos, pos, face, stack);
    }

    /** As above, with {@code usePos} one {@code face} step from the block Adventure CanPlaceOn must match. */
    static boolean canSpawnAt(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player,
                              net.minecraft.core.BlockPos pos, net.minecraft.core.BlockPos usePos,
                              net.minecraft.core.Direction face, ItemStack stack) {
        if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos)) return false;
        if (player == null) return true;
        return level.mayInteract(player, pos) && player.mayUseItemAt(usePos, face, stack)
                && (!(player instanceof net.minecraft.server.level.ServerPlayer sp)
                || com.kingodogo.buildscape.platform.Services.PLATFORM.canRotateBlock(sp, pos));
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        net.minecraft.core.BlockPos clickedPos = context.getClickedPos();
        net.minecraft.core.Direction face = context.getClickedFace();
        net.minecraft.core.BlockPos placePos = clickedPos.relative(face);
        net.minecraft.world.entity.player.Player player = context.getPlayer();
        ItemStack itemStack = context.getItemInHand();
        net.minecraft.world.level.Level level = context.getLevel();

        if (!canSpawnAt(level, player, placePos, face, itemStack)) {
            return net.minecraft.world.InteractionResult.FAIL;
        }

        net.minecraft.world.entity.Entity itemFrame = com.kingodogo.buildscape.platform.Services.PLATFORM.createColoredItemFrameEntity(level, placePos, face, colorVariant);
        if (itemFrame instanceof net.minecraft.world.entity.decoration.HangingEntity hanging) {
            if (!hanging.survives()) {
                return net.minecraft.world.InteractionResult.CONSUME;
            }
            if (!level.isClientSide()) {
                hanging.playPlacementSound();
                level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.ENTITY_PLACE, placePos);
                level.addFreshEntity(itemFrame);
                if (player != null && !player.getAbilities().instabuild) {
                    itemStack.shrink(1);
                }
            }
            return com.kingodogo.buildscape.platform.Services.PLATFORM.sidedSuccess(level.isClientSide());
        }
        return net.minecraft.world.InteractionResult.PASS;
    }
}
