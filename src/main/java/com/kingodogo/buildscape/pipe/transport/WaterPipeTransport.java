package com.kingodogo.buildscape.pipe.transport;

import com.kingodogo.buildscape.block.HollowLogBlockEntity;
import com.kingodogo.buildscape.block.HollowPipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.*;
public class WaterPipeTransport extends PipeFluidTransport {

    public static final WaterPipeTransport INSTANCE = new WaterPipeTransport();
    public static final int MAX_NETWORK_SIZE = 512;
    public static final int MAX_FLOW_DISTANCE = 128;
    public static final int MAX_HORIZONTAL_FLOW = 7;

    private static final Direction[] HORIZONTAL_DIRECTIONS = new Direction[]{
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    @Override
    public Fluid getFluidType() {
        return Fluids.WATER;
    }

    private static boolean canBubble(PipeFlowState flow) {
        if (flow == null || !flow.hasFluid()) return false;
        if (flow.hasWater()) return true;
        Fluid fluid = WorldPipeTopologyAccess.fluidById(flow.getFluidId());
        return com.kingodogo.buildscape.fluid.ModFluids.isExperience(fluid);
    }

    public record FlowStep(BlockPos pos, Direction arrivedFromDir, int distance) {}

    public Set<BlockPos> discoverComponent(PipeTopologyAccess topology, BlockPos startPos) {
        if (topology == null || startPos == null || !topology.isHollowPipe(startPos)) {
            return Collections.emptySet();
        }

        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(startPos);
        visited.add(startPos);

        int maxNetworkLimit = com.kingodogo.buildscape.world.ModGameRules.getPipeNetworkLimit();

        while (!queue.isEmpty() && visited.size() < maxNetworkLimit) {
            BlockPos curr = queue.poll();
            for (Direction dir : Direction.values()) {
                // Pipes left out here make isTruncated report the search as truncated.
                if (visited.size() < maxNetworkLimit && topology.isConnected(curr, dir)) {
                    BlockPos neighbor = curr.relative(dir);
                    if (topology.isHollowPipe(neighbor) && visited.add(neighbor)) {
                        queue.add(neighbor);
                    }
                }
            }
        }
        return visited;
    }

    private static boolean isTruncated(PipeTopologyAccess topology, Set<BlockPos> component) {
        for (BlockPos pos : component) {
            for (Direction dir : Direction.values()) {
                if (topology.isConnected(pos, dir)) {
                    BlockPos neighbor = pos.relative(dir);
                    if (!component.contains(neighbor) && topology.isHollowPipe(neighbor)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public Set<BlockPos> recalculateNetwork(Level level, BlockPos startPos) {
        PreparedNetwork prepared = prepareNetwork(level, startPos);
        if (prepared == null) {
            return Collections.emptySet();
        }
        Map<BlockPos, PipeFlowState> states = calculatePreparedNetwork(prepared);
        applyPreparedNetwork(level, prepared, states);
        return prepared.component();
    }

    public PreparedNetwork prepareNetwork(Level level, BlockPos startPos) {
        if (level == null || level.isClientSide() || startPos == null || !level.hasChunkAt(startPos)) {
            return null;
        }

        WorldPipeTopologyAccess topology = new WorldPipeTopologyAccess(level);
        Set<BlockPos> component = discoverComponent(topology, startPos);
        if (component.isEmpty()) {
            return null;
        }

        Map<BlockPos, SnapshotNode> nodes = new HashMap<>(component.size());
        List<BlockPos> sources = new ArrayList<>();
        for (BlockPos pos : component) {
            EnumSet<Direction> connections = EnumSet.noneOf(Direction.class);
            EnumSet<Direction> endpoints = EnumSet.noneOf(Direction.class);
            for (Direction direction : Direction.values()) {
                if (topology.isConnected(pos, direction)) {
                    connections.add(direction);
                }
                if (topology.isOpenEndpoint(pos, direction)) {
                    endpoints.add(direction);
                }
            }
            String sourceFluidId = topology.getSourceFluidId(pos);
            boolean source = sourceFluidId != null && !sourceFluidId.isEmpty();
            int initialDistance = topology.getInitialWaterFlowDistance(pos);
            Direction sourceInflow = topology.getSourceInflowDirection(pos);
            BubbleColumnState bubbleColumn = topology.getBubbleColumnBase(pos);
            nodes.put(pos, new SnapshotNode(connections, endpoints, bubbleColumn, sourceFluidId,
                    initialDistance, sourceInflow));
            if (source) {
                sources.add(pos);
            }
        }
        boolean truncated = isTruncated(topology, component);
        return new PreparedNetwork(Set.copyOf(component), List.copyOf(sources), new SnapshotTopology(nodes), truncated);
    }

    public Map<BlockPos, PipeFlowState> calculatePreparedNetwork(PreparedNetwork prepared) {
        if (prepared == null) {
            return Collections.emptyMap();
        }
        return calculateFlow(prepared.topology(), prepared.component(), prepared.sources());
    }

    public boolean applyPreparedNetwork(Level level, PreparedNetwork prepared,
                                        Map<BlockPos, PipeFlowState> newStates) {
        if (level == null || level.isClientSide() || prepared == null || newStates == null
                || !prepared.matches(level)) {
            return false;
        }

        if (!prepared.truncated() && prepared.sources().isEmpty()) {
            for (BlockPos pos : prepared.component()) {
                drainPipe(level, pos);
            }
            return true;
        }

        // A truncated search may not reach the source, so only pipes proven cut off are drained.
        Set<BlockPos> unfed = prepared.truncated() ? findUnfedPipes(level, prepared) : Set.of();
        List<BlockPos> drained = new ArrayList<>();

        for (BlockPos pos : prepared.component()) {
            PipeFlowState calculated = newStates.get(pos);
            if (calculated == null) {
                calculated = new PipeFlowState();
            }
            if (prepared.truncated() && !calculated.hasFluid()) {
                // Only pipes that just went dry re-queue neighbours, so already dry runs cannot loop updates.
                if (unfed.contains(pos) && drainPipe(level, pos)) {
                    drained.add(pos);
                }
                continue;
            }

            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof HollowLogBlockEntity hollowBe) {
                hollowBe.setPipeFlowState(calculated);
            }

            BlockState pipeState = level.getBlockState(pos);
            int targetLevel = 0;
            if (calculated.hasWater()) {
                if (calculated.isSource()) {
                    targetLevel = 7;
                } else {
                    targetLevel = Math.min(7, Math.max(1, 8 - calculated.getDistance()));
                }
            }
            if (pipeState.hasProperty(HollowPipeBlock.WATER_LEVEL)) {
                int currentLevel = pipeState.getValue(HollowPipeBlock.WATER_LEVEL);
                if (targetLevel != currentLevel) {
                    pipeState = pipeState.setValue(HollowPipeBlock.WATER_LEVEL, targetLevel);
                    level.setBlock(pos, pipeState, 2);
                }
            }

            if (calculated.hasFluid()) {
                handleOutflowToEndpoints(level, pos, pipeState, calculated);
                Fluid flowingFluid = WorldPipeTopologyAccess.fluidById(calculated.getFluidId());
                int delay = flowingFluid == Fluids.EMPTY ? Fluids.WATER.getTickDelay(level)
                        : flowingFluid.getTickDelay(level);
                level.scheduleTick(pos, pipeState.getBlock(), delay);
            }

            if (HollowPipeTransportManager.DEBUG_TRANSPORT) {
                logPipeDebug(pos, calculated, pipeState, prepared.topology().getBubbleColumnBase(pos));
            }
        }
        queueDownstreamFrontier(level, prepared.component(), drained);
        return true;
    }

    /** Returns true when the pipe was not already dry or draining. */
    private static boolean drainPipe(Level level, BlockPos pos) {
        boolean wasWet = false;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof HollowLogBlockEntity hollowBe) {
            wasWet = hollowBe.getTargetFlowState().hasFluid();
            PipeFlowState oldState = hollowBe.getPipeFlowState();
            if (!oldState.isEmpty()) {
                int delay = (oldState.getDistance() + 1) * 2;
                hollowBe.setPendingFlowState(new PipeFlowState(), delay);
                if (HollowPipeTransportManager.DEBUG_TRANSPORT) {
                    HollowPipeTransportManager.logDebug(String.format("Draining fluid state at %s (delay: %d ticks)", pos, delay));
                }
            }
        }
        BlockState pipeState = level.getBlockState(pos);
        if (pipeState.hasProperty(HollowPipeBlock.WATER_LEVEL) && pipeState.getValue(HollowPipeBlock.WATER_LEVEL) > 0) {
            level.setBlock(pos, pipeState.setValue(HollowPipeBlock.WATER_LEVEL, 0), 2);
        }
        return wasWet;
    }

    private static PipeFlowState targetFlow(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof HollowLogBlockEntity hollowBe ? hollowBe.getTargetFlowState() : null;
    }

    /**
     * Follows each pipe's stored inflow upstream. A pipe is unfed when that chain ends inside the searched region
     * without reaching a source; a chain that leaves the region is kept if the pipe it enters still holds fluid,
     * or if that chunk is not loaded and cannot be checked.
     */
    private static Set<BlockPos> findUnfedPipes(Level level, PreparedNetwork prepared) {
        WorldPipeTopologyAccess topology = new WorldPipeTopologyAccess(level);
        Set<BlockPos> sources = new HashSet<>(prepared.sources());
        Map<BlockPos, Boolean> resolved = new HashMap<>();
        Set<BlockPos> unfed = new HashSet<>();
        for (BlockPos start : prepared.component()) {
            Set<BlockPos> chain = new LinkedHashSet<>();
            BlockPos current = start;
            boolean fed = false;
            while (true) {
                Boolean known = resolved.get(current);
                if (known != null) {
                    fed = known;
                    break;
                }
                if (sources.contains(current)) {
                    fed = true;
                    break;
                }
                if (!chain.add(current)) break;
                PipeFlowState flow = targetFlow(level, current);
                if (flow == null || !flow.hasFluid() || flow.getInflowDirection() == null) break;
                BlockPos next = current.relative(flow.getInflowDirection());
                if (!prepared.component().contains(next) && !level.hasChunkAt(next)) {
                    fed = true;
                    break;
                }
                if (!topology.isConnected(current, flow.getInflowDirection()) || !topology.isHollowPipe(next)) break;
                if (!prepared.component().contains(next)) {
                    PipeFlowState upstream = targetFlow(level, next);
                    fed = upstream != null && upstream.hasFluid();
                    break;
                }
                current = next;
            }
            for (BlockPos pos : chain) {
                resolved.put(pos, fed);
            }
            if (!fed && !sources.contains(start)) {
                unfed.add(start);
            }
        }
        return unfed;
    }

    /**
     * Re-queues wet pipes just outside the region that touch a pipe drained here, so the drain carries on
     * downstream and another source can refill the drained run.
     */
    private static void queueDownstreamFrontier(Level level, Set<BlockPos> component, List<BlockPos> drained) {
        WorldPipeTopologyAccess topology = new WorldPipeTopologyAccess(level);
        for (BlockPos pos : drained) {
            for (Direction direction : Direction.values()) {
                BlockPos neighbor = pos.relative(direction);
                if (component.contains(neighbor) || !level.hasChunkAt(neighbor)
                        || !topology.isConnected(pos, direction)) {
                    continue;
                }
                PipeFlowState flow = targetFlow(level, neighbor);
                if (flow != null && flow.hasFluid()) {
                    HollowPipeTransportManager.markDirty(level, neighbor);
                }
            }
        }
    }

    public Map<BlockPos, PipeFlowState> calculateFlow(
            PipeTopologyAccess topology,
            Set<BlockPos> component,
            List<BlockPos> sources
    ) {
        Map<BlockPos, PipeFlowState> newStates = new HashMap<>(component.size());
        for (BlockPos pos : component) {
            newStates.put(pos, new PipeFlowState());
        }

        Queue<FlowStep> flowQueue = new ArrayDeque<>();
        List<BlockPos> orderedSources = new ArrayList<>(sources);
        orderedSources.sort(Comparator.comparingLong(BlockPos::asLong));
        for (BlockPos sourcePos : orderedSources) {
            PipeFlowState state = newStates.get(sourcePos);
            if (state != null) {
                int initialDistance = Math.min(MAX_HORIZONTAL_FLOW,
                        Math.max(0, topology.getInitialWaterFlowDistance(sourcePos)));
                String sourceFluidId = topology.getSourceFluidId(sourcePos);
                if (sourceFluidId == null || sourceFluidId.isEmpty()) continue;
                state.setFluidId(sourceFluidId);
                state.setSource(true);
                state.setDistance(initialDistance);
                state.setInflowDirection(topology.getSourceInflowDirection(sourcePos));

                BubbleColumnState baseState = canBubble(state)
                        ? topology.getBubbleColumnBase(sourcePos) : BubbleColumnState.NONE;
                if (baseState != null && baseState != BubbleColumnState.NONE) {
                    state.setBubbleColumn(baseState);
                }

                flowQueue.add(new FlowStep(sourcePos, state.getInflowDirection(), initialDistance));
            }
        }

        while (!flowQueue.isEmpty()) {
            FlowStep step = flowQueue.poll();
            BlockPos currPos = step.pos();
            Direction inDir = step.arrivedFromDir();
            int dist = step.distance();

            if (dist >= MAX_FLOW_DISTANCE) {
                continue;
            }

            PipeFlowState currFlow = newStates.get(currPos);
            if (currFlow == null || !currFlow.hasFluid()) {
                continue;
            }

            BubbleColumnState baseState = canBubble(currFlow)
                    ? topology.getBubbleColumnBase(currPos) : BubbleColumnState.NONE;
            if (baseState != null && baseState != BubbleColumnState.NONE && currFlow.getBubbleColumn() == BubbleColumnState.NONE) {
                currFlow.setBubbleColumn(baseState);
            }

            List<Direction> prioritizedExits = getPrioritizedExitDirections(topology, currPos, inDir, currFlow.getBubbleColumn());

            for (Direction exitDir : prioritizedExits) {
                BlockPos nextPos = currPos.relative(exitDir);
                PipeFlowState nextFlow = newStates.get(nextPos);

                if (nextFlow != null) {
                    boolean isDownwardDrop = (exitDir == Direction.DOWN);
                    boolean isUpwardBubble = (exitDir == Direction.UP && currFlow.getBubbleColumn() == BubbleColumnState.UP);

                    int nextDist = (isDownwardDrop || isUpwardBubble) ? 0 : (dist + 1);

                    if (!isDownwardDrop && !isUpwardBubble && nextDist > MAX_HORIZONTAL_FLOW) {
                        continue;
                    }

                    boolean needsEnqueue = false;

                    if (nextFlow.hasFluid() && !nextFlow.getFluidId().equals(currFlow.getFluidId())) {
                        continue;
                    }

                    currFlow.addFlowDirection(exitDir);
                    if (!nextFlow.hasFluid() || nextFlow.getDistance() > nextDist) {
                        nextFlow.setFluidId(currFlow.getFluidId());
                        nextFlow.setDistance(nextDist);
                        nextFlow.setInflowDirection(exitDir.getOpposite());
                        needsEnqueue = true;
                    }

                    if (exitDir == Direction.UP && currFlow.getBubbleColumn() == BubbleColumnState.UP) {
                        if (nextFlow.getBubbleColumn() != BubbleColumnState.UP) {
                            nextFlow.setBubbleColumn(BubbleColumnState.UP);
                            needsEnqueue = true;
                        }
                    } else if (exitDir == Direction.DOWN && currFlow.getBubbleColumn() == BubbleColumnState.DOWN) {
                        if (nextFlow.getBubbleColumn() != BubbleColumnState.DOWN) {
                            nextFlow.setBubbleColumn(BubbleColumnState.DOWN);
                            needsEnqueue = true;
                        }
                    }

                    if (needsEnqueue) {
                        flowQueue.add(new FlowStep(nextPos, exitDir.getOpposite(), nextDist));
                    }
                }
            }

            for (Direction dir : Direction.values()) {
                if (inDir != null && dir == inDir) {
                    continue;
                }
                if (topology.isOpenEndpoint(currPos, dir)) {
                    boolean allowed = (dir == Direction.DOWN)
                            || dir.getAxis().isHorizontal()
                            || (dir == Direction.UP && currFlow.getBubbleColumn() == BubbleColumnState.UP);
                    if (allowed) {
                        currFlow.addFlowDirection(dir);
                        currFlow.setOpenEndpoint(true);
                    }
                }
            }
        }

        List<Map.Entry<BlockPos, PipeFlowState>> orderedStates = new ArrayList<>(newStates.entrySet());
        orderedStates.sort(Comparator.comparingInt((Map.Entry<BlockPos, PipeFlowState> entry) ->
                entry.getValue().getDistance()).reversed());
        Map<BlockPos, Integer> branchMaxima = new HashMap<>(newStates.size());
        for (Map.Entry<BlockPos, PipeFlowState> entry : orderedStates) {
            PipeFlowState state = entry.getValue();
            if (!state.hasFluid()) {
                continue;
            }
            int branchMax = state.getDistance();
            for (Direction direction : state.getFlowDirections()) {
                BlockPos nextPos = entry.getKey().relative(direction);
                PipeFlowState nextState = newStates.get(nextPos);
                if (nextState != null && nextState.hasFluid()
                        && nextState.getFluidId().equals(state.getFluidId())
                        && nextState.getDistance() > state.getDistance()) {
                    branchMax = Math.max(branchMax,
                            branchMaxima.getOrDefault(nextPos, nextState.getDistance()));
                }
            }
            branchMaxima.put(entry.getKey(), branchMax);
        }

        for (Map.Entry<BlockPos, PipeFlowState> entry : newStates.entrySet()) {
            BlockPos pos = entry.getKey();
            PipeFlowState s = entry.getValue();
            if (s.hasFluid()) {
                int branchMax = branchMaxima.getOrDefault(pos, s.getDistance());
                s.setMaxDistance(Math.max(1, Math.max(s.getDistance(), branchMax)));

                for (Direction dir : s.getFlowDirections()) {
                    BlockPos neighbor = pos.relative(dir);
                    PipeFlowState neighborState = newStates.get(neighbor);
                    if (neighborState == null || !neighborState.hasFluid()
                            || !neighborState.getFluidId().equals(s.getFluidId())
                            || topology.isOpenEndpoint(pos, dir)) {
                        s.setOpenEndpoint(true);
                        break;
                    }
                }
            }
        }

        return newStates;
    }

    public List<Direction> getPrioritizedExitDirections(
            PipeTopologyAccess topology,
            BlockPos pos,
            Direction inDir,
            BubbleColumnState bubbleColumn
    ) {
        List<Direction> validExits = new ArrayList<>();

        if (inDir != Direction.DOWN && topology.isConnected(pos, Direction.DOWN)) {
            validExits.add(Direction.DOWN);
        }

        if (inDir != null) {
            Direction straightDir = inDir.getOpposite();
            if (straightDir != Direction.DOWN && straightDir != Direction.UP) {
                if (topology.isConnected(pos, straightDir)) {
                    validExits.add(straightDir);
                }
            }
        }

        for (Direction dir : HORIZONTAL_DIRECTIONS) {
            if (dir == inDir) continue;
            if (inDir != null && dir == inDir.getOpposite()) continue;
            if (topology.isConnected(pos, dir)) {
                validExits.add(dir);
            }
        }

        if (bubbleColumn == BubbleColumnState.UP && inDir != Direction.UP) {
            if (topology.isConnected(pos, Direction.UP)) {
                validExits.add(Direction.UP);
            }
        }

        return validExits;
    }

    public static final class PreparedNetwork {
        private final Set<BlockPos> component;
        private final List<BlockPos> sources;
        private final SnapshotTopology topology;
        private final boolean truncated;

        private PreparedNetwork(Set<BlockPos> component, List<BlockPos> sources, SnapshotTopology topology,
                                boolean truncated) {
            this.component = component;
            this.sources = sources;
            this.topology = topology;
            this.truncated = truncated;
        }

        public boolean truncated() {
            return truncated;
        }

        public Set<BlockPos> component() {
            return component;
        }

        private List<BlockPos> sources() {
            return sources;
        }

        private SnapshotTopology topology() {
            return topology;
        }

        private boolean matches(Level level) {
            WorldPipeTopologyAccess current = new WorldPipeTopologyAccess(level);
            for (Map.Entry<BlockPos, SnapshotNode> entry : topology.nodes.entrySet()) {
                BlockPos pos = entry.getKey();
                if (!level.hasChunkAt(pos) || !current.isHollowPipe(pos)
                        || !entry.getValue().matches(current, pos)) {
                    return false;
                }
            }
            return true;
        }
    }

    private record SnapshotNode(Set<Direction> connections, Set<Direction> endpoints,
                                BubbleColumnState bubbleColumn, String sourceFluidId,
                                int initialDistance, Direction sourceInflow) {
        private SnapshotNode {
            connections = Set.copyOf(connections);
            endpoints = Set.copyOf(endpoints);
            bubbleColumn = bubbleColumn == null ? BubbleColumnState.NONE : bubbleColumn;
        }

        private boolean matches(PipeTopologyAccess topology, BlockPos pos) {
            for (Direction direction : Direction.values()) {
                if (connections.contains(direction) != topology.isConnected(pos, direction)
                        || endpoints.contains(direction) != topology.isOpenEndpoint(pos, direction)) {
                    return false;
                }
            }
            return bubbleColumn == topology.getBubbleColumnBase(pos)
                    && Objects.equals(sourceFluidId, topology.getSourceFluidId(pos))
                    && initialDistance == topology.getInitialWaterFlowDistance(pos)
                    && sourceInflow == topology.getSourceInflowDirection(pos);
        }
    }

    private static final class SnapshotTopology implements PipeTopologyAccess {
        private final Map<BlockPos, SnapshotNode> nodes;

        private SnapshotTopology(Map<BlockPos, SnapshotNode> nodes) {
            this.nodes = Map.copyOf(nodes);
        }

        @Override
        public boolean isHollowPipe(BlockPos pos) {
            return nodes.containsKey(pos);
        }

        @Override
        public boolean isConnected(BlockPos pos, Direction dir) {
            SnapshotNode node = nodes.get(pos);
            return node != null && node.connections().contains(dir);
        }

        @Override
        public boolean isOpenEndpoint(BlockPos pos, Direction dir) {
            SnapshotNode node = nodes.get(pos);
            return node != null && node.endpoints().contains(dir);
        }

        @Override
        public BubbleColumnState getBubbleColumnBase(BlockPos pos) {
            SnapshotNode node = nodes.get(pos);
            return node == null ? BubbleColumnState.NONE : node.bubbleColumn();
        }

        @Override
        public String getSourceFluidId(BlockPos pos) {
            SnapshotNode node = nodes.get(pos);
            return node == null ? null : node.sourceFluidId();
        }

        @Override
        public int getInitialWaterFlowDistance(BlockPos pos) {
            SnapshotNode node = nodes.get(pos);
            return node == null ? 0 : node.initialDistance();
        }

        @Override
        public Direction getSourceInflowDirection(BlockPos pos) {
            SnapshotNode node = nodes.get(pos);
            return node == null ? null : node.sourceInflow();
        }
    }

    private void handleOutflowToEndpoints(Level level, BlockPos pos, BlockState state, PipeFlowState flow) {
        if (level == null || level.isClientSide() || pos == null || state == null || flow == null || !flow.hasFluid()) {
            return;
        }
        Fluid fluid = WorldPipeTopologyAccess.fluidById(flow.getFluidId());
        if (fluid == Fluids.EMPTY) return;
        HollowPipeBlock.trySpreadToWorld(level, pos, state, fluid,
                flow.getDistance(), flow.getFlowDirections());
    }

    private void logPipeDebug(BlockPos pos, PipeFlowState flow, BlockState state, BubbleColumnState base) {
        HollowPipeTransportManager.logDebug(String.format(
                "Conduit at %s: fluid=%s, isSource=%b, dist=%d, dirs=%s, bubble=%s, baseBelow=%s",
                pos, flow.getFluidId(), flow.isSource(), flow.getDistance(),
                flow.getFlowDirections(), flow.getBubbleColumn(), base
        ));
    }
}
