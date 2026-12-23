package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.block.entity.CompoundTagData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Saved mod trader offers in the 1.20.4 {id, Count} form must keep their stack sizes. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class LegacyTraderOffersUpgradeTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static CompoundTag legacyStack(String id, int count) {
        CompoundTag item = new CompoundTag();
        item.putString("id", id);
        item.putByte("Count", (byte) count);
        return item;
    }

    @Test
    void legacyOfferStacksKeepTheirCounts() {
        CompoundTag recipe = new CompoundTag();
        recipe.put("buy", legacyStack("minecraft:diamond", 12));
        recipe.put("buyB", legacyStack("minecraft:air", 0));
        recipe.put("sell", legacyStack("buildscape:confetti", 32));
        ListTag recipes = new ListTag();
        recipes.add(recipe);
        CompoundTag offers = new CompoundTag();
        offers.put("Recipes", recipes);
        CompoundTag entity = new CompoundTag();
        entity.put("Offers", offers);

        CompoundTagData.upgradeLegacyOffers(entity);

        assertEquals("minecraft:diamond", recipe.getCompound("buy").getString("id"));
        assertEquals(12, recipe.getCompound("buy").getInt("count"));
        assertEquals("buildscape:confetti", recipe.getCompound("sell").getString("id"));
        assertEquals(32, recipe.getCompound("sell").getInt("count"));
        assertFalse(recipe.contains("buyB"));
    }
}
