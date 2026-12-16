package com.kingodogo.buildscape.client;

import com.kingodogo.buildscape.block.AuroriteCrystalBlock;
import com.kingodogo.buildscape.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.DoubleSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/**
 * Shared state, clustering, and ribbon-arc math for Aurorite Crystal sky auroras.
 */
public final class AuroraSkyLogic {
    private static final Map<Long, Set<BlockPos>> CHUNK_LIGHTS = new ConcurrentHashMap<>();
    private static final List<BlockPos> CLUSTER_CENTERS = new CopyOnWriteArrayList<>();
    private static volatile boolean needsClusterRebuild = false;

    public static final double MAX_DISTANCE = 80.0;
    public static final double MAX_DISTANCE_SQ = MAX_DISTANCE * MAX_DISTANCE;
    public static final int MAX_ACTIVE_CLUSTERS = 4;
    private static final double CLUSTER_RADIUS_SQ = 32.0 * 32.0;

    @FunctionalInterface
    public interface ParticleSpawner {
        void spawn(double x, double y, double z, double xSpeed, double ySpeed, double zSpeed);
    }

    private AuroraSkyLogic() {}

    public static boolean isActiveAuroriteCrystal(BlockState state) {
        return ModBlocks.AURORITE_CRYSTAL != null
                && state != null
                && state.is(ModBlocks.AURORITE_CRYSTAL.get().getBlock())
                && AuroriteCrystalBlock.isAuroraEmitting(state);
    }

    public static boolean hasChunk(long chunkKey) {
        return CHUNK_LIGHTS.containsKey(chunkKey);
    }

    public static boolean isEmpty() {
        return CHUNK_LIGHTS.isEmpty();
    }

    public static void putChunkLights(long chunkKey, Set<BlockPos> lights) {
        if (lights != null && !lights.isEmpty()) {
            CHUNK_LIGHTS.put(chunkKey, lights);
            needsClusterRebuild = true;
        }
    }

    public static void onChunkUnload(long chunkKey) {
        if (CHUNK_LIGHTS.remove(chunkKey) != null) {
            needsClusterRebuild = true;
        }
    }

    public static long packChunk(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }

    public static void onCrystalChanged(BlockPos pos, boolean active) {
        if (pos == null) return;
        long chunkKey = packChunk(pos.getX() >> 4, pos.getZ() >> 4);
        if (active) {
            if (CHUNK_LIGHTS.computeIfAbsent(chunkKey, k -> ConcurrentHashMap.newKeySet()).add(pos.immutable())) {
                needsClusterRebuild = true;
            }
        } else {
            Set<BlockPos> set = CHUNK_LIGHTS.get(chunkKey);
            if (set != null && set.remove(pos)) {
                if (set.isEmpty()) {
                    CHUNK_LIGHTS.remove(chunkKey);
                }
                needsClusterRebuild = true;
            }
        }
    }

    public static void clear() {
        CHUNK_LIGHTS.clear();
        CLUSTER_CENTERS.clear();
        needsClusterRebuild = false;
    }

    public static boolean needsRebuild() {
        return needsClusterRebuild;
    }

    public static void rebuildClusters(Predicate<BlockPos> isLoaded, Predicate<BlockPos> isStillActive) {
        needsClusterRebuild = false;
        CLUSTER_CENTERS.clear();

        List<BlockPos> allPositions = new ArrayList<>();
        for (Iterator<Map.Entry<Long, Set<BlockPos>>> it = CHUNK_LIGHTS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, Set<BlockPos>> entry = it.next();
            Set<BlockPos> positions = entry.getValue();

            positions.removeIf(pos -> isLoaded.test(pos) && !isStillActive.test(pos));
            if (positions.isEmpty()) {
                it.remove();
            } else {
                for (BlockPos pos : positions) {
                    if (!isLoaded.test(pos) || isStillActive.test(pos)) {
                        allPositions.add(pos);
                    }
                }
            }
        }

        if (allPositions.isEmpty()) {
            return;
        }

        List<List<BlockPos>> clusters = new ArrayList<>();
        for (BlockPos pos : allPositions) {
            boolean added = false;
            for (List<BlockPos> cluster : clusters) {
                BlockPos first = cluster.get(0);
                double dx = first.getX() - pos.getX();
                double dz = first.getZ() - pos.getZ();
                if (dx * dx + dz * dz <= CLUSTER_RADIUS_SQ) {
                    cluster.add(pos);
                    added = true;
                    break;
                }
            }
            if (!added) {
                List<BlockPos> newCluster = new ArrayList<>();
                newCluster.add(pos);
                clusters.add(newCluster);
            }
        }

        for (List<BlockPos> cluster : clusters) {
            long sumX = 0;
            long sumY = 0;
            long sumZ = 0;
            for (BlockPos p : cluster) {
                sumX += p.getX();
                sumY += p.getY();
                sumZ += p.getZ();
            }
            int size = cluster.size();
            CLUSTER_CENTERS.add(new BlockPos(
                    (int) (sumX / size),
                    (int) (sumY / size),
                    (int) (sumZ / size)
            ));
        }
    }

    public static boolean hasClusters() {
        return !CLUSTER_CENTERS.isEmpty();
    }

    public static int selectNearestClusters(double playerX, double playerZ, BlockPos[] nearestOut, double[] distSqOut) {
        int found = 0;
        for (BlockPos center : CLUSTER_CENTERS) {
            double dx = (center.getX() + 0.5) - playerX;
            double dz = (center.getZ() + 0.5) - playerZ;
            double distSq = dx * dx + dz * dz;
            if (distSq > MAX_DISTANCE_SQ) continue;

            if (found < MAX_ACTIVE_CLUSTERS) {
                nearestOut[found] = center;
                distSqOut[found] = distSq;
                found++;
            } else {
                int worstIdx = 0;
                for (int i = 1; i < MAX_ACTIVE_CLUSTERS; i++) {
                    if (distSqOut[i] > distSqOut[worstIdx]) {
                        worstIdx = i;
                    }
                }
                if (distSq < distSqOut[worstIdx]) {
                    nearestOut[worstIdx] = center;
                    distSqOut[worstIdx] = distSq;
                }
            }
        }
        return found;
    }

    public static void spawnAuroraArc(
            double originX,
            double originY,
            double originZ,
            long gameTime,
            int count,
            DoubleSupplier nextDouble,
            IntUnaryOperator nextInt,
            ParticleSpawner spawner
    ) {
        double time = (gameTime + 1L) * 0.025;
        for (int i = 0; i < count; i++) {
            int ribbon = nextInt.applyAsInt(3);
            double dx = (nextDouble.getAsDouble() - 0.5) * 52.0;
            double wave = Math.sin(dx * 0.16 + time + ribbon * 1.9) * 7.0
                    + Math.sin(dx * 0.05 - time * 0.6) * 5.0;
            double rand = nextDouble.getAsDouble();

            double spawnX = originX + dx;
            double spawnY = originY + 28.0 + ribbon * 2.5 - rand * 4.5 + Math.sin(dx * 0.1 + time) * 2.0;
            double spawnZ = originZ - 14.0 + ribbon * 7.0 + wave;

            spawner.spawn(spawnX, spawnY, spawnZ, rand, 0.0, 0.0);
        }
    }
}
