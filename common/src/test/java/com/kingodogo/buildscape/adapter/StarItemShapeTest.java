package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.TestBootstrap;
import com.kingodogo.buildscape.block.StarBlock;
import com.kingodogo.buildscape.block.StarShape;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Tag("needs-vanilla-minecraft")
class StarItemShapeTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.initialize();
    }

    @Test
    void resettingToClassicRemovesShapeAndClearsEmptyBlockStateComponent() {
        ItemStack stack = new ItemStack(Items.NETHER_STAR);
        PlatformAdapterBase.applyStarItemShape(stack, StarShape.NO_BASE);

        BlockItemStateProperties shaped = stack.get(DataComponents.BLOCK_STATE);
        assertNotNull(shaped);
        assertEquals(StarShape.NO_BASE, shaped.get(StarBlock.SHAPE));

        PlatformAdapterBase.applyStarItemShape(stack, StarShape.CLASSIC);
        assertNull(stack.get(DataComponents.BLOCK_STATE));
    }

    @Test
    void resettingToClassicRemovesShapeWhilePreservingOtherBlockStateProperties() {
        ItemStack stack = new ItemStack(Items.NETHER_STAR);
        stack.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("lit", "true")));
        PlatformAdapterBase.applyStarItemShape(stack, StarShape.NO_BASE);

        BlockItemStateProperties shaped = stack.get(DataComponents.BLOCK_STATE);
        assertNotNull(shaped);
        assertEquals(StarShape.NO_BASE, shaped.get(StarBlock.SHAPE));
        assertEquals("true", shaped.properties().get("lit"));

        PlatformAdapterBase.applyStarItemShape(stack, StarShape.CLASSIC);
        BlockItemStateProperties reset = stack.get(DataComponents.BLOCK_STATE);
        assertNotNull(reset);
        assertFalse(reset.properties().containsKey(StarBlock.SHAPE.getName()));
        assertEquals("true", reset.properties().get("lit"));
    }

    @Test
    void resettingToClassicLeavesUnrelatedBlockStateUntouched() {
        ItemStack stack = new ItemStack(Items.NETHER_STAR);
        BlockItemStateProperties original = new BlockItemStateProperties(Map.of("lit", "true"));
        stack.set(DataComponents.BLOCK_STATE, original);

        PlatformAdapterBase.applyStarItemShape(stack, StarShape.CLASSIC);
        assertEquals(original, stack.get(DataComponents.BLOCK_STATE));
    }
}
