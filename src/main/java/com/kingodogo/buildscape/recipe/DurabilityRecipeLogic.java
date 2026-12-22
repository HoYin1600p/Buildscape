package com.kingodogo.buildscape.recipe;

import com.kingodogo.buildscape.platform.Services;
import net.minecraft.world.item.ItemStack;

import java.security.SecureRandom;

public final class DurabilityRecipeLogic {
    private DurabilityRecipeLogic() {}

    private static final SecureRandom RANDOM = new SecureRandom();

    public static ItemStack getRemainingItem(ItemStack stack, int damageAmount) {
        if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;

        if ((stack.isDamageableItem() || stack.getMaxDamage() > 0)
                && !Services.PLATFORM.isArmorItem(stack)) {
            // Only the one tool used by this craft is returned, whatever the slot holds.
            ItemStack damagedStack = stack.copy();
            damagedStack.setCount(1);
            // A tool with durability that reports itself undamageable carries the Unbreakable flag.
            if (!damagedStack.isDamageableItem()) return damagedStack;
            int unbreakingLevel = Services.PLATFORM.getUnbreakingLevel(damagedStack);
            if (unbreakingLevel > 0
                    && RANDOM.nextFloat() >= 1.0f / (unbreakingLevel + 1.0f)) {
                return damagedStack;
            }

            long newDamage = (long) damagedStack.getDamageValue() + damageAmount;
            damagedStack.setDamageValue((int) Math.min(newDamage, Integer.MAX_VALUE));
            return newDamage < damagedStack.getMaxDamage() ? damagedStack : ItemStack.EMPTY;
        }

        return Services.PLATFORM.getCraftingRemainingItem(stack);
    }
}
