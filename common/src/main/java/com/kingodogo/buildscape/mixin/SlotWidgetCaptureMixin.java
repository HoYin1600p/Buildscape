package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.ClientMixinHooks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tracks the hovered container slot stack while SlotWidget updates and submits its tooltip in 26.4. */
@Mixin(SlotWidget.class)
public abstract class SlotWidgetCaptureMixin {
    @Shadow
    public abstract Slot slot();

    @Inject(method = "extractTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("HEAD"))
    private void buildscape$beginSlotTooltip(GuiGraphicsExtractor extractor, CallbackInfo ci) {
        Slot s = this.slot();
        ClientMixinHooks.setHoveredSlotStack(s != null && s.hasItem() ? s.getItem() : ItemStack.EMPTY);
    }

    @Inject(method = "extractTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("RETURN"))
    private void buildscape$endSlotTooltip(GuiGraphicsExtractor extractor, CallbackInfo ci) {
        ClientMixinHooks.setHoveredSlotStack(ItemStack.EMPTY);
    }
}
