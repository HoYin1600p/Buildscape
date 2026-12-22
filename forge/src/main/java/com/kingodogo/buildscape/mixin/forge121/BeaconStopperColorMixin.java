package com.kingodogo.buildscape.mixin.forge121;

import com.kingodogo.buildscape.util.BeaconBeamStoppers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BeaconBlockEntity.class)
abstract class BeaconStopperColorMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/level/block/state/BlockState;getBeaconColorMultiplier(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)I"))
    private static int buildscape$stopperColor(BlockState state, LevelReader level, BlockPos pos, BlockPos beaconPos) {
        if (BeaconBeamStoppers.isStopper(state)) return -1;
        Integer beam = com.kingodogo.buildscape.util.BeaconScanContext.beamColor(state, level, pos, beaconPos);
        if (beam != null) {
            int argb = 0xFF000000 | beam;
            return argb == -1 ? 0xFFF9FFFE : argb;
        }
        return state.getBeaconColorMultiplier(level, pos, beaconPos);
    }
}
