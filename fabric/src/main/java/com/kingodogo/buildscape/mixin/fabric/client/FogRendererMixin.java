package com.kingodogo.buildscape.mixin.fabric.client;

import com.kingodogo.buildscape.adapter.ExperienceFluids;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogParameters;
import net.minecraft.client.renderer.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    private static boolean buildscape$isExperience(Camera camera) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && ExperienceFluids.still().isSame(
                mc.level.getFluidState(camera.getBlockPosition()).getType());
    }

    @Inject(method = "computeFogColor", at = @At("RETURN"), cancellable = true)
    private static void buildscape$fluidColor(Camera camera, float partialTick, ClientLevel level,
            int renderDistance, float bossFog, CallbackInfoReturnable<Vector4f> cir) {
        if (!buildscape$isExperience(camera)) return;
        cir.setReturnValue(new Vector4f(0.3F, 0.9F, 0.1F, 1.0F));
    }

    @Inject(method = "setupFog", at = @At("RETURN"), cancellable = true)
    private static void buildscape$fluidDistance(Camera camera, FogRenderer.FogMode mode,
            Vector4f fogColor, float distance, boolean thickFog, float partialTick,
            CallbackInfoReturnable<FogParameters> cir) {
        if (!buildscape$isExperience(camera)) return;
        cir.setReturnValue(new FogParameters(0.5F, 12.0F, FogShape.SPHERE, 0.3F, 0.9F, 0.1F, 1.0F));
    }
}
