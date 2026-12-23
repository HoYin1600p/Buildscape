package com.kingodogo.buildscape.adapter.client;

import com.kingodogo.buildscape.block.GlassJarBlockEntity;
import com.kingodogo.buildscape.client.workbench.ClientBlockColorCatalog;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public final class GlassJarSpecialRenderer implements SpecialModelRenderer<GlassJarSpecialRenderer.CachedState> {
    private static final int MAX_CACHE_SIZE = 256;

    public record CacheKey(Block block, int generation, CompoundTag storedItem, int itemCount,
                           CompoundTag liquidItem, int liquidLevel) {}

    public record CachedState(CacheKey key, GlassJarRenderer.State state) {
        @Override
        public boolean equals(Object other) {
            return other instanceof CachedState that && Objects.equals(this.key, that.key);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(this.key);
        }
    }

    private int cachedGeneration = -1;
    private final Map<CacheKey, CachedState> cache = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CacheKey, CachedState> eldest) {
            return size() > MAX_CACHE_SIZE;
        }
    };

    public static CacheKey keyFor(Block block, int generation, CompoundTag tag) {
        if (tag == null || tag.getBooleanOr("IsEmpty", false)) {
            return new CacheKey(block, generation, null, 0, null, 0);
        }
        CompoundTag stored = tag.getCompound("StoredItem").orElse(null);
        int count = 0;
        if (stored != null && !stored.isEmpty()) {
            Integer tagCount = stored.getInt("count").orElse(null);
            Integer legacyCount = stored.getInt("Count").orElse(null);
            int savedCount = tagCount != null ? tagCount : (legacyCount != null ? legacyCount : 1);
            int realCount = stored.getIntOr("RealCount", 0);
            if (savedCount > 0 || (tagCount == null && legacyCount != null && legacyCount != 0
                    && realCount > 0 && (byte) realCount == legacyCount.byteValue())) {
                count = com.kingodogo.buildscape.block.GlassJarCountHelper.resolveRealCount(savedCount, realCount, tagCount, legacyCount);
            }
        }
        CompoundTag storedKey = count > 0 ? stored.copy() : null;

        CompoundTag liquid = tag.getCompound("StoredLiquidItem").orElse(null);
        int level = liquid == null ? 0 : Math.max(0, tag.getIntOr("LiquidLevel", 0));
        CompoundTag liquidKey = level > 0 ? liquid.copy() : null;

        return new CacheKey(block, generation, storedKey, count, liquidKey, level);
    }

    @Override public CachedState extractArgument(ItemStack stack) {
        Block block = stack.getItem() instanceof BlockItem item ? item.getBlock()
                : Services.PLATFORM.getBlock(CommonId.of("buildscape", "glass_jar"));
        var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        int generation = ClientBlockColorCatalog.generation();
        CacheKey key = keyFor(block, generation, data == null ? null : data.getUnsafe());
        synchronized (cache) {
            if (cachedGeneration != generation) {
                cache.clear();
                cachedGeneration = generation;
            }
            CachedState existing = cache.get(key);
            if (existing != null) {
                return existing;
            }
        }
        GlassJarBlockEntity[] created = new GlassJarBlockEntity[1];
        Services.PLATFORM.wrapRegistryAction(() -> created[0] = new GlassJarBlockEntity(BlockPos.ZERO, block.defaultBlockState()));
        var jar = created[0];
        var client = Minecraft.getInstance();
        if (data != null && client.level != null) data.loadInto(jar, client.level.registryAccess());
        GlassJarRenderer.State state = new GlassJarRenderer.State();
        GlassJarRenderer.extractContents(jar, state, 0, true);
        CachedState result = new CachedState(key, state);
        if (client.level != null || data == null) {
            synchronized (cache) {
                if (cachedGeneration == generation) {
                    cache.put(key, result);
                }
            }
        }
        return result;
    }

    @Override public void submit(CachedState state, PoseStack pose, SubmitNodeCollector collector,
            int light, int overlay, boolean foil, int outlineColor) {
        GlassJarRenderer.submitContents(state.state(), pose, collector, light, overlay, outlineColor);
    }

    @Override public void getExtents(Consumer<Vector3fc> output) {
        for (float x : new float[] {0.25F, 0.75F}) {
            for (float y : new float[] {0, 0.875F}) {
                for (float z : new float[] {0.25F, 0.75F}) output.accept(new Vector3f(x, y, z));
            }
        }
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<CachedState> {
        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());
        @Override public MapCodec<Unbaked> type() { return MAP_CODEC; }
        @Override public GlassJarSpecialRenderer bake(BakingContext context) { return new GlassJarSpecialRenderer(); }
    }
}
