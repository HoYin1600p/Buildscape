package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.FestiveStackHolder;
import net.minecraft.client.renderer.entity.state.ThrownTridentRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Keeps the thrown trident's stack on its render state, which 1.21.2+ reduces to the foil flag. */
@Mixin(ThrownTridentRenderState.class)
public abstract class ThrownTridentRenderStateMixin implements FestiveStackHolder {
    @Unique
    private ItemStack buildscape$festiveStack = ItemStack.EMPTY;

    @Override
    public ItemStack buildscape$getFestiveStack() {
        return buildscape$festiveStack;
    }

    @Override
    public void buildscape$setFestiveStack(ItemStack stack) {
        buildscape$festiveStack = stack == null ? ItemStack.EMPTY : stack;
    }
}
