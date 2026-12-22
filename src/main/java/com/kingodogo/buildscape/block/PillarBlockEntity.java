package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.network.NetworkPacketLimits;
import com.kingodogo.buildscape.particle.ModParticles;
import com.kingodogo.buildscape.particle.PillarSparkleDataQueue;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.BlockPos;
import com.kingodogo.buildscape.block.entity.DataBlockEntity;
import com.kingodogo.buildscape.block.entity.IBlockEntityReadData;
import com.kingodogo.buildscape.block.entity.IBlockEntityWriteData;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import java.util.Random;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
public class PillarBlockEntity extends DataBlockEntity {

    public static final int MAX_DYE_COLORS = 5;

    public static final String[] PATTERNS = {
            "none",
            "default",
            "beam",
            "spiral",
            "fountain",
            "pulse",
            "ring",
            "burst",
            "snowflake"
    };

    public static final String[] RAINBOW_COLORS = {
            "#FF0000",
            "#FF7F00",
            "#FFFF00",
            "#00FF00",
            "#0000FF",
            "#4B0082",
            "#9400D3"
    };

    private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("^#[0-9A-Fa-f]{6}$");
    // Looser than generated IDs so older saves keep theirs, but bounded and free of odd characters.
    private static final Pattern SAVED_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");

    private ItemStack displayedItem = ItemStack.EMPTY;
    private float facingYaw = 0.0f;
    private String particlePattern = null;
    private Double patternSpeed = null;
    private Double patternSpread = null;
    private Double patternIntensity = null;
    private Boolean usePattern = null;
    private Integer maxParticleColor = null;

    private String pillarId = null;
    private List<String> particleColors = null;
    private boolean colorsInitialized = false;
    private long lastParticleTick = 0L;
    private int particleColorCounter = 0;
    private int colorsVersion = 0;

