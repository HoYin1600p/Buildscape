package com.kingodogo.buildscape.adapter;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression test ensuring 26.4 vehicles with default entity_data are not misclassified as spawn eggs. */
@Tag("needs-vanilla-minecraft")
class SpawnEggDetectionTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (DataComponentInitializers.PendingComponents<?> pending
                : BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())) {
            pending.apply();
        }
    }

    @Test
    void boatsAndMinecartsAreNotSpawnEggs() {
        ItemStack oakBoat = new ItemStack(Items.OAK_BOAT);
        ItemStack minecart = new ItemStack(Items.MINECART);
        assertNotNull(TypedEntityData.getType(oakBoat));
        assertNotNull(TypedEntityData.getType(minecart));
        assertFalse(PlatformAdapterBase.isSpawnEggStack(ItemStack.EMPTY));
        assertFalse(PlatformAdapterBase.isSpawnEggStack(oakBoat));
        assertFalse(PlatformAdapterBase.isSpawnEggStack(new ItemStack(Items.OAK_CHEST_BOAT)));
        assertFalse(PlatformAdapterBase.isSpawnEggStack(minecart));
        assertFalse(PlatformAdapterBase.isSpawnEggStack(new ItemStack(Items.CHEST_MINECART)));
    }

    @Test
    void realSpawnEggsAreDetected() {
        assertTrue(PlatformAdapterBase.isSpawnEggStack(new ItemStack(Items.CREEPER_SPAWN_EGG)));
        assertTrue(PlatformAdapterBase.isSpawnEggStack(new ItemStack(Items.ZOMBIE_SPAWN_EGG)));
    }
}
