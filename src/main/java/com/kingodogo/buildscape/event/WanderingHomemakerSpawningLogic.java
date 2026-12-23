package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.block.*;
import com.kingodogo.buildscape.entity.ModEntities;
import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.time.LocalDate;
import java.util.UUID;

public final class WanderingHomemakerSpawningLogic {

    private WanderingHomemakerSpawningLogic() {}

    private enum BlockCategory {
        DECORATED_POT,
        BIG_CANDLE,
        PILLAR,
        STAR,
        CUSHION,
        NONE
    }

    private static BlockCategory getCategory(Block block) {
        if (block instanceof DecoratedPotBlock || block instanceof TrappedDecoratedPotBlock || isVanillaPotReplacement(block)) return BlockCategory.DECORATED_POT;
        if (block instanceof BigCandleBlock) return BlockCategory.BIG_CANDLE;
        if (block instanceof PillarBlock || block instanceof AshenKingPillarBlock) return BlockCategory.PILLAR;
        if (block instanceof StarBlock) return BlockCategory.STAR;
        if (block instanceof CushionBlock || isVanillaCushion(block)) return BlockCategory.CUSHION;
        return BlockCategory.NONE;
    }

    // Targets with vanilla cushions drop Buildscape's, so theirs have to keep counting for the square.
    private static boolean isVanillaCushion(Block block) {
        CommonId id = Services.PLATFORM.getBlockId(block);
        return id != null && "minecraft".equals(id.getNamespace()) && id.getPath().endsWith("_cushion");
    }

    // 1.21.1 and 26.x drop Buildscape's plain decorated pot in favour of the vanilla one (ContentRemovalPolicy), so the
    // vanilla pot has to keep counting for the Wandering Homemaker square as main's plain pot does.
    private static boolean isVanillaPotReplacement(Block block) {
        return (Services.isVersionCluster("minecraft1211") || Services.isVersionCluster("minecraft262")
                || Services.isVersionCluster("minecraft263"))
                && "block.minecraft.decorated_pot".equals(block.getDescriptionId());
    }

    private static final int[][] OFFSETS_1 = {{0, 0}, {1, 0}, {0, 1}, {1, 1}};
    private static final int[][] OFFSETS_2 = {{-1, 0}, {0, 0}, {-1, 1}, {0, 1}};
    private static final int[][] OFFSETS_3 = {{0, -1}, {1, -1}, {0, 0}, {1, 0}};
    private static final int[][] OFFSETS_4 = {{-1, -1}, {0, -1}, {-1, 0}, {0, 0}};
    private static final int[][][] ALL_SQUARES = {OFFSETS_1, OFFSETS_2, OFFSETS_3, OFFSETS_4};

    private static boolean formsSquare(Level level, BlockPos pos, BlockCategory category) {
        if (category == BlockCategory.NONE) return false;

        for (int[][] square : ALL_SQUARES) {
            boolean match = true;
            for (int[] offset : square) {
                BlockPos p = pos.offset(offset[0], 0, offset[1]);
                if (!level.isLoaded(p) || getCategory(level.getBlockState(p).getBlock()) != category) {
                    match = false;
                    break;
                }
            }
            if (match) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasValidSquare(Level level, BlockPos pos) {
        BlockCategory category = getCategory(level.getBlockState(pos).getBlock());
        return category != BlockCategory.NONE && formsSquare(level, pos, category);
    }

    public static void onBlockPlaced(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel) || player == null) {
            return;
        }

        BlockCategory category = getCategory(state.getBlock());
        if (category == BlockCategory.NONE || !formsSquare(level, pos, category)) {
            return;
        }

        CompoundTag data = Services.PLATFORM.getEntityData(player);
        saveSquareLocation(data, serverLevel, pos);

        long currentTime = System.currentTimeMillis();
        long cooldown = Services.PLATFORM.getTagLong(data, "WanderingHomemakerCooldownRealTime", 0L);
        if (currentTime < cooldown) {
            return;
        }

        spawnHomemakerAt(serverLevel, pos, player, data, currentTime);
    }

    public static void tickAutoRespawn(Player player) {
        if (player == null || player.tickCount % 20 != 0) {
            return;
        }
        Level level = Services.PLATFORM.getEntityLevel(player);
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        CompoundTag data = Services.PLATFORM.getEntityData(player);
        String dimKey = Services.PLATFORM.getTagString(data, "WanderingHomemakerSquareDim", "");
        if (dimKey == null || dimKey.isEmpty()) {
            return;
        }
        long currentTime = System.currentTimeMillis();
        long cooldown = Services.PLATFORM.getTagLong(data, "WanderingHomemakerCooldownRealTime", 0L);
        if (currentTime < cooldown) {
            return;
        }
        if (Services.PLATFORM.hasTagUUID(data, "WanderingHomemakerUUID")) {
            UUID oldUuid = Services.PLATFORM.getTagUUID(data, "WanderingHomemakerUUID");
            if (oldUuid != null) {
                for (ServerLevel sl : serverLevel.getServer().getAllLevels()) {
                    Entity oldEntity = sl.getEntity(oldUuid);
                    if (oldEntity != null && oldEntity.isAlive()) {
                        return;
                    }
                }
            }
        }
        if (!serverLevel.dimension().toString().equals(dimKey)) {
            return;
        }
        int sx = Services.PLATFORM.getTagInt(data, "WanderingHomemakerSquareX", 0);
        int sy = Services.PLATFORM.getTagInt(data, "WanderingHomemakerSquareY", Integer.MIN_VALUE);
        int sz = Services.PLATFORM.getTagInt(data, "WanderingHomemakerSquareZ", 0);
        if (sy == Integer.MIN_VALUE) {
            return;
        }
        BlockPos squarePos = new BlockPos(sx, sy, sz);
        // Every square through this block must be readable, or an unloaded neighbour would look like a broken one.
        if (!serverLevel.isLoaded(squarePos.offset(-1, 0, -1)) || !serverLevel.isLoaded(squarePos.offset(-1, 0, 1))
                || !serverLevel.isLoaded(squarePos.offset(1, 0, -1)) || !serverLevel.isLoaded(squarePos.offset(1, 0, 1))) {
            return;
        }
        if (player.distanceToSqr(sx + 0.5D, sy, sz + 0.5D) > 64.0D * 64.0D) {
            return;
        }
        if (!hasValidSquare(serverLevel, squarePos)) {
            clearSquareLocation(data);
            return;
        }
        spawnHomemakerAt(serverLevel, squarePos, player, data, currentTime);
    }

