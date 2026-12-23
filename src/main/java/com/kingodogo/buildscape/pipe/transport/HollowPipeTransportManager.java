package com.kingodogo.buildscape.pipe.transport;

import com.kingodogo.buildscape.block.HollowPipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
public class HollowPipeTransportManager {

    private static final long RECALCULATION_BUDGET_NANOS = 2_000_000L;
    private static final int MAX_NETWORKS_PER_TICK = 16;
    private static final int MAX_ASYNC_NETWORKS = Math.max(1,
            Math.min(4, Runtime.getRuntime().availableProcessors() / 2));
    public static boolean DEBUG_TRANSPORT = false;
    private static final Map<Level, Set<BlockPos>> PENDING_DIRTY = new ConcurrentHashMap<>();
    private static final Map<Level, Map<BlockPos, NetworkJob>> IN_FLIGHT = new ConcurrentHashMap<>();
    private static final Map<Level, Long> LAST_TICKED_GAME_TIME = new ConcurrentHashMap<>();
    private static final Queue<CompletedJob> COMPLETED = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger ASYNC_NETWORKS = new AtomicInteger();

    public static void markDirty(Level level, BlockPos pos) {
        if (level == null || level.isClientSide() || pos == null) {
            return;
        }
        BlockPos immutablePos = pos.immutable();
        Map<BlockPos, NetworkJob> jobs = IN_FLIGHT.get(level);
        NetworkJob job = jobs == null ? null : jobs.get(immutablePos);
        if (job != null) {
            job.markDirty(immutablePos);
            return;
        }
        PENDING_DIRTY.computeIfAbsent(level, k -> Collections.synchronizedSet(new LinkedHashSet<>())).add(immutablePos);
    }

    public static void tickLevel(Level level) {
        if (level == null || level.isClientSide()) return;
        long gameTime = level.getGameTime();
        Long previous = LAST_TICKED_GAME_TIME.put(level, gameTime);
        if (previous != null && previous == gameTime) {
            return;
        }
        long deadlineNanos = System.nanoTime() + RECALCULATION_BUDGET_NANOS;
        int remainingNetworks = MAX_NETWORKS_PER_TICK;
        remainingNetworks -= processCompletedRecalculations(deadlineNanos, remainingNetworks);
        if (remainingNetworks > 0 && PENDING_DIRTY.containsKey(level)) {
            processPendingRecalculations(level, deadlineNanos, remainingNetworks);
        }
    }

    private static int processPendingRecalculations(Level level, long deadlineNanos, int networkBudget) {
        Set<BlockPos> queue = PENDING_DIRTY.get(level);
        if (queue == null) {
            return 0;
        }
        if (queue.isEmpty()) {
            PENDING_DIRTY.remove(level, queue);
            return 0;
        }

        int processed = 0;
        while (processed < networkBudget && System.nanoTime() < deadlineNanos
                && ASYNC_NETWORKS.get() < MAX_ASYNC_NETWORKS) {
            BlockPos nextPos;
            synchronized (queue) {
                Iterator<BlockPos> iterator = queue.iterator();
                if (!iterator.hasNext()) {
                    PENDING_DIRTY.remove(level, queue);
                    break;
                }
                nextPos = iterator.next();
                iterator.remove();
            }

            if (!level.hasChunkAt(nextPos)) {
                continue;
            }

            Map<BlockPos, NetworkJob> levelJobs = IN_FLIGHT.computeIfAbsent(level,
                    ignored -> new ConcurrentHashMap<>());
            NetworkJob overlapping = levelJobs.get(nextPos);
            if (overlapping != null) {
                overlapping.defer(nextPos);
                continue;
            }

            WaterPipeTransport.PreparedNetwork prepared = WaterPipeTransport.INSTANCE.prepareNetwork(level, nextPos);
            if (prepared == null || prepared.component().isEmpty()) {
                continue;
            }

            for (BlockPos componentPos : prepared.component()) {
                overlapping = levelJobs.get(componentPos);
                if (overlapping != null) break;
            }
            if (overlapping != null) {
                // Not a change to that job's pipes, so its result stays valid and this search runs after it.
                overlapping.defer(nextPos);
                continue;
            }

            NetworkJob job = new NetworkJob(level, prepared, nextPos);
            for (BlockPos componentPos : prepared.component()) {
                levelJobs.put(componentPos, job);
            }
            ASYNC_NETWORKS.incrementAndGet();
            CompletableFuture.supplyAsync(
                            () -> WaterPipeTransport.INSTANCE.calculatePreparedNetwork(prepared),
                            ForkJoinPool.commonPool())
                    .whenComplete((states, error) -> {
                        ASYNC_NETWORKS.decrementAndGet();
                        synchronized (job) {
                            if (!job.cancelled.get()) {
                                COMPLETED.add(new CompletedJob(job, states, error));
                            }
                        }
                    });

            Set<BlockPos> component = prepared.component();
            if (!component.isEmpty()) {
                synchronized (queue) {
                    queue.removeAll(component);
                }
            }
            processed++;
        }

        synchronized (queue) {
            if (queue.isEmpty()) {
                PENDING_DIRTY.remove(level, queue);
            }
        }
        return processed;
    }

