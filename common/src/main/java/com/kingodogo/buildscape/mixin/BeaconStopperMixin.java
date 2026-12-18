package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.util.BeaconBeamHeightAccessor;
import com.kingodogo.buildscape.util.BeaconBeamScanState;
import com.kingodogo.buildscape.util.BeaconBeamStoppers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import java.util.List;

/**
 * Stopper blocks end the beam. Their colour is handled by the loader mixins: Fabric redirects the scan's getBlock,
 * Forge and NeoForge their getBeaconColorMultiplier hook (their tick never calls getBlock).
 */
@Mixin(BeaconBlockEntity.class)
abstract class BeaconStopperMixin {
    // 1.21.2+ dropped the level and position from getLightBlock; the scanned block sits one above lastCheckY.
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getLightBlock()I"))
    private static int buildscape$stopperLight(BlockState state, Level level, BlockPos beaconPos,
            BlockState beaconState, BeaconBlockEntity beacon) {
        if (BeaconBeamStoppers.isStopper(state)) {
            int scanY = ((BeaconBlockEntityAccessor) beacon).getLastCheckY() + 1;
            ((BeaconBeamHeightAccessor) beacon).buildscape$markBeamBlocked(scanY - beaconPos.getY());
            return 15;
        }
        return state.getLightBlock();
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private static boolean buildscape$stopperOverridesBedrock(BlockState state, Block block) {
        return !BeaconBeamStoppers.isStopper(state) && state.is(block);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V", remap = false))
    private static void buildscape$keepStoppedSections(List<?> sections,
            Level level, BlockPos pos, BlockState state, BeaconBlockEntity beacon) {
        if (((BeaconBeamHeightAccessor) beacon).buildscape$getPendingBeamHeight() >= BeaconBeamScanState.UNLIMITED) sections.clear();
    }
}
