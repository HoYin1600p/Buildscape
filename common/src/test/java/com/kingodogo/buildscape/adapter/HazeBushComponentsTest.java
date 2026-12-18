package com.kingodogo.buildscape.adapter;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The 1.20.1-1.20.4 haze bush keeps its drained state in the stack's NBT tag (no item components before 1.20.5). */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class HazeBushComponentsTest {
    private static HazeBushItem item;

    @BeforeAll
    static void bootstrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        com.kingodogo.buildscape.platform.Services.PLATFORM.wrapRegistryAction(
                () -> item = new HazeBushItem(Blocks.STONE, new Item.Properties()));
    }

    @Test
    void blockStateTagTakesPrecedenceOverTheLegacyFlag() {
        var stack = new ItemStack(Items.STICK);
        assertFalse(item.hasDrainedState(stack));
        var state = new CompoundTag();
        state.putString("has_haze", "false");
        var tag = stack.getOrCreateTag();
        tag.put("BlockStateTag", state);
        tag.putBoolean("HasHaze", true);
        assertTrue(item.hasDrainedState(stack));
        state.putString("has_haze", "true");
        tag.put("BlockStateTag", state);
        tag.putBoolean("HasHaze", false);
        assertFalse(item.hasDrainedState(stack));
        tag.remove("BlockStateTag");
        assertTrue(item.hasDrainedState(stack));
    }

    @Test
    void customDataFallbackAndWriterPreserveUnrelatedProperties() {
        var stack = new ItemStack(Items.STICK);
        stack.getOrCreateTag().putBoolean("HasHaze", true);
        assertFalse(item.hasDrainedState(stack));
        var state = new CompoundTag();
        state.putString("other", "retained");
        stack.getTag().put("BlockStateTag", state);
        stack.getTag().putInt("Unrelated", 7);
        item.writeDrainedState(stack);
        assertTrue(item.hasDrainedState(stack));
        var written = stack.getTag();
        assertFalse(written.getBoolean("HasHaze"));
        assertEquals(7, written.getInt("Unrelated"));
        assertEquals("retained", written.getCompound("BlockStateTag").getString("other"));
        assertEquals("false", written.getCompound("BlockStateTag").getString("has_haze"));
    }
}
