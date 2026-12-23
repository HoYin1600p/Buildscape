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
            ItemStack stored = platform.loadSingleItemStack(withParentDataVersion(beTag, itemTag, platform));
            if (!stored.isEmpty()) {
                int savedCount = stored.getCount();
                int count = GlassJarBlockEntity.resolveRealCount(savedCount,
                        platform.getTagInt(itemTag, "RealCount", 0),
                        itemTag.contains("count") ? platform.getTagInt(itemTag, "count", savedCount) : null,
                        itemTag.contains("Count") ? platform.getTagInt(itemTag, "Count", savedCount) : null);
                tooltip.accept(platform.literal(
                        "Stored: " + stored.getHoverName().getString() + " x" + count)
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        CompoundTag liquidTag = platform.getTagCompound(beTag, "StoredLiquidItem");
        if (liquidTag != null && !liquidTag.isEmpty()) {
            ItemStack liquid = platform.loadSingleItemStack(withParentDataVersion(beTag, liquidTag, platform));
            int liquidLevel = platform.getTagInt(beTag, "LiquidLevel", 0);
            if (!liquid.isEmpty() && liquidLevel > 0) {
                int max = GlassJarBlockEntity.getLiquidCap(liquid);
                tooltip.accept(platform.literal(
                        "Stored Liquid: " + liquid.getHoverName().getString() + " (" + liquidLevel + "/" + max + ")")
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /** Only the block entity tag records which game version wrote the nested item tags. */
    private static CompoundTag withParentDataVersion(CompoundTag beTag, CompoundTag itemTag, IPlatformAdapter platform) {
        int dataVersion = platform.getTagInt(beTag, "DataVersion", 0);
        if (dataVersion <= 0 || itemTag.contains("DataVersion")) return itemTag;
        CompoundTag versioned = itemTag.copy();
        versioned.putInt("DataVersion", dataVersion);
        return versioned;
    }
}
