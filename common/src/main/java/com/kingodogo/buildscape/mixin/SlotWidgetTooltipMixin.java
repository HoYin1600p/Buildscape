package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.MixinFactory;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Applies custom tag tooltips and Shift-preview hints to item SlotWidget tooltips (including Creative inventory) in 26.4. */
@Mixin(Tooltip.class)
public abstract class SlotWidgetTooltipMixin {
    @Unique
    private static final ThreadLocal<Boolean> BUILDSCAPE$PREPARING_TOOLTIP = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(
            method = "createForItem(Ljava/util/List;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/client/gui/components/Tooltip;",
            at = @At("HEAD"),
            cancellable = true)
    private static void buildscape$prepareItemTooltip(List<Component> lines, ItemStack stack, CallbackInfoReturnable<Tooltip> cir) {
        if (Boolean.TRUE.equals(BUILDSCAPE$PREPARING_TOOLTIP.get()) || stack == null || stack.isEmpty()) {
            return;
        }
        List<Component> updated = MixinFactory.get().prepareCustomTooltipText(stack, lines);
        if (updated != lines) {
            BUILDSCAPE$PREPARING_TOOLTIP.set(Boolean.TRUE);
            try {
                cir.setReturnValue(Tooltip.createForItem(updated, stack));
            } finally {
                BUILDSCAPE$PREPARING_TOOLTIP.set(Boolean.FALSE);
            }
        }
    }
}
