package com.kingodogo.buildscape.mixin.client;

import com.kingodogo.buildscape.adapter.client.HollowLogRenderer;
import com.kingodogo.buildscape.client.ClientEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftDisconnectMixin {
    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("TAIL"))
    private void buildscape$afterDisconnect(Screen screen, boolean keepResourcePacks, boolean stopSound, CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.isSameThread()) {
            ClientEvents.onClientDisconnect();
            HollowLogRenderer.clearFailedRenderCache();
            com.kingodogo.buildscape.client.particle.HazeBushParticleHandler.clear();
            com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.clearInputRenderState();
        } else {
            mc.execute(() -> {
                ClientEvents.onClientDisconnect();
                HollowLogRenderer.clearFailedRenderCache();
                com.kingodogo.buildscape.client.particle.HazeBushParticleHandler.clear();
                com.kingodogo.buildscape.adapter.client.ClientPlatformHooks.clearInputRenderState();
            });
        }
    }
}
