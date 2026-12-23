package com.kingodogo.buildscape.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import com.kingodogo.buildscape.block.PillarBlockEntity;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class PillarIdManager {
    private static volatile MinecraftServer currentServerInstance = null;

    public static void setCurrentServer(MinecraftServer server) {
        currentServerInstance = server;
    }

    public static MinecraftServer getCurrentServer() {
        return currentServerInstance;
    }


    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .create();
    private static final String FILE_NAME = "pillar-ids.dat";
    private static final String BACKUP_FILE_NAME = "pillar-ids.bak.dat";
    private static final String FOLDER_NAME = "buildscape";
    private static final PillarIdManager SERVER_INSTANCE = new PillarIdManager(true);
    private static final PillarIdManager CLIENT_INSTANCE = new PillarIdManager(false);

    private final boolean serverAuthoritative;

    private final Map<String, PillarData> pillarData = new ConcurrentHashMap<>();
    private final Map<String, PillarData> removedFrames = new ConcurrentHashMap<>();
    // Pillars removed while unloaded; their saved block data is reset when they next register.
    private final Map<String, PillarData> removedPillars = new ConcurrentHashMap<>();

    public static final String VALID_ID_PATTERN = "^[A-Z][A-Za-z0-9-]{1,31}$";
    private final Map<String, String> positionIndex = new ConcurrentHashMap<>();
    private volatile List<PillarData> syncSnapshot = Collections.emptyList();

    private volatile long lastLoadedTime = 0L;
    private volatile long lastFileSize = 0L;

    private volatile boolean hasLoaded = false;
    private volatile boolean loadInProgress = false;
    private boolean hadColorsOnLoad = false;
    private boolean isServerSynced = false;
    private volatile boolean allowEmptySave = false;
    private volatile boolean dirty = false;

    private static boolean recoveryScheduled = false;
    private static long recoveryScheduledTime = 0L;
    private static boolean recoveryClearColors = false;
    private static final long RECOVERY_DELAY_MS = 5000;
    private static boolean recoveryInProgress = false;

    private static long worldLoadStartTime = 0L;
    private static final long MIN_WORLD_LOAD_TIME_MS = 15000;

    private static File cachedWorldSaveDir = null;

    public static final String PREFIX_MOSSY = "M";
    public static final String PREFIX_STONE = "S";
    public static final String PREFIX_DEEPSLATE = "D";
    public static final String PREFIX_QUARTZ = "Q";
    public static final String PREFIX_ITEM_FRAME = "I-F";

    public static void resetWorldCache() {
        cachedWorldSaveDir = null;
        worldLoadStartTime = System.currentTimeMillis();
        recoveryScheduled = false;
        recoveryScheduledTime = 0L;
        recoveryClearColors = false;
        recoveryInProgress = false;

        SERVER_INSTANCE.resetState(false);
    }

    public static PillarIdManager get() {
        return SERVER_INSTANCE;
    }

    public static PillarIdManager getClient() {
        return CLIENT_INSTANCE;
    }

    public static PillarIdManager get(Level level) {
        return level != null && level.isClientSide() ? CLIENT_INSTANCE : SERVER_INSTANCE;
    }

    public static void resetClientCache() {
        CLIENT_INSTANCE.resetState(true);
    }

    private PillarIdManager(boolean serverAuthoritative) {
        this.serverAuthoritative = serverAuthoritative;
    }

    private void resetState(boolean serverSynced) {
        isServerSynced = serverSynced;
        pillarData.clear();
        removedFrames.clear();
        removedPillars.clear();
        positionIndex.clear();
        hasLoaded = false;
        loadInProgress = false;
        hadColorsOnLoad = false;
        lastLoadedTime = 0L;
        lastFileSize = 0L;
        allowEmptySave = false;
        dirty = false;
        saveRequested = false;
        syncPending = false;
        fileWasDeleted = false;
        syncSnapshot = Collections.emptyList();
        syncRevision.incrementAndGet();
        lastBroadcastRevision = -1L;
    }

    public boolean hasLoaded() {
        return hasLoaded;
    }

    public boolean isLoadInProgress() {
        return loadInProgress;
    }

    public boolean needsWorldRecovery() {
        return serverAuthoritative && hasLoaded && fileWasDeleted && pillarData.isEmpty();
    }

    public static String getVariantPrefix(Level level, BlockPos pos) {
        if (level == null || pos == null) return PREFIX_STONE + "-P";

        if (
                !level.isClientSide() &&
                        !com.kingodogo.buildscape.BuildscapeCommon.isServerFullyInitialized()
        ) {
            return PREFIX_STONE + "-P";
        }

        if (!level.hasChunkAt(pos)) {
            return PREFIX_STONE + "-P";
        }

        try {
            if (!level.isClientSide()) {
                net.minecraft.world.level.chunk.ChunkAccess chunk = level.getChunk(pos);
                if (!(chunk instanceof net.minecraft.world.level.chunk.LevelChunk)) {
                    return PREFIX_STONE + "-P";
                }
            }
        } catch (Exception e) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.debug("Unable to resolve block metadata for pillar ID prefix, using stone prefix", e);
            // The reference uses the stone prefix when block metadata cannot be resolved.
            return PREFIX_STONE + "-P";
        }

        try {
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();
            String blockName = Services.PLATFORM.getBlockId(block).getPath();

            if (blockName.contains("mossy")) {
                return PREFIX_MOSSY + "-P";
            } else if (blockName.contains("deepslate")) {
                return PREFIX_DEEPSLATE + "-P";
            } else if (blockName.contains("quartz")) {
                return PREFIX_QUARTZ + "-P";
            } else if (blockName.contains("ashenking_diamond")) {
                return "AK-D";
            } else if (blockName.contains("ashenking_emerald")) {
                return "AK-E";
            } else if (blockName.contains("ashenking_netherite")) {
                return "AK-N";
            } else if (blockName.contains("ashenking_gold")) {
                return "AK-G";
            } else if (blockName.contains("ashenking_pillar")) {
                return "AK-P";
            } else if (blockName.contains("amethyst")) {
                return "AM-P";
            } else if (blockName.contains("andesite")) {
                return "AN-P";
            } else if (blockName.contains("basalt")) {
                return "BS-P";
            } else if (blockName.contains("blackstone")) {
                return "BL-P";
            } else if (blockName.contains("blue_ice")) {
                return "BI-P";
            } else if (blockName.contains("calcite")) {
                return "CA-P";
            } else if (blockName.contains("cinnabar")) {
                return "CI-P";
            } else if (blockName.contains("exposed_copper")) {
                return "EC-P";
            } else if (blockName.contains("oxidized_copper")) {
                return "OC-P";
            } else if (blockName.contains("weathered_copper")) {
                return "WC-P";
            } else if (blockName.contains("copper")) {
                return "CO-P";
            } else if (blockName.contains("dark_prismarine")) {
                return "DP-P";
            } else if (blockName.contains("prismarine")) {
                return "PR-P";
            } else if (blockName.contains("diorite")) {
                return "DI-P";
            } else if (blockName.contains("dripstone")) {
                return "DR-P";
            } else if (blockName.contains("granite")) {
                return "GR-P";
            } else if (blockName.contains("netherrack")) {
                return "NE-P";
            } else if (blockName.contains("obsidian")) {
                return "OB-P";
            } else if (blockName.contains("packed_mud")) {
                return "PM-P";
            } else if (blockName.contains("sculk")) {
                return "SC-P";
            } else if (blockName.contains("sulfur")) {
                return "SU-P";
            } else if (blockName.contains("tuff")) {
                return "TU-P";
            } else if (blockName.contains("stone")) {
                return PREFIX_STONE + "-P";
            } else {
                return PREFIX_STONE + "-P";
            }
        } catch (Exception e) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.debug("Unable to resolve block metadata for pillar ID prefix, using stone prefix", e);
            // The reference uses the stone prefix when block metadata cannot be resolved.
            return PREFIX_STONE + "-P";
        }
    }

    private void updateCachedWorldDir() {
        try {
            if (!com.kingodogo.buildscape.BuildscapeCommon.isServerFullyInitialized()) {
                return;
            }

            MinecraftServer server = getCurrentServer();
            if (
                    server != null &&
                            server.isRunning() &&
                            server.getPlayerList().getPlayerCount() > 0
            ) {
                try {
                    Path worldPath = server.getWorldPath(LevelResource.ROOT);
                    if (worldPath != null) {
                        File buildscapeDir = worldPath.resolve(FOLDER_NAME).toFile();
                        if (!buildscapeDir.exists()) {
                            buildscapeDir.mkdirs();
                        }
                        cachedWorldSaveDir = buildscapeDir;
                    }
                } catch (Exception e) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed during updateCachedWorldDir", e);
                }
            }
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed during updateCachedWorldDir", t);
        }
    }

    private File getDataFile() {
        return new File(getDataDir(), FILE_NAME);
    }

    private File getBackupDataFile() {
        return new File(getDataDir(), BACKUP_FILE_NAME);
    }

    private File getDataDir() {
        try {
            if (cachedWorldSaveDir != null && cachedWorldSaveDir.exists()) {
                return cachedWorldSaveDir;
            }

            MinecraftServer server = getCurrentServer();
            if (server != null) {
                try {
                    Path worldPath = server.getWorldPath(LevelResource.ROOT);
                    if (worldPath != null) {
                        File buildscapeDir = worldPath.resolve(FOLDER_NAME).toFile();
                        if (!buildscapeDir.exists()) {
                            buildscapeDir.mkdirs();
                        }
                        cachedWorldSaveDir = buildscapeDir;
                        return buildscapeDir;
                    }
                } catch (Exception e) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed during getDataDir", e);
                }
            }

            String configPath = ConfigPaths.dir("buildscape", "pillar").toString();
            File dir = new File(configPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            return dir;
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Unable to resolve pillar data directory", t);
            return new File(".");
        }
    }

    public static void fullReset() {
        cachedWorldSaveDir = null;
        worldLoadStartTime = System.currentTimeMillis();
        recoveryScheduled = false;
        recoveryScheduledTime = 0L;
        recoveryClearColors = false;
        recoveryInProgress = false;

        SERVER_INSTANCE.resetState(false);
    }

    public static void checkAndRunScheduledRecovery() {
        if (!recoveryScheduled) {
            return;
        }

        long elapsed = System.currentTimeMillis() - recoveryScheduledTime;
        if (elapsed < RECOVERY_DELAY_MS) {
            return;
        }

        MinecraftServer server = getCurrentServer();
        if (server == null || !server.isRunning()) {
            return;
        }

        PillarIdManager manager = get();
        if (manager == null) {
            return;
        }

        if (!manager.hasLoaded()) {
            return;
        }

        if (server.getPlayerList().getPlayerCount() == 0 || !isWorldReadyForRecovery()) {
            return;
        }

        recoveryScheduled = false;
        boolean clearColors = recoveryClearColors;
        recoveryClearColors = false;
        manager.recoverPillarsFromWorld(server, clearColors);
    }

    private static boolean isWorldReadyForRecovery() {
        if (worldLoadStartTime == 0L) {
            return true;
        }
        long elapsed = System.currentTimeMillis() - worldLoadStartTime;
        return elapsed >= MIN_WORLD_LOAD_TIME_MS;
    }

    public String generatePillarId(String expectedPrefix) {
        if (expectedPrefix == null || expectedPrefix.isEmpty()) {
            expectedPrefix = PREFIX_STONE + "-P";
        }

        String prefix = expectedPrefix;
        Random random = new Random();

        for (int attempt = 0; attempt < 50; attempt++) {
            int num = random.nextInt(9999) + 1;
            String id = prefix + String.format(Locale.ROOT, "%04d", num);
            if (!isIdTaken(id)) {
                return id;
            }
        }

        for (int num = 1; num <= 9999; num++) {
            String id = prefix + String.format(Locale.ROOT, "%04d", num);
            if (!isIdTaken(id)) {
                return id;
            }
        }

        for (int attempt = 0; attempt < 100; attempt++) {
            char c1 = (char) ('a' + random.nextInt(26));
            char c2 = ALPHANUMERIC.charAt(random.nextInt(36));
            char c3 = ALPHANUMERIC.charAt(random.nextInt(36));
            char c4 = ALPHANUMERIC.charAt(random.nextInt(36));
            String id = prefix + c1 + c2 + c3 + c4;
            if (!isIdTaken(id)) {
                return id;
            }
        }

        for (int i = 10; i < 36; i++) {
            char c1 = ALPHANUMERIC.charAt(i);
            for (int j = 0; j < 36; j++) {
                for (int k = 0; k < 36; k++) {
                    for (int l = 0; l < 36; l++) {
                        String id =
                                prefix +
                                        c1 +
                                        ALPHANUMERIC.charAt(j) +
                                        ALPHANUMERIC.charAt(k) +
                                        ALPHANUMERIC.charAt(l);
                        if (!isIdTaken(id)) {
                            return id;
                        }
                    }
                }
            }
        }

        return prefix + Long.toString(System.currentTimeMillis(), 36);
    }

    private static final String ALPHANUMERIC =
            "0123456789abcdefghijklmnopqrstuvwxyz";

    public String generatePillarId() {
        return generatePillarId(PREFIX_STONE + "-P");
    }

    public PillarData getOrCreatePillarData(Level level, BlockPos pos) {
        BlockPos basePos = pos;
        BlockState state = level.getBlockState(pos);
        if (PillarBlockEntity.isStackablePillar(state.getBlock())) {
            BlockPos current = pos;
            int limit = Math.max(256, level.getHeight());
            while (limit > 0 && PillarBlockEntity.isStackablePillar(level.getBlockState(current.below()).getBlock())) {
                current = current.below();
                limit--;
            }
            basePos = current;
        }

        String dimension = getDimensionKey(level);
        String expectedPrefix = getVariantPrefix(level, basePos);
        String posKey = positionKey(dimension, basePos);

        String existingId = positionIndex.get(posKey);
        if (existingId != null) {
            PillarData existing = pillarData.get(existingId);
            // Stacks may mix variants, so a bottom block with another prefix keeps the stack's record.
            if (existing != null) {
                return existing;
            }
            positionIndex.remove(posKey);
        }

        String id = generatePillarId(expectedPrefix);
        PillarData newData = new PillarData(id, dimension, basePos);

        net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(basePos);
        if (be instanceof com.kingodogo.buildscape.block.PillarBlockEntity pillar) {
            pillar.setPillarId(id);
            pillar.setChanged();
            syncPatternSettingsFromNBT(pillar, newData);

            List<String> worldColors = pillar.getParticleColors();
            if (worldColors != null && !worldColors.isEmpty()) {
                for (String color : worldColors) {
                    newData.addColor(color);
                }
            }
        }

        pillarData.put(id, newData);
        positionIndex.put(posKey, id);

        if (!recoveryInProgress) {
            requestSave();
        }
        return newData;
    }

    private String positionKey(String dimension, BlockPos pos) {
        return positionKey(dimension, pos, null);
    }

    public String positionKey(String dimension, BlockPos pos, net.minecraft.core.Direction facing) {
        String key = dimension + ":" + pos.getX() + ":" + pos.getY() + ":" + pos.getZ();
        if (facing != null) {
            key += ":" + facing.getSerializedName();
        }
        return key;
    }

    public static String getDimensionKey(Level level) {
        if (level == null) return "unknown";
        return Services.PLATFORM.getDimensionId(level).toString();
    }

    public String getIdForPosition(String posKey) {
        if (posKey == null) return null;
        return positionIndex.get(posKey);
    }

    public String getFrameIdAt(String dimension, BlockPos pos, net.minecraft.core.Direction facing, String storedId) {
        return findFrameId(pillarData.values(), dimension, pos,
                facing != null ? facing.getSerializedName() : null, storedId);
    }

    public static boolean isFrameData(PillarData data) {
        return data != null && data.id != null && (data.id.startsWith(PREFIX_ITEM_FRAME) || data.id.startsWith("F-")
                || (data.pillarType != null && data.pillarType.endsWith("item_frame")));
    }

    private static final java.util.concurrent.ExecutorService SAVE_EXECUTOR =
            java.util.concurrent.Executors.newSingleThreadExecutor(runnable -> {
                Thread t = new Thread(runnable, "buildscape-pillar-save");
                t.setDaemon(true);
                return t;
            });

    private boolean isRemovedFrame(String id, String dimension, BlockPos pos, net.minecraft.core.Direction facing) {
        boolean hasId = id != null && !id.isEmpty();
        if (hasId && removedFrames.containsKey(id)) return true;
        String facingName = facing == null ? null : facing.getSerializedName();
        if (findFrameId(pillarData.values(), dimension, pos, facingName, null) != null) return false;
        String posKey = positionKey(dimension, pos);
        for (PillarData data : removedFrames.values()) {
            if (posKey.equals(positionKey(data.dimension, new BlockPos(data.x, data.y, data.z)))
                    && (!hasId || id.equals(data.id)) && isSameFrameLocation(data, dimension, pos, facing)) {
                return true;
            }
        }
        return false;
    }

    private void pruneRemovedFrames() {
        pruneTombstones(removedFrames);
        pruneTombstones(removedPillars);
    }

    private static void pruneTombstones(Map<String, PillarData> tombstones) {
        int excess = tombstones.size() - 4096;
        if (excess <= 0) return;
        List<PillarData> oldest = new ArrayList<>(tombstones.values());
        oldest.sort(Comparator.comparingLong((PillarData data) -> data.modifiedTime).thenComparing(data -> data.id));
        for (int i = 0; i < excess; i++) tombstones.remove(oldest.get(i).id, oldest.get(i));
    }

    private Map<String, PillarData> persistedSnapshot() {
        Map<String, PillarData> snapshot = new HashMap<>(removedFrames);
        snapshot.putAll(removedPillars);
        snapshot.putAll(pillarData);
        return snapshot;
    }

    private void clearRemovedFrame(net.minecraft.world.entity.Entity entity) {
        CompoundTag tag = Services.PLATFORM.getEntityData(entity);
        tag.remove("BuildScapeFrameId");
        tag.remove("BuildScapeParticlePattern");
        tag.remove("BuildScapeParticleColors");
        tag.remove("BuildScapeParticleEnabled");
        tag.remove("PATTERN");
        tag.remove("COLORS");
        com.kingodogo.buildscape.event.ItemFrameParticleHandler.clearCaches(entity.getId());
        if (entity instanceof com.kingodogo.buildscape.entity.ColoredItemFrameEntity frame) {
            frame.setParticlePattern("none");
            frame.setParticleColorsRaw("");
        }
    }

    private void clearLoadedRemovedFrame(PillarData data) {
        MinecraftServer server = getCurrentServer();
        if (server == null) return;
        for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
            if (!Objects.equals(getDimensionKey(level), data.dimension) || !level.hasChunkAt(data.getBlockPos())) continue;
            for (net.minecraft.world.entity.Entity entity : level.getEntities(null, new net.minecraft.world.phys.AABB(data.getBlockPos()).inflate(1.0))) {
                net.minecraft.core.Direction facing;
                if (entity instanceof net.minecraft.world.entity.decoration.ItemFrame frame) facing = frame.getDirection();
                else if (entity instanceof com.kingodogo.buildscape.entity.ColoredItemFrameEntity frame) facing = frame.getFrameDirection();
                else continue;
                if (!isSameFrameLocation(data, data.dimension, entity.blockPosition(), facing)) continue;
                CompoundTag tag = Services.PLATFORM.getEntityData(entity);
                String id = Services.PLATFORM.getTagString(tag, "BuildScapeFrameId", "");
                if (isRemovedFrame(id, data.dimension, entity.blockPosition(), facing)) clearRemovedFrame(entity);
            }
        }
    }

    public void markFrameEdit(PillarData data) {
        if (!serverAuthoritative || !isFrameData(data)) return;
        data.frameEditPending = true;
        MinecraftServer server = getCurrentServer();
        if (server == null) return;
        for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
            if (!Objects.equals(getDimensionKey(level), data.dimension) || !level.hasChunkAt(data.getBlockPos())) continue;
            for (net.minecraft.world.entity.Entity entity : level.getEntities(null, new net.minecraft.world.phys.AABB(data.getBlockPos()).inflate(1.0))) {
                net.minecraft.core.Direction facing;
                if (entity instanceof net.minecraft.world.entity.decoration.ItemFrame frame) facing = frame.getDirection();
                else if (entity instanceof com.kingodogo.buildscape.entity.ColoredItemFrameEntity frame) facing = frame.getFrameDirection();
                else continue;
                if (isSameFrameLocation(data, data.dimension, entity.blockPosition(), facing)) {
                    CompoundTag tag = Services.PLATFORM.getEntityData(entity);
                    String storedId = Services.PLATFORM.getTagString(tag, "BuildScapeFrameId", "");
                    if (storedId == null || storedId.isEmpty() || storedId.equals(data.id)) {
                        applyPendingFrameEdit(data, tag, false);
                        if (entity instanceof com.kingodogo.buildscape.entity.ColoredItemFrameEntity frame) {
                            frame.setParticlePattern(framePattern(data.pattern));
                            frame.setParticleColorsRaw(String.join(";", frameColors(data.dyeColors)));
                        }
                        return;
                    }
                }
            }
        }
    }

    private boolean applyPendingFrameEdit(PillarData data, CompoundTag tag, boolean immediate) {
        if (data == null || !Boolean.TRUE.equals(data.frameEditPending)) return false;
        if (!immediate) {
            tag.putString("BuildScapeParticlePattern", framePattern(data.pattern));
            Services.PLATFORM.putTagStringList(tag, "BuildScapeParticleColors", frameColors(data.dyeColors));
            if (tag.contains("PATTERN")) tag.putString("PATTERN", framePattern(data.pattern));
            if (tag.contains("COLORS")) Services.PLATFORM.putTagStringList(tag, "COLORS", frameColors(data.dyeColors));
        }
        data.frameEditPending = null;
        saveFrameChange(immediate);
        return !immediate;
    }

    private static String framePattern(String pattern) {
        return pattern == null || pattern.isEmpty() ? "none" : pattern;
    }

    private static List<String> frameColors(List<String> colors) {
        return colors == null ? List.of() : colors;
    }

    private static boolean hasFrameParticleData(String pattern, List<String> colors) {
        return (colors != null && !colors.isEmpty()) || (pattern != null && !pattern.isEmpty()
                && !"none".equals(pattern) && !"__not_set__".equals(pattern));
    }

    private static boolean isColoredFrameData(PillarData data) {
        return data.pillarType != null && data.pillarType.startsWith("buildscape:")
                && data.pillarType.endsWith("item_frame");
    }

    static String findFrameId(Collection<PillarData> entries, String dimension, BlockPos pos,
                              String facing, String storedId) {
        PillarData best = null;
        for (PillarData data : entries) {
            if (!isFrameData(data) || !Objects.equals(data.dimension, dimension)
                    || !data.getBlockPos().equals(pos) || facing == null
                    || !facing.equals(data.facing)) continue;
            if (data.id.equals(storedId)) return data.id;
            if (best == null || compareFrameRecency(data, best) > 0) best = data;
        }
        // A known identity must never inherit another frame's settings.
        return storedId != null && !storedId.isEmpty() ? null : best != null ? best.id : null;
    }

    private static int compareFrameRecency(PillarData a, PillarData b) {
        int result = Long.compare(a.modifiedTime, b.modifiedTime);
        if (result == 0) result = Long.compare(a.createdTime, b.createdTime);
        return result != 0 ? result : a.id.compareTo(b.id);
    }

    private static boolean framesConflict(PillarData a, PillarData b) {
        return Objects.equals(a.dimension, b.dimension) && a.getBlockPos().equals(b.getBlockPos())
                && (isColoredFrameData(a) || isColoredFrameData(b) || a.facing == null
                || b.facing == null || Objects.equals(a.facing, b.facing));
    }

    static int deduplicateFrames(Map<String, PillarData> entries, Set<String> preferredIds) {
        List<PillarData> frames = new ArrayList<>();
        for (PillarData data : entries.values()) if (isFrameData(data)) frames.add(data);
        frames.sort((a, b) -> {
            int preferred = Boolean.compare(preferredIds.contains(b.id), preferredIds.contains(a.id));
            return preferred != 0 ? preferred : compareFrameRecency(b, a);
        });
        Map<String, List<PillarData>> kept = new HashMap<>();
        int removed = 0;
        for (PillarData frame : frames) {
            String key = frame.dimension + ":" + frame.x + ":" + frame.y + ":" + frame.z;
            List<PillarData> atPosition = kept.computeIfAbsent(key, ignored -> new ArrayList<>());
            if (atPosition.stream().anyMatch(other -> framesConflict(frame, other))) {
                if (entries.remove(frame.id, frame)) removed++;
            } else {
                atPosition.add(frame);
            }
        }
        return removed;
    }

    private boolean removeOtherFrameEntries(String id, String dimension, BlockPos pos,
                                             net.minecraft.core.Direction facing, boolean colored) {
        PillarData current = new PillarData(id, dimension, pos);
        current.facing = facing != null ? facing.getSerializedName() : null;
        if (colored) current.pillarType = "buildscape:item_frame";
        boolean removed = pillarData.values().removeIf(other -> isFrameData(other)
                && !other.id.equals(id) && framesConflict(current, other));
        if (removed) rebuildPositionIndex();
        return removed;
    }

    public java.util.Collection<PillarData> getAllData() {
        return pillarData.values();
    }

    public PillarData getPillarData(String pillarId) {
        if (pillarId == null) return null;
        return pillarData.get(pillarId);
    }

    public String addDyeColor(Level level, BlockPos pos, String colorCode) {
        PillarData data = getOrCreatePillarData(level, pos);

        net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof com.kingodogo.buildscape.block.PillarBlockEntity pillar) {
            syncPatternSettingsFromNBT(pillar, data);
        }

        if (data.addColor(colorCode)) {
            if (data.pattern == null || data.pattern.equals("default")) {
                data.pattern = com.kingodogo.buildscape.config.PillarParticleConfig.get().pattern;
                if (data.pattern == null || data.pattern.isEmpty()) {
                    data.pattern = "ring";
                }
            }
            requestSave();
            return data.id;
        }
        return null;
    }

    public PillarData getPillarDataByPosition(Level level, BlockPos pos) {
        String dimension = getDimensionKey(level);
        String id = positionIndex.get(positionKey(dimension, pos));
        return id != null ? pillarData.get(id) : null;
    }

    public String getPillarIdByPosition(Level level, BlockPos pos) {
        PillarData data = getPillarDataByPosition(level, pos);
        return data != null ? data.id : null;
    }

    public boolean isIdTaken(String id) {
        return id != null && (pillarData.containsKey(id) || removedFrames.containsKey(id)
                || removedPillars.containsKey(id));
    }

    private volatile boolean saveRequested = false;
    // Changes not yet broadcast to players.
    private volatile boolean syncPending = false;

    public void requestSave() {
        if (!serverAuthoritative) {
            return;
        }
        saveRevision.incrementAndGet();
        dirty = true;
        saveRequested = true;
        syncPending = true;
    }

    /** Sends the pillar list to all players now, so the next flush does not send it again. */
    public void broadcastPillarData() {
        com.kingodogo.buildscape.network.SyncPillarIdsPacket.sendToAll(getAllPillarDataForSync());
        lastBroadcastRevision = syncRevision.get();
        syncPending = false;
    }

    /** Counts changes to the synced pillar data; it never goes backwards, including across world reloads. */
    public long getSyncRevision() {
        return syncRevision.get();
    }

    private final java.util.concurrent.atomic.AtomicLong syncRevision = new java.util.concurrent.atomic.AtomicLong();
    private volatile long lastBroadcastRevision = -1L;

    private final java.util.concurrent.atomic.AtomicLong saveGeneration = new java.util.concurrent.atomic.AtomicLong();
    private volatile long lastWrittenGeneration = 0L;
    /** Counts save requests, so a write never marks edits made after its snapshot as saved. */
    private final java.util.concurrent.atomic.AtomicLong saveRevision = new java.util.concurrent.atomic.AtomicLong();
    private final Object writeLock = new Object();

    public void flushRequestedSave() {
        // A request made while loading or recovering stays pending until a flush can write it.
        if (!saveRequested || !serverAuthoritative || recoveryInProgress || !hasLoaded) {
            return;
        }
        saveRequested = false;
        final File targetFile = getDataFile();
        if (targetFile == null) {
            return;
        }
        final long revision = saveRevision.get();
        // Detached copies, so serializing off the server thread cannot race later edits.
        final Map<String, PillarData> snapshot = persistedSnapshot();
        snapshot.replaceAll((id, data) -> data.detachedCopy());
        final long gen = saveGeneration.incrementAndGet();
        refreshSyncSnapshot();
        if (syncRevision.get() == lastBroadcastRevision) {
            syncPending = false;
        }
        if (syncPending && getCurrentServer() != null) {
            try {
                broadcastPillarData();
            } catch (Exception e) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed to broadcast pillar updates on flush", e);
            }
        }
        SAVE_EXECUTOR.execute(() -> {
            final String json;
            try {
                json = GSON.toJson(snapshot);
            } catch (Exception e) {
                dirty = true;
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("PillarIdManager: failed to serialize pillar data", e);
                return;
            }
            if (writeSnapshotToFile(targetFile, FILE_NAME, json, gen) && saveGeneration.get() == gen) {
                clearDirtyIfUnchanged(revision);
                fileWasDeleted = false;
                allowEmptySave = false;
            }
        });
    }

    private void clearDirtyIfUnchanged(long revision) {
        if (saveRevision.get() != revision) return;
        dirty = false;
        // A request may have landed between the check and the write above.
        if (saveRevision.get() != revision) dirty = true;
    }

    public void drainPendingSaves(long timeoutMs) {
        if (saveRequested) {
            flushRequestedSave();
        }
        try {
            SAVE_EXECUTOR.submit(() -> {}).get(Math.max(100L, timeoutMs), java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: timed out waiting for pending save flush", e);
        }
    }

    private boolean writeSnapshotToFile(File file, String tempFileName, String json, long generation) {
        synchronized (writeLock) {
            // Only the primary file drives reload detection and write ordering; a backup must not move either.
            boolean primary = FILE_NAME.equals(tempFileName);
            if (primary && generation < lastWrittenGeneration) {
                return true;
            }
            try {
                File parentDir = file.getParentFile();
                if (parentDir != null && !parentDir.exists()) {
                    parentDir.mkdirs();
                }
                File tempFile = new File(file.getParentFile(), tempFileName + ".tmp");
                try (FileOutputStream fos = new FileOutputStream(tempFile);
                     OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
                     BufferedWriter writer = new BufferedWriter(osw)) {
                    writer.write(json);
                    writer.flush();
                    osw.flush();
                    fos.flush();
                    try {
                        fos.getChannel().force(true);
                    } catch (Exception forceEx) {
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed during async save", forceEx);
                    }
                }
                try {
                    Files.move(tempFile.toPath(), file.toPath(),
                            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException exception) {
                    Files.move(tempFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
                if (primary) {
                    if (file.exists()) {
                        lastLoadedTime = file.lastModified();
                        lastFileSize = file.length();
                    }
                    lastWrittenGeneration = generation;
                }
                return true;
            } catch (Exception e) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error(
                        "BuildScape: Error saving pillar data to " + file.getAbsolutePath(), e);
                return false;
            }
        }
    }

    public void markPillarEditPending(PillarData data) {
        if (data != null) {
            data.pillarEditPending = Boolean.TRUE;
        }
    }

    private static boolean isSameFrameLocation(PillarData data, String dimension, BlockPos pos, net.minecraft.core.Direction facing) {
        if (!Objects.equals(data.dimension, dimension)) return false;
        if (data.x != pos.getX() || data.y != pos.getY() || data.z != pos.getZ()) return false;
        return data.facing == null || facing == null || data.facing.equals(facing.getSerializedName());
    }

    public void removePillar(String pillarId) {
        removePillars(Collections.singleton(pillarId));
    }

    public void unregisterDestroyedFrame(String frameId) {
        if (frameId == null) return;
        PillarData removed = pillarData.remove(frameId);
        boolean removedTombstone = removedFrames.remove(frameId) != null;
        if (removed == null && !removedTombstone) return;
        positionIndex.values().removeIf(frameId::equals);
        if (pillarData.isEmpty()) allowEmptySave = true;
        requestSave();
    }

    public void removePillarData(String pillarId) {
        removePillar(pillarId);
    }

    public void saveAllPillars() {
        requestSave();
    }

    public void updatePillarData(PillarData data) {
        if (data != null && data.id != null) {
            pillarData.put(data.id, data);
            data.modifiedTime = System.currentTimeMillis();
            requestSave();
        }
    }

    public boolean resetPillarOverrides(String pillarId) {
        PillarData data = pillarId == null ? null : pillarData.get(pillarId);
        if (data == null) {
            return false;
        }
        clearPillarOverrides(data);
        data.modifiedTime = System.currentTimeMillis();
        requestSave();
        return true;
    }

    public static void clearPillarOverrides(PillarData data) {
        if (data == null) {
            return;
        }
        if (data.dyeColors == null) {
            data.dyeColors = new ArrayList<>();
        } else {
            data.dyeColors.clear();
        }
        data.use_pattern = null;
        data.usePattern = null;
        data.pattern = null;
        data.pattern_speed = null;
        data.patternSpeed = null;
        data.pattern_spread = null;
        data.patternSpread = null;
        data.pattern_intensity = null;
        data.patternIntensity = null;
        data.max_particle_color = null;
        data.maxParticleColor = null;
    }

    public boolean resetPillars(Collection<String> ids) {
        if (ids == null) return false;
        boolean changed = false;
        Set<String> frames = new LinkedHashSet<>();
        for (String id : ids) {
            PillarData data = id == null ? null : pillarData.get(id);
            if (data == null) continue;
            clearPillarOverrides(data);
            data.modifiedTime = System.currentTimeMillis();
            if (serverAuthoritative) {
                if (isFrameData(data)) {
                    frames.add(id);
                } else {
                    data.pillarResetPending = true;
                    applyPendingPillarReset(data);
                }
            }
            changed = true;
        }
        if (!frames.isEmpty()) removePillars(frames);
        if (changed) requestSave();
        return changed;
    }

    private void applyPendingPillarReset(PillarData data) {
        if (!Boolean.TRUE.equals(data.pillarResetPending)) return;
        MinecraftServer server = getCurrentServer();
        if (server == null) return;
        for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
            if (Objects.equals(getDimensionKey(level), data.dimension) && level.hasChunkAt(data.getBlockPos())) {
                if (!(level.getBlockEntity(data.getBlockPos()) instanceof com.kingodogo.buildscape.block.PillarBlockEntity pillar)) return;
                if (!PillarBlockEntity.isStackablePillar(pillar.getBlockState().getBlock())) {
                    pillar.resetParticleSettings();
                } else {
                    BlockPos pos = pillar.findStackBottom();
                    int maxSteps = Math.max(256, level.getHeight());
                    for (int i = 0; i < maxSteps && PillarBlockEntity.isStackablePillar(level.getBlockState(pos).getBlock()); i++, pos = pos.above()) {
                        if (level.getBlockEntity(pos) instanceof PillarBlockEntity part) part.resetParticleSettings();
                    }
                }
                data.pillarResetPending = null;
                requestSave();
                return;
            }
        }
    }

    private PillarBlockEntity loadedPillarAt(PillarData data) {
        MinecraftServer server = getCurrentServer();
        if (server == null) return null;
        for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
            if (!Objects.equals(getDimensionKey(level), data.dimension)) continue;
            if (!level.hasChunkAt(data.getBlockPos())) return null;
            return level.getBlockEntity(data.getBlockPos()) instanceof PillarBlockEntity pillar ? pillar : null;
        }
        return null;
    }

    private void applyLoadedPillarEdit(PillarData data) {
        if (!Boolean.TRUE.equals(data.pillarEditPending) || data.id == null) return;
        PillarBlockEntity pillar = loadedPillarAt(data);
        if (pillar == null || !data.id.equals(pillar.getPillarId())) return;
        pillar.applyManagerDataToStack(data);
        data.pillarEditPending = null;
        requestSave();
    }

    private void resetLoadedRemovedPillar(PillarData removed) {
        PillarBlockEntity pillar = loadedPillarAt(removed);
        if (pillar == null) return;
        Level level = pillar.getLevel();
        int topY = pillar.findStackTop().getY();
        for (BlockPos pos = pillar.findStackBottom(); pos.getY() <= topY; pos = pos.above()) {
            if (level.getBlockEntity(pos) instanceof PillarBlockEntity part && applyRemovedPillar(part)) return;
        }
    }

    /** Resets this stack if its record was removed while unreachable; false when it is not that stack. */
    public boolean applyRemovedPillar(PillarBlockEntity pillar) {
        String id = pillar.getPillarId();
        PillarData removed = id == null ? null : removedPillars.get(id);
        Level level = pillar.getLevel();
        if (removed == null || level == null) return false;
        BlockPos pos = pillar.getBlockPos();
        if (!Objects.equals(removed.dimension, getDimensionKey(level)) || removed.x != pos.getX()
                || removed.z != pos.getZ() || removed.y < pillar.findStackBottom().getY()
                || removed.y > pillar.findStackTop().getY()) {
            return false;
        }
        PillarResetHandler.resetStack(pillar);
        removedPillars.remove(id);
        requestSave();
        return true;
    }

    /** Keeps a reset that could not reach its unloaded blocks, so it runs when they next register. */
    void deferPillarReset(PillarData data) {
        if (!serverAuthoritative || data.id == null || isFrameData(data)) return;
        PillarData live = pillarData.get(data.id);
        if (live != null && live == data) {
            live.pillarResetPending = Boolean.TRUE;
        } else if (live == null) {
            data.removed = Boolean.TRUE;
            data.modifiedTime = System.currentTimeMillis();
            removedPillars.put(data.id, data);
        } else if (Objects.equals(live.dimension, data.dimension)
                && live.x == data.x && live.y == data.y && live.z == data.z) {
            clearPillarOverrides(live);
            live.pillarResetPending = Boolean.TRUE;
        }
        // If a distinct live pillar at a different position now holds this ID, do not shadow it with a tombstone.
        requestSave();
    }

    public boolean removePillars(Collection<String> pillarIds) {
        if (pillarIds == null || pillarIds.isEmpty()) {
            return false;
        }

        boolean changed = false;
        Set<String> removedIds = new HashSet<>();
        for (String pillarId : pillarIds) {
            if (pillarId == null) {
                continue;
            }
            PillarData data = pillarData.remove(pillarId);
            if (data == null) {
                continue;
            }
            removedIds.add(pillarId);
            if (serverAuthoritative) {
                if (isFrameData(data)) {
                    data.removed = true;
                    data.frameEditPending = null;
                    data.modifiedTime = System.currentTimeMillis();
                    removedFrames.put(pillarId, data);
                    clearLoadedRemovedFrame(data);
                } else {
                    if (!isRecordLoaded(data)) {
                        data.removed = true;
                        data.modifiedTime = System.currentTimeMillis();
                        removedPillars.put(pillarId, data);
                    }
                    PillarResetHandler.resetPillarFromData(data);
                }
            }
            changed = true;
        }

        if (changed) {
            positionIndex.values().removeIf(removedIds::contains);
            pruneRemovedFrames();
            if (pillarData.isEmpty()) {
                allowEmptySave = true;
            }
            requestSave();
        }
        return changed;
    }

    private boolean isRecordLoaded(PillarData data) {
        MinecraftServer server = getCurrentServer();
        if (server == null) return false;
        for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
            if (Objects.equals(getDimensionKey(level), data.dimension)) return level.hasChunkAt(data.getBlockPos());
        }
        return false;
    }

    /** Removes a pillar record without invoking PillarResetHandler on connected blocks. */
    public void removePillarRecordOnly(String pillarId) {
        if (pillarId == null || pillarId.isEmpty()) {
            return;
        }
        PillarData data = pillarData.remove(pillarId);
        if (data == null) {
            return;
        }
        positionIndex.values().removeIf(pillarId::equals);
        if (pillarData.isEmpty()) {
            allowEmptySave = true;
        }
        requestSave();
    }

    public void updateDisplayedItem(String pillarId, String itemResourceId) {
        if (pillarId == null) return;
        PillarData data = pillarData.get(pillarId);
        if (data != null) {
            boolean changed = false;
            if (itemResourceId == null || itemResourceId.isEmpty()) {
                if (data.displayedItem != null) {
                    data.displayedItem = null;
                    changed = true;
                }
            } else if (!itemResourceId.equals(data.displayedItem)) {
                data.displayedItem = itemResourceId;
                changed = true;
            }

            if (changed) {
                data.modifiedTime = System.currentTimeMillis();
                requestSave();
            }
        }
    }

    public void movePillarPosition(Level level, PillarData data, BlockPos oldPos, BlockPos newPos) {
        if (level == null || data == null || data.id == null || newPos == null) return;
        String dimension = getDimensionKey(level);
        if (oldPos != null) {
            positionIndex.remove(positionKey(dimension, oldPos), data.id);
        }
        data.x = newPos.getX();
        data.y = newPos.getY();
        data.z = newPos.getZ();
        positionIndex.put(positionKey(dimension, newPos), data.id);
        requestSave();
    }

    public void removePillarPositionOnly(Level level, BlockPos pos) {
        if (level == null || pos == null) return;
        String dimension = getDimensionKey(level);
        String posKey = positionKey(dimension, pos);
        if (positionIndex.remove(posKey) != null) {
            requestSave();
        }
    }

    public void removePillarByPosition(Level level, BlockPos pos) {
        String dimension = getDimensionKey(level);
        String posKey = positionKey(dimension, pos);

        String idToRemove = positionIndex.remove(posKey);
        if (idToRemove != null) {
            positionIndex.values().removeIf(idToRemove::equals);
            PillarData dataToReset = pillarData.remove(idToRemove);
            if (dataToReset != null) {
                PillarResetHandler.resetPillarFromData(dataToReset);
            }
            if (pillarData.isEmpty()) {
                allowEmptySave = true;
            }
            requestSave();
        }
    }

    /** Whether the record for {@code id} sits in the pillar column through {@code pos} between the two heights. */
    public boolean isRecordedInColumn(Level level, String id, BlockPos pos, int minY, int maxY) {
        PillarData data = id == null ? null : pillarData.get(id);
        return data != null && Objects.equals(data.dimension, getDimensionKey(level))
                && data.x == pos.getX() && data.z == pos.getZ() && data.y >= minY && data.y <= maxY;
    }

    /** Gives a disconnected segment its own ID, with a copy of the original record's settings. */
    public String splitPillarRecord(Level level, String oldId, List<BlockPos> segment) {
        if (level == null || level.isClientSide() || oldId == null || segment.isEmpty()) return null;
        PillarData source = pillarData.get(oldId);
        if (source == null) return null;
        String dimension = getDimensionKey(level);
        BlockPos base = segment.get(0);
        String newId = generatePillarId(idPrefix(level, base, oldId));
        PillarData copy = GSON.fromJson(GSON.toJson(source), PillarData.class);
        copy.id = newId;
        copy.dimension = dimension;
        copy.x = base.getX();
        copy.y = base.getY();
        copy.z = base.getZ();
        pillarData.put(newId, copy);
        for (BlockPos pos : segment) {
            positionIndex.put(positionKey(dimension, pos), newId);
        }
        requestSave();
        return newId;
    }

    // Reusing the old prefix keeps the block's variant even while the level cannot be queried for it yet.
    private static String idPrefix(Level level, BlockPos pos, String id) {
        java.util.regex.Matcher matcher = ID_PREFIX.matcher(id);
        return matcher.find() ? matcher.group() : getVariantPrefix(level, pos);
    }

    private static final java.util.regex.Pattern ID_PREFIX = java.util.regex.Pattern.compile("^[A-Z]+-[A-Z]");

    public void clearPillarColors(String pillarId) {
        PillarData data = pillarData.get(pillarId);
        if (data != null) {
            data.clearColors();
            requestSave();
        }
    }

    public boolean hasCustomColors(Level level, BlockPos pos) {
        PillarData data = getPillarDataByPosition(level, pos);
        return data != null && data.hasColors();
    }

    public void updateDisplayedItemByPosition(Level level, BlockPos pos, String itemResourceId) {
        PillarData data = getOrCreatePillarData(level, pos);
        if (data != null) {
            boolean changed = false;

            net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof com.kingodogo.buildscape.block.PillarBlockEntity pillar) {
                if (syncPatternSettingsFromNBT(pillar, data)) {
                    changed = true;
                }
            }

            if (itemResourceId == null || itemResourceId.isEmpty()) {
                if (data.displayedItem != null) {
                    data.displayedItem = null;
                    changed = true;
                }
            } else if (!itemResourceId.equals(data.displayedItem)) {
                data.displayedItem = itemResourceId;
                changed = true;
            }

            if (changed) {
                data.modifiedTime = System.currentTimeMillis();
                requestSave();
            }
        }
    }

    public void load() {
        if (!serverAuthoritative) {
            return;
        }
        if (isServerSynced) {
            return;
        }
        try {
            MinecraftServer server = getCurrentServer();
            if (server == null) {
                return;
            }

            if (hasLoaded || loadInProgress) {
                return;
            }

            loadInProgress = true;
            server.execute(() -> {
                try {
                    loadFileAsync(server);
                } catch (Exception e) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error in async file load: " + e.getMessage(), e);
                    hasLoaded = true;
                } finally {
                    loadInProgress = false;
                }
            });
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Critical error in load() - will recover from world later: " +
                            t.getMessage(), t);
            loadInProgress = false;
            hasLoaded = true;
            pillarData.clear();
            lastLoadedTime = 0L;
            lastFileSize = 0L;
            fileWasDeleted = true;
        }
    }

    public Set<String> getAllPillarIds() {
        return Collections.unmodifiableSet(pillarData.keySet());
    }

    public int getPillarCount() {
        return pillarData.size();
    }

    private void handleCorruptedFile(
            File file,
            Throwable error,
            String errorType
    ) {
        System.err.println(
                "BuildScape: Pillar data file is corrupted (" +
                        errorType +
                        "). Creating backup and starting fresh."
        );
        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Corrupted pillar data file", error);

        pillarData.clear();
        lastLoadedTime = 0L;
        lastFileSize = 0L;

        MinecraftServer server = getCurrentServer();
        if (server != null && server.isRunning()) {
            server.execute(() -> {
                try {
                    try {
                        File backupFile = new File(
                                file.getParent(),
                                FILE_NAME + ".corrupted." + System.currentTimeMillis()
                        );
                        if (file.exists() && file.length() > 0) {
                            java.nio.file.Files.copy(
                                    file.toPath(),
                                    backupFile.toPath(),
                                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
                            );

                        }
                    } catch (Exception backupEx) {
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Failed to backup corrupted file: " +
                                        backupEx.getMessage(), backupEx);
                    }

                    try {
                        if (file.exists()) {
                            file.delete();
                        }
                    } catch (Exception deleteEx) {
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed during handleCorruptedFile", deleteEx);
                    }

                    try {
                        requestSave();
                    } catch (Exception saveEx) {
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Failed to create new pillar data file: " +
                                        saveEx.getMessage(), saveEx);
                    }
                } catch (Exception e) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error in deferred file recovery: " + e.getMessage(), e);
                }
            });
        } else {
            try {
                try {
                    File backupFile = new File(
                            file.getParent(),
                            FILE_NAME + ".corrupted." + System.currentTimeMillis()
                    );
                    if (file.exists() && file.length() > 0) {
                        java.nio.file.Files.copy(
                                file.toPath(),
                                backupFile.toPath(),
                                java.nio.file.StandardCopyOption.REPLACE_EXISTING
                        );

                    }
                } catch (Exception backupEx) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Failed to backup corrupted file: " +
                                    backupEx.getMessage(), backupEx);
                }

                try {
                    if (file.exists()) {
                        file.delete();
                    }
                } catch (Exception deleteEx) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed during handleCorruptedFile", deleteEx);
                }

                try {
                    requestSave();
                } catch (Exception saveEx) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Failed to create new pillar data file (will retry later): " +
                                    saveEx.getMessage(), saveEx);
                }
            } catch (Exception e) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error in file recovery: " + e.getMessage(), e);
            }
        }
    }

    private volatile boolean fileWasDeleted = false;

    private static String toAsciiDigits(String id) {
        StringBuilder result = new StringBuilder(id.length());
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            result.append(Character.isDigit(c) ? (char) ('0' + Character.getNumericValue(c)) : c);
        }
        return result.toString();
    }

    private void processLoadedData(Map<String, PillarData> loaded, MinecraftServer server, File sourceFile) {
        try {

                Map<String, PillarData> existingData = new HashMap<>(pillarData);

                pillarData.clear();
            removedFrames.clear();
            removedPillars.clear();
            positionIndex.clear();

                if (loaded != null && !loaded.isEmpty()) {
                    int migrated = 0;
                    int skipped = 0;

                    for (Map.Entry<String, PillarData> entry : loaded.entrySet()) {
                        try {
                            String id = entry.getKey();
                            PillarData data = entry.getValue();

                            if (id == null || id.isEmpty() || data == null) {
                                skipped++;
                                continue;
                            }

                            boolean needsMigration = false;

                            // IDs saved under some locales hold non-ASCII digits, which the ID pattern rejects.
                            String asciiId = toAsciiDigits(id);
                            if (!asciiId.equals(id) && !loaded.containsKey(asciiId) && !pillarData.containsKey(asciiId)) {
                                id = asciiId;
                                data.id = asciiId;
                                needsMigration = true;
                            }

                            if (data.dimension == null || data.dimension.isEmpty()) {
                                data.dimension = "minecraft:overworld";
                                needsMigration = true;
                            }

                            List<String> originalFileColors = null;
                            if (data.dyeColors != null) {
                                originalFileColors = new ArrayList<>(data.dyeColors);
                            }

                            if (originalFileColors != null && !originalFileColors.isEmpty()) {
                                data.dyeColors = originalFileColors;
                            } else {
                                if (data.dyeColors == null) {
                                    data.dyeColors = new ArrayList<>();
                                    needsMigration = true;
                                }
                            }

                            try {
                                BlockPos pos = data.getBlockPos();
                                if (pos == null) {
                                    skipped++;
                                    continue;
                                }
                            } catch (Exception e) {
                                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Skipping unreadable pillar record", e);
                                // The reference skips malformed or unreadable individual pillar records.
                                skipped++;
                                continue;
                            }

                            if (!id.matches(VALID_ID_PATTERN)) {
                                skipped++;
                                continue;
                            }

                            if (data.dyeColors == null || data.dyeColors.isEmpty()) {
                                if (originalFileColors != null && !originalFileColors.isEmpty()) {
                                    data.dyeColors = new ArrayList<>(originalFileColors);
                                } else if (data.dyeColors == null) {
                                    data.dyeColors = new ArrayList<>();
                                }
                            }

                            if (Boolean.TRUE.equals(data.removed)) {
                                (isFrameData(data) ? removedFrames : removedPillars).put(id, data);
                                continue;
                            }
                            pillarData.put(id, data);
                            net.minecraft.core.Direction facing = null;
                            if (data.facing != null) {
                                facing = net.minecraft.core.Direction.byName(data.facing);
                            }
                            positionIndex.put(positionKey(data.dimension, data.getBlockPos(), facing), id);
                            if (needsMigration) {
                                migrated++;
                            }
                        } catch (Exception e) {
                            // The reference skips malformed or unreadable individual pillar records.
                            skipped++;
                            continue;
                        }
                    }

                    if (migrated > 0) {
                        if (server != null && server.isRunning()) {
                            server.execute(() -> {
                                try {
                                    requestSave();
                                } catch (Exception e) {
                                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed during processLoadedData", e);
                                }
                            });
                        }
                    }

                    if (skipped > 0) {
                    }

                }

            for (Map.Entry<String, PillarData> entry : existingData.entrySet()) {
                if (!pillarData.containsKey(entry.getKey()) && !removedFrames.containsKey(entry.getKey())
                        && !removedPillars.containsKey(entry.getKey())) {
                    PillarData earlyData = entry.getValue();
                    net.minecraft.core.Direction earlyFacing = earlyData.facing == null ? null : net.minecraft.core.Direction.byName(earlyData.facing);
                    if (isFrameData(earlyData) && isRemovedFrame(earlyData.id, earlyData.dimension, earlyData.getBlockPos(), earlyFacing)) continue;
                    pillarData.put(entry.getKey(), earlyData);

                    net.minecraft.core.Direction facing = null;
                    if (earlyData.facing != null) {
                        facing = net.minecraft.core.Direction.byName(earlyData.facing);
                    }
                    positionIndex.put(positionKey(earlyData.dimension, earlyData.getBlockPos(), facing), entry.getKey());
                }
            }

            pruneRemovedFrames();
            int duplicateFrames = deduplicateFrames(pillarData, existingData.keySet());
            rebuildPositionIndex();
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.info(
                    "BuildScape: Removed {} duplicate frame registry entries on load", duplicateFrames);

            int colorsCountAfterMerge = 0;
            for (PillarData data : pillarData.values()) {
                if (data != null && data.hasColors()) {
                    colorsCountAfterMerge++;
                }
            }
            hadColorsOnLoad = (colorsCountAfterMerge > 0);

                fileWasDeleted = false;

                if (sourceFile != null) {
                    lastLoadedTime = sourceFile.lastModified();
                    lastFileSize = sourceFile.length();
                }

                hasLoaded = true;

                for (PillarData removed : removedFrames.values()) clearLoadedRemovedFrame(removed);
                for (PillarData removed : new ArrayList<>(removedPillars.values())) resetLoadedRemovedPillar(removed);

                // Pillars in already-loaded chunks registered before this load and will not register again.
                for (PillarData data : new ArrayList<>(pillarData.values())) {
                    if (data == null) continue;
                    if (Boolean.TRUE.equals(data.frameEditPending)) markFrameEdit(data);
                    applyPendingPillarReset(data);
                    applyLoadedPillarEdit(data);
                }

                if (duplicateFrames > 0) requestSave();
                updateCachedWorldDir();
                refreshSyncSnapshot();
                if (server != null && server.isRunning()) {
                    try {
                        List<PillarData> syncList = getAllPillarDataForSync();
                        com.kingodogo.buildscape.network.SyncPillarIdsPacket.sendToAll(syncList);
                    } catch (Throwable ignored) {}
                }


        } catch (Exception e) {
            fileWasDeleted = true;
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error processing loaded data: " + e.getMessage(), e);
            pillarData.clear();
            lastLoadedTime = 0L;
            lastFileSize = 0L;
            hasLoaded = true;
            scheduleRecoveryFromWorld(server, false);
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Critical error in loadFileAsync() - will recover after world is fully loaded: " +
                            t.getMessage(), t);
            fileWasDeleted = true;
            pillarData.clear();
            lastLoadedTime = 0L;
            lastFileSize = 0L;
            hasLoaded = true;
            scheduleRecoveryFromWorld(server, false);
        }
    }

    private void loadFileAsync(MinecraftServer server) {
        try {
            File file = getDataFile();

            Map<String, PillarData> loadedData = null;
            File sourceFile = null;

            if (file.exists() && file.length() > 0) {
                try {
                    loadedData = loadFromFile(file);
                    if (loadedData != null) {
                        sourceFile = file;
                    }
                } catch (Exception e) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error loading main file: " + e.getMessage(), e);
                }
            }

            if (loadedData == null) {
                File backupFile = getBackupDataFile();
                if (backupFile.exists() && backupFile.length() > 0) {
                    try {
                        Map<String, PillarData> backupData = loadFromFile(backupFile);
                        if (backupData != null && !backupData.isEmpty()) {
                            loadedData = backupData;
                            sourceFile = backupFile;
                        }
                    } catch (Exception e) {
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error loading backup file: " + e.getMessage(), e);
                    }
                }
            }

            // Records created before the load finished are kept; their pending save writes and syncs them.
            if (loadedData == null) {
                File unreadableFile = getDataFile();
                if (unreadableFile != null && unreadableFile.exists() && unreadableFile.length() > 0) {
                    try {
                        File corruptBackup = new File(unreadableFile.getParentFile(),
                                FILE_NAME + ".corrupted." + System.currentTimeMillis());
                        Files.copy(unreadableFile.toPath(), corruptBackup.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn(
                                "Backed up unreadable pillar data file to {}", corruptBackup.getName());
                    } catch (Exception backupEx) {
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn(
                                "Failed to back up unreadable pillar data file", backupEx);
                    }
                }
                fileWasDeleted = true;
                lastLoadedTime = 0L;
                lastFileSize = 0L;
                hasLoaded = true;
                refreshSyncSnapshot();
                scheduleRecoveryFromWorld(server, false);
                return;
            }

            processLoadedData(loadedData, server, sourceFile);

        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Critical error in loadFileAsync() - will recover after world is fully loaded: " +
                            t.getMessage(), t);
            fileWasDeleted = true;
            pillarData.clear();
            refreshSyncSnapshot();
            lastLoadedTime = 0L;
            lastFileSize = 0L;
            hasLoaded = true;
            scheduleRecoveryFromWorld(server, false);
        }
    }

    private Map<String, PillarData> loadFromFile(File file) throws Exception {
        try (
                FileInputStream fis = new FileInputStream(file);
                InputStreamReader isr = new InputStreamReader(fis, StandardCharsets.UTF_8);
                BufferedReader reader = new BufferedReader(isr)
        ) {
            Type type = new TypeToken<Map<String, PillarData>>() {}.getType();
            return GSON.fromJson(reader, type);
        }
    }

    public synchronized boolean saveImmediate(MinecraftServer server) {
        if (server != null) {
            setCurrentServer(server);
        }
        return saveImmediate();
    }

    public synchronized void load(MinecraftServer server) {
        if (server != null) {
            setCurrentServer(server);
        }
        load();
    }

    public synchronized boolean saveImmediate() {
        if (!serverAuthoritative) {
            return true;
        }
        dirty = true;
        try {
            if (recoveryInProgress) {
                return false;
            }

            MinecraftServer server = getCurrentServer();
            if (server == null) {
                return false;
            }

            if (!com.kingodogo.buildscape.BuildscapeCommon.isServerFullyInitialized()) {
                return false;
            }

            if (pillarData.isEmpty() && lastFileSize > 0 && !allowEmptySave) {
                boolean fileHasColors = false;
                try {
                    File mainFile = getDataFile();
                    if (mainFile.exists() && mainFile.length() > 0) {
                        try (FileInputStream fis = new FileInputStream(mainFile);
                             InputStreamReader isr = new InputStreamReader(fis, StandardCharsets.UTF_8);
                             BufferedReader reader = new BufferedReader(isr)) {
                            Type type = new TypeToken<Map<String, PillarData>>() {
                            }.getType();
                            Map<String, PillarData> fileData = GSON.fromJson(reader, type);
                            if (fileData != null && !fileData.isEmpty()) {
                                fileHasColors = true;
                            }
                        }
                    }
                } catch (Exception exception) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn(
                            "Unable to verify existing pillar data before an empty save", exception);
                }

                if (fileHasColors && !hasLoaded) {
                    load();
                    return false;
                }
            }

            if (!saveToFile(getDataFile(), FILE_NAME)) {
                return false;
            }
            allowEmptySave = false;

            File mainFile = getDataFile();
            if (mainFile.exists()) {
                lastLoadedTime = mainFile.lastModified();
                lastFileSize = mainFile.length();
            }

            dirty = false;
            fileWasDeleted = false;
            refreshSyncSnapshot();
            return true;
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("Unable to save pillar data", t);
            return false;
        }
    }

    public void scheduleRecoveryFromWorld(
            MinecraftServer server,
            boolean clearColors
    ) {
        if (!serverAuthoritative || server == null || !server.isRunning()) {
            return;
        }
        recoveryScheduled = true;
        recoveryScheduledTime = System.currentTimeMillis();
        recoveryClearColors = clearColors;
    }

    public int clearAllPillarIdsFromWorld(MinecraftServer server) {
        if (server == null || !server.isRunning()) {
            return 0;
        }

        if (server.getPlayerList().getPlayerCount() == 0) {
            return 0;
        }

        int clearedCount = 0;

        try {

            for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
                if (level == null) continue;

                try {
                    int chunkRange = 64;
                    net.minecraft.core.BlockPos spawnPos = Services.PLATFORM.getSharedSpawnPos(level);
                    int spawnChunkX = spawnPos != null ? (spawnPos.getX() >> 4) : 0;
                    int spawnChunkZ = spawnPos != null ? (spawnPos.getZ() >> 4) : 0;

                    for (
                            int chunkX = spawnChunkX - chunkRange;
                            chunkX <= spawnChunkX + chunkRange;
                            chunkX++
                    ) {
                        for (
                                int chunkZ = spawnChunkZ - chunkRange;
                                chunkZ <= spawnChunkZ + chunkRange;
                                chunkZ++
                        ) {
                            if (!level.hasChunk(chunkX, chunkZ)) {
                                continue;
                            }

                            try {
                                net.minecraft.world.level.chunk.ChunkAccess chunkAccess =
                                        level.getChunk(chunkX, chunkZ);

                                if (
                                        !(chunkAccess instanceof net.minecraft.world.level.chunk.LevelChunk chunk)
                                ) {
                                    continue;
                                }



                                for (net.minecraft.world.level.block.entity.BlockEntity be : chunk
                                        .getBlockEntities()
                                        .values()) {
                                    if (
                                            be instanceof com.kingodogo.buildscape.block.PillarBlockEntity pillarBE
                                    ) {

                                        if (
                                                pillarBE.getPillarId() != null &&
                                                        !pillarBE.getPillarId().isEmpty()
                                        ) {
                                            pillarBE.clearLocalStateOnly();
                                            pillarBE.setChanged();

                                            level.sendBlockUpdated(
                                                    be.getBlockPos(),
                                                    level.getBlockState(be.getBlockPos()),
                                                    level.getBlockState(be.getBlockPos()),
                                                    3
                                            );

                                            clearedCount++;
                                        }
                                    }
                                }
                            } catch (Exception e) {
                                // The reference skips malformed or unreadable individual pillar records.
                                continue;
                            }
                        }
                    }
                } catch (Exception e) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error scanning chunks to clear pillar IDs: " +
                                    e.getMessage(), e);
                }
            }

        } catch (Exception e) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error clearing pillar IDs from world: " + e.getMessage(), e);
        }

        return clearedCount;
    }

    public void recoverPillarsFromWorld(
            MinecraftServer server,
            boolean clearColors
    ) {
        if (server == null || !server.isRunning()) {
            return;
        }

        if (server.getPlayerList().getPlayerCount() == 0) {
            return;
        }

        try {
            if (clearColors) {
                int clearedCount = clearAllPillarIdsFromWorld(server);
                requestSave();
                return;
            }

            recoveryInProgress = true;
            int recoveredCount = 0;
            int skippedCount = 0;
            int colorClearedCount = 0;

            for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
                if (level == null) continue;

                String dimensionKey = getDimensionKey(level);

                try {
                    java.util.Set<
                            net.minecraft.world.level.block.entity.BlockEntity
                            > allBlockEntities = new java.util.HashSet<>();

                    int chunkRange = 64;
                    net.minecraft.core.BlockPos spawnPos = Services.PLATFORM.getSharedSpawnPos(level);
                    int spawnChunkX = spawnPos != null ? (spawnPos.getX() >> 4) : 0;
                    int spawnChunkZ = spawnPos != null ? (spawnPos.getZ() >> 4) : 0;

                    for (
                            int chunkX = spawnChunkX - chunkRange;
                            chunkX <= spawnChunkX + chunkRange;
                            chunkX++
                    ) {
                        for (
                                int chunkZ = spawnChunkZ - chunkRange;
                                chunkZ <= spawnChunkZ + chunkRange;
                                chunkZ++
                        ) {
                            if (!level.hasChunk(chunkX, chunkZ)) {
                                continue;
                            }

                            try {
                                net.minecraft.world.level.chunk.ChunkAccess chunkAccess =
                                        level.getChunk(chunkX, chunkZ);

                                if (
                                        !(chunkAccess instanceof net.minecraft.world.level.chunk.LevelChunk chunk)
                                ) {
                                    continue;
                                }



                                for (net.minecraft.world.level.block.entity.BlockEntity be : chunk
                                        .getBlockEntities()
                                        .values()) {
                                    if (
                                            be instanceof
                                                    com.kingodogo.buildscape.block.PillarBlockEntity
                                    ) {
                                        allBlockEntities.add(be);
                                    }
                                }
                            } catch (Exception e) {
                                // The reference skips malformed or unreadable individual pillar records.
                                continue;
                            }
                        }
                    }

                    for (net.minecraft.world.level.block.entity.BlockEntity be : allBlockEntities) {
                        if (
                                be instanceof com.kingodogo.buildscape.block.PillarBlockEntity pillarBE
                        ) {
                            try {

                                String pillarId = pillarBE.getPillarId();
                                if (pillarId == null || pillarId.isEmpty()) {
                                    skippedCount++;
                                    continue;
                                }

                                BlockPos pos = pillarBE.findStackBottom();

                                PillarData existingData = pillarData.get(pillarId);

                                if (existingData != null) {
                                    boolean positionChanged = !(
                                            existingData.dimension.equals(dimensionKey) &&
                                                    existingData.x == pos.getX() &&
                                                    existingData.y == pos.getY() &&
                                                    existingData.z == pos.getZ()
                                    );

                                    if (positionChanged) {

                                        existingData.dimension = dimensionKey;
                                        existingData.x = pos.getX();
                                        existingData.y = pos.getY();
                                        existingData.z = pos.getZ();
                                        requestSave();
                                    }

                                    if (!clearColors) {
                                        java.util.List<String> pillarColors =
                                                pillarBE.getParticleColors();
                                        if (pillarColors != null && !pillarColors.isEmpty()) {
                                            boolean colorsChanged = false;
                                            if (existingData.dyeColors == null || existingData.dyeColors.size() != pillarColors.size()) {
                                                colorsChanged = true;
                                            } else {
                                                for (int i = 0; i < pillarColors.size(); i++) {
                                                    String nbtColor = pillarColors.get(i);
                                                    String managerColor = i < existingData.dyeColors.size() ? existingData.dyeColors.get(i) : null;
                                                    if (nbtColor == null || !nbtColor.equals(managerColor)) {
                                                        colorsChanged = true;
                                                        break;
                                                    }
                                                }
                                            }

                                            if (colorsChanged) {
                                                existingData.clearColors();
                                                for (String color : pillarColors) {
                                                    if (color != null && !color.isEmpty()) {
                                                        existingData.addColor(color);
                                                    }
                                                }
                                            }
                                        }
                                    } else if (clearColors && existingData.hasColors()) {
                                        existingData.clearColors();
                                        colorClearedCount++;
                                    }

                                    continue;
                                }

                                PillarData data = new PillarData(pillarId, dimensionKey, pos);

                                if (clearColors) {
                                    data.clearColors();
                                    colorClearedCount++;
                                } else {
                                    java.util.List<String> pillarColors =
                                            pillarBE.getParticleColors();
                                    if (pillarColors != null && !pillarColors.isEmpty()) {
                                        for (String color : pillarColors) {
                                            if (color != null && !color.isEmpty()) {
                                                data.addColor(color);
                                            }
                                        }
                                    }
                                }

                                pillarData.put(pillarId, data);
                                recoveredCount++;
                            } catch (Exception e) {
                                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error processing pillar: " + e.getMessage(), e);
                                skippedCount++;
                            }
                        }
                    }
                } catch (Exception e) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error scanning chunks for pillars: " + e.getMessage(), e);
                    skippedCount++;
                }
            }

            rebuildPositionIndex();
            syncColorsFromNBTToManager(server);

            recoveryInProgress = false;

            if (recoveredCount > 0 || colorClearedCount > 0) {
                requestSave();
            } else {
            }

        } catch (Exception e) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error during pillar recovery: " + e.getMessage(), e);
        } finally {
            recoveryInProgress = false;
        }
    }

    public void save() {
        saveImmediate();
    }

    public void forceSaveImmediate() {
        if (!serverAuthoritative) {
            return;
        }
        dirty = true;
        try {
            if (recoveryInProgress) {
                return;
            }

            if (!hasLoaded) {
                return;
            }

            int saveCount = pillarData.size();
            if (saveCount == 0) {
                return;
            }

            File saveDir = cachedWorldSaveDir;
            if (saveDir == null || !saveDir.exists()) {
                try {
                    MinecraftServer server = getCurrentServer();
                    if (server != null) {
                        Path worldPath = server.getWorldPath(LevelResource.ROOT);
                        if (worldPath != null) {
                            saveDir = worldPath.resolve(FOLDER_NAME).toFile();
                            if (!saveDir.exists()) {
                                saveDir.mkdirs();
                            }
                        }
                    }
                } catch (Exception e) {
                    com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed during forceSaveImmediate", e);
                }
            }

            if (saveDir == null || !saveDir.exists()) {
                System.err.println("BuildScape: forceSaveImmediate - Cannot find save directory!");
                return;
            }

            File saveFile = new File(saveDir, FILE_NAME);
            if (!saveToFile(saveFile, FILE_NAME)) {
                return;
            }

            File backupFile = new File(saveDir, BACKUP_FILE_NAME);
            saveToFile(backupFile, BACKUP_FILE_NAME);

            if (saveFile.exists()) {
                lastLoadedTime = saveFile.lastModified();
                lastFileSize = saveFile.length();
            }

            dirty = false;
            fileWasDeleted = false;
            refreshSyncSnapshot();
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error in forceSaveImmediate: " + t.getMessage(), t);
        }
    }

    public void savePeriodic(boolean includeBackup) {
        if (!serverAuthoritative) {
            return;
        }
        if (recoveryInProgress || !hasLoaded) {
            return;
        }
        if (pillarData.isEmpty() && lastFileSize > 0L && !allowEmptySave) {
            return;
        }

        boolean savedPendingChanges = false;
        if (dirty) {
            File mainFile = getDataFile();
            if (!saveToFile(mainFile, FILE_NAME)) {
                return;
            }
            if (mainFile.exists()) {
                lastLoadedTime = mainFile.lastModified();
                lastFileSize = mainFile.length();
            }
            dirty = false;
            allowEmptySave = false;
            fileWasDeleted = false;
            refreshSyncSnapshot();
            savedPendingChanges = true;
        }
        if (includeBackup) {
            saveToFile(getBackupDataFile(), BACKUP_FILE_NAME);
        }
        if (savedPendingChanges && syncRevision.get() != lastBroadcastRevision) {
            try {
                broadcastPillarData();
            } catch (RuntimeException e) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("Unable to sync pillar data to players", e);
            }
        }
    }

    public void checkAndReload() {
        if (!serverAuthoritative) {
            return;
        }
        File mainFile = getDataFile();

        if (mainFile.exists()) {
            long currentModified = mainFile.lastModified();
            long currentSize = mainFile.length();
            if (currentModified != lastLoadedTime || currentSize != lastFileSize) {
                if (!isServerSynced) {
                    load();
                }
            }
        }
    }

    private boolean saveToFile(File file, String tempFileName) {
        final String json;
        final long gen;
        try {
            synchronized (this) {
                json = GSON.toJson(persistedSnapshot());
                gen = saveGeneration.incrementAndGet();
            }
        } catch (Exception e) {
            dirty = true;
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("PillarIdManager: failed to serialize pillar data", e);
            return false;
        }
        return writeSnapshotToFile(file, tempFileName, json, gen);
    }

    public void forceReload() {
        load();
    }

    public void syncAllLoadedPillars(
            net.minecraft.server.MinecraftServer server
    ) {
        if (server == null || !server.isRunning()) {
            return;
        }

        if (server.getPlayerList().getPlayerCount() == 0) {
            return;
        }

        try {
            int syncedCount = 0;
            int skippedCount = 0;

            for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
                if (level == null) continue;

                if (!server.isRunning()) break;

                String dimensionKey = getDimensionKey(level);

                for (PillarData data : pillarData.values()) {
                    if (data == null) continue;
                    if (!data.dimension.equals(dimensionKey)) continue;

                    try {
                        BlockPos pos = data.getBlockPos();

                        if (!level.hasChunkAt(pos)) {
                            skippedCount++;
                            continue;
                        }

                        net.minecraft.world.level.chunk.ChunkAccess chunk = level.getChunk(
                                pos
                        );
                        if (
                                !(chunk instanceof net.minecraft.world.level.chunk.LevelChunk)
                        ) {
                            skippedCount++;
                            continue;
                        }



                        net.minecraft.world.level.block.entity.BlockEntity be =
                                level.getBlockEntity(pos);
                        if (
                                be instanceof com.kingodogo.buildscape.block.PillarBlockEntity pillarBE
                        ) {

                            pillarBE.syncFromData(data);
                            syncedCount++;
                        }
                    } catch (Exception e) {
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error syncing pillar " +
                                        (data != null ? data.id : "unknown") +
                                        ": " +
                                        e.getMessage(), e);
                    }
                }
            }

        } catch (Exception e) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error in syncAllLoadedPillars: " + e.getMessage(), e);
        }
    }

    public void saveBackupFile() {
        try {
            MinecraftServer server = getCurrentServer();
            if (server == null || !server.isRunning()) {
                return;
            }

            if (!hasLoaded) {
                return;
            }

            int saveCount = pillarData.size();
            int colorsCount = 0;
            for (PillarData data : pillarData.values()) {
                if (data != null && data.hasColors()) {
                    colorsCount++;
                }
            }


            saveToFile(getBackupDataFile(), BACKUP_FILE_NAME);
        } catch (Throwable t) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error saving backup file: " + t.getMessage(), t);
        }
    }

    public void cleanupOrphans(Level level) {
    }

    public void syncColorsFromNBTToManager(MinecraftServer server) {
        if (server == null) {
            return;
        }


        if (!hasLoaded()) {
            return;
        }

        try {
            int syncedCount = 0;
            int preservedCount = 0;
            int patternSyncedCount = 0;

            for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
                if (level == null) continue;

                String dimensionKey = getDimensionKey(level);

                for (PillarData data : pillarData.values()) {
                    if (data == null) continue;
                    if (!data.dimension.equals(dimensionKey)) continue;

                    int existingColorCount = (data.dyeColors != null) ? data.dyeColors.size() : 0;

                    try {
                        BlockPos pos = data.getBlockPos();

                        if (!level.isLoaded(pos)) {
                            preservedCount++;
                            continue;
                        }

                        net.minecraft.world.level.chunk.ChunkAccess chunk = level.getChunk(pos);
                        if (!(chunk instanceof net.minecraft.world.level.chunk.LevelChunk)) {
                            preservedCount++;
                            continue;
                        }


                        net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
                        if (!(be instanceof com.kingodogo.buildscape.block.PillarBlockEntity pillarBE)) {
                            preservedCount++;
                            continue;
                        }

                        BlockPos bottomPos = pillarBE.findStackBottom();
                        net.minecraft.world.level.block.entity.BlockEntity bottomBE = level.getBlockEntity(bottomPos);

                        if (!(bottomBE instanceof com.kingodogo.buildscape.block.PillarBlockEntity bottomPillarBE)) {
                            preservedCount++;
                            continue;
                        }

                        java.util.List<String> nbtColors = bottomPillarBE.getParticleColors();

                        if (nbtColors != null && !nbtColors.isEmpty()) {
                            boolean needsSync = false;
                            if (data.dyeColors == null || data.dyeColors.isEmpty()) {
                                needsSync = true;
                            } else if (data.dyeColors.size() != nbtColors.size()) {
                                needsSync = true;
                            } else {
                                for (int i = 0; i < nbtColors.size(); i++) {
                                    String nbtColor = nbtColors.get(i);
                                    String managerColor = i < data.dyeColors.size() ? data.dyeColors.get(i) : null;
                                    if (nbtColor == null || !nbtColor.equals(managerColor)) {
                                        needsSync = true;
                                        break;
                                    }
                                }
                            }

                            if (needsSync) {
                                data.clearColors();
                                for (String color : nbtColors) {
                                    if (color != null && !color.isEmpty()) {
                                        data.addColor(color);
                                    }
                                }
                                syncedCount++;
                            } else {
                                preservedCount++;
                            }

                            if (syncPatternSettingsFromNBT(bottomPillarBE, data)) {
                                patternSyncedCount++;
                            }
                        } else {
                            if (existingColorCount > 0) {
                                preservedCount++;
                            }
                            if (syncPatternSettingsFromNBT(bottomPillarBE, data)) {
                                patternSyncedCount++;
                            }
                        }
                    } catch (Exception e) {
                        preservedCount++;
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error syncing colors from NBT for pillar " +
                                        (data != null ? data.id : "unknown") +
                                        ": " + e.getMessage(), e);
                    }
                }
            }

            if (syncedCount > 0 || patternSyncedCount > 0) {
                requestSave();
            } else if (preservedCount > 0) {
            }
        } catch (Exception e) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error in syncColorsFromNBTToManager: " + e.getMessage(), e);
        }
    }

    public void loadColorsFromNBT(MinecraftServer server) {
        if (server == null || !server.isRunning()) {
            return;
        }

        if (server.getPlayerList().getPlayerCount() == 0) {
            return;
        }

        try {
            int loadedCount = 0;

            for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
                if (level == null) continue;

                String dimensionKey = getDimensionKey(level);

                for (PillarData data : pillarData.values()) {
                    if (data == null) continue;
                    if (!data.dimension.equals(dimensionKey)) continue;

                    try {
                        BlockPos pos = data.getBlockPos();

                        if (!level.isLoaded(pos)) {
                            continue;
                        }

                        net.minecraft.world.level.chunk.ChunkAccess chunk = level.getChunk(pos);
                        if (!(chunk instanceof net.minecraft.world.level.chunk.LevelChunk)) {
                            continue;
                        }


                        net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
                        if (!(be instanceof com.kingodogo.buildscape.block.PillarBlockEntity pillarBE)) {
                            continue;
                        }

                        BlockPos bottomPos = pillarBE.findStackBottom();
                        net.minecraft.world.level.block.entity.BlockEntity bottomBE = level.getBlockEntity(bottomPos);

                        if (!(bottomBE instanceof com.kingodogo.buildscape.block.PillarBlockEntity bottomPillarBE)) {
                            continue;
                        }

                        java.util.List<String> nbtColors = bottomPillarBE.getParticleColors();

                        if (nbtColors != null && !nbtColors.isEmpty()) {
                            data.clearColors();
                            for (String color : nbtColors) {
                                if (color != null && !color.isEmpty()) {
                                    data.addColor(color);
                                }
                            }
                            loadedCount++;
                        } else {
                            int fileColorCount = (data.dyeColors != null) ? data.dyeColors.size() : 0;
                            if (fileColorCount > 0) {
                            }
                        }
                    } catch (Exception e) {
                        com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error loading colors from NBT for pillar " +
                                        (data != null ? data.id : "unknown") +
                                        ": " + e.getMessage(), e);
                    }
                }
            }

            if (loadedCount > 0) {
                requestSave();
            } else {
            }
        } catch (Exception e) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.error("BuildScape: Error in loadColorsFromNBT: " + e.getMessage(), e);
        }
    }

    public boolean syncPatternSettingsFromNBT(
            com.kingodogo.buildscape.block.PillarBlockEntity pillarBE,
            PillarData data
    ) {
        if (pillarBE == null || data == null) {
            return false;
        }

        boolean needsSave = false;

        String pillarType = Services.PLATFORM.getItemId(pillarBE.getBlockState().getBlock().asItem()).toString();
        if (data.pillarType == null || !data.pillarType.equals(pillarType)) {
            data.pillarType = pillarType;
            needsSave = true;
        }

        String nbtPattern = pillarBE.getParticlePattern();
        if (nbtPattern != null && !nbtPattern.isEmpty()) {
            if (data.pattern == null || !data.pattern.equals(nbtPattern)) {
                data.pattern = nbtPattern;
                needsSave = true;
            }
        }

        Double nbtSpeed = pillarBE.getPatternSpeed();
        if (nbtSpeed != null) {
            if (data.pattern_speed == null || !data.pattern_speed.equals(nbtSpeed)) {
                data.pattern_speed = nbtSpeed;
                needsSave = true;
            }
        }

        Double nbtSpread = pillarBE.getPatternSpread();
        if (nbtSpread != null) {
            if (data.pattern_spread == null || !data.pattern_spread.equals(nbtSpread)) {
                data.pattern_spread = nbtSpread;
                needsSave = true;
            }
        }

        Double nbtIntensity = pillarBE.getPatternIntensity();
        if (nbtIntensity != null) {
            if (data.pattern_intensity == null || !data.pattern_intensity.equals(nbtIntensity)) {
                data.pattern_intensity = nbtIntensity;
                needsSave = true;
            }
        }

        Boolean nbtUsePattern = pillarBE.getUsePattern();
        if (nbtUsePattern != null && !nbtUsePattern.equals(data.use_pattern)) {
            data.use_pattern = nbtUsePattern;
            data.usePattern = nbtUsePattern;
            needsSave = true;
        }

        java.util.List<String> nbtColors = pillarBE.getParticleColors();
        Integer nbtMaxColor = pillarBE.getMaxParticleColor();
        if (nbtMaxColor != null) {
            if (!nbtMaxColor.equals(data.max_particle_color)) {
                data.max_particle_color = nbtMaxColor;
                data.maxParticleColor = nbtMaxColor;
                needsSave = true;
            }
        } else if (nbtColors != null && !nbtColors.isEmpty() && data.max_particle_color == null) {
            data.max_particle_color = nbtColors.size();
            needsSave = true;
        }

        net.minecraft.core.BlockPos topPos = pillarBE.findStackTop();
        net.minecraft.world.level.block.entity.BlockEntity topBE = pillarBE.getLevel().getBlockEntity(topPos);
        net.minecraft.world.item.ItemStack displayedItem = net.minecraft.world.item.ItemStack.EMPTY;

        if (topBE instanceof com.kingodogo.buildscape.block.PillarBlockEntity topPillar) {
            displayedItem = topPillar.getDisplayedItem();
        } else {
            displayedItem = pillarBE.getDisplayedItem();
        }

        if (displayedItem != null && !displayedItem.isEmpty()) {
            CommonId key = Services.PLATFORM.getItemId(displayedItem.getItem());
            String itemId = key != null ? key.toString() : null;
            if (itemId != null && (data.displayedItem == null || !data.displayedItem.equals(itemId))) {
                data.displayedItem = itemId;
                needsSave = true;
            }
        } else {
            if (data.displayedItem != null) {
                data.displayedItem = null;
                needsSave = true;
            }
        }

        float itemYaw = pillarBE.getFacingYaw();
        if (data.itemYaw == null || !data.itemYaw.equals(itemYaw)) {
            data.itemYaw = itemYaw;
            needsSave = true;
        }

        if (needsSave) {
            data.modifiedTime = System.currentTimeMillis();
        }

        return needsSave;
    }


    public Map<String, PillarData> copyDataSnapshot() {
        Map<String, PillarData> snapshot = new HashMap<>();
        for (Map.Entry<String, PillarData> entry : pillarData.entrySet()) {
            PillarData original = entry.getValue();
            if (original != null) {
                PillarData copy = new PillarData();
                copy.id = original.id;
                copy.frameEditPending = original.frameEditPending;
                copy.pillarResetPending = original.pillarResetPending;
                copy.pillarEditPending = original.pillarEditPending;
                copy.dimension = original.dimension;
                copy.x = original.x;
                copy.y = original.y;
                copy.z = original.z;
                copy.createdTime = original.createdTime;
                copy.modifiedTime = original.modifiedTime;
                copy.pattern = original.pattern;
                copy.pattern_speed = original.pattern_speed != null ? original.pattern_speed : original.patternSpeed;
                copy.patternSpeed = copy.pattern_speed;
                copy.pattern_spread = original.pattern_spread != null ? original.pattern_spread : original.patternSpread;
                copy.patternSpread = copy.pattern_spread;
                copy.pattern_intensity = original.pattern_intensity != null ? original.pattern_intensity : original.patternIntensity;
                copy.patternIntensity = copy.pattern_intensity;
                copy.max_particle_color = original.max_particle_color != null ? original.max_particle_color : original.maxParticleColor;
                copy.maxParticleColor = copy.max_particle_color;
                copy.use_pattern = original.use_pattern != null ? original.use_pattern : original.usePattern;
                copy.usePattern = copy.use_pattern;
                copy.displayedItem = original.displayedItem;
                copy.pillarType = original.pillarType;
                copy.facing = original.facing;
                copy.itemYaw = original.itemYaw;
                if (original.dyeColors != null && !original.dyeColors.isEmpty()) {
                    copy.dyeColors = new ArrayList<>(original.dyeColors);
                } else {
                    copy.dyeColors = new ArrayList<>();
                }
                snapshot.put(entry.getKey(), copy);
            }
        }
        return snapshot;
    }

    public synchronized void replaceAllPillarData(Map<String, PillarData> newData) {
        if (newData == null) {
            return;
        }
        pillarData.clear();
        pillarData.putAll(newData);
        rebuildPositionIndex();
        requestSave();
    }

    public synchronized void replaceFromServerSync(Collection<PillarData> syncedData) {
        if (serverAuthoritative) {
            throw new IllegalStateException("Cannot replace authoritative pillar data from a client sync");
        }
        pillarData.clear();
        if (syncedData != null) {
            for (PillarData data : syncedData) {
                if (data != null && data.id != null) {
                    if (data.usePattern == null) data.usePattern = data.use_pattern;
                    if (data.use_pattern == null) data.use_pattern = data.usePattern;
                    if (data.patternSpeed == null) data.patternSpeed = data.pattern_speed;
                    if (data.pattern_speed == null) data.pattern_speed = data.patternSpeed;
                    if (data.patternSpread == null) data.patternSpread = data.pattern_spread;
                    if (data.pattern_spread == null) data.pattern_spread = data.patternSpread;
                    if (data.patternIntensity == null) data.patternIntensity = data.pattern_intensity;
                    if (data.pattern_intensity == null) data.pattern_intensity = data.patternIntensity;
                    if (data.maxParticleColor == null) data.maxParticleColor = data.max_particle_color;
                    if (data.max_particle_color == null) data.max_particle_color = data.maxParticleColor;
                    pillarData.put(data.id, data);
                }
            }
        }
        rebuildPositionIndex();
        com.kingodogo.buildscape.event.ItemFrameParticleHandler.clearClientCaches();
        hasLoaded = true;
        isServerSynced = true;
    }

    private void rebuildPositionIndex() {
        positionIndex.clear();
        for (PillarData data : pillarData.values()) {
            if (data == null || data.id == null || data.dimension == null) {
                continue;
            }
            try {
                net.minecraft.core.Direction facing = data.facing != null
                        ? net.minecraft.core.Direction.byName(data.facing)
                        : null;
                positionIndex.put(positionKey(data.dimension, data.getBlockPos(), facing), data.id);
            } catch (Exception ignored) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed during rebuildPositionIndex", ignored);
            }
        }
    }

    public void clearForServerSync() {
        pillarData.clear();
        positionIndex.clear();
        com.kingodogo.buildscape.event.ItemFrameParticleHandler.clearClientCaches();
        hasLoaded = false;
    }

    public void addPillarDataFromSync(PillarData data) {
        if (data == null || data.id == null) {
            return;
        }
        pillarData.put(data.id, data);
        if (data.dimension != null) {
            try {
                net.minecraft.core.Direction facing = null;
                if (data.facing != null) {
                    facing = net.minecraft.core.Direction.byName(data.facing);
                }
                positionIndex.put(positionKey(data.dimension, data.getBlockPos(), facing), data.id);
            } catch (Exception ignored) {
                com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("PillarIdManager: failed during addPillarDataFromSync", ignored);
            }
        }
    }

    public void registerPillar(net.minecraft.world.level.block.entity.BlockEntity be) {
        if (be == null || be.getLevel() == null || be.getLevel().isClientSide()) {
            return;
        }

        if (!(be instanceof com.kingodogo.buildscape.block.PillarBlockEntity pillar)) {
            return;
        }

        String id = pillar.getPillarId();
        if (id == null || id.isEmpty()) {
            return;
        }

        String dimension = getDimensionKey(pillar.getLevel());
        BlockPos pos = pillar.getBlockPos();
        String posKey = positionKey(dimension, pos);

        if (removedPillars.containsKey(id)) {
            if (applyRemovedPillar(pillar)) {
                return;
            }
            // A copy elsewhere must not take over the removed ID, or the original would look like the copy.
            id = assignCopyId(pillar, id);
        }

        PillarData existing = pillarData.get(id);
        if (existing != null && !isFrameData(existing)) {
            BlockPos stackBottom = pillar.findStackBottom();
            if (!isRecordedInColumn(pillar.getLevel(), id, pos, stackBottom.getY(), pillar.findStackTop().getY())) {
                Boolean occupied = recordedPositionHoldsPillar(pillar.getLevel(), existing);
                if (Boolean.FALSE.equals(occupied)) {
                    // The stack was moved: follow it so that breaking it still removes its record.
                    positionIndex.remove(positionKey(existing.dimension, existing.getBlockPos()), id);
                    existing.dimension = dimension;
                    movePillarPosition(pillar.getLevel(), existing, null, stackBottom);
                } else {
                    // A cloned or copied pillar carries the original's ID; it gets its own instead of aliasing it.
                    // An unloaded original cannot be checked, so it is assumed to still be there.
                    id = assignCopyId(pillar, id);
                    existing = null;
                }
            }
        }
        if (existing == null) {
            PillarData data = new PillarData(id, dimension, pos);

            syncPatternSettingsFromNBT(pillar, data);

            List<String> colors = pillar.getParticleColors();
            if (colors != null && !colors.isEmpty()) {
                for (String c : colors) data.addColor(c);
            }

            pillarData.put(id, data);
            positionIndex.put(posKey, id);

            requestSave();
        } else {
            positionIndex.put(posKey, id);

            if (Boolean.TRUE.equals(existing.pillarResetPending)) {
                applyPendingPillarReset(existing);
            }

            if (Boolean.TRUE.equals(existing.pillarEditPending)) {
                // The whole stack must take the edit first, or another part would write its stale NBT back.
                pillar.applyManagerDataToStack(existing);
                existing.pillarEditPending = null;
                requestSave();
            }

            // Only the record's own block may rewrite it, or each part of a stack overwrites yaw, type and pattern.
            if (pos.equals(existing.getBlockPos()) && syncPatternSettingsFromNBT(pillar, existing)) {
                requestSave();
            }
        }
    }

    /** Null when the recorded position is not loaded and so cannot be judged. */
    private Boolean recordedPositionHoldsPillar(Level level, PillarData data) {
        MinecraftServer server = level.getServer();
        if (server == null) return null;
        for (net.minecraft.server.level.ServerLevel other : server.getAllLevels()) {
            if (!Objects.equals(getDimensionKey(other), data.dimension)) continue;
            if (!other.hasChunkAt(data.getBlockPos())) return null;
            return other.getBlockState(data.getBlockPos()).getBlock() instanceof com.kingodogo.buildscape.block.PillarBlock;
        }
        return null;
    }

    private String assignCopyId(PillarBlockEntity pillar, String oldId) {
        Level level = pillar.getLevel();
        BlockPos bottom = pillar.findStackBottom();
        int topY = pillar.findStackTop().getY();
        String newId = generatePillarId(idPrefix(level, bottom, oldId));
        for (BlockPos pos = bottom; pos.getY() <= topY; pos = pos.above()) {
            if (level.getBlockEntity(pos) instanceof PillarBlockEntity part && oldId.equals(part.getPillarId())) {
                part.setPillarId(newId);
                level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), 3);
            }
        }
        return newId;
    }

    private void saveFrameChange(boolean immediate) {
        if (immediate) {
            requestSave();
        } else {
            requestSave();
        }
    }

    public void registerItemFrame(net.minecraft.world.entity.decoration.ItemFrame frame) {
        registerItemFrame(frame, false);
    }

    static String resolveItemFrameType(CommonId entityTypeId) {
        return entityTypeId != null ? entityTypeId.toString() : "minecraft:item_frame";
    }

    public void registerItemFrame(net.minecraft.world.entity.decoration.ItemFrame frame, boolean immediate) {
        if (frame == null) {
            return;
        }
        Level level = Services.PLATFORM.getEntityLevel(frame);
        if (level == null || level.isClientSide()) {
            return;
        }

        CompoundTag dataTag = Services.PLATFORM.getEntityData(frame);
        String id = Services.PLATFORM.getTagString(dataTag, "BuildScapeFrameId", "");
        String pattern = Services.PLATFORM.getTagString(dataTag, "BuildScapeParticlePattern", "");
        List<String> colors = Services.PLATFORM.getTagStringList(dataTag, "BuildScapeParticleColors");

        String dimension = getDimensionKey(level);
        BlockPos pos = frame.blockPosition();
        net.minecraft.core.Direction facing = frame.getDirection();
        String posKey = positionKey(dimension, pos, facing);
        if ((id == null || id.isEmpty()) && !hasFrameParticleData(pattern, colors)) {
            return;
        }
        if (isRemovedFrame(id, dimension, pos, facing)) {
            if (!immediate) {
                clearRemovedFrame(frame);
                return;
            }
            id = com.kingodogo.buildscape.event.ItemFrameParticleHandler.reassignFrameId(frame);
        }

        if (id == null || id.isEmpty()) {
            id = com.kingodogo.buildscape.event.ItemFrameParticleHandler.getFrameId(frame);
        }

        String frameType = resolveItemFrameType(Services.PLATFORM.getEntityTypeId(frame.getType()));

        PillarData existing = pillarData.get(id);
        if (existing == null && !hasFrameParticleData(pattern, colors)) return;
        if (existing != null && !isSameFrameLocation(existing, dimension, pos, facing)) {
            id = com.kingodogo.buildscape.event.ItemFrameParticleHandler.reassignFrameId(frame);
            existing = null;
        }
        if (applyPendingFrameEdit(existing, dataTag, immediate)) {
            pattern = framePattern(existing.pattern);
            colors = new ArrayList<>(frameColors(existing.dyeColors));
        }
        boolean removedDuplicates = removeOtherFrameEntries(id, dimension, pos, facing, false);
        if (existing == null) {
            PillarData data = new PillarData(id, dimension, pos);
            data.pattern = pattern;
            data.dyeColors = colors;

            data.pillarType = frameType;
            data.facing = facing != null ? facing.getSerializedName() : null;

            if (!frame.getItem().isEmpty()) {
                CommonId itemRL = Services.PLATFORM.getItemId(frame.getItem().getItem());
                if (itemRL != null) data.displayedItem = itemRL.toString();
            }

            pillarData.put(id, data);
            positionIndex.put(posKey, id);

            saveFrameChange(immediate);
        } else {
            positionIndex.put(posKey, id);
            boolean changed = removedDuplicates;

            if (!Objects.equals(existing.pillarType, frameType)) {
                existing.pillarType = frameType;
                changed = true;
            }
            if (!Objects.equals(existing.facing, facing != null ? facing.getSerializedName() : null)) {
                existing.facing = facing != null ? facing.getSerializedName() : null;
                changed = true;
            }

            if (!Objects.equals(existing.pattern, pattern)) {
                existing.pattern = pattern;
                changed = true;
            }
            if (!Objects.equals(existing.dyeColors, colors)) {
                existing.dyeColors = colors;
                changed = true;
            }

            if (!frame.getItem().isEmpty()) {
                CommonId itemKey = Services.PLATFORM.getItemId(frame.getItem().getItem());
                String itemId = itemKey != null ? itemKey.toString() : null;
                if (!Objects.equals(existing.displayedItem, itemId)) {
                    existing.displayedItem = itemId;
                    changed = true;
                }
            } else if (existing.displayedItem != null) {
                existing.displayedItem = null;
                changed = true;
            }

            if (changed) {
                existing.modifiedTime = System.currentTimeMillis();
                saveFrameChange(immediate);
            }
        }
    }


    public void registerColoredItemFrame(com.kingodogo.buildscape.entity.ColoredItemFrameEntity frame) {
        registerColoredItemFrame(frame, false);
    }

    public void registerColoredItemFrame(com.kingodogo.buildscape.entity.ColoredItemFrameEntity frame, boolean immediate) {
        if (frame == null) {
            return;
        }
        Level level = frame.getEntityLevel();
        if (level == null || level.isClientSide()) {
            return;
        }

        CompoundTag dataTag = Services.PLATFORM.getEntityData(frame.asEntity());
        String id = Services.PLATFORM.getTagString(dataTag, "BuildScapeFrameId", "");
        String pattern = Services.PLATFORM.getTagString(dataTag, "BuildScapeParticlePattern", "");
        List<String> colors = Services.PLATFORM.getTagStringList(dataTag, "BuildScapeParticleColors");

        String dimension = getDimensionKey(level);
        BlockPos pos = frame.blockPosition();
        net.minecraft.core.Direction facing = frame.getFrameDirection();
        if (isRemovedFrame(id, dimension, pos, facing)) {
            if (!immediate) {
                clearRemovedFrame(frame.asEntity());
                return;
            }
            id = com.kingodogo.buildscape.event.ItemFrameParticleHandler.reassignFrameId(frame.asEntity());
        }

        if (id == null || id.isEmpty()) {
            if (!hasFrameParticleData(pattern, colors)) return;
            id = com.kingodogo.buildscape.event.ItemFrameParticleHandler.getFrameIdColored(frame);
        }

        String posKey = positionKey(dimension, pos, facing);

        PillarData existing = pillarData.get(id);
        if (existing == null && !hasFrameParticleData(pattern, colors)) return;
        if (existing != null && !isSameFrameLocation(existing, dimension, pos, facing)) {
            id = com.kingodogo.buildscape.event.ItemFrameParticleHandler.reassignFrameId(frame.asEntity());
            existing = null;
        }
        if (applyPendingFrameEdit(existing, dataTag, immediate)) {
            pattern = framePattern(existing.pattern);
            colors = new ArrayList<>(frameColors(existing.dyeColors));
            frame.setParticlePattern(pattern);
            frame.setParticleColorsRaw(String.join(";", colors));
        }
        boolean removedDuplicates = removeOtherFrameEntries(id, dimension, pos, facing, true);
        if (existing == null) {
            PillarData data = new PillarData(id, dimension, pos);
            data.pattern = pattern;
            data.dyeColors = colors;

            String color = frame.getColorVariant();
            if (color == null || color.isEmpty()) color = "white";
            else color = color.toLowerCase(java.util.Locale.ROOT);
            if (CommonId.tryParse("buildscape:" + color + "_item_frame") == null) {
                color = "white";
            }

            data.pillarType = "buildscape:" + color + "_item_frame";
            data.facing = facing != null ? facing.getSerializedName() : null;

            if (!frame.getItem().isEmpty()) {
                CommonId itemKey = Services.PLATFORM.getItemId(frame.getItem().getItem());
                if (itemKey != null) {
                    data.displayedItem = itemKey.toString();
                }
            }

            pillarData.put(id, data);
            positionIndex.put(posKey, id);

            saveFrameChange(immediate);
        } else {
            positionIndex.put(posKey, id);
            boolean changed = removedDuplicates;

            String color = frame.getColorVariant();
            if (color == null || color.isEmpty()) color = "white";
            else color = color.toLowerCase(java.util.Locale.ROOT);
            if (CommonId.tryParse("buildscape:" + color + "_item_frame") == null) {
                color = "white";
            }
            String expectedType = "buildscape:" + color + "_item_frame";

            if (existing.pillarType == null || !existing.pillarType.equals(expectedType)) {
                existing.pillarType = expectedType;
                changed = true;
            }
            if (!Objects.equals(existing.facing, facing != null ? facing.getSerializedName() : null)) {
                existing.facing = facing != null ? facing.getSerializedName() : null;
                changed = true;
            }

            if (!Objects.equals(existing.pattern, pattern)) {
                existing.pattern = pattern;
                changed = true;
            }
            if (!Objects.equals(existing.dyeColors, colors)) {
                existing.dyeColors = colors;
                changed = true;
            }

            if (!frame.getItem().isEmpty()) {
                CommonId itemKey = Services.PLATFORM.getItemId(frame.getItem().getItem());
                String itemId = itemKey != null ? itemKey.toString() : null;
                if (!Objects.equals(existing.displayedItem, itemId)) {
                    existing.displayedItem = itemId;
                    changed = true;
                }
            } else if (existing.displayedItem != null) {
                existing.displayedItem = null;
                changed = true;
            }

            if (changed) {
                existing.modifiedTime = System.currentTimeMillis();
                saveFrameChange(immediate);
            }
        }
    }

    public void markAsLoaded() {
        hasLoaded = true;
        isServerSynced = true;
    }

    public java.util.List<PillarData> getAllPillarDataForSync() {
        if (serverAuthoritative && saveRequested) {
            refreshSyncSnapshot();
        }
        return serverAuthoritative ? syncSnapshot : new ArrayList<>(pillarData.values());
    }

    private void refreshSyncSnapshot() {
        List<PillarData> previous = syncSnapshot;
        List<PillarData> next = Collections.unmodifiableList(new ArrayList<>(copyDataSnapshot().values()));
        syncSnapshot = next;
        if (!sameSyncData(previous, next)) {
            syncRevision.incrementAndGet();
        }
    }

    private static boolean sameSyncData(List<PillarData> before, List<PillarData> after) {
        if (before.size() != after.size()) return false;
        Map<String, PillarData> byId = new HashMap<>(before.size());
        for (PillarData data : before) byId.put(data.id, data);
        for (PillarData data : after) {
            PillarData old = byId.get(data.id);
            if (old == null || !old.sameSyncFields(data)) return false;
        }
        return true;
    }

    public static class PillarData {

        // Compares the fields SyncPillarIdsPacket writes; keep the two lists in step.
        private boolean sameSyncFields(PillarData other) {
            return x == other.x && y == other.y && z == other.z
                    && createdTime == other.createdTime && modifiedTime == other.modifiedTime
                    && Objects.equals(dimension, other.dimension) && Objects.equals(dyeColors, other.dyeColors)
                    && Objects.equals(use_pattern, other.use_pattern) && Objects.equals(pattern, other.pattern)
                    && Objects.equals(pattern_speed, other.pattern_speed)
                    && Objects.equals(pattern_spread, other.pattern_spread)
                    && Objects.equals(pattern_intensity, other.pattern_intensity)
                    && Objects.equals(max_particle_color, other.max_particle_color)
                    && Objects.equals(displayedItem, other.displayedItem)
                    && Objects.equals(pillarType, other.pillarType) && Objects.equals(facing, other.facing)
                    && Objects.equals(itemYaw, other.itemYaw);
        }

        // Every field must be listed here, or it is lost from the data written by a flush.
        private PillarData detachedCopy() {
            PillarData copy = new PillarData();
            copy.id = id;
            copy.removed = removed;
            copy.frameEditPending = frameEditPending;
            copy.pillarResetPending = pillarResetPending;
            copy.pillarEditPending = pillarEditPending;
            copy.dyeColors = dyeColors == null ? null : new ArrayList<>(dyeColors);
            copy.dimension = dimension;
            copy.x = x;
            copy.y = y;
            copy.z = z;
            copy.createdTime = createdTime;
            copy.modifiedTime = modifiedTime;
            copy.use_pattern = use_pattern;
            copy.pattern = pattern;
            copy.pattern_speed = pattern_speed;
            copy.pattern_spread = pattern_spread;
            copy.pattern_intensity = pattern_intensity;
            copy.max_particle_color = max_particle_color;
            copy.usePattern = usePattern;
            copy.patternSpeed = patternSpeed;
            copy.patternSpread = patternSpread;
            copy.patternIntensity = patternIntensity;
            copy.maxParticleColor = maxParticleColor;
            copy.displayedItem = displayedItem;
            copy.pillarType = pillarType;
            copy.facing = facing;
            copy.itemYaw = itemYaw;
            return copy;
        }

        public String id;
        public Boolean removed;
        public Boolean frameEditPending;
        public Boolean pillarResetPending;
        public Boolean pillarEditPending;
        public List<String> dyeColors = new ArrayList<>();
        public String dimension;
        public int x, y, z;
        public long createdTime;
        public long modifiedTime;

        public Boolean use_pattern = null;
        public String pattern = null;
        public Double pattern_speed = null;
        public Double pattern_spread = null;
        public Double pattern_intensity = null;
        public Integer max_particle_color = null;

        public Boolean usePattern = null;
        public Double patternSpeed = null;
        public Double patternSpread = null;
        public Double patternIntensity = null;
        public Integer maxParticleColor = null;

        public String displayedItem = null;
        public String pillarType = null;
        public String facing = null;
        public Float itemYaw = null;

        public PillarData() {
        }

        public PillarData(String id, String dimension, BlockPos pos) {
            this.id = id;
            this.dimension = dimension;
            this.x = pos.getX();
            this.y = pos.getY();
            this.z = pos.getZ();
            this.createdTime = System.currentTimeMillis();
            this.modifiedTime = this.createdTime;
        }

        public BlockPos getBlockPos() {
            return new BlockPos(x, y, z);
        }

        public boolean addColor(String colorCode) {
            if (dyeColors.size() >= 5) {
                return false;
            }
            dyeColors.add(colorCode.toUpperCase());
            modifiedTime = System.currentTimeMillis();
            return true;
        }

        public void clearColors() {
            dyeColors.clear();
            modifiedTime = System.currentTimeMillis();
        }

        public List<String> getColors() {
            return Collections.unmodifiableList(dyeColors);
        }

        public boolean hasColors() {
            return !dyeColors.isEmpty();
        }

        public int getColorCount() {
            return dyeColors.size();
        }
    }
}
