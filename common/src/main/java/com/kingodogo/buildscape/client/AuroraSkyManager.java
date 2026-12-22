package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.block.ModBlocks;
import com.kingodogo.buildscape.particle.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class AuroraSkyManager {
    private static ClientLevel lastLevel = null;
    private static int tickCounter = 0;

    private AuroraSkyManager() {}

    public static void onChunkLoad(LevelChunk chunk) {
        if (chunk == null || ModBlocks.AURORITE_CRYSTAL == null) return;

        // Chunks can load before the first tick in a new level; switch levels here so tick() keeps them.
        if (chunk.getLevel() instanceof ClientLevel level && level != lastLevel) {
            clear();
            lastLevel = level;
        }

        Set<BlockPos> lightsInChunk = null;
        LevelChunkSection[] sections = chunk.getSections();

        for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
            LevelChunkSection section = sections[sectionIndex];
            if (section == null || section.hasOnlyAir()) continue;
            if (!section.maybeHas(AuroraSkyLogic::isActiveAuroriteCrystal)) continue;

            int bottomY = chunk.getSectionYFromSectionIndex(sectionIndex) << 4;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (AuroraSkyLogic.isActiveAuroriteCrystal(section.getBlockState(x, y, z))) {
                            if (lightsInChunk == null) {
                                lightsInChunk = ConcurrentHashMap.newKeySet();
                            }
                            lightsInChunk.add(chunk.getPos().getBlockAt(x, bottomY + y, z));
                        }
                    }
                }
            }
        }

        if (lightsInChunk != null && !lightsInChunk.isEmpty()) {
            AuroraSkyLogic.putChunkLights(AuroraSkyLogic.packChunk(chunk.getPos().x, chunk.getPos().z), lightsInChunk);
        }
    }

    public static void onChunkUnload(ChunkPos pos) {
        if (pos != null) {
            AuroraSkyLogic.onChunkUnload(AuroraSkyLogic.packChunk(pos.x, pos.z));
        }
    }

    public static void onCrystalChanged(BlockPos pos, boolean active) {
        AuroraSkyLogic.onCrystalChanged(pos, active);
    }

    private static void scanNearbyChunks(ClientLevel level, LocalPlayer player) {
        int centerChunkX = player.getBlockX() >> 4;
        int centerChunkZ = player.getBlockZ() >> 4;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                int cx = centerChunkX + dx;
                int cz = centerChunkZ + dz;
                if (level.hasChunk(cx, cz)) {
                    LevelChunk chunk = level.getChunk(cx, cz);
                    if (!AuroraSkyLogic.hasChunk(AuroraSkyLogic.packChunk(chunk.getPos().x, chunk.getPos().z))) {
                        onChunkLoad(chunk);
                    }
                }
            }
        }
    }

    public static void clear() {
        AuroraSkyLogic.clear();
        lastLevel = null;
        tickCounter = 0;
    }

    public static void tick(Minecraft client) {
        ClientLevel level = client.level;
        LocalPlayer player = client.player;

        if (level == null || player == null) {
            if (lastLevel != null) {
                clear();
            }
            return;
        }

        if (level != lastLevel) {
            clear();
            lastLevel = level;
        }

        if (client.isPaused()) return;

        tickCounter++;

        if (AuroraSkyLogic.isEmpty() && (tickCounter % 40 == 0)) {
            scanNearbyChunks(level, player);
        }

        if (AuroraSkyLogic.needsRebuild() || (tickCounter % 40 == 0)) {
            AuroraSkyLogic.rebuildClusters(
                    pos -> level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4),
                    pos -> AuroraSkyLogic.isActiveAuroriteCrystal(level.getBlockState(pos))
            );
        }

        if (!AuroraSkyLogic.hasClusters()) return;

        ParticleStatus particleSetting = client.options.particles().get();
        int particlesPerCluster = 3;
        if (particleSetting == ParticleStatus.MINIMAL) {
            if (tickCounter % 2 != 0) return;
            particlesPerCluster = 1;
        } else if (particleSetting == ParticleStatus.DECREASED) {
            particlesPerCluster = 2;
        }

        BlockPos[] nearest = new BlockPos[AuroraSkyLogic.MAX_ACTIVE_CLUSTERS];
        double[] nearestDistSq = new double[AuroraSkyLogic.MAX_ACTIVE_CLUSTERS];
        int found = AuroraSkyLogic.selectNearestClusters(player.getX(), player.getZ(), nearest, nearestDistSq);

        var random = level.getRandom();
        long gameTime = level.getGameTime();
        var auroraParticle = ModParticles.AURORA.get();
        for (int i = 0; i < found; i++) {
            BlockPos center = nearest[i];
            AuroraSkyLogic.spawnAuroraArc(
                    center.getX() + 0.5,
                    center.getY(),
                    center.getZ() + 0.5,
                    gameTime,
                    particlesPerCluster,
                    random::nextDouble,
                    random::nextInt,
                    (x, y, z, xs, ys, zs) -> level.addParticle(auroraParticle, x, y, z, xs, ys, zs)
            );
        }
    }
}
