package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.TestBootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class LegacyItemStackUpgradeTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.initialize();
    }

    @Test
    void upgrades1204CountTagStack() {
        CompoundTag legacy = new CompoundTag();
        legacy.putString("id", "minecraft:diamond_sword");
        legacy.putByte("Count", (byte) 1);
        CompoundTag tag = new CompoundTag();
        CompoundTag display = new CompoundTag();
        display.putString("Name", "{\"text\":\"Old Blade\"}");
        tag.put("display", display);
        legacy.put("tag", tag);

        assertEquals(3465, ValueInputData.detectLegacyStackVersion(legacy));
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        CompoundTag upgraded = ValueInputData.upgradeStackTag(legacy, current);
        assertEquals("minecraft:diamond_sword", upgraded.getStringOr("id", ""));
        assertEquals(1, upgraded.getIntOr("count", 0));
        assertFalse(upgraded.contains("Count"));
        assertFalse(upgraded.contains("tag"));
    }

    @Test
    void upgrades1214LegacyComponentStructures() {
        CompoundTag stack = new CompoundTag();
        stack.putString("id", "minecraft:leather_chestplate");
        stack.putInt("count", 1);
        CompoundTag components = new CompoundTag();
        CompoundTag ench = new CompoundTag();
        CompoundTag levels = new CompoundTag();
        levels.putInt("minecraft:unbreaking", 3);
        ench.put("levels", levels);
        components.put("minecraft:enchantments", ench);
        CompoundTag dyed = new CompoundTag();
        dyed.putInt("rgb", 0xFF0000);
        components.put("minecraft:dyed_color", dyed);
        components.putString("minecraft:custom_name", "{\"text\":\"Sword\"}");
        stack.put("components", components);

        assertEquals(4189, ValueInputData.detectLegacyStackVersion(stack));
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        CompoundTag upgraded = ValueInputData.upgradeStackTag(stack, current);
        CompoundTag upgradedComponents = upgraded.getCompound("components").orElseThrow();
        CompoundTag upgradedEnch = upgradedComponents.getCompound("minecraft:enchantments").orElseThrow();
        assertFalse(upgradedEnch.contains("levels"));
        assertEquals(3, upgradedEnch.getIntOr("minecraft:unbreaking", 0));
        assertEquals(0xFF0000, upgradedComponents.getIntOr("minecraft:dyed_color", 0));
        var name = upgradedComponents.get("minecraft:custom_name");
        assertNotNull(name);
        assertFalse(name instanceof StringTag s && s.value().startsWith("{"),
                "JSON custom_name should be unflattened: " + name);
    }

    @Test
    void renamesChainToIronChainAndSkipsModernStacks() {
        CompoundTag chain = new CompoundTag();
        chain.putString("id", "minecraft:chain");
        chain.putInt("count", 4);
        assertEquals(4189, ValueInputData.detectLegacyStackVersion(chain));
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        CompoundTag upgraded = ValueInputData.upgradeStackTag(chain, current);
        assertEquals("minecraft:iron_chain", upgraded.getStringOr("id", ""));
        assertEquals(4, upgraded.getIntOr("count", 0));

        CompoundTag modern = new CompoundTag();
        modern.putString("id", "minecraft:stone");
        modern.putInt("count", 1);
        assertEquals(0, ValueInputData.detectLegacyStackVersion(modern));
    }
}