    private static void saveSquareLocation(CompoundTag data, ServerLevel level, BlockPos pos) {
        data.putInt("WanderingHomemakerSquareX", pos.getX());
        data.putInt("WanderingHomemakerSquareY", pos.getY());
        data.putInt("WanderingHomemakerSquareZ", pos.getZ());
        data.putString("WanderingHomemakerSquareDim", level.dimension().toString());
    }

    private static void clearSquareLocation(CompoundTag data) {
        data.remove("WanderingHomemakerSquareX");
        data.remove("WanderingHomemakerSquareY");
        data.remove("WanderingHomemakerSquareZ");
        data.remove("WanderingHomemakerSquareDim");
    }

    /** A loaded spot near the square with two blocks of headroom, or null when none was found. */
    private static net.minecraft.world.phys.Vec3 findSpawnSpot(ServerLevel level, BlockPos pos) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = level.getRandom().nextDouble() * 2.0D * Math.PI;
            double distance = 2.0D + level.getRandom().nextDouble() * 1.0D;
            double x = pos.getX() + 0.5D + Math.cos(angle) * distance;
            double z = pos.getZ() + 0.5D + Math.sin(angle) * distance;
            BlockPos feet = new BlockPos(Mth.floor(x), pos.getY(), Mth.floor(z));
            if (level.hasChunkAt(feet)
                    && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                    && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    && level.getBlockState(feet).getFluidState().isEmpty()
                    && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                    && level.getBlockState(feet.above()).getFluidState().isEmpty()) {
                return new net.minecraft.world.phys.Vec3(x, pos.getY(), z);
            }
        }
        return null;
    }

    private static void spawnHomemakerAt(ServerLevel serverLevel, BlockPos pos, Player player,
                                         CompoundTag data, long currentTime) {
        // Found first, so a failed attempt leaves the current homemaker alone and is retried later.
        net.minecraft.world.phys.Vec3 spot = findSpawnSpot(serverLevel, pos);
        if (spot == null) return;

        if (Services.PLATFORM.hasTagUUID(data, "WanderingHomemakerUUID")) {
            UUID oldUuid = Services.PLATFORM.getTagUUID(data, "WanderingHomemakerUUID");
            if (oldUuid != null) {
                for (ServerLevel sl : serverLevel.getServer().getAllLevels()) {
                    Entity oldEntity = sl.getEntity(oldUuid);
                    if (oldEntity != null && oldEntity.isAlive()) {
                        oldEntity.discard();
                    }
                }
            }
        }

        LocalDate today = LocalDate.now();
        int month = today.getMonthValue();
        int day = today.getDayOfMonth();

        boolean spawnFestive = false;
        if (month == 12) {
            if (day == 24 || day == 25) {
                spawnFestive = serverLevel.getRandom().nextFloat() < 0.99f;
            } else {
                spawnFestive = serverLevel.getRandom().nextFloat() < 0.50f;
            }
        }

        double spawnX = spot.x;
        double spawnY = spot.y;
        double spawnZ = spot.z;

        Entity homemaker = Services.PLATFORM.createWanderingHomemakerEntity(serverLevel, spawnFestive);
        if (homemaker == null) return;
        homemaker.setPos(spawnX, spawnY, spawnZ);
        homemaker.setYRot(serverLevel.getRandom().nextFloat() * 360F);
        if (!serverLevel.addFreshEntity(homemaker)) return;
        Services.PLATFORM.putTagUUID(data, "WanderingHomemakerUUID", homemaker.getUUID());

        BlockPos spawnPos = new BlockPos(Mth.floor(spawnX), Mth.floor(spawnY), Mth.floor(spawnZ));
        Services.PLATFORM.playEvokerPrepareSummon(serverLevel, spawnPos);

        for (int i = 0; i < 20; i++) {
            double px = spawnX + (serverLevel.getRandom().nextDouble() - 0.5D) * 1.5D;
            double py = spawnY + 0.5D + serverLevel.getRandom().nextDouble() * 2.0D;
            double pz = spawnZ + (serverLevel.getRandom().nextDouble() - 0.5D) * 1.5D;
            serverLevel.sendParticles(ParticleTypes.CLOUD, px, py, pz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        long cooldownMinutes = com.kingodogo.buildscape.world.ModGameRules.getHomemakerCooldownMinutes();
        long cooldownEnd = cooldownMinutes > 0 ? (currentTime + cooldownMinutes * 60000L) : 0L;
        data.putLong("WanderingHomemakerCooldownRealTime", cooldownEnd);
        if (player instanceof ServerPlayer serverPlayer) {
            com.kingodogo.buildscape.network.PacketFactory.sendToPlayer(serverPlayer,
                    new com.kingodogo.buildscape.network.SyncHomemakerCooldownPacket(cooldownEnd));
        }
    }
}