    private static int processCompletedRecalculations(long deadlineNanos, int networkBudget) {
        int processed = 0;
        while (processed < networkBudget && System.nanoTime() < deadlineNanos) {
            CompletedJob completed = COMPLETED.poll();
            if (completed == null) {
                break;
            }

            NetworkJob job = completed.job();
            Map<BlockPos, NetworkJob> levelJobs = IN_FLIGHT.get(job.level);
            if (levelJobs != null) {
                for (BlockPos pos : job.prepared.component()) {
                    levelJobs.remove(pos, job);
                }
                if (levelJobs.isEmpty()) {
                    IN_FLIGHT.remove(job.level, levelJobs);
                }
            }

            if (job.cancelled.get()) {
                processed++;
                continue;
            }
            if (completed.error() != null) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to calculate pipe network", completed.error());
                requeue(job, List.of(job.origin));
                requeue(job, job.prepared.component());
            } else if (!job.dirtyPositions.isEmpty()) {
                // A truncated search may not reach its origin again from the changed positions alone.
                requeue(job, List.of(job.origin));
                requeue(job, job.dirtyPositions);
            } else if (!WaterPipeTransport.INSTANCE.applyPreparedNetwork(
                    job.level, job.prepared, completed.states())) {
                requeue(job, List.of(job.origin));
                requeue(job, job.prepared.component());
            }
            requeue(job, job.deferredOrigins);
            processed++;
        }
        return processed;
    }

    private static void requeue(NetworkJob job, Collection<BlockPos> positions) {
        if (job.cancelled.get()) {
            return;
        }
        Set<BlockPos> queue = PENDING_DIRTY.computeIfAbsent(job.level,
                ignored -> Collections.synchronizedSet(new LinkedHashSet<>()));
        synchronized (queue) {
            for (BlockPos pos : positions) {
                if (job.level.hasChunkAt(pos)) {
                    queue.add(pos.immutable());
                }
            }
        }
    }

    public static void onLevelUnload(Level level) {
        if (level != null) {
            PENDING_DIRTY.remove(level);
            LAST_TICKED_GAME_TIME.remove(level);
            Map<BlockPos, NetworkJob> jobs = IN_FLIGHT.remove(level);
            if (jobs != null) {
                for (NetworkJob job : new HashSet<>(jobs.values())) {
                    // Serialize cancellation with completion so an unloaded level cannot be enqueued later.
                    synchronized (job) {
                        job.cancelled.set(true);
                    }
                }
            }
            COMPLETED.removeIf(completed -> completed.job().level == level);
        }
    }

    public static void onServerStopping() {
        Set<Level> levels = new HashSet<>(PENDING_DIRTY.keySet());
        levels.addAll(IN_FLIGHT.keySet());
        levels.forEach(HollowPipeTransportManager::onLevelUnload);
        LAST_TICKED_GAME_TIME.clear();
        COMPLETED.clear();
    }

    private static final class NetworkJob {
        private final Level level;
        private final WaterPipeTransport.PreparedNetwork prepared;
        private final BlockPos origin;
        private final Set<BlockPos> dirtyPositions = ConcurrentHashMap.newKeySet();
        /** Searches that ran into this job; server thread only. */
        private final Set<BlockPos> deferredOrigins = new LinkedHashSet<>();
        private final AtomicBoolean cancelled = new AtomicBoolean();

        private NetworkJob(Level level, WaterPipeTransport.PreparedNetwork prepared, BlockPos origin) {
            this.level = level;
            this.prepared = prepared;
            this.origin = origin.immutable();
        }

        private void markDirty(BlockPos pos) {
            dirtyPositions.add(pos.immutable());
        }

        private void defer(BlockPos pos) {
            deferredOrigins.add(pos.immutable());
        }
    }

    private record CompletedJob(NetworkJob job, Map<BlockPos, PipeFlowState> states, Throwable error) {
    }

    public static void onBlockPlaced(Level level, BlockPos pos, BlockState state) {
        if (level == null || level.isClientSide() || pos == null || state == null) {
            return;
        }
        markDirty(level, pos);
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = pos.relative(dir);
            if (!level.isLoaded(neighborPos)) continue;
            BlockState neighborState = level.getBlockState(neighborPos);
            if (PipeFluidTransport.isHollowPipe(neighborState)) {
                markDirty(level, neighborPos);
            }
        }
    }

    public static void onBlockRemoved(Level level, BlockPos pos, BlockState state) {
        if (level == null || level.isClientSide() || pos == null || state == null) {
            return;
        }
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = pos.relative(dir);
            if (!level.isLoaded(neighborPos)) continue;
            BlockState neighborState = level.getBlockState(neighborPos);
            if (PipeFluidTransport.isHollowPipe(neighborState)) {
                markDirty(level, neighborPos);
            }
        }
    }

    public static void onNeighborChanged(Level level, BlockPos pos, BlockState state, BlockPos neighborPos) {
        if (level == null || level.isClientSide() || pos == null) {
            return;
        }

        if (level.isLoaded(neighborPos) && affectsNetwork(level, pos, state, neighborPos)) {
            markDirty(level, pos);
        }
        // Outlets stop ticking while blocked; any neighbour change may have cleared one.
        HollowPipeBlock.scheduleOutletTick(level, pos, state);
    }

    private static boolean affectsNetwork(Level level, BlockPos pos, BlockState state, BlockPos neighborPos) {
        BlockState neighborState = level.getBlockState(neighborPos);
        FluidState neighborFluid = level.getFluidState(neighborPos);

        if (PipeFluidTransport.isHollowPipe(neighborState)) return true;
        if (!neighborFluid.isEmpty() && WorldPipeTopologyAccess.isTransportFluid(neighborFluid.getType())) return true;

        for (Direction direction : Direction.values()) {
            if (pos.relative(direction).equals(neighborPos)
                    && PipeFluidTransport.isOpenEndpoint(state, direction)) {
                return true;
            }
        }
        return false;
    }

    public static void onBucketUsed(Level level, BlockPos pos, BlockState state) {
        markDirty(level, pos);
    }

    public static void logDebug(String message) {
        if (DEBUG_TRANSPORT) {
            System.out.println("[PipeTransport] " + message);
        }
    }
}
