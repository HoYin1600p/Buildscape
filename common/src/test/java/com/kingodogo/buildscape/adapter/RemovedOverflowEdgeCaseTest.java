package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.TestBootstrap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@Tag("needs-vanilla-minecraft")
class RemovedOverflowEdgeCaseTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.initialize();
    }

    @Test
    void legacyCount120WithoutRealCountClampsAndOverflows() {
        CompoundTag saved = chest();
        ListTag items = new ListTag();
        CompoundTag stack = new CompoundTag();
        stack.putString("id", "minecraft:diamond");
        stack.putByte("Count", (byte) 120);
        stack.putByte("Slot", (byte) 0);
        items.add(stack);
        saved.put("Items", items);

        ListTag converted = RemovedBlockEntityData.convertChest(saved, "minecraft:chest").getListOrEmpty("Items");
        assertEquals(2, converted.size());
        assertEquals(99, converted.getCompoundOrEmpty(0).getIntOr("count", 0));
        assertFalse(converted.getCompoundOrEmpty(0).contains("RealCount"));
        assertEquals(21, converted.getCompoundOrEmpty(1).getIntOr("count", 0));
        assertFalse(converted.getCompoundOrEmpty(1).contains("RealCount"));
    }

    @Test
    void wrappedByteCount0WithRealCount256UpgradesAndSplitsOverflow() {
        CompoundTag saved = chest();
        ListTag items = new ListTag();
        CompoundTag stack = new CompoundTag();
        stack.putString("id", "minecraft:emerald");
        stack.putByte("Count", (byte) 0);
        stack.putInt("RealCount", 256);
        stack.putByte("Slot", (byte) 0);
        items.add(stack);
        saved.put("Items", items);

        ListTag converted = RemovedBlockEntityData.convertChest(saved, "minecraft:chest").getListOrEmpty("Items");
        assertEquals(3, converted.size());
        assertEquals(99, converted.getCompoundOrEmpty(0).getIntOr("count", 0));
        assertEquals(99, converted.getCompoundOrEmpty(1).getIntOr("count", 0));
        assertEquals(58, converted.getCompoundOrEmpty(2).getIntOr("count", 0));
        for (int i = 0; i < converted.size(); i++) {
            assertFalse(converted.getCompoundOrEmpty(i).contains("RealCount"));
        }
    }

    @Test
    void modernCount64WithRealCount150ClampsOverflowsAndDropsRealCount() {
        CompoundTag saved = chest();
        ListTag items = new ListTag();
        CompoundTag stack = new CompoundTag();
        stack.putString("id", "minecraft:gold_ingot");
        stack.putInt("count", 64);
        stack.putInt("RealCount", 150);
        stack.putByte("Slot", (byte) 0);
        items.add(stack);
        saved.put("Items", items);

        ListTag converted = RemovedBlockEntityData.convertChest(saved, "minecraft:chest").getListOrEmpty("Items");
        assertEquals(2, converted.size());
        assertEquals(99, converted.getCompoundOrEmpty(0).getIntOr("count", 0));
        assertEquals(51, converted.getCompoundOrEmpty(1).getIntOr("count", 0));
        assertFalse(converted.getCompoundOrEmpty(0).contains("RealCount"));
        assertFalse(converted.getCompoundOrEmpty(1).contains("RealCount"));
    }

    private static CompoundTag chest() {
        CompoundTag saved = new CompoundTag();
        saved.putString("id", "buildscape:copper_chest");
        saved.putInt("x", 0);
        saved.putInt("y", 64);
        saved.putInt("z", 0);
        return saved;
    }
}
