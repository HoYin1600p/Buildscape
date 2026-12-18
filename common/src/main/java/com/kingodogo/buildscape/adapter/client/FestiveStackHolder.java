package com.kingodogo.buildscape.adapter.client;

import net.minecraft.world.item.ItemStack;

/** Added to ItemStackRenderState so its render call knows which stack it shows (1.21.4 states hold no stack). */
public interface FestiveStackHolder {
    ItemStack buildscape$getFestiveStack();

    void buildscape$setFestiveStack(ItemStack stack);
}
