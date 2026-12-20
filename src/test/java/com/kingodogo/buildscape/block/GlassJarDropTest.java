package com.kingodogo.buildscape.block;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure logic behind the glass jar content drops and the festive stocking support check (no game needed). */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class GlassJarDropTest {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void foodIsSplitIntoStacksThatAddUpToTheStoredCount() {
        assertArrayEquals(new int[] {64}, GlassJarBlockEntity.splitStackSizes(64, 64));
        assertArrayEquals(new int[] {16, 16, 16, 12}, GlassJarBlockEntity.splitStackSizes(60, 16));
        assertArrayEquals(new int[] {1, 1, 1}, GlassJarBlockEntity.splitStackSizes(3, 1));
        assertArrayEquals(new int[0], GlassJarBlockEntity.splitStackSizes(0, 64));
        assertArrayEquals(new int[] {1, 1}, GlassJarBlockEntity.splitStackSizes(2, 0));
    }

    @Test
    void stockingBreaksOnlyWhenTheBlockItHangsOnChanges() {
        // A stocking facing NORTH hangs on the block to its SOUTH.
        assertTrue(FestiveStockingBlock.losesSupport(Direction.NORTH, Direction.SOUTH, false));
        assertFalse(FestiveStockingBlock.losesSupport(Direction.NORTH, Direction.SOUTH, true));
        assertFalse(FestiveStockingBlock.losesSupport(Direction.NORTH, Direction.EAST, false));
        assertTrue(FestiveStockingBlock.losesSupport(Direction.UP, Direction.DOWN, false));
    }
}
