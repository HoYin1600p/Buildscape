package com.kingodogo.buildscape.rewards;

import com.kingodogo.buildscape.block.StarBlock;
import com.kingodogo.buildscape.block.StarShape;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Reads {@link StarBlock#SHAPE} from an {@link ItemStack} across both legacy NBT {@code BlockStateTag}
 * and modern {@code DataComponents.BLOCK_STATE}.
 */
public final class StarShapeItemHelper {

    private StarShapeItemHelper() {}

    public static StarShape getStarItemShape(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;

        // 1.18.2 - 1.20.4 BlockStateTag
        try {
            Method getTag = stack.getClass().getMethod("getTag");
            Object tagObj = getTag.invoke(stack);
            if (tagObj instanceof CompoundTag tag && tag.contains("BlockStateTag")) {
                CompoundTag bsTag = Services.PLATFORM.getTagCompound(tag, "BlockStateTag");
                if (bsTag != null) {
                    String raw = Services.PLATFORM.getTagString(bsTag, "shape", null);
                    if (raw != null && !raw.isEmpty()) {
                        return StarShape.fromId(raw);
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        // 1.20.6+ DataComponents.BLOCK_STATE
        try {
            Class<?> dataComponentsClass = Class.forName("net.minecraft.core.component.DataComponents");
            Field blockStateField = dataComponentsClass.getField("BLOCK_STATE");
            Object componentType = blockStateField.get(null);
            Method getMethod = stack.getClass().getMethod("get", Class.forName("net.minecraft.core.component.DataComponentType"));
            Object props = getMethod.invoke(stack, componentType);
            if (props != null) {
                Method propGet = props.getClass().getMethod("get", Class.forName("net.minecraft.world.level.block.state.properties.Property"));
                Object val = propGet.invoke(props, StarBlock.SHAPE);
                if (val instanceof StarShape shape) {
                    return shape;
                }
            }
        } catch (Throwable ignored) {
        }

        return null;
    }

    public static void setStarItemShape(ItemStack stack, StarShape shape) {
        if (stack == null || stack.isEmpty() || shape == null || shape == StarShape.CLASSIC) return;

        // 1.20.6+ DataComponents.BLOCK_STATE
        try {
            Class<?> dataComponentsClass = Class.forName("net.minecraft.core.component.DataComponents");
            Class<?> componentTypeClass = Class.forName("net.minecraft.core.component.DataComponentType");
            Class<?> blockStatePropsClass = Class.forName("net.minecraft.world.item.component.BlockItemStateProperties");
            Class<?> propertyClass = Class.forName("net.minecraft.world.level.block.state.properties.Property");

            Object componentType = dataComponentsClass.getField("BLOCK_STATE").get(null);
            Method getMethod = stack.getClass().getMethod("get", componentTypeClass);
            Object props = getMethod.invoke(stack, componentType);
            if (props == null) {
                props = blockStatePropsClass.getField("EMPTY").get(null);
            }
            Method withMethod = blockStatePropsClass.getMethod("with", propertyClass, Comparable.class);
            Object updatedProps = withMethod.invoke(props, StarBlock.SHAPE, shape);
            Method setMethod = stack.getClass().getMethod("set", componentTypeClass, Object.class);
            setMethod.invoke(stack, componentType, updatedProps);
            return;
        } catch (Throwable ignored) {
        }

        // 1.18.2 - 1.20.4 BlockStateTag
        try {
            Method getOrCreateTag = stack.getClass().getMethod("getOrCreateTag");
            Object tagObj = getOrCreateTag.invoke(stack);
            if (tagObj instanceof CompoundTag tag) {
                CompoundTag bsTag = Services.PLATFORM.getTagCompound(tag, "BlockStateTag");
                if (bsTag == null) {
                    bsTag = new CompoundTag();
                }
                bsTag.putString("shape", shape.getSerializedName());
                tag.put("BlockStateTag", bsTag);
            }
        } catch (Throwable ignored) {
        }
    }
}
