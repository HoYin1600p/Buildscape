package com.kingodogo.buildscape.recipe;

import com.kingodogo.buildscape.TestBootstrap;
import com.kingodogo.buildscape.firework.CustomFireworkShapeRegistry;
import com.kingodogo.buildscape.mixin.FireworkRocketRecipeMixin;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntLists;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.FireworkRocketRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Tag("needs-vanilla-minecraft")
class FireworkRocketShapeCarryoverTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.initialize();
    }

    @Test
    void customStarCarriesShapeAndFadeColorsIntoRocket() {
        ItemStack customStar = new ItemStack(Items.FIREWORK_STAR);
        FireworkExplosion nativeExp = new FireworkExplosion(
                FireworkExplosion.Shape.SMALL_BALL,
                new IntArrayList(new int[]{0xFF0000}),
                new IntArrayList(new int[]{0x00FF00}),
                true,
                true
        );
        customStar.set(DataComponents.FIREWORK_EXPLOSION, nativeExp);
        CompoundTag customTag = new CompoundTag();
        CompoundTag expTag = new CompoundTag();
        expTag.putByte("Type", CustomFireworkShapeRegistry.PHOENIX_ID);
        customTag.put("Explosion", expTag);
        customStar.set(DataComponents.CUSTOM_DATA, CustomData.of(customTag));

        CraftingInput input = CraftingInput.of(3, 1, List.of(
                new ItemStack(Items.PAPER),
                new ItemStack(Items.GUNPOWDER),
                customStar
        ));
        FireworkRocketRecipe recipe = new FireworkRocketRecipe(
                Ingredient.of(Items.PAPER),
                Ingredient.of(Items.GUNPOWDER),
                Ingredient.of(Items.FIREWORK_STAR),
                new ItemStackTemplate(Items.FIREWORK_ROCKET, 3)
        );
        ItemStack result = recipe.assemble(input);
        FireworkRocketRecipeMixin.applyCustomShapes(input, result);

        CustomData data = result.get(DataComponents.CUSTOM_DATA);
        assertNotNull(data);
        CompoundTag fireworksTag = data.copyTag().getCompound("Fireworks").orElseThrow();
        assertEquals((byte) 1, fireworksTag.getByteOr("Flight", (byte) -1));
        ListTag explosions = fireworksTag.getListOrEmpty("Explosions");
        assertEquals(1, explosions.size());
        CompoundTag entry = explosions.getCompoundOrEmpty(0);
        assertEquals(CustomFireworkShapeRegistry.PHOENIX_ID, entry.getByteOr("Type", (byte) 0));
        assertArrayEquals(new int[]{0xFF0000}, entry.getIntArray("Colors").orElse(new int[0]));
        assertArrayEquals(new int[]{0x00FF00}, entry.getIntArray("FadeColors").orElse(new int[0]));
        assertTrue(entry.getBooleanOr("Trail", false));
        assertTrue(entry.getBooleanOr("Flicker", false));
    }

    @Test
    void mixedVanillaAndCustomStarsKeepGridOrderWithPlaceholder() {
        ItemStack vanillaStar = new ItemStack(Items.FIREWORK_STAR);
        vanillaStar.set(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(
                FireworkExplosion.Shape.LARGE_BALL,
                new IntArrayList(new int[]{0x0000FF}),
                IntLists.emptyList(),
                false,
                false
        ));

        ItemStack customStar = new ItemStack(Items.FIREWORK_STAR);
        customStar.set(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(
                FireworkExplosion.Shape.SMALL_BALL,
                new IntArrayList(new int[]{0xFFFFFF}),
                new IntArrayList(new int[]{0xFFFF00}),
                false,
                true
        ));
        CompoundTag customTag = new CompoundTag();
        CompoundTag expTag = new CompoundTag();
        expTag.putByte("Type", CustomFireworkShapeRegistry.CAKE_ID);
        customTag.put("Explosion", expTag);
        customStar.set(DataComponents.CUSTOM_DATA, CustomData.of(customTag));

        CraftingInput input = CraftingInput.of(2, 2, List.of(
                new ItemStack(Items.PAPER),
                vanillaStar,
                new ItemStack(Items.GUNPOWDER),
                customStar
        ));
        ItemStack result = new ItemStack(Items.FIREWORK_ROCKET, 3);
        result.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(
                vanillaStar.get(DataComponents.FIREWORK_EXPLOSION),
                customStar.get(DataComponents.FIREWORK_EXPLOSION)
        )));

        FireworkRocketRecipeMixin.applyCustomShapes(input, result);

        CustomData data = result.get(DataComponents.CUSTOM_DATA);
        assertNotNull(data);
        CompoundTag fireworksTag = data.copyTag().getCompound("Fireworks").orElseThrow();
        assertEquals((byte) 1, fireworksTag.getByteOr("Flight", (byte) -1));
        ListTag explosions = fireworksTag.getListOrEmpty("Explosions");
        assertEquals(2, explosions.size());
        assertEquals((byte) 0, explosions.getCompoundOrEmpty(0).getByteOr("Type", (byte) -1));
        CompoundTag customEntry = explosions.getCompoundOrEmpty(1);
        assertEquals(CustomFireworkShapeRegistry.CAKE_ID, customEntry.getByteOr("Type", (byte) 0));
        assertArrayEquals(new int[]{0xFFFFFF}, customEntry.getIntArray("Colors").orElse(new int[0]));
        assertArrayEquals(new int[]{0xFFFF00}, customEntry.getIntArray("FadeColors").orElse(new int[0]));
        assertFalse(customEntry.getBooleanOr("Trail", true));
        assertTrue(customEntry.getBooleanOr("Flicker", false));
    }
}
