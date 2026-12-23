package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.IcicleBlockStateMigration;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wraps {@link BlockState#CODEC} to migrate legacy {@code buildscape:icicle[sideless=true]} chunk palette entries. */
@Mixin(BlockState.class)
public abstract class BlockStateCodecMixin {
    @Shadow
    @Final
    @Mutable
    public static Codec<BlockState> CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void buildscape$wrapBlockStateCodec(CallbackInfo ci) {
        CODEC = IcicleBlockStateMigration.wrapCodec(CODEC);
    }
}
