package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.ClientMixinHooks;
import com.kingodogo.buildscape.mixinsupport.MixinFactory;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Shadow
    protected Slot hoveredSlot;

    @Shadow
    protected abstract List<Component> getTooltipFromContainerItem(ItemStack stack);

    @Inject(method = "init", at = @At("TAIL"))
    protected void buildscape$initStonecutterCutAll(CallbackInfo ci) {
        if ((Object) this instanceof StonecutterScreen screen) {
            MixinFactory.addStonecutterCutAllButton(screen, this.leftPos + 142, this.topPos + 10, screen.getMenu());
        }
    }

    @Inject(method = "extractSlot(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/inventory/Slot;II)V", at = @At("TAIL"))
    private void renderFilterPlaceholder(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        MixinFactory.renderFilterPlaceholder(screen.getMenu(), slot, graphics);
    }

    @Redirect(
            method = "extractTooltip(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;getTooltipFromContainerItem(Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"))
    private List<Component> buildscape$containerTooltipText(AbstractContainerScreen<?> screen, ItemStack stack) {
        List<Component> lines = this.getTooltipFromContainerItem(stack);
        if (stack == null || stack.isEmpty() || lines == null) {
            return lines;
        }
        return MixinFactory.get().prepareCustomTooltipText(stack, lines);
    }

    @Inject(method = "extractTooltip(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V", at = @At("HEAD"))
    private void buildscape$beginContainerTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        Slot slot = this.hoveredSlot;
        ClientMixinHooks.setHoveredSlotStack(slot != null && slot.hasItem() ? slot.getItem() : ItemStack.EMPTY);
    }

    @Inject(method = "extractTooltip(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V", at = @At("RETURN"))
    private void buildscape$endContainerTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        ClientMixinHooks.setHoveredSlotStack(ItemStack.EMPTY);
    }
}
