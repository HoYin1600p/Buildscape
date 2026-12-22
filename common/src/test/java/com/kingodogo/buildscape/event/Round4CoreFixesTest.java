package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.recipe.framework.compiler.AliasResolver;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure-Java regression tests for Round 4 core fixes on 26.2. */
@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
class Round4CoreFixesTest {

    @Test
    @SuppressWarnings("unchecked")
    void pillarIdManagerTombstonesPreventIdCollision() throws Exception {
        PillarIdManager.resetWorldCache();
        try {
            PillarIdManager manager = PillarIdManager.get();
            Field activeField = PillarIdManager.class.getDeclaredField("pillarData");
            Field removedFramesField = PillarIdManager.class.getDeclaredField("removedFrames");
            Field removedPillarsField = PillarIdManager.class.getDeclaredField("removedPillars");
            activeField.setAccessible(true);
            removedFramesField.setAccessible(true);
            removedPillarsField.setAccessible(true);

            Map<String, PillarIdManager.PillarData> active =
                    (Map<String, PillarIdManager.PillarData>) activeField.get(manager);
            Map<String, PillarIdManager.PillarData> removedFrames =
                    (Map<String, PillarIdManager.PillarData>) removedFramesField.get(manager);
            Map<String, PillarIdManager.PillarData> removedPillars =
                    (Map<String, PillarIdManager.PillarData>) removedPillarsField.get(manager);

            String activeId = "S-P1";
            String frameTombstoneId = "S-P2";
            String pillarTombstoneId = "S-P3";
            active.put(activeId, new PillarIdManager.PillarData(activeId, "minecraft:overworld", BlockPos.ZERO));
            removedFrames.put(frameTombstoneId, new PillarIdManager.PillarData(frameTombstoneId, "minecraft:overworld", BlockPos.ZERO));
            removedPillars.put(pillarTombstoneId, new PillarIdManager.PillarData(pillarTombstoneId, "minecraft:overworld", BlockPos.ZERO));

            assertTrue(manager.isIdTaken(activeId));
            assertTrue(manager.isIdTaken(frameTombstoneId));
            assertTrue(manager.isIdTaken(pillarTombstoneId));
            assertFalse(manager.isIdTaken("S-P999"));

            for (int i = 0; i < 64; i++) {
                String generated = manager.generatePillarId("S-P");
                assertFalse(manager.isIdTaken(generated), "Generated ID collided with active or tombstoned ID: " + generated);
            }
        } finally {
            PillarIdManager.resetWorldCache();
        }
    }

    @Test
    void aliasResolverNormalizesShortPrefixes() {
        AliasResolver resolver = new AliasResolver();
        assertEquals("minecraft:netherite_ingot", resolver.resolveString("MC:netherite_ingot"));
        assertEquals("buildscape:moss_layer", resolver.resolveString("BS:moss_layer"));
        assertEquals("#c:planks", resolver.resolveString("#F:planks"));
    }
}
