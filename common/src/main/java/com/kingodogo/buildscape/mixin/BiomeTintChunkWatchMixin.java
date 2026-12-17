package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.biome.BiomeTintSync;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.20.2 moved chunk sending to PlayerChunkSender; ChunkMap now only marks a chunk as pending for a player. */
@Mixin(ChunkMap.class)
abstract class BiomeTintChunkWatchMixin {
    @Inject(method = "markChunkPendingToSend(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/chunk/LevelChunk;)V",
            at = @At("TAIL"))
    private static void buildscape$sendBiomeTints(ServerPlayer player, LevelChunk chunk, CallbackInfo ci) {
        if (Services.PLATFORM.getEntityLevel(player) instanceof ServerLevel level) {
            BiomeTintSync.sendChunk(level, player, chunk.getPos().getMinBlockX() >> 4,
                    chunk.getPos().getMinBlockZ() >> 4);
        }
    }
}
