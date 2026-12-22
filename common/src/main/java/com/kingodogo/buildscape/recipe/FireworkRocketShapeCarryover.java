package com.kingodogo.buildscape.recipe;

import com.kingodogo.buildscape.firework.CustomFireworkShapeRegistry;
import com.kingodogo.buildscape.mixinsupport.MixinFactory;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Keeps custom firework shapes on stars and rockets. The shape type lives in custom_data, while colours and
 * effects are read from the vanilla components so later star edits (such as fades) are not lost.
 */
public final class FireworkRocketShapeCarryover {
    private FireworkRocketShapeCarryover() {}

    @Nullable
    public static CompoundTag customStarExplosion(ItemStack star) {
        CustomData data = star.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag explosion = data.copyTag().getCompound("Explosion");
        if (!CustomFireworkShapeRegistry.isCustomShape(explosion.getByte("Type"))) return null;
        FireworkExplosion component = star.get(DataComponents.FIREWORK_EXPLOSION);
        if (component != null) syncEffects(explosion, component);
        return explosion;
    }

    /** Explosions are stored in the same order as the rocket's component, with a placeholder per vanilla star. */
    public static void carryOver(List<ItemStack> inputs, ItemStack rocket) {
        Fireworks fireworks = rocket.get(DataComponents.FIREWORKS);
        if (fireworks == null) return;
        ListTag explosions = new ListTag();
        boolean custom = false;
        for (ItemStack input : inputs) {
            // Vanilla only takes explosions from firework stars.
            if (!input.is(net.minecraft.world.item.Items.FIREWORK_STAR)) continue;
            if (input.get(DataComponents.FIREWORK_EXPLOSION) == null) continue;
            CompoundTag explosion = customStarExplosion(input);
            if (explosion == null) {
                explosion = new CompoundTag();
                explosion.putByte("Type", (byte) 0);
            } else {
                custom = true;
            }
            explosions.add(explosion);
        }
        if (!custom) return;
        CompoundTag data = new CompoundTag();
        data.putByte("Flight", (byte) fireworks.flightDuration());
        data.put("Explosions", explosions);
        CustomData.update(DataComponents.CUSTOM_DATA, rocket, root -> root.put("Fireworks", data));
    }

    /** Returns false, leaving the tooltip untouched, when the rocket carries no custom shape. */
    public static boolean appendRocketTooltip(ItemStack rocket, Item.TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        CustomData data = rocket.get(DataComponents.CUSTOM_DATA);
        Fireworks fireworks = rocket.get(DataComponents.FIREWORKS);
        if (data == null || fireworks == null) return false;
        ListTag stored = data.copyTag().getCompound("Fireworks").getList("Explosions", Tag.TAG_COMPOUND);
        boolean custom = false;
        for (int i = 0; i < stored.size(); i++) {
            custom |= CustomFireworkShapeRegistry.isCustomShape(stored.getCompound(i).getByte("Type"));
        }
        if (!custom) return false;

        if (fireworks.flightDuration() > 0) {
            tooltip.add(Component.translatable("item.minecraft.firework_rocket.flight").append(CommonComponents.SPACE)
                    .append(String.valueOf(fireworks.flightDuration())).withStyle(ChatFormatting.GRAY));
        }
        for (int i = 0; i < fireworks.explosions().size(); i++) {
            FireworkExplosion explosion = fireworks.explosions().get(i);
            CompoundTag shape = i < stored.size() ? stored.getCompound(i).copy() : new CompoundTag();
            syncEffects(shape, explosion);
            List<Component> lines = new ArrayList<>();
            if (!MixinFactory.appendFireworkCustomHoverText(shape, lines)) {
                explosion.addToTooltip(context, lines::add, flag);
            }
            for (int line = 0; line < lines.size(); line++) {
                tooltip.add(line == 0 ? lines.get(line)
                        : Component.literal("  ").append(lines.get(line)).withStyle(ChatFormatting.GRAY));
            }
        }
        return true;
    }

    private static void syncEffects(CompoundTag explosion, FireworkExplosion component) {
        explosion.putIntArray("Colors", component.colors().toIntArray());
        explosion.putIntArray("FadeColors", component.fadeColors().toIntArray());
        explosion.putBoolean("Trail", component.hasTrail());
        explosion.putBoolean("Flicker", component.hasTwinkle());
    }
}
