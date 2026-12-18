package com.kingodogo.buildscape.registry;

import com.kingodogo.buildscape.block.ModBlocks;
import com.kingodogo.buildscape.entity.ModEntities;
import com.kingodogo.buildscape.item.ModItems;
import com.kingodogo.buildscape.platform.Services;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Content that exists only on the 1.18.2/1.21.1 clusters (the "legacy" gate) and the removal tables must stay out of
 * the modern registration queues.
 */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class RetiredContentRegistrationTest {
    private static Path sharedSources() {
        String root = System.getProperty("templateRoot");
        assertNotNull(root, "templateRoot system property");
        return Path.of(root).resolve("shared/src/main/java/com/kingodogo/buildscape");
    }

    private static List<String> ids(String source, String expression) {
        var matcher = Pattern.compile(expression).matcher(source);
        var result = new ArrayList<String>();
        while (matcher.find()) result.add(matcher.group(1));
        return result;
    }

    private static List<String> legacyIds(String kind) throws Exception {
        String source = Files.readString(sharedSources().resolve(
                kind + "/" + (kind.equals("block") ? "ModBlocks" : "ModItems") + ".java"));
        String gate = kind.equals("block") ? "registerLegacyBlock" : "registerLegacy";
        return ids(source, "\\b" + gate + "\\(\"([^\"]+)\"");
    }

    @Test
    void legacyGatesKeepTheirClusterConditionsAndNeverRepeatAnId() throws Exception {
        for (String kind : List.of("block", "item")) {
            String source = Files.readString(sharedSources().resolve(
                    kind + "/" + (kind.equals("block") ? "ModBlocks" : "ModItems") + ".java"));
            List<String> actual = legacyIds(kind);
            assertFalse(actual.isEmpty(), kind + " has no legacy registrations");
            assertEquals(new LinkedHashSet<>(actual).size(), actual.size(), kind + " legacy registrations contain duplicates");
            assertTrue(source.contains("if (Services.isVersionCluster(\"minecraft1182\")"));
            assertTrue(source.contains("ContentRemovalPolicy.removes(\"minecraft1182\", id)"));
            assertTrue(source.contains(": !Services.isVersionCluster(\"minecraft1211\")"));
            assertTrue(source.contains("ContentRemovalPolicy.removes(\"minecraft1211\", id)"));
        }
    }

    @Test
    void legacyEntityAndCreativeOrderStayConsistent() throws Exception {
        String entities = Files.readString(sharedSources().resolve("entity/ModEntities.java"));
        assertEquals(List.of("mangrove_boat"), ids(entities, "registerLegacy\\(\"([^\"]+)\""));
        assertTrue(entities.indexOf("registerLegacy(\"mangrove_boat\")")
                < entities.indexOf("register(\"colored_item_frame\")"));

        String tabs = Files.readString(sharedSources().resolve("item/ModCreativeTabs.java"));
        String orderMethod = tabs.substring(tabs.indexOf("private static List<String> legacyItemOrder()"),
                tabs.indexOf("private static List<String> loadOrderedItemIds()"));
        List<String> order = ids(orderMethod, "\"([a-z0-9_]+)\"");
        assertFalse(order.isEmpty(), "legacyItemOrder should not be empty");
        assertEquals(new LinkedHashSet<>(order).size(), order.size(), "legacyItemOrder contains duplicates");
        assertTrue(tabs.contains("if (Services.isVersionCluster(\"minecraft1182\")) return withVerticalStairs(legacyItemOrder());"));
    }

    @Test
    void retiredIdsAreAbsentFromRegistrationQueues() throws Exception {
        assertFalse(Services.isVersionCluster("minecraft1182"));
        ModBlocks.init();
        ModItems.init();
        ModEntities.init();
        var registered = new LinkedHashSet<String>();
        Services.REGISTERED_BLOCKS.forEach(entry -> registered.add(entry.getId()));
        Services.REGISTERED_ITEMS.forEach(entry -> registered.add(entry.getId()));
        for (var removal : ContentRemovalPolicy.removals("minecraft262")) {
            assertFalse(registered.contains(removal.id()), removal.id() + " must stay retired on minecraft262");
        }
        for (String kind : List.of("block", "item")) {
            for (String id : legacyIds(kind)) {
                assertFalse(registered.contains("buildscape:" + id), id + " is legacy content and must stay retired on minecraft262");
            }
        }
        assertTrue(Services.REGISTERED_ENTITIES.stream().noneMatch(entry -> entry.getId().equals("buildscape:mangrove_boat")));
    }
}
