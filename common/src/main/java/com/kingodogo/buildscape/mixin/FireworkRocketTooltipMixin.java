package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.firework.CustomFireworkShapeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Consumer;

@Mixin(Fireworks.class)
public abstract class FireworkRocketTooltipMixin {

    @Shadow @Final private int flightDuration;
    @Shadow @Final private List<FireworkExplosion> explosions;

    @Inject(method = "addToTooltip(Lnet/minecraft/world/item/Item$TooltipContext;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;Lnet/minecraft/core/component/DataComponentGetter;)V",
            at = @At("HEAD"), cancellable = true)
    private void buildscape$customRocketTooltip(Item.TooltipContext context, Consumer<Component> tooltip,
            TooltipFlag flags, DataComponentGetter components, CallbackInfo ci) {
        CustomData customData = components.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return;
        }
        CompoundTag fireworksTag = customData.copyTag().getCompound("Fireworks").orElse(null);
        if (fireworksTag == null) {
            return;
        }
        ListTag customExplosions = fireworksTag.getList("Explosions").orElse(null);
        if (customExplosions == null || customExplosions.isEmpty()) {
            return;
        }
        boolean hasCustomShape = false;
        for (int i = 0; i < customExplosions.size(); i++) {
            byte type = customExplosions.getCompound(i).map(tag -> tag.getByteOr("Type", (byte) 0)).orElse((byte) 0);
            if (CustomFireworkShapeRegistry.isCustomShape(type)) {
                hasCustomShape = true;
                break;
            }
        }
        if (!hasCustomShape) {
            return;
        }

        if (this.flightDuration > 0) {
            tooltip.accept(Component.translatable("item.minecraft.firework_rocket.flight")
                    .append(CommonComponents.SPACE)
                    .append(String.valueOf(this.flightDuration))
                    .withStyle(ChatFormatting.GRAY));
        }

        FireworkExplosion prevExplosion = null;
        byte prevCustomType = 0;
        int count = 0;
        for (int i = 0; i < this.explosions.size(); i++) {
            FireworkExplosion current = this.explosions.get(i);
            byte currentCustomType = i < customExplosions.size()
                    ? customExplosions.getCompound(i).map(tag -> tag.getByteOr("Type", (byte) 0)).orElse((byte) 0)
                    : 0;
            if (!CustomFireworkShapeRegistry.isCustomShape(currentCustomType)) {
                currentCustomType = 0;
            }
            if (prevExplosion == null) {
                prevExplosion = current;
                prevCustomType = currentCustomType;
                count = 1;
            } else if (prevCustomType == currentCustomType && prevExplosion.equals(current)) {
                count++;
            } else {
                addCustomExplosionTooltip(tooltip, prevExplosion, prevCustomType, count);
                prevExplosion = current;
                prevCustomType = currentCustomType;
                count = 1;
            }
        }
        if (prevExplosion != null) {
            addCustomExplosionTooltip(tooltip, prevExplosion, prevCustomType, count);
        }
        ci.cancel();
    }

    private static void addCustomExplosionTooltip(Consumer<Component> tooltip, FireworkExplosion explosion, byte customType, int count) {
        Component shapeName = CustomFireworkShapeRegistry.isCustomShape(customType)
                ? Component.translatable(customShapeTranslationKey(customType))
                : explosion.shape().getName();
        if (count == 1) {
            tooltip.accept(Component.translatable("item.minecraft.firework_rocket.single_star", shapeName)
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.accept(Component.translatable("item.minecraft.firework_rocket.multiple_stars", count, shapeName)
                    .withStyle(ChatFormatting.GRAY));
        }
        explosion.addAdditionalTooltip(line -> tooltip.accept(Component.literal("  ").append(line)));
    }

    private static String customShapeTranslationKey(byte type) {
        return switch (type) {
            case CustomFireworkShapeRegistry.CAKE_ID -> "item.minecraft.firework_star.shape.cake";
            case CustomFireworkShapeRegistry.CROWN_ID -> "item.minecraft.firework_star.shape.crown";
            case CustomFireworkShapeRegistry.TROPHY_ID -> "item.minecraft.firework_star.shape.trophy";
            case CustomFireworkShapeRegistry.CHRISTMAS_TREE_ID -> "item.minecraft.firework_star.shape.christmas_tree";
            case CustomFireworkShapeRegistry.PRESENTS_ID -> "item.minecraft.firework_star.shape.presents";
            case CustomFireworkShapeRegistry.CANDY_CANE_ID -> "item.minecraft.firework_star.shape.candy_cane";
            case CustomFireworkShapeRegistry.PHOENIX_ID -> "item.minecraft.firework_star.shape.phoenix";
            case CustomFireworkShapeRegistry.SNOWFLAKE_ID -> "item.minecraft.firework_star.shape.snowflake";
            default -> "item.minecraft.firework_star.shape.custom";
        };
    }
}
