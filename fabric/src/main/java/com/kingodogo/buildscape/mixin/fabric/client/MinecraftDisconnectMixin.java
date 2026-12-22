package com.kingodogo.buildscape.mixin.fabric.client;

import com.kingodogo.buildscape.adapter.client.HazeBushParticleHandler;
import com.kingodogo.buildscape.client.ClientEvents;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftDisconnectMixin {
    // disconnect drops queued tasks, which can discard the cleanup scheduled by the networking event.
    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("TAIL"))
    private void buildscape$afterDisconnect(CallbackInfo ci) {
        ClientEvents.onClientDisconnect();
        HazeBushParticleHandler.clear();
    }
}
