package com.kingodogo.buildscape.adapter.client;

import com.kingodogo.buildscape.adapter.fluid.ExperienceFluids;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import org.joml.Vector4f;

/** Shared reference fog values, also callable from the Fabric fog extraction hook. */
public final class ExperienceFluidFog {
    private ExperienceFluidFog() {}

    public static boolean isExperienceFluid(Camera camera, ClientLevel level) {
        if (camera == null || level == null) return false;
        var pos = camera.blockPosition();
        var fluidState = level.getFluidState(pos);
        var fluid = fluidState.getType();
        if (fluid != ExperienceFluids.still() && fluid != ExperienceFluids.flowing()) return false;
        return camera.position().y < pos.getY() + fluidState.getHeightForCamera(level, pos);
    }

    public static void color(Vector4f color) { color.set(0.3F, 0.9F, 0.1F, 1.0F); }

    public static void distances(FogData fog) {
        fog.environmentalStart = 0.5F;
        fog.environmentalEnd = 12.0F;
    }

    /** Apply after vanilla extraction, before FogRenderer uploads the fog buffer. */
    public static void apply(Camera camera, ClientLevel level, FogData fog) {
        if (!isExperienceFluid(camera, level)) return;
        color(fog.color);
        distances(fog);
    }
}
