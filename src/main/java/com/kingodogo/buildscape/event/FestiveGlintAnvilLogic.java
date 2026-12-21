package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.item.ModItems;
import com.kingodogo.buildscape.util.FestiveGlintHelper;
import net.minecraft.world.item.ItemStack;

public final class FestiveGlintAnvilLogic {

    private FestiveGlintAnvilLogic() {}

    public static class AnvilResult {
        public final ItemStack output;
        public final int cost;
        public final int materialCost;

        public AnvilResult(ItemStack output, int cost, int materialCost) {
            this.output = output;
            this.cost = cost;
            this.materialCost = materialCost;
        }
    }

    public static int computeOutputCount(int leftCount) {
        return leftCount > 0 ? 1 : 0;
    }

    public static int computeRemainingLeftCount(int leftCount, int takenCount) {
        if (leftCount <= 0) {
            return 0;
        }
        int taken = Math.max(0, takenCount);
        return Math.max(0, leftCount - taken);
    }

    public static AnvilResult processAnvil(ItemStack left, ItemStack right, String renameText) {
        if (left.isEmpty() || right.isEmpty()) {
            return null;
        }

        net.minecraft.world.item.Item shard = com.kingodogo.buildscape.platform.Services.PLATFORM.getItem(new com.kingodogo.buildscape.util.CommonId("buildscape", "festive_glint_shard"));
        if ((shard != null && right.is(shard)) || right.getItem() instanceof com.kingodogo.buildscape.item.FestiveGlintShardItem) {
            if (!FestiveGlintHelper.isEnchantedItem(left)) {
                return null;
            }

            ItemStack output = left.copy();
            output.setCount(computeOutputCount(left.getCount()));
            FestiveGlintHelper.applyFestiveGlint(output);
            if (renameText != null && !renameText.isEmpty()) {
                if (!renameText.equals(left.getHoverName().getString())) {
                    com.kingodogo.buildscape.platform.Services.PLATFORM.setItemCustomName(output,
                            com.kingodogo.buildscape.util.ComponentHelper.literal(renameText));
                }
            } else {
                com.kingodogo.buildscape.platform.Services.PLATFORM.setItemCustomName(output, null);
            }

            return new AnvilResult(output, 0, 0);
        }

        return null;
    }
}
