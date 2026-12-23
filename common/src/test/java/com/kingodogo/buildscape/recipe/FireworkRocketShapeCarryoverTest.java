package com.kingodogo.buildscape.recipe;

import com.kingodogo.buildscape.firework.CustomFireworkShapeRegistry;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class FireworkRocketShapeCarryoverTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void singleCustomStarKeepsShapeAndCurrentEffects() {
        var star = customStar(CustomFireworkShapeRegistry.CROWN_ID);
        var rocket = rocket(2, star);

        FireworkRocketShapeCarryover.carryOver(List.of(new ItemStack(Items.PAPER), star, new ItemStack(Items.GUNPOWDER)), rocket);

        var fireworks = rocket.get(DataComponents.CUSTOM_DATA).copyTag().getCompound("Fireworks");
        assertEquals(2, fireworks.getByte("Flight"));
        var explosions = fireworks.getList("Explosions", Tag.TAG_COMPOUND);
        assertEquals(1, explosions.size());
        var explosion = explosions.getCompound(0);
        assertEquals(CustomFireworkShapeRegistry.CROWN_ID, explosion.getByte("Type"));
        assertArrayEquals(new int[]{0xFF0000}, explosion.getIntArray("Colors"));
        assertArrayEquals(new int[]{0x00FF00}, explosion.getIntArray("FadeColors"));
        assertTrue(explosion.getBoolean("Trail"));
        assertTrue(explosion.getBoolean("Flicker"));
    }

    @Test
    void mixedStarsKeepGridOrderWithPlaceholders() {
        var vanilla = star();
        var cake = customStar(CustomFireworkShapeRegistry.CAKE_ID);
        var snowflake = customStar(CustomFireworkShapeRegistry.SNOWFLAKE_ID);
        var rocket = rocket(1, vanilla, cake, vanilla, snowflake);

        FireworkRocketShapeCarryover.carryOver(List.of(vanilla, cake, ItemStack.EMPTY, vanilla, snowflake), rocket);

        var explosions = rocket.get(DataComponents.CUSTOM_DATA).copyTag().getCompound("Fireworks")
                .getList("Explosions", Tag.TAG_COMPOUND);
        assertEquals(4, explosions.size());
        assertEquals(0, explosions.getCompound(0).getByte("Type"));
        assertEquals(CustomFireworkShapeRegistry.CAKE_ID, explosions.getCompound(1).getByte("Type"));
        assertEquals(0, explosions.getCompound(2).getByte("Type"));
        assertEquals(CustomFireworkShapeRegistry.SNOWFLAKE_ID, explosions.getCompound(3).getByte("Type"));
    }

    @Test
    void vanillaStarsLeaveTheRocketUntouched() {
        var vanilla = star();
        var rocket = rocket(1, vanilla);

        FireworkRocketShapeCarryover.carryOver(List.of(vanilla), rocket);

        assertNull(rocket.get(DataComponents.CUSTOM_DATA));
    }

    private static ItemStack star() {
        var stack = new ItemStack(Items.FIREWORK_STAR);
        stack.set(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(FireworkExplosion.Shape.SMALL_BALL,
                IntList.of(0xFF0000), IntList.of(0x00FF00), true, true));
        return stack;
    }

    private static ItemStack customStar(byte type) {
        var stack = star();
        var explosion = new CompoundTag();
        explosion.putByte("Type", type);
        explosion.putIntArray("Colors", new int[]{0x123456});
        var data = new CompoundTag();
        data.put("Explosion", explosion);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return stack;
    }

    private static ItemStack rocket(int flight, ItemStack... stars) {
        var rocket = new ItemStack(Items.FIREWORK_ROCKET, 3);
        rocket.set(DataComponents.FIREWORKS, new Fireworks(flight, java.util.Arrays.stream(stars)
                .map(star -> star.get(DataComponents.FIREWORK_EXPLOSION)).toList()));
        return rocket;
    }
}
