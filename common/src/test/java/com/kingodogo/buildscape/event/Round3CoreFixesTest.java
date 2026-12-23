package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.network.UpdateConfigPacket;
import com.kingodogo.buildscape.recipe.framework.compiler.FamilyExpander;
import com.kingodogo.buildscape.recipe.framework.compiler.TemplateEngine;
import com.kingodogo.buildscape.recipe.framework.parser.RecipeIR;
import com.kingodogo.buildscape.worldgen.MangroveRootLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure-Java regression tests for Round 3 core logic fixes on 26.4. */
class Round3CoreFixesTest {

    @Test
    void mangroveRootLogicRespectsWidthAndLengthBounds() {
        BlockPos base = new BlockPos(0, 10, 0);
        int maxWidth = 2;
        int maxLength = 3;
        Random random = new Random(42L);
        List<BlockPos> placed = new ArrayList<>();

        MangroveRootLogic.place(
                List.of(base),
                1.0F,
                maxWidth,
                maxLength,
                pos -> pos.getY() <= 4,
                pos -> true,
                (pos, state) -> placed.add(pos.immutable()),
                () -> null,
                random::nextInt,
                random::nextDouble);

        assertFalse(placed.isEmpty(), "Expected at least one placed root block");
        for (BlockPos pos : placed) {
            int horizontal = Math.abs(pos.getX() - base.getX()) + Math.abs(pos.getZ() - base.getZ());
            int vertical = base.getY() - pos.getY();
            assertTrue(horizontal <= maxWidth, "Horizontal distance exceeded maxWidth: " + pos);
            assertTrue(vertical >= 0, "Root went above trunk base: " + pos);
            assertTrue(horizontal + vertical <= maxLength, "Total root length exceeded maxLength: " + pos);
        }
    }

    @Test
    void sprintSwimSpeedConvergesWithoutExponentialRunaway() {
        Vec3 velocity = new Vec3(0.15D, 0.05D, 0.15D);
        for (int tick = 0; tick < 200; tick++) {
            velocity = ModCommonEvents.boostExperienceSwimmingCapped(velocity);
        }
        double horizontal = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        assertTrue(Double.isFinite(horizontal), "Horizontal speed must stay finite");
        assertTrue(horizontal <= 0.40D + 1.0e-6D, "Horizontal speed exceeded cap: " + horizontal);
        assertTrue(Math.abs(velocity.y) <= 0.40D + 1.0e-6D, "Vertical speed exceeded cap: " + velocity.y);

        Vec3 fastIncoming = new Vec3(0.60D, 0.50D, 0.0D);
        Vec3 preserved = ModCommonEvents.boostExperienceSwimmingCapped(fastIncoming);
        double preservedHorizontal = Math.sqrt(preserved.x * preserved.x + preserved.z * preserved.z);
        assertEquals(0.60D, preservedHorizontal, 1.0e-6D, "Faster incoming horizontal speed should not be amplified");
        assertEquals(0.50D, preserved.y, 1.0e-6D, "Faster incoming vertical speed should not be amplified");
    }

    @Test
    void updateConfigPacketPreservesSpeedOnlyCustomization() throws Exception {
        Method hasOverrides = UpdateConfigPacket.class.getDeclaredMethod("hasOverrides", PillarIdManager.PillarData.class);
        hasOverrides.setAccessible(true);

        PillarIdManager.PillarData empty = new PillarIdManager.PillarData("p0", "minecraft:overworld", BlockPos.ZERO);
        assertFalse((Boolean) hasOverrides.invoke(null, empty), "Default pillar data has no overrides");

        PillarIdManager.PillarData snakeSpeed = new PillarIdManager.PillarData("p1", "minecraft:overworld", BlockPos.ZERO);
        snakeSpeed.pattern_speed = 1.5D;
        assertTrue((Boolean) hasOverrides.invoke(null, snakeSpeed), "pattern_speed alone must count as a customization");

        PillarIdManager.PillarData camelSpeed = new PillarIdManager.PillarData("p2", "minecraft:overworld", BlockPos.ZERO);
        camelSpeed.patternSpeed = 1.5D;
        assertTrue((Boolean) hasOverrides.invoke(null, camelSpeed), "patternSpeed alone must count as a customization");
    }

    @Test
    void familyExpanderVerticalSlabStonecuttingCountIsTwo() {
        FamilyExpander expander = new FamilyExpander(new TemplateEngine(), true);
        RecipeIR.FamilySpec family = new RecipeIR.FamilySpec(
                "stone",
                "minecraft:stone",
                "buildscape:test_stone_",
                List.of("vertical_slab"),
                List.of(),
                false);
        List<RecipeIR.RecipeSpec> recipes = expander.expandFamily(family);
        RecipeIR.RecipeSpec stonecutting = recipes.stream()
                .filter(spec -> "stonecutting".equals(spec.type()))
                .findFirst()
                .orElse(null);
        assertNotNull(stonecutting, "Expected a stonecutting recipe for vertical_slab");
        assertEquals(2, stonecutting.result().count(), "Stonecutting a full block into vertical_slabs must yield 2");
    }
}
