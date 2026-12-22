package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.ClientMixinHooks;
import com.kingodogo.buildscape.mixinsupport.MixinFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.List;

/** Item tooltips are scheduled by the graphics extractor and SlotWidget in 26.4. */
@Mixin(value = GuiGraphicsExtractor.class, priority = 900)
public abstract class ScreenMixin {
    @Unique private ItemStack buildscape$currentHoverStack = ItemStack.EMPTY;

    @Dynamic
    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void buildscape$captureStack(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        buildscape$currentHoverStack = stack;
    }

    @Dynamic
    @Redirect(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;getTooltipFromItem(Lnet/minecraft/client/Minecraft;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"))
    private List<Component> buildscape$tooltipText(Minecraft minecraft, ItemStack stack) {
        return MixinFactory.get().prepareCustomTooltipText(stack, Screen.getTooltipFromItem(minecraft, stack));
    }

    @Dynamic
    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;II)V", at = @At("HEAD"))
    private void buildscape$captureStackPositioned(Font font, ItemStack stack, ClientTooltipPositioner positioner, int x, int y, CallbackInfo ci) {
        buildscape$currentHoverStack = stack;
    }

    @Dynamic
    @Redirect(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;getTooltipFromItem(Lnet/minecraft/client/Minecraft;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"))
    private List<Component> buildscape$tooltipTextPositioned(Minecraft minecraft, ItemStack stack) {
        return MixinFactory.get().prepareCustomTooltipText(stack, Screen.getTooltipFromItem(minecraft, stack));
    }

    @Dynamic
    @ModifyVariable(method = "setTooltipForNextFrameInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;ZI)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private List<ClientTooltipComponent> buildscape$attachPreview(List<ClientTooltipComponent> components) {
        ItemStack active = !buildscape$currentHoverStack.isEmpty() ? buildscape$currentHoverStack : ClientMixinHooks.peekHoveredSlotStack();
        return ClientMixinHooks.attachCustomScreenTooltip((Object) this, components, active, Minecraft.getInstance().font);
    }

    @Dynamic
    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("RETURN"))
    private void buildscape$clearStack(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        buildscape$currentHoverStack = ItemStack.EMPTY;
    }

    @Dynamic
    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;II)V", at = @At("RETURN"))
    private void buildscape$clearStackPositioned(Font font, ItemStack stack, ClientTooltipPositioner positioner, int x, int y, CallbackInfo ci) {
        buildscape$currentHoverStack = ItemStack.EMPTY;
    }
}
