package com.kingodogo.buildscape.recipe.framework.compiler;

import com.kingodogo.buildscape.recipe.framework.parser.RecipeIR;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecipeIdAllocatorTest {

    private static RecipeIR.RecipeSpec shapeless(String ingredient, String result) {
        return new RecipeIR.RecipeSpec(
                null,
                "shapeless",
                null,
                null,
                Map.of(),
                List.of(ingredient),
                null,
                new RecipeIR.ResultSpec(result, 1, null),
                0,
                0f,
                null
        );
    }

    @Test
    void assignsStableOrdinalSuffixesOnCollision() {
        AliasResolver aliases = new AliasResolver();
        RecipeIdAllocator allocator = new RecipeIdAllocator();

        RecipeIR.RecipeSpec first = shapeless("minecraft:stone", "buildscape:test_block");
        RecipeIR.RecipeSpec second = shapeless("minecraft:dirt", "buildscape:test_block");
        RecipeIR.RecipeSpec third = shapeless("minecraft:sand", "buildscape:test_block");

        assertEquals("buildscape:autogen/crafting/test_block", allocator.allocate("crafting", first, aliases));
        assertEquals("buildscape:autogen/crafting/test_block_2", allocator.allocate("crafting", second, aliases));
        assertEquals("buildscape:autogen/crafting/test_block_3", allocator.allocate("crafting", third, aliases));
    }

    @Test
    void keepsOrdinalStableAcrossContentEditsAndDuplicates() {
        AliasResolver aliases = new AliasResolver();

        RecipeIdAllocator allocatorA = new RecipeIdAllocator();
        RecipeIR.RecipeSpec first = shapeless("minecraft:stone", "buildscape:test_block");
        RecipeIR.RecipeSpec secondBefore = shapeless("minecraft:dirt", "buildscape:test_block");
        String firstId = allocatorA.allocate("crafting", first, aliases);
        String secondIdBefore = allocatorA.allocate("crafting", secondBefore, aliases);
        assertEquals(secondIdBefore, allocatorA.allocate("crafting", secondBefore, aliases));

        RecipeIdAllocator allocatorB = new RecipeIdAllocator();
        RecipeIR.RecipeSpec secondAfter = shapeless("minecraft:cobblestone", "buildscape:test_block");
        assertEquals(firstId, allocatorB.allocate("crafting", first, aliases));
        assertEquals("buildscape:autogen/crafting/test_block_2", allocatorB.allocate("crafting", secondAfter, aliases));
    }
}
