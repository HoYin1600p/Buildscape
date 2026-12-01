package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.block.StringLightShape;
import com.kingodogo.buildscape.util.ComponentHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

import java.util.function.Consumer;

/**
 * Shape template item that can be crafted with any {@link SawItem} to lock its applied shape.
 */
public class SawShapeTemplateItem extends Item {

    private final StringLightShape shape;

    public SawShapeTemplateItem(StringLightShape shape, Properties properties) {
        super(properties);
        this.shape = shape;
    }

    public StringLightShape getShape() {
        return shape;
    }

    public void appendTemplateTooltip(Consumer<Component> tooltip) {
        tooltip.accept(ComponentHelper.literal("Shape: " + shape.getDisplayName()).withStyle(ChatFormatting.AQUA));
        tooltip.accept(ComponentHelper.literal("Craft with any Saw to apply this shape directly").withStyle(ChatFormatting.GRAY));
    }
}
