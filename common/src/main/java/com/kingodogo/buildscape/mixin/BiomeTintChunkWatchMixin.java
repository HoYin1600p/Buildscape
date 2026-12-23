package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.biome.BiomeTintSync;
import com.kingodogo.buildscape.cosmetic.sign.SignFrameAttachment;
import com.kingodogo.buildscape.cosmetic.sign.SignFrameType;
import com.kingodogo.buildscape.data.PersistentDataPeek;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.SyncSignFramePacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerChunkSender.class)
abstract class BiomeTintChunkWatchMixin {
    @Inject(method = "sendChunk", at = @At("TAIL"))
    private static void buildscape$sendBiomeTints(ServerGamePacketListenerImpl connection,
            ServerLevel level, LevelChunk chunk, CallbackInfo ci) {
        BiomeTintSync.sendChunk(level, connection.player, chunk.getPos().getMinBlockX() >> 4,
                chunk.getPos().getMinBlockZ() >> 4);
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            if (!(be instanceof SignBlockEntity sign) || !SignFrameAttachment.isValidSign(sign.getBlockState(), sign)) {
                continue;
            }
            CompoundTag data = PersistentDataPeek.peek(sign);
            if (data == null || !data.contains(SignFrameAttachment.NBT_KEY)) {
                continue;
            }
            SignFrameType frame = SignFrameType.fromId(data.getStringOr(SignFrameAttachment.NBT_KEY, ""));
            if (frame != SignFrameType.NONE) {
                PacketFactory.sendToPlayer(connection.player, new SyncSignFramePacket(sign.getBlockPos(), frame.getId()));
            }
        }
    }
}
