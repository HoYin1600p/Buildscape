package com.kingodogo.buildscape.mixin.client;

import com.kingodogo.buildscape.adapter.client.FireworkStarterAccess;
import com.kingodogo.buildscape.mixinsupport.FireworkContext;
import com.kingodogo.buildscape.mixinsupport.FireworkSparkAccess;
import com.kingodogo.buildscape.mixinsupport.MixinFactory;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.particle.FireworkParticles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft 1.20.1-1.20.4 particle helpers take int[] colors; the shared bridge passes IntList, so convert here. */
@Mixin(FireworkParticles.Starter.class)
public abstract class FireworkStarterEffectsMixin implements FireworkSparkAccess, FireworkStarterAccess {
    @Shadow private int life;

    @Override public int buildscape$life() { return life; }

    @Inject(method = "<init>(Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDDLnet/minecraft/client/particle/ParticleEngine;Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At("RETURN"))
    private void buildscape$rememberRocket(CallbackInfo ci) {
        FireworkContext.remember(this);
    }

    @Override
    public void buildscape$spawnSpark(double x, double y, double z, double vx, double vy, double vz,
                                      IntList colors, IntList fades, boolean trail, boolean flicker) {
        buildscape$createParticle(x, y, z, vx, vy, vz, colors.toIntArray(), fades.toIntArray(), trail, flicker);
    }

    @Invoker("createParticle")
    public abstract void buildscape$createParticle(double x, double y, double z, double vx, double vy, double vz,
                                                   int[] colors, int[] fades, boolean trail, boolean flicker);

    @Invoker("createParticleBall")
    public abstract void buildscape$vanillaBall(double speed, int size, int[] colors, int[] fades,
                                               boolean trail, boolean flicker);

    @Redirect(method = "tick()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/particle/FireworkParticles$Starter;createParticleBall(DI[I[IZZ)V"))
    private void buildscape$customBurst(FireworkParticles.Starter starter, double speed, int size,
                                        int[] colors, int[] fades, boolean trail, boolean flicker) {
        if (!MixinFactory.get().renderCustomFireworkExplosion(starter, new IntArrayList(colors), new IntArrayList(fades), trail, flicker)) {
            buildscape$vanillaBall(speed, size, colors, fades, trail, flicker);
        }
    }
}
