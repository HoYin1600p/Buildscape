package com.kingodogo.buildscape.biome;

import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BiomeTintDataTest {
    @Test
    void importsReleaseDataAndRoundTripsThroughModernCodec() {
        long chunkKey = BiomeTintStore.chunkKey(-1, 2);
        CompoundTag valid = new CompoundTag();
        valid.putInt("Index", 15);
        valid.putString("Biome", "minecraft:swamp");
        CompoundTag invalid = new CompoundTag();
        invalid.putInt("Index", 300);
        invalid.putString("Biome", "minecraft:plains");
        ListTag columns = new ListTag();
        columns.add(valid);
        columns.add(invalid);
        CompoundTag chunk = new CompoundTag();
        chunk.putLong("Chunk", chunkKey);
        chunk.put("Columns", columns);
        ListTag chunks = new ListTag();
        chunks.add(chunk);
        CompoundTag payload = new CompoundTag();
        payload.put("Chunks", chunks);
        CompoundTag legacy = new CompoundTag();
        legacy.put("data", payload);

        BiomeTintData data = BiomeTintData.fromLegacy(legacy);
        assertEquals(CommonId.of("minecraft", "swamp"), data.getChunk(chunkKey).get(15));
        assertEquals(1, data.getChunk(chunkKey).size());
        assertFalse(data.putColumn(-1, 32, CommonId.of("minecraft", "swamp")));
        assertTrue(data.putColumn(-1, 32, CommonId.of("minecraft", "plains")));
        var encoded = BiomeTintData.CODEC.encodeStart(NbtOps.INSTANCE, data).result().orElseThrow();
        BiomeTintData decoded = BiomeTintData.CODEC.parse(NbtOps.INSTANCE, encoded).result().orElseThrow();
        assertEquals(data.getChunk(chunkKey), decoded.getChunk(chunkKey));
        assertThrows(IllegalArgumentException.class, () -> BiomeTintData.fromLegacy(new CompoundTag()));
        CompoundTag malformed = new CompoundTag();
        malformed.putString("data", "not a compound");
        assertThrows(IllegalArgumentException.class, () -> BiomeTintData.fromLegacy(malformed));
        assertTrue(BiomeTintData.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).result().isEmpty());
        var empty = BiomeTintData.CODEC.encodeStart(NbtOps.INSTANCE, new BiomeTintData()).result().orElseThrow();
        assertTrue(BiomeTintData.CODEC.parse(NbtOps.INSTANCE, empty).result().isPresent());
    }

    @Test
    void skipsMissingChunkKeysAndMergesDuplicateChunks() {
        long originKey = BiomeTintStore.chunkKey(0, 0);
        long dupKey = BiomeTintStore.chunkKey(-2, 3);

        CompoundTag originCol = new CompoundTag();
        originCol.putInt("Index", 0);
        originCol.putString("Biome", "minecraft:plains");
        ListTag originCols = new ListTag();
        originCols.add(originCol);
        CompoundTag originChunk = new CompoundTag();
        originChunk.putLong("Chunk", originKey);
        originChunk.put("Columns", originCols);

        CompoundTag missingCol = new CompoundTag();
        missingCol.putInt("Index", 0);
        missingCol.putString("Biome", "minecraft:badlands");
        ListTag missingCols = new ListTag();
        missingCols.add(missingCol);
        CompoundTag missingChunk = new CompoundTag();
        missingChunk.put("Columns", missingCols);

        CompoundTag dupColA = new CompoundTag();
        dupColA.putInt("Index", 1);
        dupColA.putString("Biome", "minecraft:swamp");
        ListTag dupColsA = new ListTag();
        dupColsA.add(dupColA);
        CompoundTag dupChunkA = new CompoundTag();
        dupChunkA.putLong("Chunk", dupKey);
        dupChunkA.put("Columns", dupColsA);

        CompoundTag dupColB = new CompoundTag();
        dupColB.putInt("Index", 2);
        dupColB.putString("Biome", "minecraft:desert");
        ListTag dupColsB = new ListTag();
        dupColsB.add(dupColB);
        CompoundTag dupChunkB = new CompoundTag();
        dupChunkB.putLong("Chunk", dupKey);
        dupChunkB.put("Columns", dupColsB);

        ListTag chunks = new ListTag();
        chunks.add(originChunk);
        chunks.add(missingChunk);
        chunks.add(dupChunkA);
        chunks.add(dupChunkB);
        CompoundTag payload = new CompoundTag();
        payload.put("Chunks", chunks);

        BiomeTintData decoded = BiomeTintData.CODEC.parse(NbtOps.INSTANCE, payload).result().orElseThrow();
        assertEquals(CommonId.of("minecraft", "plains"), decoded.getChunk(originKey).get(0));
        assertEquals(CommonId.of("minecraft", "swamp"), decoded.getChunk(dupKey).get(1));
        assertEquals(CommonId.of("minecraft", "desert"), decoded.getChunk(dupKey).get(2));
        assertEquals(2, decoded.getChunk(dupKey).size());
    }
}
