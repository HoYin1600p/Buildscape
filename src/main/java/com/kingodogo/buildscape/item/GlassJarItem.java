package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.block.GlassJarBlockEntity;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

public class GlassJarItem extends BlockItem {

    public GlassJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static void appendStoredTooltipFromTag(CompoundTag beTag, Consumer<Component> tooltip) {
        if (beTag == null || Services.PLATFORM.getTagBoolean(beTag, "IsEmpty", false)) {
            return;
        }
        CompoundTag itemTag = Services.PLATFORM.getTagCompound(beTag, "StoredItem");
        if (itemTag != null && !itemTag.isEmpty()) {
            ItemStack stored = Services.PLATFORM.loadSingleItemStack(itemTag);
            int count = Services.PLATFORM.getTagInt(itemTag, "RealCount", stored.getCount());
            if (!stored.isEmpty() && count > 0) {
                tooltip.accept(ComponentHelper.literal(
                        "Stored: " + stored.getHoverName().getString() + " x" + count)
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        CompoundTag liquidTag = Services.PLATFORM.getTagCompound(beTag, "StoredLiquidItem");
        if (liquidTag != null && !liquidTag.isEmpty()) {
            ItemStack liquid = Services.PLATFORM.loadSingleItemStack(liquidTag);
            int liquidLevel = Services.PLATFORM.getTagInt(beTag, "LiquidLevel", 0);
            if (!liquid.isEmpty() && liquidLevel > 0) {
                int max = GlassJarBlockEntity.getLiquidCap(liquid);
                tooltip.accept(ComponentHelper.literal(
                        "Stored Liquid: " + liquid.getHoverName().getString() + " (" + liquidLevel + "/" + max + ")")
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
