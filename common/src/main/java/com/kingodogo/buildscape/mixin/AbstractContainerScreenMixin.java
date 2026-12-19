package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.MixinFactory;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.kingodogo.buildscape.util.GhostFilterMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Inject(method = "init", at = @At("TAIL"))
    protected void buildscape$initStonecutterCutAll(CallbackInfo ci) {
        if ((Object) this instanceof StonecutterScreen screen) {
            MixinFactory.addStonecutterCutAllButton(screen, this.leftPos + 142, this.topPos + 10, screen.getMenu());
        }
    }

    @Inject(method = "extractSlots(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"))
    private void renderFilterPlaceholder(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        var menu = screen.getMenu();
        if (menu == null) return;
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) this.leftPos, (float) this.topPos);
        try {
            for (Slot slot : menu.slots) {
                if (slot.isActive()) {
                    MixinFactory.renderFilterPlaceholder(menu, slot, graphics);
                }
            }
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
