package com.kingodogo.buildscape.item;

import com.kingodogo.buildscape.block.StarShape;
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
    private final StarShape starShape;

    public SawShapeTemplateItem(StringLightShape shape, Properties properties) {
        super(properties);
        this.shape = shape;
        this.starShape = null;
    }

    public SawShapeTemplateItem(StarShape starShape, Properties properties) {
        super(properties);
        this.shape = null;
        this.starShape = starShape;
    }

    public StringLightShape getShape() {
        return shape;
    }

    public StarShape getStarShape() {
        return starShape;
    }

    public void appendTemplateTooltip(Consumer<Component> tooltip) {
        if (starShape != null) {
            tooltip.accept(ComponentHelper.literal("Star Shape: " + starShape.getDisplayName()).withStyle(ChatFormatting.AQUA));
            tooltip.accept(ComponentHelper.literal("Craft with any Saw to apply this star shape directly").withStyle(ChatFormatting.GRAY));
        } else if (shape != null) {
            tooltip.accept(ComponentHelper.literal("Shape: " + shape.getDisplayName()).withStyle(ChatFormatting.AQUA));
            tooltip.accept(ComponentHelper.literal("Craft with any Saw to apply this shape directly").withStyle(ChatFormatting.GRAY));
        }
    }
}
