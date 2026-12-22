package com.kingodogo.buildscape.adapter.client;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GlassJarCacheKeyTest {
    @Test
    void equalJarContentsProduceEqualCacheKeysAndCachedStates() {
        CompoundTag tagA = jarWithFood("minecraft:apple", 5);
        CompoundTag tagB = jarWithFood("minecraft:apple", 5);

        var keyA = GlassJarSpecialRenderer.keyFor(null, 3, tagA);
        var keyB = GlassJarSpecialRenderer.keyFor(null, 3, tagB);
        assertEquals(keyA, keyB);
        assertEquals(keyA.hashCode(), keyB.hashCode());

        var stateA = new GlassJarSpecialRenderer.CachedState(keyA, null);
        var stateB = new GlassJarSpecialRenderer.CachedState(keyB, null);
        assertEquals(stateA, stateB);
        assertEquals(stateA.hashCode(), stateB.hashCode());
    }

    @Test
    void distinctCountsLiquidsLevelsOrGenerationsProduceDifferentKeys() {
        var food5 = GlassJarSpecialRenderer.keyFor(null, 1, jarWithFood("minecraft:apple", 5));
        var food6 = GlassJarSpecialRenderer.keyFor(null, 1, jarWithFood("minecraft:apple", 6));
        var otherGen = GlassJarSpecialRenderer.keyFor(null, 2, jarWithFood("minecraft:apple", 5));
        var liquid2 = GlassJarSpecialRenderer.keyFor(null, 1, jarWithLiquid("minecraft:honey_bottle", 2));
        var liquid4 = GlassJarSpecialRenderer.keyFor(null, 1, jarWithLiquid("minecraft:honey_bottle", 4));

        assertNotEquals(food5, food6);
        assertNotEquals(food5, otherGen);
        assertNotEquals(liquid2, liquid4);
        assertNotEquals(food5, liquid2);
    }

    @Test
    void emptyAndNullTagsNormalizeToSameKey() {
        CompoundTag empty = new CompoundTag();
        empty.putBoolean("IsEmpty", true);
        assertEquals(GlassJarSpecialRenderer.keyFor(null, 1, null),
                GlassJarSpecialRenderer.keyFor(null, 1, empty));
    }

    private static CompoundTag jarWithFood(String itemId, int count) {
        CompoundTag stored = new CompoundTag();
        stored.putString("id", itemId);
        stored.putInt("count", count);
        CompoundTag root = new CompoundTag();
        root.putBoolean("IsEmpty", false);
        root.put("StoredItem", stored);
        return root;
    }

    private static CompoundTag jarWithLiquid(String itemId, int level) {
        CompoundTag liquid = new CompoundTag();
        liquid.putString("id", itemId);
        liquid.putInt("count", 1);
        CompoundTag root = new CompoundTag();
        root.putBoolean("IsEmpty", false);
        root.put("StoredLiquidItem", liquid);
        root.putInt("LiquidLevel", level);
        return root;
    }
}
