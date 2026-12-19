package com.kingodogo.buildscape.adapter.client;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import com.kingodogo.buildscape.mixin.SpriteAccessor;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.IntPredicate;

/** Texture-space coverage including a transparent texel of filtering padding. */
record HazeTextureBounds(float minU, float maxU, float minV, float maxV) {
    static final HazeTextureBounds FULL = new HazeTextureBounds(0, 1, 0, 1);
    static final HazeTextureBounds EMPTY = new HazeTextureBounds(0, 0, 0, 0);
    private static final Map<TextureAtlasSprite, Coverage> CACHE = new WeakHashMap<>();

    static HazeTextureBounds forSprite(TextureAtlasSprite sprite, int cutoff) {
        if (sprite == null) return FULL;
        Coverage cached = CACHE.get(sprite);
        if (cached == null) {
            var images = ((SpriteAccessor) sprite).buildscape$getImages();
            if (images == null || images.length == 0 || images[0] == null) return FULL;
            var image = images[0];
            int width = sprite.getWidth();
            int height = sprite.getHeight();
            if (width <= 0 || height <= 0) return FULL;
            int columns = image.getWidth() / width;
            int rows = image.getHeight() / height;
            if (columns <= 0 || rows <= 0) return FULL;
            int[] frames = validFrames(sprite.getUniqueFrames().toArray(), columns * rows);
            int[] alpha = readAlpha(width, height, frames,
                    (frame, x, y) -> image.getPixelRGBA((frame % columns) * width + x,
                            (frame / columns) * height + y));
            if (alpha == null) return FULL;
            cached = new Coverage(width, height, alpha);
            CACHE.put(sprite, cached);
        }
        Coverage coverage = cached;
        int clamped = Math.max(0, Math.min(255, cutoff));
        if (coverage.bounds[clamped] == null) coverage.bounds[clamped] = compute(coverage.width, coverage.height, index -> coverage.alpha[index] <= clamped);
        return coverage.bounds[clamped];
    }

    static int[] validFrames(int[] rawFrames, int maxFrames) {
        if (rawFrames == null || rawFrames.length == 0 || maxFrames <= 0) return new int[]{0};
        int count = 0;
        for (int frame : rawFrames) {
            if (frame >= 0 && frame < maxFrames) count++;
        }
        if (count == 0) return new int[]{0};
        if (count == rawFrames.length) return rawFrames;
        int[] filtered = new int[count];
        int i = 0;
        for (int frame : rawFrames) {
            if (frame >= 0 && frame < maxFrames) filtered[i++] = frame;
        }
        return filtered;
    }

    boolean isEmpty() { return minU == maxU || minV == maxV; }
    static int[] readAlpha(int width, int height, int[] frames, FramePixels pixels) {
        int[] alpha = new int[width * height];
        try {
            for (int frame : frames) for (int index = 0; index < alpha.length; index++) alpha[index] = Math.max(alpha[index], pixels.rgba(frame, index % width, index / width) >>> 24);
        } catch (IllegalStateException closedImage) { return null; }
        return alpha;
    }
    static HazeTextureBounds compute(int width, int height, IntPredicate transparent) {
        int minX = width, minY = height, maxX = -1, maxY = -1;
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) if (!transparent.test(y * width + x)) {
            minX = Math.min(minX, x); minY = Math.min(minY, y); maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
        }
        if (maxX < 0) return EMPTY;
        return new HazeTextureBounds(Math.max(0, minX - 1) / (float) width, Math.min(width, maxX + 2) / (float) width,
                Math.max(0, minY - 1) / (float) height, Math.min(height, maxY + 2) / (float) height);
    }
    private static final class Coverage {
        private final int width, height;
        private final int[] alpha;
        private final HazeTextureBounds[] bounds = new HazeTextureBounds[256];
        private Coverage(int width, int height, int[] alpha) { this.width = width; this.height = height; this.alpha = alpha; }
    }
    interface FramePixels { int rgba(int frame, int x, int y); }
}
