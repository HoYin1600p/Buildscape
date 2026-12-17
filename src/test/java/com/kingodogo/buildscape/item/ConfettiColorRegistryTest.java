package com.kingodogo.buildscape.item;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConfettiColorRegistryTest {

    @Test
    void registersAllSixteenVanillaDyesAndMetallicNuggets() {
        Map<String, ConfettiColorRegistry.ColorEntry> all = ConfettiColorRegistry.getAll();
        assertTrue(all.size() >= 19, "Expected 16 vanilla dyes plus metallic nuggets");
        assertEquals(0xFF0000, all.get("minecraft:red_dye").rgb());
        assertEquals(0xBFFE00, all.get("minecraft:lime_dye").rgb());
        assertEquals(0xFFD700, all.get("minecraft:gold_nugget").rgb());
        assertEquals(0xC0C0C0, all.get("minecraft:iron_nugget").rgb());
        assertEquals(0xCD7F32, all.get("minecraft:copper_nugget").rgb());
    }

    @Test
    void displayNameResolvesKnownColorsAndFormatsUnknownHex() {
        assertEquals("Gold", ConfettiColorRegistry.getDisplayName(0xFFFFD700));
        assertEquals("Red", ConfettiColorRegistry.getDisplayName(0xFF0000));
        assertEquals("#123456", ConfettiColorRegistry.getDisplayName(0xFF123456));
    }
}
