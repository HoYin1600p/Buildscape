package com.kingodogo.buildscape.mixin.client;

import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLanguage.class)
public abstract class ClientLanguageMixin {
    private static final String CREEPER_JAR_BLOCK_KEY = "block.buildscape.classic_creeper_jar";
    private static final String CREEPER_JAR_ITEM_KEY = "item.buildscape.classic_creeper_jar";
    private static final String CREEPER_JAR_NAME = "Classic Creeper Jar";

    @Inject(method = "getOrDefault", at = @At("RETURN"), cancellable = true)
    private void buildscape$classicCreeperJarName(String key, String defaultValue, CallbackInfoReturnable<String> cir) {
        if ((CREEPER_JAR_BLOCK_KEY.equals(key) || CREEPER_JAR_ITEM_KEY.equals(key))
                && defaultValue.equals(cir.getReturnValue())) {
            cir.setReturnValue(CREEPER_JAR_NAME);
        }
    }

    @Inject(method = "has", at = @At("RETURN"), cancellable = true)
    private void buildscape$hasClassicCreeperJarName(String key, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && (CREEPER_JAR_BLOCK_KEY.equals(key) || CREEPER_JAR_ITEM_KEY.equals(key))) {
            cir.setReturnValue(true);
        }
    }
}