    public PillarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PILLAR_TYPE, pos, state);
    }

    /** Ashen King pillars are pillars but never join a stack. */
    public static boolean isStackablePillar(Block block) {
        return block instanceof PillarBlock && !(block instanceof AshenKingPillarBlock);
    }

    // Set by client setup, so this common class never links the client-only renderers.
    private static java.util.function.Consumer<BlockPos> clientRemovalListener = pos -> {};

    public static void setClientRemovalListener(java.util.function.Consumer<BlockPos> listener) {
        clientRemovalListener = listener;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && level.isClientSide()) {
            clientRemovalListener.accept(worldPosition);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, PillarBlockEntity be) {
        if (level == null || !level.isClientSide()) {
            return;
        }
        if (!ClientParticleHelper.isWithinRange(pos)) return;
        if (!be.hasDisplayItem()) {
            return;
        }

        long time = level.getGameTime();
        if ((time - be.lastParticleTick) < 5) {
            return;
        }

        PillarParticleConfig cfg = PillarParticleConfig.peek();
        if (cfg.particle_density <= 0) return;
        if (!cfg.matches(be.displayedItem)) {
            return;
        }

        String earlyPattern = be.getParticlePattern();
        if (earlyPattern == null || earlyPattern.isEmpty() || "default".equals(earlyPattern)) {
            earlyPattern = cfg.pattern != null ? cfg.pattern : "ring";
        }
        if ("none".equals(earlyPattern)) {
            return;
        }

        be.lastParticleTick = time;

        boolean usePattern = be.usePattern != null ? be.usePattern : cfg.use_pattern;
        ParticleSettings settings = new ParticleSettings(earlyPattern, usePattern,
                be.patternSpeed != null ? be.patternSpeed : usePattern ? cfg.pattern_speed : cfg.particle_speed,
                be.patternSpread != null ? be.patternSpread : usePattern ? cfg.pattern_spread : cfg.particle_spread,
                be.patternIntensity != null ? be.patternIntensity : cfg.pattern_intensity);
        int count = particleCount(cfg.particle_density, settings.usePattern, settings.intensity);
        if (count == 0) return;

        Random rand = java.util.concurrent.ThreadLocalRandom.current();
        double centerX = pos.getX() + 0.5D;
        boolean isAshen = state.getBlock() instanceof AshenKingPillarBlock;
        double centerY = pos.getY() + (isAshen ? 0.75D : 1.0D);
        double centerZ = pos.getZ() + 0.5D;

        ClientParticleHelper.spawnParticles(level, pos, be, cfg, settings, time, count, rand, centerX, centerY, centerZ);
    }

    public static int particleCount(int density, boolean usePattern, double intensity) {
        if (density <= 0) return 0;
        return (int) Math.min(64L, Math.max(0L, usePattern ? Math.round(density * intensity) : density));
    }

    private record ParticleSettings(String pattern, boolean usePattern, double speed, double spread, double intensity) {}

    private static class ClientParticleHelper {
        private static boolean isWithinRange(BlockPos pos) {
            return Services.PLATFORM.getMainCameraPosition().distanceToSqr(
                    pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 32.0D * 32.0D;
        }

        private static void spawnParticles(
                Level level,
                BlockPos pos,
                PillarBlockEntity be,
                PillarParticleConfig cfg,
                ParticleSettings settings,
                long time,
                int count,
                Random rand,
                double centerX,
                double centerY,
                double centerZ
        ) {
            boolean isSnowflake = "snowflake".equals(settings.pattern);
            ParticleOptions particleType = isSnowflake
                    ? (ModParticles.SNOWFLAKE.isPresent() ? ModParticles.SNOWFLAKE.get() : ParticleTypes.SNOWFLAKE)
                    : (ModParticles.GLOW_LIME_SPARKLE.isPresent() ? ModParticles.GLOW_LIME_SPARKLE.get() : ParticleTypes.ENCHANT);

            for (int i = 0; i < count; i++) {
                ParticleSpawnData data = calculateParticleData(settings, cfg, time, i, count, rand);
                if (data == null) {
                    continue;
                }

                double particleX = centerX + data.sx();
                double particleY = centerY + data.sy();
                double particleZ = centerZ + data.sz();

                if (!isSnowflake) {
                    String colorCode = be.getParticleColor(cfg);
                    PillarSparkleDataQueue.queueColor(particleX, particleY, particleZ, colorCode);
                    if (data.size() != 1.0F) {
                        PillarSparkleDataQueue.queueSize(particleX, particleY, particleZ, data.size());
                    }
                }

                level.addParticle(particleType, particleX, particleY, particleZ, data.vx(), data.vy(), data.vz());
            }
        }
    }
    private static ParticleSpawnData calculateParticleData(
            ParticleSettings settings,
            PillarParticleConfig cfg,
            long time,
            int i,
            int count,
            Random rand
    ) {
        double sx, sy, sz, vx, vy, vz;
        float size = 1.0f;

        if (settings.usePattern) {
            String pattern = settings.pattern;
            double speed = settings.speed * settings.intensity;
            double spread = settings.spread;

            switch (pattern) {
                case "beam" -> {
                    sx = (rand.nextDouble() - 0.5D) * spread * 0.3D;
                    sy = 0.0D;
                    sz = (rand.nextDouble() - 0.5D) * spread * 0.3D;
                    vx = (rand.nextDouble() - 0.5D) * speed * 0.2D;
                    vy = speed * (0.8D + rand.nextDouble() * 0.4D);
                    vz = (rand.nextDouble() - 0.5D) * speed * 0.2D;
                }
                case "spiral" -> {
                    double angle = (time * 0.1D + (i * 2.0D * Math.PI) / count) % (2.0D * Math.PI);
                    double radius = spread * 0.5D;
                    sx = Math.cos(angle) * radius;
                    sy = 0.0D;
                    sz = Math.sin(angle) * radius;
                    vx = Math.cos(angle) * speed * 0.3D;
                    vy = speed * 0.6D;
                    vz = Math.sin(angle) * speed * 0.3D;
                }
                case "fountain" -> {
                    double fAngle = rand.nextDouble() * 2.0D * Math.PI;
                    double fRadius = rand.nextDouble() * spread;
                    sx = Math.cos(fAngle) * fRadius;
                    sy = rand.nextDouble() * spread * 0.5D;
                    sz = Math.sin(fAngle) * fRadius;
                    vx = Math.cos(fAngle) * speed * 0.5D;
                    vy = speed * 0.3D - rand.nextDouble() * speed * 0.2D;
                    vz = Math.sin(fAngle) * speed * 0.5D;
                }
                case "pulse" -> {
                    double pulsePhase = (time * 0.2D) % (2.0D * Math.PI);
                    double pulseRadius = spread * (0.3D + Math.sin(pulsePhase) * 0.7D);
                    double pAngle = rand.nextDouble() * 2.0D * Math.PI;
                    sx = Math.cos(pAngle) * pulseRadius;
                    sy = (rand.nextDouble() - 0.5D) * spread * 0.5D;
                    sz = Math.sin(pAngle) * pulseRadius;
                    vx = Math.cos(pAngle) * speed * Math.sin(pulsePhase);
                    vy = speed * 0.2D;
                    vz = Math.sin(pAngle) * speed * Math.sin(pulsePhase);
                }
                case "ring" -> {
                    double rAngle = ((i * 2.0D * Math.PI) / count) + (time * 0.05D);
                    double rRadius = spread * 0.8D;
                    sx = Math.cos(rAngle) * rRadius;
                    sy = (rand.nextDouble() - 0.5D) * spread * 0.3D;
                    sz = Math.sin(rAngle) * rRadius;
                    vx = Math.cos(rAngle + Math.PI / 2.0D) * speed * 0.4D;
                    vy = speed * 0.3D;
                    vz = Math.sin(rAngle + Math.PI / 2.0D) * speed * 0.4D;
                }
                case "burst" -> {
                    double bAngle = rand.nextDouble() * 2.0D * Math.PI;
                    double bElevation = (rand.nextDouble() - 0.5D) * Math.PI * 0.5D;
                    sx = Math.cos(bAngle) * Math.cos(bElevation) * spread * 0.3D;
                    sy = Math.sin(bElevation) * spread * 0.3D;
                    sz = Math.sin(bAngle) * Math.cos(bElevation) * spread * 0.3D;
                    vx = Math.cos(bAngle) * Math.cos(bElevation) * speed;
                    vy = Math.sin(bElevation) * speed;
                    vz = Math.sin(bAngle) * Math.cos(bElevation) * speed;
                    size = 0.5F;
                }
                case "snowflake" -> {
                    double sfAngle = rand.nextDouble() * 2.0D * Math.PI;
                    double sfRadius = rand.nextDouble() * spread;
                    sx = Math.cos(sfAngle) * sfRadius;
                    sy = 2.0D;
                    sz = Math.sin(sfAngle) * sfRadius;
                    vx = (rand.nextDouble() - 0.5D) * speed * 0.1D;
                    vy = -speed * 0.3D;
                    vz = (rand.nextDouble() - 0.5D) * speed * 0.1D;
                    size = 0.3F;
                }
                default -> {
                    sx = (rand.nextDouble() - 0.5D) * spread;
                    sy = rand.nextDouble() * spread;
                    sz = (rand.nextDouble() - 0.5D) * spread;
                    vx = (rand.nextDouble() - 0.5D) * speed;
                    vy = rand.nextDouble() * speed;
                    vz = (rand.nextDouble() - 0.5D) * speed;
                }
            }
        } else {
            double pSpeed = settings.speed;
            double pSpread = settings.spread;
            double rAngle = ((i * 2.0D * Math.PI) / count) + (time * 0.05D);
            double rRadius = pSpread * 0.8D;
            sx = Math.cos(rAngle) * rRadius;
            sy = (rand.nextDouble() - 0.5D) * pSpread * 0.3D;
            sz = Math.sin(rAngle) * rRadius;
            vx = Math.cos(rAngle + Math.PI / 2.0D) * pSpeed * 0.4D;
            vy = pSpeed * 0.3D;
            vz = Math.sin(rAngle + Math.PI / 2.0D) * pSpeed * 0.4D;
        }

        return new ParticleSpawnData(sx, sy, sz, vx, vy, vz, size);
    }

    public static double[] previewPatternParticle(String pattern, double speed, double spread, double intensity,
                                                  long time, int i, int count, Random rand) {
        String pat = (pattern == null || pattern.isBlank()) ? "default" : pattern;
        boolean usePattern = !"default".equals(pat);
        ParticleSettings settings = new ParticleSettings(pat, usePattern, speed, spread, intensity);
        ParticleSpawnData d = calculateParticleData(
                settings, null, time, i, Math.max(1, count), rand);
        return new double[]{d.sx(), d.sy(), d.sz(), d.vx(), d.vy(), d.vz(), d.size()};
    }

    public void cycleParticlePattern() {
        String current = getParticlePattern();
        if (current == null) {
            current = "default";
        }

        int currentIndex = 1;
        for (int i = 0; i < PATTERNS.length; i++) {
            if (PATTERNS[i].equals(current)) {
                currentIndex = i;
                break;
            }
        }

        int nextIndex = (currentIndex + 1) % PATTERNS.length;
        setParticlePattern(PATTERNS[nextIndex]);
        propagatePatternToStack(this.particlePattern);

        if (level != null && !level.isClientSide()) {
            PillarIdManager manager = PillarIdManager.get(level);
            if (this.pillarId != null) {
                PillarIdManager.PillarData data = manager.getPillarData(this.pillarId);
                if (data != null) {
                    data.pattern = this.particlePattern;
                    manager.requestSave();
                }
            }
        }
    }
    String getParticleColor(PillarParticleConfig cfg) {
        if (particleColors != null && !particleColors.isEmpty()) {
            int numColors = limitColorCount(particleColors.size());
            int colorIndex = particleColorCounter % numColors;
            particleColorCounter++;

            String customColor = particleColors.get(colorIndex);
            if (customColor != null && HEX_COLOR_PATTERN.matcher(customColor).matches()) {
                return customColor.toUpperCase();
            }
        }

        if (cfg == null) {
            return "#FFFFFF";
        }

        List<String> colorsToUse = cfg.particle_color;
        if (colorsToUse == null || colorsToUse.isEmpty()) {
            colorsToUse = new ArrayList<>();
            colorsToUse.add("#FFB81C");
            colorsToUse.add("#FFFFFF");
            colorsToUse.add("#FFFF00");
        }

        int maxColors = limitColorCount(Math.max(1, Math.min(7, Math.min(cfg.max_particle_color, colorsToUse.size()))));
        int colorIndex = particleColorCounter % maxColors;
        particleColorCounter++;
        if (colorIndex < 0 || colorIndex >= colorsToUse.size()) {
            colorIndex = 0;
        }

        String configColor = colorsToUse.get(colorIndex);
        if (configColor != null && HEX_COLOR_PATTERN.matcher(configColor).matches()) {
            return configColor.toUpperCase();
        }
        return "#FFFFFF";
    }
    public boolean addParticleColor(String hexColor) {
        if (hexColor == null || !canAddMoreColors()) {
            return false;
        }

        // A new record copies the block's colors, so fetch it before adding the dye locally.
        PillarIdManager manager = level != null && !level.isClientSide() ? PillarIdManager.get(level) : null;
        PillarIdManager.PillarData data = manager != null ? manager.getOrCreatePillarData(level, worldPosition) : null;

        int previousCount = getDyeColorCount();
        this.maxParticleColor = raiseColorLimit(this.maxParticleColor, previousCount);
        if (particleColors == null) {
            particleColors = new ArrayList<>();
        }
        particleColors.add(hexColor);
        colorsInitialized = true;
        particleColorCounter = 0;
        colorsVersion++;
        setChanged();

        if (data != null) {
            this.pillarId = data.id;
            data.addColor(hexColor);
            data.max_particle_color = raiseColorLimit(data.max_particle_color, previousCount);
            data.maxParticleColor = raiseColorLimit(data.maxParticleColor, previousCount);
            manager.requestSave();

            propagateToStack(this.particleColors, this.pillarId);

            BlockState currentState = getBlockState();
            level.sendBlockUpdated(worldPosition, currentState, currentState, 3);
        }
        return true;
    }

    private int limitColorCount(int available) {
        return maxParticleColor != null && maxParticleColor > 0 ? Math.min(available, maxParticleColor) : available;
    }

    // A limit that already covered every color grows with a new dye; a higher or lower deliberate limit stays.
    private static Integer raiseColorLimit(Integer limit, int previousCount) {
        return limit != null && limit > 0 && limit == previousCount
                ? Integer.valueOf(Math.min(MAX_DYE_COLORS, previousCount + 1)) : limit;
    }

    public void clearParticleColors() {
        String oldId = this.pillarId;
        clearLocalStateOnly();
        if (level != null && !level.isClientSide()) {
            PillarIdManager manager = PillarIdManager.get(level);
            if (oldId != null) {
                manager.removePillar(oldId);
            }
            manager.removePillarByPosition(level, worldPosition);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void setParticleColors(List<String> colors) {
        forceSetColors(colors, this.pillarId);
    }

    public void forceSetColors(List<String> colors, String id) {
        if (colors == null || colors.isEmpty()) {
            return;
        }

        this.particleColors = new ArrayList<>(colors);
        this.pillarId = id;
        this.colorsInitialized = true;
        this.particleColorCounter = 0;
        this.lastParticleTick = 0;
        this.colorsVersion++;

        this.setChanged();

        if (level != null && !level.isClientSide()) {
            BlockState currentState = getBlockState();
            level.sendBlockUpdated(worldPosition, currentState, currentState, 3);
            Services.PLATFORM.markChunkUnsaved(level, worldPosition);
        }
    }
    public void propagateToStack(List<String> colors, String id) {
        if (level == null || level.isClientSide() || !isStackablePillar(getBlockState().getBlock())) {
            return;
        }

        BlockPos current = worldPosition.above();
        while (isStackablePillar(level.getBlockState(current).getBlock())) {
            BlockEntity be = level.getBlockEntity(current);
            if (be instanceof PillarBlockEntity pillarBE) {
                pillarBE.particleColors = new ArrayList<>(colors);
                pillarBE.maxParticleColor = this.maxParticleColor;
                pillarBE.pillarId = id;
                pillarBE.colorsInitialized = true;
                pillarBE.setChanged();
                level.sendBlockUpdated(current, level.getBlockState(current), level.getBlockState(current), 3);
            }
            current = current.above();
        }

        current = worldPosition.below();
        while (isStackablePillar(level.getBlockState(current).getBlock())) {
            BlockEntity be = level.getBlockEntity(current);
            if (be instanceof PillarBlockEntity pillarBE) {
                pillarBE.particleColors = new ArrayList<>(colors);
                pillarBE.maxParticleColor = this.maxParticleColor;
                pillarBE.pillarId = id;
                pillarBE.colorsInitialized = true;
                pillarBE.setChanged();
                level.sendBlockUpdated(current, level.getBlockState(current), level.getBlockState(current), 3);
            }
            current = current.below();
        }
    }
    public void propagatePatternToStack(String pattern) {
        if (level == null || level.isClientSide() || !isStackablePillar(getBlockState().getBlock())) {
            return;
        }

        BlockPos current = worldPosition.above();
        while (isStackablePillar(level.getBlockState(current).getBlock())) {
            BlockEntity be = level.getBlockEntity(current);
            if (be instanceof PillarBlockEntity pillarBE) {
                pillarBE.particlePattern = pattern;
                pillarBE.setChanged();
                level.sendBlockUpdated(current, level.getBlockState(current), level.getBlockState(current), 3);
            }
            current = current.above();
        }

        current = worldPosition.below();
        while (isStackablePillar(level.getBlockState(current).getBlock())) {
            BlockEntity be = level.getBlockEntity(current);
            if (be instanceof PillarBlockEntity pillarBE) {
                pillarBE.particlePattern = pattern;
                pillarBE.setChanged();
                level.sendBlockUpdated(current, level.getBlockState(current), level.getBlockState(current), 3);
            }
            current = current.below();
        }
    }

    public void resetToDefaultAppearance() {
        resetParticleSettings();
        this.pillarId = null;
    }

    public void resetParticleSettings() {
        this.particleColors = null;
        this.colorsInitialized = false;
        this.particlePattern = null;
        this.patternSpeed = null;
        this.patternSpread = null;
        this.patternIntensity = null;
        this.usePattern = null;
        this.maxParticleColor = null;
        this.particleColorCounter = 0;
        this.lastParticleTick = 0;
        this.colorsVersion++;

        this.setChanged();

        if (level != null && !level.isClientSide()) {
            BlockState currentState = getBlockState();
            level.sendBlockUpdated(worldPosition, currentState, currentState, 3);
            Services.PLATFORM.markChunkUnsaved(level, worldPosition);
        }
    }

    private static final int SYNC_INTERVAL = 100;
    private int syncTickCounter = 0;

    // Main registers in onLoad, once the chunk is loaded. setLevel runs while the chunk is still being built (chunk post-load),
    // and registering from there reads blocks through the level, which waits on that same chunk and deadlocks the server thread.
    // onLoad exists only on Forge/NeoForge, so the first server tick (chunk is full by then) does the same registration on every loader.
    private boolean registeredWithManager = false;

    private void registerWithManager() {
        registeredWithManager = true;
        if (level == null || level.isClientSide()) {
            return;
        }
        PillarIdManager manager = PillarIdManager.get(level);
        try {
            manager.load();
            manager.registerPillar(this);
        } catch (Exception e) {
            // Main ignores a failed manager load here; the periodic sync retries later.
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PillarBlockEntity be) {
        if (!be.registeredWithManager) {
            be.registerWithManager();
        }
        be.syncTickCounter++;
        if (be.syncTickCounter >= SYNC_INTERVAL) {
            be.syncTickCounter = 0;
            be.syncBothFromManager();
        }
    }

    private void syncBothFromManager() {
        if (level == null || level.isClientSide()) {
            return;
        }
        if (level.getServer() == null || !level.getServer().isRunning()
                || !com.kingodogo.buildscape.BuildscapeCommon.isServerFullyInitialized()) {
            return;
        }
        if (level.getServer().getPlayerList().getPlayerCount() == 0) {
            return;
        }
        if (!level.hasChunkAt(worldPosition)) {
            return;
        }

        PillarIdManager manager = PillarIdManager.get(level);
        if (!manager.hasLoaded()) {
            return;
        }

        String idToSync = (this.pillarId != null && !this.pillarId.isEmpty()) ? this.pillarId : getStackPillarId();
        if (idToSync == null || idToSync.isEmpty()) {
            return;
        }

        PillarIdManager.PillarData data = manager.getPillarData(idToSync);
        boolean changed = false;

        if (data != null && data.hasColors()) {
            List<String> managerColors = data.getColors();
            boolean colorsDiffer = this.particleColors == null || this.particleColors.isEmpty()
                    || !idToSync.equals(this.pillarId) || managerColors.size() != this.particleColors.size();
            if (!colorsDiffer) {
                for (int i = 0; i < managerColors.size(); i++) {
                    String mc = managerColors.get(i);
                    if (mc == null || !mc.equals(this.particleColors.get(i))) {
                        colorsDiffer = true;
                        break;
                    }
                }
            }
            if (colorsDiffer) {
                this.pillarId = idToSync;
                this.particleColors = new ArrayList<>(managerColors);
                this.colorsInitialized = true;
                this.particleColorCounter = 0;
                this.lastParticleTick = 0;
                this.colorsVersion++;
                changed = true;
            }
        }

        if (data != null) {
            String managerPattern = data.pattern;
            if (managerPattern != null && !managerPattern.isEmpty()) {
                boolean validPattern = java.util.Arrays.asList(PATTERNS).contains(managerPattern);
                if (validPattern && !managerPattern.equals(this.particlePattern)) {
                    this.particlePattern = managerPattern;
                    changed = true;
                }
            } else if (this.particlePattern != null) {
                this.particlePattern = null;
                changed = true;
            }

            if (data.pattern_speed != null && !data.pattern_speed.equals(this.patternSpeed)) {
                this.patternSpeed = data.pattern_speed;
                changed = true;
            } else if (data.pattern_speed == null && this.patternSpeed != null) {
                this.patternSpeed = null;
                changed = true;
            }

            if (data.pattern_spread != null && !data.pattern_spread.equals(this.patternSpread)) {
                this.patternSpread = data.pattern_spread;
                changed = true;
            } else if (data.pattern_spread == null && this.patternSpread != null) {
                this.patternSpread = null;
                changed = true;
            }

            if (data.pattern_intensity != null
                    && (this.patternIntensity == null || !this.patternIntensity.equals(data.pattern_intensity))) {
                this.patternIntensity = data.pattern_intensity;
                changed = true;
            } else if (data.pattern_intensity == null && this.patternIntensity != null) {
                this.patternIntensity = null;
                changed = true;
            }
        }

        if (changed) {
            this.setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void syncFromData(PillarIdManager.PillarData data) {
        if (data == null) {
            return;
        }

        boolean changed = false;

        if (data.hasColors()) {
            this.particleColors = new ArrayList<>(data.getColors());
            this.pillarId = data.id;
            this.colorsInitialized = true;
            this.particleColorCounter = 0;
            this.lastParticleTick = 0;
            this.colorsVersion++;
            changed = true;
        }

        if (data.pattern != null && !data.pattern.isEmpty()) {
            this.particlePattern = data.pattern;
            changed = true;
        }

        if (data.patternSpeed != null) {
            this.patternSpeed = data.patternSpeed;
            changed = true;
        }

        if (data.patternSpread != null) {
            this.patternSpread = data.patternSpread;
            changed = true;
        }

        if (data.patternIntensity != null) {
            this.patternIntensity = data.patternIntensity;
            changed = true;
        }

        if (data.usePattern != null) {
            this.usePattern = data.usePattern;
            changed = true;
        }

        if (data.maxParticleColor != null) {
            this.maxParticleColor = data.maxParticleColor;
            changed = true;
        }

        if (changed) {
            this.setChanged();
            if (level != null && !level.isClientSide()) {
                BlockState currentState = getBlockState();
                level.sendBlockUpdated(worldPosition, currentState, currentState, 3);
            }
        }
    }

    /** Applies the manager record to every part of this pillar's stack, bottom to top. */
    public void applyManagerDataToStack(PillarIdManager.PillarData data) {
        if (level == null || getBlockState().getBlock() instanceof AshenKingPillarBlock) {
            applyFromManagerData(data);
            return;
        }
        BlockPos current = findStackBottom();
        int maxSteps = Math.max(256, level.getHeight());
        for (int checked = 0; checked < maxSteps; checked++, current = current.above()) {
            net.minecraft.world.level.block.Block block = level.getBlockState(current).getBlock();
            if (!(block instanceof PillarBlock) || block instanceof AshenKingPillarBlock) break;
            if (level.getBlockEntity(current) instanceof PillarBlockEntity part) {
                part.applyFromManagerData(data);
            }
        }
    }

    /** Takes the manager record as authoritative, including cleared values. */
    public void applyFromManagerData(PillarIdManager.PillarData data) {
        if (data == null) {
            return;
        }

        this.pillarId = data.id;
        if (data.dyeColors == null || data.dyeColors.isEmpty()) {
            this.particleColors = null;
            this.colorsInitialized = false;
        } else {
            this.particleColors = new ArrayList<>(data.dyeColors);
            this.colorsInitialized = true;
        }
        this.particleColorCounter = 0;
        this.lastParticleTick = 0;
        this.colorsVersion++;

        if (data.pattern == null || data.pattern.isEmpty()) {
            this.particlePattern = null;
        } else if (java.util.Arrays.asList(PATTERNS).contains(data.pattern)) {
            this.particlePattern = data.pattern;
        }

        this.usePattern = data.use_pattern != null ? data.use_pattern : data.usePattern;
        this.patternSpeed = boundedRate(data.pattern_speed != null ? data.pattern_speed : data.patternSpeed,
                NetworkPacketLimits.MAX_PARTICLE_SPEED);
        this.patternSpread = boundedRate(data.pattern_spread != null ? data.pattern_spread : data.patternSpread,
                NetworkPacketLimits.MAX_PARTICLE_SPREAD);
        this.patternIntensity = boundedRate(data.pattern_intensity != null ? data.pattern_intensity : data.patternIntensity,
                NetworkPacketLimits.MAX_PARTICLE_INTENSITY);
        Integer maxColors = data.max_particle_color != null ? data.max_particle_color : data.maxParticleColor;
        this.maxParticleColor = maxColors == null ? null
                : Math.max(0, Math.min(NetworkPacketLimits.MAX_DYE_COLORS, maxColors));

        this.setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            Services.PLATFORM.markChunkUnsaved(level, worldPosition);
        }
    }

    private static Double boundedRate(Double value, double maximum) {
        if (value == null || !Double.isFinite(value)) {
            return null;
        }
        return NetworkPacketLimits.clamp(value, NetworkPacketLimits.MIN_PARTICLE_RATE, maximum);
    }

    public String getParticlePattern() {
        if (particlePattern != null) {
            return particlePattern;
        }
        return getStackParticlePattern();
    }

    public void setParticlePattern(String pattern) {
        this.particlePattern = pattern;
        this.setChanged();
        if (level != null && !level.isClientSide()) {
            propagatePatternToStack(pattern);
            updatePatternInConfig(pattern);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private void updatePatternInConfig(String pattern) {
        if (level == null || level.isClientSide()) {
            return;
        }
        PillarIdManager manager = PillarIdManager.get(level);
        PillarIdManager.PillarData data = manager.getOrCreatePillarData(level, findStackBottom());
        if (data != null) {
            manager.syncPatternSettingsFromNBT(this, data);
            data.pattern = pattern;
            data.modifiedTime = System.currentTimeMillis();
            manager.requestSave();
        }
    }

    private String getStackParticlePattern() {
        if (level == null || !isStackablePillar(getBlockState().getBlock())) {
            return null;
        }

        BlockPos bottom = findStackBottom();
        BlockPos current = bottom;
        int checked = 0;
        int maxSteps = Math.max(256, level.getHeight());

        while (isStackablePillar(level.getBlockState(current).getBlock()) && checked < maxSteps) {
            BlockEntity be = level.getBlockEntity(current);
            if (be instanceof PillarBlockEntity pillarBE) {
                if (pillarBE.particlePattern != null && !pillarBE.particlePattern.isEmpty() && !"default".equals(pillarBE.particlePattern)) {
                    return pillarBE.particlePattern;
                }
            }
            current = current.above();
            checked++;
        }
        return null;
    }

    public String getStackPillarId() {
        if (level == null || !isStackablePillar(getBlockState().getBlock())) {
            return this.pillarId;
        }

        BlockPos bottom = findStackBottom();
        BlockPos current = bottom;
        int checked = 0;
        int maxSteps = Math.max(256, level.getHeight());

        while (isStackablePillar(level.getBlockState(current).getBlock()) && checked < maxSteps) {
            BlockEntity be = level.getBlockEntity(current);
            if (be instanceof PillarBlockEntity pillarBE) {
                if (pillarBE.pillarId != null && !pillarBE.pillarId.isEmpty()) {
                    return pillarBE.pillarId;
                }
            }
            current = current.above();
            checked++;
        }
        return this.pillarId;
    }

    public BlockPos findStackBottom() {
        if (level == null || !isStackablePillar(getBlockState().getBlock())) {
            return worldPosition;
        }
        BlockPos current = worldPosition;
        while (isStackablePillar(level.getBlockState(current.below()).getBlock())) {
            current = current.below();
        }
        return current;
    }

    public BlockPos findStackTop() {
        if (level == null || !isStackablePillar(getBlockState().getBlock())) {
            return worldPosition;
        }
        BlockPos current = worldPosition;
        while (isStackablePillar(level.getBlockState(current.above()).getBlock())) {
            current = current.above();
        }
        return current;
    }

    public PillarBlockEntity getTopPillar() {
        BlockPos topPos = findStackTop();
        if (level != null && level.getBlockEntity(topPos) instanceof PillarBlockEntity be) {
            return be;
        }
        return this;
    }

    public boolean isTopPillar() {
        if (level == null || !isStackablePillar(getBlockState().getBlock())) {
            return true;
        }
        return !isStackablePillar(level.getBlockState(worldPosition.above()).getBlock());
    }

    public ItemStack getDisplayedItem() {
        return displayedItem;
    }

    public boolean hasDisplayItem() {
        return !displayedItem.isEmpty();
    }

    public void setDisplayedItem(ItemStack item) {
        this.displayedItem = item;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            recordDisplayedItemInManager(item);
        }
    }

    public void setDisplayedItem(ItemStack item, float yaw) {
        this.displayedItem = item;
        this.facingYaw = yaw;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            recordDisplayedItemInManager(item);
        }
    }

    /** The reference records the displayed item in the pillar ID manager, creating the stack's ID when it has none. */
    private void recordDisplayedItemInManager(ItemStack item) {
        PillarIdManager manager = PillarIdManager.get(level);
        String itemId = item.isEmpty() ? null : Services.PLATFORM.getItemId(item.getItem()).toString();
        if (this.pillarId != null) {
            manager.updateDisplayedItem(this.pillarId, itemId);
        } else {
            String stackId = getStackPillarId();
            if (stackId != null) {
                manager.updateDisplayedItem(stackId, itemId);
            } else if (!item.isEmpty()) {
                manager.updateDisplayedItemByPosition(level, worldPosition, itemId);
            }
        }
    }

    public float getFacingYaw() {
        return facingYaw;
    }

    public void setFacingYaw(float yaw) {
        this.facingYaw = yaw % 360.0f;
        if (this.facingYaw < 0.0f) {
            this.facingYaw += 360.0f;
        }
        setChanged();
    }

    public void rotateFacing() {
        this.facingYaw = (this.facingYaw + 90.0f) % 360.0f;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public String getPillarId() {
        return pillarId;
    }

    public void setPillarId(String id) {
        this.pillarId = id;
        setChanged();
    }

    public boolean hasCustomColors() {
        return particleColors != null && !particleColors.isEmpty();
    }

    public List<String> getParticleColors() {
        return particleColors;
    }

    public int getDyeColorCount() {
        return particleColors != null ? particleColors.size() : 0;
    }

    public boolean canAddMoreColors() {
        return getDyeColorCount() < MAX_DYE_COLORS;
    }

    public void resetParticleTick() {
        resetParticleTick(false);
    }

    public void resetParticleTick(boolean useConfigColors) {
        this.lastParticleTick = 0L;
        this.particleColorCounter = 0;
        if (useConfigColors) {
            if (particleColors != null && !colorsInitialized) {
                this.particleColors = null;
            }
        }
    }

    public void clearLocalStateOnly() {
        this.particleColors = null;
        this.colorsInitialized = false;
        this.pillarId = null;
        this.particleColorCounter = 0;
        this.lastParticleTick = 0;
        this.colorsVersion++;
        setChanged();
    }

    public Double getPatternSpeed() {
        return patternSpeed;
    }

    public void setPatternSpeed(Double speed) {
        this.patternSpeed = speed;
        setChanged();
    }

    public Double getPatternSpread() {
        return patternSpread;
    }

    public void setPatternSpread(Double spread) {
        this.patternSpread = spread;
        setChanged();
    }

    public Double getPatternIntensity() {
        return patternIntensity;
    }

    public void setPatternIntensity(Double intensity) {
        this.patternIntensity = intensity;
        setChanged();
    }

    public Boolean getUsePattern() {
        return usePattern;
    }

    public void setUsePattern(Boolean usePattern) {
        this.usePattern = usePattern;
        setChanged();
    }

    public Integer getMaxParticleColor() {
        return maxParticleColor;
    }

    public void setMaxParticleColor(Integer maxParticleColor) {
        this.maxParticleColor = maxParticleColor;
        setChanged();
    }


    public AABB getRenderBoundingBox() {
        if (!hasDisplayItem()) {
            return new AABB(worldPosition);
        }
        return new AABB(
                worldPosition.getX() - 2, worldPosition.getY(), worldPosition.getZ() - 2,
                worldPosition.getX() + 3, worldPosition.getY() + 8, worldPosition.getZ() + 3
        );
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void writeData(IBlockEntityWriteData output) {
        if (!displayedItem.isEmpty()) {
            output.putSavedItem("DisplayedItem", displayedItem);
        }
        new SavedSettings(facingYaw, particlePattern, patternSpeed, patternSpread, patternIntensity,
                usePattern, maxParticleColor, pillarId, particleColors, particleColorCounter, colorsInitialized)
                .save(output);
    }

    @Override
    public void readData(IBlockEntityReadData input) {
        if (input.getSubData("DisplayedItem").isPresent()) {
            displayedItem = SavedItem.read(input);
        } else {
            // The earliest pillar saves stored just the registry name.
            String itemId = input.getStringOr("ITEM", "minecraft:air");
            var id = com.kingodogo.buildscape.util.CommonId.tryParse(itemId);
            var item = id == null ? null : Services.PLATFORM.getItem(id);
            displayedItem = item == null ? ItemStack.EMPTY : new ItemStack(item);
        }
        SavedSettings saved = SavedSettings.read(input);
        facingYaw = saved.facingYaw();
        particlePattern = saved.particlePattern();
        patternSpeed = saved.patternSpeed();
        patternSpread = saved.patternSpread();
        patternIntensity = saved.patternIntensity();
        usePattern = saved.usePattern();
        maxParticleColor = saved.maxParticleColor();
        pillarId = saved.pillarId();
        particleColors = saved.particleColors();
        particleColorCounter = saved.particleColorCounter();
        colorsInitialized = saved.colorsInitialized();
        lastParticleTick = 0;
    }

    @Override
    protected boolean syncCustomData() { return true; }

    @Override
    protected void writeUpdateData(IBlockEntityWriteData output) {
        writeData(output);
        if (displayedItem.isEmpty()) output.putSavedItem("DisplayedItem", ItemStack.EMPTY);
    }

    // Kept separate from block registration so the persisted layout can be tested independently.
    record SavedSettings(float facingYaw, String particlePattern, Double patternSpeed, Double patternSpread,
                         Double patternIntensity, Boolean usePattern, Integer maxParticleColor, String pillarId,
                         List<String> particleColors, int particleColorCounter, boolean colorsInitialized) {
        void save(IBlockEntityWriteData output) {
            output.putFloat("FacingYaw", facingYaw);
            if (particlePattern != null) output.putString("ParticlePattern", particlePattern);
            if (patternSpeed != null) output.putDouble("PatternSpeed", patternSpeed);
            if (patternSpread != null) output.putDouble("PatternSpread", patternSpread);
            if (patternIntensity != null) output.putDouble("PatternIntensity", patternIntensity);
            if (usePattern != null) output.putBoolean("UsePattern", usePattern);
            if (maxParticleColor != null) output.putInt("MaxParticleColor", maxParticleColor);
            if (pillarId != null && !pillarId.isEmpty()) output.putString("PillarId", pillarId);
            if (particleColors != null && !particleColors.isEmpty()) {
                output.putStringList("ParticleColors", particleColors);
            }
            output.putInt("ParticleColorCounter", particleColorCounter);
            output.putBoolean("ColorsInitialized", colorsInitialized);
        }

        static SavedSettings read(IBlockEntityReadData input) {
            String pattern = input.getStringOr("ParticlePattern",
                    input.getStringOr("PATTERN", input.getStringOr("Pattern", null)));
            if (pattern != null && !java.util.Arrays.asList(PATTERNS).contains(pattern)) pattern = null;
            List<String> colors = new ArrayList<>();
            int colorIndex = 0;
            for (String color : input.getStringListOrEmpty("ParticleColors")) {
                if (colorIndex++ >= 7) break;
                if (HEX_COLOR_PATTERN.matcher(color).matches()) colors.add(color.toUpperCase(java.util.Locale.ROOT));
            }
            String id = input.getStringOr("PillarId", null);
            if (id != null && !SAVED_ID_PATTERN.matcher(id).matches()) id = null;
            float yaw = input.getFloatOr("FacingYaw", 0) % 360.0f;
            if (!Float.isFinite(yaw)) yaw = 0.0f;
            if (yaw < 0) yaw += 360.0f;
            return new SavedSettings(yaw, pattern,
                    boundedRate(input.getDouble("PatternSpeed").orElse(null), NetworkPacketLimits.MAX_PARTICLE_SPEED),
                    boundedRate(input.getDouble("PatternSpread").orElse(null), NetworkPacketLimits.MAX_PARTICLE_SPREAD),
                    boundedRate(input.getDouble("PatternIntensity").orElse(null), NetworkPacketLimits.MAX_PARTICLE_INTENSITY),
                    input.getBoolean("UsePattern").orElse(null),
                    input.getInt("MaxParticleColor").orElse(null), id,
                    colors.isEmpty() ? null : colors,
                    input.getIntOr("ParticleColorCounter", 0),
                    input.getBooleanOr("ColorsInitialized", !colors.isEmpty()) || !colors.isEmpty());
        }
    }

    static final class SavedItem {
        private SavedItem() {}

        static ItemStack read(IBlockEntityReadData input) { return input.getSavedItemOrEmpty("DisplayedItem"); }
    }

    private record ParticleSpawnData(double sx, double sy, double sz, double vx, double vy, double vz, float size) {
    }
}
