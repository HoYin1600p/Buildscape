package com.kingodogo.buildscape.recipe.framework.compiler;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeConditionOperatorsTest {
    private static final String PRESENT = "{\"type\":\"forge:mod_loaded\",\"modid\":\"present\"}";
    private static final String MISSING = "{\"type\":\"neoforge:mod_loaded\",\"modid\":\"missing\"}";
    private static final String UNKNOWN = "{\"type\":\"example:unknown\"}";

    @Test
    void constantsAndNegation() {
        assertTrue(met("{\"type\":\"forge:true\"}"));
        assertTrue(met("{\"type\":\"neoforge:true\"}"));
        assertFalse(met("{\"type\":\"forge:false\"}"));
        assertFalse(met("{\"type\":\"neoforge:false\"}"));
        assertTrue(met("{\"type\":\"forge:not\",\"value\":" + MISSING + "}"));
        assertFalse(met("{\"type\":\"neoforge:not\",\"value\":" + PRESENT + "}"));
        assertTrue(met("{\"condition\":\"fabric:not\",\"value\":" + MISSING + "}"));
        assertTrue(met("{\"type\":\"forge:not\",\"values\":[" + PRESENT + "," + MISSING + "]}"));
    }

    @Test
    void andOrAndAnyModLoaded() {
        assertTrue(met("{\"type\":\"forge:and\",\"values\":[" + PRESENT + "," + PRESENT + "]}"));
        assertFalse(met("{\"type\":\"neoforge:and\",\"values\":[" + PRESENT + "," + MISSING + "]}"));
        assertTrue(met("{\"type\":\"forge:or\",\"values\":[" + MISSING + "," + PRESENT + "]}"));
        assertFalse(met("{\"type\":\"neoforge:or\",\"values\":[" + MISSING + "]}"));
        assertTrue(met("{\"condition\":\"fabric:any_mod_loaded\",\"values\":[\"missing\",\"present\"]}"));
        assertFalse(met("{\"condition\":\"fabric:any_mod_loaded\",\"values\":[\"missing\"]}"));
    }

    @Test
    void unknownAndMalformedFailClosedEvenWhenNegated() {
        assertFalse(met(UNKNOWN));
        assertFalse(met("{\"type\":\"forge:not\",\"value\":" + UNKNOWN + "}"));
        assertFalse(met("{\"type\":\"forge:not\"}"));
        assertFalse(met("{\"type\":\"forge:not\",\"value\":{\"type\":\"forge:mod_loaded\"}}"));
        assertFalse(met("{\"type\":\"forge:not\",\"value\":{\"type\":\"forge:and\",\"values\":[]}}"));
        assertFalse(met("{\"type\":\"forge:or\",\"values\":[]}"));
        assertFalse(met("{\"type\":\"forge:or\",\"values\":[" + PRESENT + ",1]}"));
        assertFalse(met("{\"type\":\"forge:and\",\"values\":[" + PRESENT + "," + UNKNOWN + "]}"));
    }

    @Test
    void deeplyNestedConditionsFailClosed() {
        String condition = PRESENT;
        for (int i = 0; i < 20; i++) {
            condition = "{\"type\":\"forge:and\",\"values\":[" + condition + "]}";
        }
        assertFalse(met(condition));
    }

    private static boolean met(String condition) {
        return BuildScapeRecipeCompiler.conditionsMet(
                JsonParser.parseString("[" + condition + "]"), Set.of("present")::contains);
    }
}
