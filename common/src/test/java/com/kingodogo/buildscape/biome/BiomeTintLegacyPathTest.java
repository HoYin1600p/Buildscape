package com.kingodogo.buildscape.biome;

import com.kingodogo.buildscape.TestBootstrap;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@Tag("needs-vanilla-minecraft")
class BiomeTintLegacyPathTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.initialize();
    }
    @Test
    void resolvesLegacyWorldPathsForAllVanillaDimensions(@TempDir Path worldRoot) {
        var overworld = BiomeTintData.legacyPaths(Level.OVERWORLD, worldRoot);
        assertTrue(overworld.contains(worldRoot.resolve("data/buildscape_biome_tints.dat")));

        var nether = BiomeTintData.legacyPaths(Level.NETHER, worldRoot);
        assertTrue(nether.contains(worldRoot.resolve("DIM-1/data/buildscape_biome_tints.dat")));

        var end = BiomeTintData.legacyPaths(Level.END, worldRoot);
        assertTrue(end.contains(worldRoot.resolve("DIM1/data/buildscape_biome_tints.dat")));
    }

    @Test
    void mergesMissingLegacyEntriesWithoutOverwritingNewerOnes(@TempDir Path worldRoot) throws Exception {
        Path legacyFile = worldRoot.resolve("data/buildscape_biome_tints.dat");
        Files.createDirectories(legacyFile.getParent());
        long chunkKey = BiomeTintStore.chunkKey(0, 0);

        CompoundTag col0 = new CompoundTag();
        col0.putInt("Index", 0);
        col0.putString("Biome", "minecraft:swamp");
        CompoundTag col1 = new CompoundTag();
        col1.putInt("Index", 1);
        col1.putString("Biome", "minecraft:desert");
        ListTag columns = new ListTag();
        columns.add(col0);
        columns.add(col1);
        CompoundTag chunk = new CompoundTag();
        chunk.putLong("Chunk", chunkKey);
        chunk.put("Columns", columns);
        ListTag chunks = new ListTag();
        chunks.add(chunk);
        CompoundTag payload = new CompoundTag();
        payload.put("Chunks", chunks);
        CompoundTag root = new CompoundTag();
        root.put("data", payload);
        NbtIo.writeCompressed(root, legacyFile);

        BiomeTintData current = new BiomeTintData();
        current.putColumn(0, 0, CommonId.of("minecraft", "plains"));

        assertTrue(BiomeTintData.mergeLegacyFiles(current, BiomeTintData.legacyPaths(Level.OVERWORLD, worldRoot)));
        assertEquals(CommonId.of("minecraft", "plains"), current.getChunk(chunkKey).get(0));
        assertEquals(CommonId.of("minecraft", "desert"), current.getChunk(chunkKey).get(1));
        assertFalse(BiomeTintData.mergeLegacyFiles(current, BiomeTintData.legacyPaths(Level.OVERWORLD, worldRoot)));
    }
}
