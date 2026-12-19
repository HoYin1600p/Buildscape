package com.kingodogo.buildscape.adapter.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class HazeTextureBoundsTest {
    @Test
    void nonAnimatedFrameOneFallsBackToFrameZero() {
        assertArrayEquals(new int[]{0}, HazeTextureBounds.validFrames(new int[]{1}, 1));
    }

    @Test
    void validFramesFiltersOutOfBoundsIndices() {
        assertArrayEquals(new int[]{0, 2}, HazeTextureBounds.validFrames(new int[]{0, 2, 5}, 4));
    }

    @Test
    void trimmedBoundsComputedForNonAnimatedSprite() {
        int size = 16;
        int[] frames = HazeTextureBounds.validFrames(new int[]{1}, 1);
        int[] alpha = HazeTextureBounds.readAlpha(size, size, frames, (frame, x, y) -> {
            if (frame != 0) throw new IllegalArgumentException("Out of bounds frame: " + frame);
            boolean opaque = x >= 4 && x <= 11 && y >= 4 && y <= 11;
            return opaque ? 0xFFFFFFFF : 0x00000000;
        });
        assertNotEquals(null, alpha);
        HazeTextureBounds bounds = HazeTextureBounds.compute(size, size, index -> alpha[index] <= 0);
        assertFalse(bounds.isEmpty());
        assertNotEquals(HazeTextureBounds.FULL, bounds);
        assertEquals(3f / 16f, bounds.minU());
        assertEquals(13f / 16f, bounds.maxU());
        assertEquals(3f / 16f, bounds.minV());
        assertEquals(13f / 16f, bounds.maxV());
    }
}
