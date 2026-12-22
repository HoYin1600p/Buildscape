package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.client.tooltip.BuildersPouchTooltipData;
import com.kingodogo.buildscape.client.tooltip.ShulkerBoxTooltipData;
import com.kingodogo.buildscape.config.CosmeticsConfig;
import com.kingodogo.buildscape.item.BuildersPouchItem;
import com.kingodogo.buildscape.item.FestiveStockingItem;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TagTooltipHandler {

    public static boolean isShulkerPreviewEnabled() {
        try {
            Player player = Services.PLATFORM.getClientPlayer();
            if (player != null) {
                return CosmeticsConfig.get().getShulkerPreview(player.getUUID());
            }
            return CosmeticsConfig.get().getShulkerPreview(null);
        } catch (Throwable t) {
            return true;
        }
    }

    public static void handleItemTooltip(ItemStack stack, List<Component> tooltips) {
        try {
            if (stack == null || stack.isEmpty()) return;

            if (stack.getItem() instanceof BlockItem blockItem
                    && blockItem.getBlock() instanceof com.kingodogo.buildscape.block.StarBlock) {
                com.kingodogo.buildscape.block.StarBlock.appendShapeTooltip(stack, line -> addOnce(tooltips, line));
            }

            com.kingodogo.buildscape.rewards.RewardDefinition rewardDef =
                    com.kingodogo.buildscape.rewards.RewardRegistry.getByItemStack(stack);
            if (rewardDef != null) {
                com.kingodogo.buildscape.rewards.PlayerUnlockManager.checkForRemoteUpdatesIfStale();
                boolean alreadyTagged = tooltips.stream().anyMatch(c -> {
                    String s = c.getString();
                    return s.startsWith("Insider Reward") || s.startsWith("Locked Reward")
                            || s.startsWith("DEV Reward") || s.startsWith("DEV-Only Reward");
                });
                if (!alreadyTagged) {
                    boolean unlocked = com.kingodogo.buildscape.rewards.PlayerUnlockManager
                            .clientCanAccessItemId(rewardDef.itemId());
                    if (rewardDef.devOnly()) {
                        tooltips.add(com.kingodogo.buildscape.util.ComponentHelper.literal(
                                unlocked ? "DEV Reward (Unlocked)" : "DEV-Only Reward (Locked)")
                                .withStyle(unlocked ? net.minecraft.ChatFormatting.LIGHT_PURPLE
                                        : net.minecraft.ChatFormatting.RED));
                    } else {
                        tooltips.add(com.kingodogo.buildscape.util.ComponentHelper.literal(
                                unlocked ? "Insider Reward (Unlocked)" : "Locked Reward: Redeem in Buildscape Config -> Rewards")
                                .withStyle(unlocked ? net.minecraft.ChatFormatting.GREEN
                                        : net.minecraft.ChatFormatting.RED));
                    }
                }
            }

            if (stack.getItem() instanceof FestiveStockingItem) {
                CompoundTag tag = Services.PLATFORM.getCustomData(stack, false);
                if (tag != null) {
                    CompoundTag storedTag = Services.PLATFORM.getTagCompound(tag, "StoredItem");
                    if (storedTag != null && !storedTag.isEmpty()) {
                        ItemStack storedItem = Services.PLATFORM.loadSingleItemStack(storedTag);
                        if (!storedItem.isEmpty()) {
                            addOnce(tooltips,
                                Services.PLATFORM.translatable(
                                    "tooltip.buildscape.festive_stocking.contains",
                                    storedItem.getCount(),
                                    storedItem.getDisplayName()
                                )
                            );
                        }
                    }
                }
            }

            if (!isShulkerPreviewEnabled()) {
                return;
            }

            if (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock) {
                CompoundTag tag = Services.PLATFORM.getCustomData(stack, false);
                CompoundTag blockEntityTag = tag != null ? Services.PLATFORM.getTagCompound(tag, "BlockEntityTag") : null;
                if (blockEntityTag != null && (blockEntityTag.contains("GhostFilters") || blockEntityTag.contains("Items"))) {
                    if (blockEntityTag.get("Items") instanceof net.minecraft.nbt.ListTag contents && !contents.isEmpty()) {
                        // Index 0 is the box's own name, which may look like a content line.
                        for (int i = tooltips.size() - 1; i > 0; i--) {
                            if (isShulkerContentLine(tooltips.get(i).getString())) tooltips.remove(i);
                        }
                    }
                    if (!Services.PLATFORM.hasShiftDown()) {
                        addOnce(tooltips, Services.PLATFORM.translatable("tooltip.buildscape.hold_shift_contents"));
                    }
                }
            } else if (stack.getItem() instanceof BuildersPouchItem) {
                if (!Services.PLATFORM.hasShiftDown()) {
                    addOnce(tooltips, Services.PLATFORM.translatable("tooltip.buildscape.hold_shift_contents"));
                }
            }
        } catch (Throwable t) {
            BuildscapeCommon.logError("TagTooltipHandler: Suppressed tooltip error", t);
        }
    }

    private static boolean isShulkerContentLine(String line) {
        return line.matches(".+ x\\d+")
                || matchesCountTranslation(line, "container.shulkerBox.more")
                || matchesCountTranslation(line, "item.container.more_items");
    }

    private static boolean matchesCountTranslation(String line, String key) {
        String template = Services.PLATFORM.translatable(key, "\u0000").getString();
        int at = template.indexOf('\u0000');
        return at >= 0 && line.length() >= template.length()
                && line.startsWith(template.substring(0, at)) && line.endsWith(template.substring(at + 1));
    }

    /**
     * Forge/NeoForge run handleItemTooltip from ItemTooltipEvent and again from the screen tooltip mixin on the
     * same list, so every line is added only if an identical line is not already present.
     */
    private static void addOnce(List<Component> tooltips, Component line) {
        String text = line.getString();
        for (Component existing : tooltips) {
            if (existing != null && text.equals(existing.getString())) {
                return;
            }
        }
        tooltips.add(line);
    }

    @Nullable
    public static ShulkerBoxTooltipData getShulkerTooltipData(ItemStack stack) {
        try {
            if (stack == null || stack.isEmpty()) return null;
            if (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock sbb) {
                CompoundTag tag = Services.PLATFORM.getCustomData(stack, false);
                CompoundTag blockEntityTag = tag != null ? Services.PLATFORM.getTagCompound(tag, "BlockEntityTag") : null;
                if (blockEntityTag != null && (blockEntityTag.contains("GhostFilters") || blockEntityTag.contains("Items"))) {
                    NonNullList<ItemStack> filterStacks = NonNullList.withSize(27, ItemStack.EMPTY);
                    NonNullList<ItemStack> realStacks = NonNullList.withSize(27, ItemStack.EMPTY);
                    boolean hasAnyData = false;

                    List<String> ghostFilters = Services.PLATFORM.getTagStringList(blockEntityTag, "GhostFilters");
                    if (ghostFilters != null && !ghostFilters.isEmpty()) {
                        for (int i = 0; i < 27 && i < ghostFilters.size(); i++) {
                            String id = ghostFilters.get(i);
                            CommonId cid = CommonId.tryParse(id);
                            if (cid != null) {
                                Item item = Services.PLATFORM.getItem(cid);
                                if (item != null && item != Items.AIR) {
                                    ItemStack ghostStack = new ItemStack(item);
                                    Services.PLATFORM.updateCustomData(ghostStack, t -> t.putBoolean("ghost", true));
                                    filterStacks.set(i, ghostStack);
                                    hasAnyData = true;
                                }
                            }
                        }
                    }

                    if (blockEntityTag.contains("Items")) {
                        Services.PLATFORM.loadAllItems(blockEntityTag, realStacks);
                        for (ItemStack item : realStacks) {
                            if (!item.isEmpty()) {
                                hasAnyData = true;
                                break;
                            }
                        }
                    }

                    if (hasAnyData) {
                        return new ShulkerBoxTooltipData(filterStacks, realStacks, sbb.getColor());
                    }
                }
            }
        } catch (Throwable t) {
            BuildscapeCommon.logError("TagTooltipHandler: Error reading shulker tooltip data", t);
        }
        return null;
    }

    @Nullable
    public static BuildersPouchTooltipData getBuildersPouchTooltipData(ItemStack stack) {
        try {
            if (stack == null || stack.isEmpty()) return null;
            if (stack.getItem() instanceof BuildersPouchItem) {
                NonNullList<ItemStack> filterStacks = NonNullList.withSize(BuildersPouchItem.SLOT_COUNT, ItemStack.EMPTY);
                NonNullList<ItemStack> realStacks = NonNullList.withSize(BuildersPouchItem.SLOT_COUNT, ItemStack.EMPTY);

                List<String> filters = BuildersPouchItem.getFilters(stack);
                for (int i = 0; i < BuildersPouchItem.SLOT_COUNT && i < filters.size(); i++) {
                    String id = filters.get(i);
                    CommonId cid = CommonId.tryParse(id);
                    if (cid != null) {
                        Item item = Services.PLATFORM.getItem(cid);
                        if (item != null && item != Items.AIR) {
                            ItemStack ghostStack = new ItemStack(item);
                            Services.PLATFORM.updateCustomData(ghostStack, t -> t.putBoolean("ghost", true));
                            filterStacks.set(i, ghostStack);
                        }
                    }
                }

                CompoundTag data = BuildersPouchItem.getData(stack, false);
                if (data != null && data.contains("Items")) {
                    Services.PLATFORM.loadAllItems(data, realStacks);
                }

                return new BuildersPouchTooltipData(filterStacks, realStacks);
            }
        } catch (Throwable t) {
            BuildscapeCommon.logError("TagTooltipHandler: Error reading builder pouch tooltip data", t);
        }
        return null;
    }
}
