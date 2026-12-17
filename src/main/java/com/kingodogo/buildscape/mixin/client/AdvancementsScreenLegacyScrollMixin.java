package com.kingodogo.buildscape.mixin.client;

import com.kingodogo.buildscape.client.ClientAdvancementEvents;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Advancement-screen scroll panning for Minecraft 1.20.1, where the screen only inherits the three-argument
 * {@code mouseScrolled(DDD)Z}; the four-argument form that {@link AdvancementsScreenMixin} injects into exists from
 * 1.20.2. Register this class only in the 1.20.1 mixin config (it adds a method, it is not an injection).
 */
@Mixin(AdvancementsScreen.class)
public abstract class AdvancementsScreenLegacyScrollMixin {
    @Shadow private AdvancementTab selectedTab;

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        ClientAdvancementEvents.pan(selectedTab, 0.0D, delta);
        return true;
    }
}
