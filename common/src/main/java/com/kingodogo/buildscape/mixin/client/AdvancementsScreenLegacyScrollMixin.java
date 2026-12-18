package com.kingodogo.buildscape.mixin.client;

import com.kingodogo.buildscape.client.ClientAdvancementEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Advancement-screen scroll panning for Minecraft 1.20.1, where the screen only inherits the three-argument
 * {@code mouseScrolled(DDD)Z}; the four-argument form that {@link AdvancementsScreenMixin} injects into exists from
 * 1.20.2. Register this class only in the 1.20.1 mixin config (it adds an override, it is not an injection).
 *
 * <p>The mixin extends {@link Screen} so the added method is a real {@code @Override} of
 * {@code GuiEventListener.mouseScrolled}: the remapper then renames it to the intermediary/SRG name together with
 * the vanilla method, which a plain unannotated method on an {@code Object}-based mixin would not get.
 */
@Mixin(AdvancementsScreen.class)
public abstract class AdvancementsScreenLegacyScrollMixin extends Screen {
    @Shadow private AdvancementTab selectedTab;

    protected AdvancementsScreenLegacyScrollMixin(Component title) {
        super(title);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (selectedTab == null) {
            return super.mouseScrolled(mouseX, mouseY, delta);
        }
        ClientAdvancementEvents.pan(selectedTab, 0.0D, delta);
        return true;
    }
}
