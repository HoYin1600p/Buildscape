package com.kingodogo.buildscape.mixin.fabric;

import com.kingodogo.buildscape.util.BeaconScanContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge and NeoForge ask each scanned block for its beam colour; Fabric has no such hook, so the scan's colour lookup is
 * redirected here. BuildScape's colouring blocks implement BeaconBeamBlock so the scan reaches that lookup, and
 * {@link BeaconScanContext#beamColor} supplies their real colour (and tinted blocking).
 */
@Mixin(BeaconBlockEntity.class)
public abstract class BeaconBlockEntityColorMixin {
    private static final ThreadLocal<Level> buildscape$scanLevel = new ThreadLocal<>();
    private static final ThreadLocal<BlockPos> buildscape$scanPos = new ThreadLocal<>();

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState buildscape$trackScannedBlock(Level level, BlockPos pos) {
        buildscape$scanLevel.set(level);
        buildscape$scanPos.set(pos);
        return level.getBlockState(pos);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/BeaconBeamBlock;getColor()I"))
    private static int buildscape$beamColor(BeaconBeamBlock block) {
        Level level = buildscape$scanLevel.get();
        BlockPos pos = buildscape$scanPos.get();
        BeaconBlockEntity beacon = BeaconScanContext.activeBeacon();
        if (level != null && pos != null && beacon != null) {
            Integer rgb = BeaconScanContext.beamColor(level.getBlockState(pos), level, pos, beacon.getBlockPos());
            if (rgb != null) return 0xFF000000 | rgb;
        }
        return block.getColor();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private static void buildscape$resetScanContextAtHead(Level level, BlockPos pos, BlockState state,
                                                          BeaconBlockEntity beacon, CallbackInfo ci) {
        buildscape$scanLevel.remove();
        buildscape$scanPos.remove();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private static void buildscape$clearScanContext(Level level, BlockPos pos, BlockState state,
                                                    BeaconBlockEntity beacon, CallbackInfo ci) {
        buildscape$scanLevel.remove();
        buildscape$scanPos.remove();
    }
}
