package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.block.GlassJarBlockEntity;
import com.kingodogo.buildscape.platform.IPlatformAdapter;
import com.kingodogo.buildscape.platform.Services;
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
        appendStoredTooltipFromTag(beTag, tooltip, Services.PLATFORM);
    }

    static void appendStoredTooltipFromTag(CompoundTag beTag, Consumer<Component> tooltip, IPlatformAdapter platform) {
        if (beTag == null || platform.getTagBoolean(beTag, "IsEmpty", false)) {
            return;
        }
        CompoundTag itemTag = platform.getTagCompound(beTag, "StoredItem");
        if (itemTag != null && !itemTag.isEmpty()) {
            ItemStack stored = platform.loadSingleItemStack(itemTag);
            int count = platform.getTagInt(itemTag, "RealCount", stored.getCount());
            if (!stored.isEmpty() && count > 0) {
                tooltip.accept(platform.literal(
                        "Stored: " + stored.getHoverName().getString() + " x" + count)
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        CompoundTag liquidTag = platform.getTagCompound(beTag, "StoredLiquidItem");
        if (liquidTag != null && !liquidTag.isEmpty()) {
            ItemStack liquid = platform.loadSingleItemStack(liquidTag);
            int liquidLevel = platform.getTagInt(beTag, "LiquidLevel", 0);
            if (!liquid.isEmpty() && liquidLevel > 0) {
                int max = GlassJarBlockEntity.getLiquidCap(liquid);
                tooltip.accept(platform.literal(
                        "Stored Liquid: " + liquid.getHoverName().getString() + " (" + liquidLevel + "/" + max + ")")
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
