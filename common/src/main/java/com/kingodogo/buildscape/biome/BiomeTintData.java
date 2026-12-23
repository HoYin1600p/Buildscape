package com.kingodogo.buildscape.biome;

import com.kingodogo.buildscape.util.CommonId;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Persistent biome tints, including import of the 1.18.2 release's saved data. */
public final class BiomeTintData extends SavedData {
    static final Codec<BiomeTintData> CODEC = Codec.PASSTHROUGH.flatXmap(BiomeTintData::decodeResult,
            data -> DataResult.success(new Dynamic<>(NbtOps.INSTANCE, data.encode())));
    private static final SavedDataType<BiomeTintData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("buildscape", "biome_tints"), BiomeTintData::new, CODEC, null);
    private final BiomeTintStore store = new BiomeTintStore();
    private boolean legacyImported;

    public static BiomeTintData get(ServerLevel level) {
        var storage = level.getDataStorage();
        Path worldRoot = level.getServer().getWorldPath(LevelResource.ROOT);
        BiomeTintData existing = storage.get(TYPE);
        if (existing != null) {
            existing.importLegacyIfNeeded(legacyPaths(level.dimension(), worldRoot));
            return existing;
        }

        Path dimension = DimensionType.getStorageFolder(level.dimension(), worldRoot);
        Path modern = dimension.resolve("data/buildscape/biome_tints.dat");
        if (Files.exists(modern)) {
            throw new IllegalStateException("Unable to load existing biome tint data: " + modern);
        }
        BiomeTintData data = new BiomeTintData();
        data.importLegacyIfNeeded(legacyPaths(level.dimension(), worldRoot));
        storage.set(TYPE, data);
        return data;
    }

    boolean importLegacyIfNeeded(java.util.List<Path> paths) {
        if (legacyImported) {
            return false;
        }
        boolean merged = mergeLegacyFiles(this, paths);
        legacyImported = true;
        setDirty();
        return merged;
    }

    boolean isLegacyImported() {
        return legacyImported;
    }

    static java.util.List<Path> legacyPaths(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,
                                            Path worldRoot) {
        java.util.LinkedHashSet<Path> paths = new java.util.LinkedHashSet<>();
        paths.add(DimensionType.getStorageFolder(dimension, worldRoot).resolve("data/buildscape_biome_tints.dat"));
        if (net.minecraft.world.level.Level.OVERWORLD.equals(dimension)) {
            paths.add(worldRoot.resolve("data/buildscape_biome_tints.dat"));
        } else if (net.minecraft.world.level.Level.NETHER.equals(dimension)) {
            paths.add(worldRoot.resolve("DIM-1/data/buildscape_biome_tints.dat"));
        } else if (net.minecraft.world.level.Level.END.equals(dimension)) {
            paths.add(worldRoot.resolve("DIM1/data/buildscape_biome_tints.dat"));
        }
        return java.util.List.copyOf(paths);
    }

    static boolean mergeLegacyFiles(BiomeTintData target, java.util.List<Path> paths) {
        boolean merged = false;
        for (Path legacy : paths) {
            if (!Files.exists(legacy)) continue;
            try {
                if (!Files.isRegularFile(legacy)) throw new IOException("Not a regular file");
                CompoundTag root = NbtIo.readCompressed(legacy, NbtAccounter.create(256L * 1024 * 1024));
                merged |= target.mergeMissingFrom(fromLegacy(root));
            } catch (IOException | RuntimeException error) {
                throw new IllegalStateException("Unable to import legacy biome tint data: " + legacy, error);
            }
        }
        return merged;
    }

    boolean mergeMissingFrom(BiomeTintData other) {
        boolean changed = false;
        for (var entry : other.store.snapshot().entrySet()) {
            long chunkKey = entry.getKey();
            Map<Integer, CommonId> current = store.getChunk(chunkKey);
            Map<Integer, CommonId> merged = new HashMap<>(current);
            boolean chunkChanged = false;
            for (var column : entry.getValue().entrySet()) {
                if (!merged.containsKey(column.getKey())) {
                    merged.put(column.getKey(), column.getValue());
                    chunkChanged = true;
                }
            }
            if (chunkChanged) {
                store.restoreChunk(chunkKey, merged);
                changed = true;
            }
        }
        return changed;
    }

    static BiomeTintData fromLegacy(CompoundTag root) {
        CompoundTag payload = root.getCompound("data").orElseThrow(
                () -> new IllegalArgumentException("Missing saved-data payload"));
        if (payload.getList("Chunks").isEmpty()) {
            throw new IllegalArgumentException("Missing biome tint chunks");
        }
        return decode(new Dynamic<>(NbtOps.INSTANCE, payload));
    }

    private static DataResult<BiomeTintData> decodeResult(Dynamic<?> root) {
        if (root.get("Chunks").asStreamOpt().result().isEmpty()) {
            return DataResult.error(() -> "Missing biome tint chunks");
        }
        return DataResult.success(decode(root));
    }

    private static BiomeTintData decode(Dynamic<?> root) {
        BiomeTintData data = new BiomeTintData();
        data.legacyImported = root.get("legacyImported").asBoolean(false);
        root.get("Chunks").asStreamOpt().result().ifPresent(chunks -> chunks.forEach(chunk -> {
            var keyOpt = chunk.get("Chunk").asNumber().result();
            if (keyOpt.isEmpty()) {
                return;
            }
            long key = keyOpt.get().longValue();
            Map<Integer, CommonId> columns = new HashMap<>();
            chunk.get("Columns").asStreamOpt().result().ifPresent(entries -> entries.forEach(entry -> {
                int index = entry.get("Index").asInt(-1);
                CommonId biome = CommonId.tryParse(entry.get("Biome").asString(""));
                if (index >= 0 && index < 256 && biome != null) columns.put(index, biome);
            }));
            if (!columns.isEmpty()) data.store.mergeChunk(key, columns);
        }));
        return data;
    }

    private CompoundTag encode() {
        CompoundTag tag = new CompoundTag();
        ListTag chunks = new ListTag();
        store.snapshot().forEach((key, columns) -> {
            CompoundTag chunk = new CompoundTag();
            chunk.putLong("Chunk", key);
            ListTag entries = new ListTag();
            columns.forEach((index, biome) -> {
                CompoundTag column = new CompoundTag();
                column.putInt("Index", index);
                column.putString("Biome", biome.toString());
                entries.add(column);
            });
            chunk.put("Columns", entries);
            chunks.add(chunk);
        });
        tag.put("Chunks", chunks);
        tag.putBoolean("legacyImported", legacyImported);
        return tag;
    }

    public boolean putColumn(int x, int z, CommonId biome) {
        if (!store.putColumn(x, z, biome)) return false;
        setDirty();
        return true;
    }

    public boolean removeColumn(int x, int z) {
        long chunkKey = BiomeTintStore.chunkKey(x >> 4, z >> 4);
        Map<Integer, CommonId> current = store.getChunk(chunkKey);
        int index = BiomeTintStore.columnIndex(x, z);
        if (!current.containsKey(index)) return false;
        Map<Integer, CommonId> updated = new HashMap<>(current);
        updated.remove(index);
        store.restoreChunk(chunkKey, updated);
        setDirty();
        return true;
    }

    public boolean hasChunk(long chunk) { return store.hasChunk(chunk); }
    public Map<Integer, CommonId> getChunk(long chunk) { return store.getChunk(chunk); }
}
