package com.kingodogo.buildscape.config;

import com.kingodogo.buildscape.block.PillarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
public class PillarResetHandler {
    private static ServerLevel findLevel(MinecraftServer server, String dimension) {
        for (ServerLevel level : server.getAllLevels()) {
            if (com.kingodogo.buildscape.platform.Services.PLATFORM.getDimensionId(level).toString().equals(dimension)) {
                return level;
            }
        }
        return null;
    }

    /** Resets this pillar and every part stacked with it. */
    static void resetStack(PillarBlockEntity pillar) {
        net.minecraft.world.level.Level level = pillar.getLevel();
        if (level == null || !PillarBlockEntity.isStackablePillar(pillar.getBlockState().getBlock())) {
            pillar.resetToDefaultAppearance();
            return;
        }
        BlockPos current = pillar.findStackBottom();
        int resetCount = 0;

        int maxParts = Math.max(256, level.getHeight());
        while (PillarBlockEntity.isStackablePillar(level.getBlockState(current).getBlock())) {
            BlockEntity be = level.getBlockEntity(current);
            if (be instanceof PillarBlockEntity pillarBE) {
                pillarBE.resetToDefaultAppearance();
                resetCount++;
            }
            current = current.above();
            if (resetCount > maxParts) {
                break;
            }
        }
    }
    public static void resetPillarFromData(MinecraftServer server, PillarIdManager.PillarData data) {
        if (server == null || data == null || data.dimension == null) {
            return;
        }

        // Captured now: a replacement pillar may occupy the position by the time the task runs.
        String expectedId = data.id;
        String dimension = data.dimension;
        BlockPos pos = data.getBlockPos();
        server.execute(() -> {
            ServerLevel level = findLevel(server, dimension);
            if (level == null) {
                return;
            }
            if (!level.isLoaded(pos)) {
                PillarIdManager.get().deferPillarReset(data);
                return;
            }
            if (level.getBlockEntity(pos) instanceof PillarBlockEntity bottomBE
                    && (expectedId == null || expectedId.isEmpty()
                    ? bottomBE.getPillarId() == null || bottomBE.getPillarId().equals(expectedId)
                    : expectedId.equals(bottomBE.getPillarId()) || expectedId.equals(bottomBE.getStackPillarId()))) {
                resetStack(bottomBE);
            }
        });
    }

    public static void resetPillarFromData(PillarIdManager.PillarData data) {
        resetPillarFromData(PillarIdManager.getCurrentServer(), data);
    }
}
