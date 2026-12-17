package com.kingodogo.buildscape.client.screen;

import com.kingodogo.buildscape.cfgscreen.ConfigScreenDataManager;
import com.kingodogo.buildscape.cfgscreen.ui.ConfigScreenMath;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class BuildScapeConfigContinuationTest {
    @Test
    void destructivePillarActionsRequireAnExplicitSecondActivation() {
        assertFalse(ConfigScreenMath.isConfirmedAction(null, "remove:selected"));
        assertTrue(ConfigScreenMath.isConfirmedAction("remove:selected", "remove:selected"));
        assertFalse(ConfigScreenMath.isConfirmedAction("remove:all", "remove:selected"));
    }

    @Test
    void presetNamesAreTrimmedAndBounded() {
        assertEquals("My Build", ConfigScreenMath.normalizePresetName("  My Build  "));
        assertEquals("Custom Preset", ConfigScreenMath.normalizePresetName("   "));
        assertEquals(32, ConfigScreenMath.normalizePresetName("x".repeat(40)).length());
    }

    @Test
    void keyboardTabNavigationWrapsInBothDirections() {
        assertEquals(0, ConfigScreenMath.moveSelection(5, 1, 6));
        assertEquals(5, ConfigScreenMath.moveSelection(0, -1, 6));
    }

    @Test
    void optionalBackgroundsAreNotNamedByTheMod() {
        List<String> ids = ConfigBackgrounds.getBuiltInBackgroundIds();
        assertEquals("none", ids.get(0));
        assertTrue(ids.containsAll(List.of("green_creeper", "golden_creeper", "diamond_creeper", "crimson_creeper")));
        assertEquals(ids.size(), ids.stream().distinct().count());
        assertTrue(ids.stream().noneMatch(id -> id.contains("buildscape")));
        assertEquals("Sky Castle", ConfigBackgrounds.formatDisplayName("sky_castle.png"));
    }

    @Test
    void presetSideTabUsesCompactCenteredGeometry() {
        ConfigScreenMath.PresetSideTabGeometry idle = ConfigScreenMath.calculatePresetSideTabGeometry(100, 40, false);
        ConfigScreenMath.PresetSideTabGeometry hovered = ConfigScreenMath.calculatePresetSideTabGeometry(100, 40, true);

        assertEquals(98, idle.x());
        assertEquals(30, idle.width());
        assertEquals(30, idle.height());
        assertEquals(idle.x() + idle.width() / 2, idle.centerX());
        assertEquals(32, hovered.width());
        assertEquals(hovered.x() + hovered.width() / 2, hovered.centerX());
    }

    @Test
    void emptyTagDiscoveryIsRetriedInsteadOfCached() {
        assertFalse(ConfigScreenMath.shouldCacheTagDiscovery(List.of()));
        assertTrue(ConfigScreenMath.shouldCacheTagDiscovery(List.of("minecraft:logs")));
    }

    @Test
    void itemToolbarAlwaysFitsOnOneLine() {
        ConfigScreenMath.ItemToolbarGeometry toolbar = ConfigScreenMath.calculateItemToolbarGeometry(824);

        assertTrue(toolbar.filterWidth() > 0);
        assertTrue(toolbar.searchWidth() > 0);
        assertTrue(toolbar.namespaceWidth() > 0);
        assertTrue(toolbar.totalWidth() <= 824);
        assertTrue(toolbar.filterWidth() >= 88);
        assertTrue(toolbar.namespaceWidth() >= 120);
    }

    @Test
    void authoritativeRegistryTagsAreMergedWithHolderCounts() {
        assertEquals(List.of("#buildscape:pillars", "#c:gems", "#forge:ores"),
                ConfigScreenMath.mergeDiscoveredTags(
                        List.of("forge:ores", "c:gems", "buildscape:pillars"),
                        List.of("#forge:ores", "#c:gems")));
    }

    @Test
    void serverSyncedPermissionLevelOverridesUnreliableClientPermissions() {
        assertEquals(4, ConfigScreenMath.resolveClientPermissionLevel(4, false, false));
        assertEquals(2, ConfigScreenMath.resolveClientPermissionLevel(-1, true, false));
        assertEquals(0, ConfigScreenMath.resolveClientPermissionLevel(-1, false, false));
    }

    @Test
    void readOnlyFeedbackExpiresCleanly() {
        assertTrue(ConfigScreenMath.readOnlyFeedbackAlpha(1_000L, 1_000L) > 0.0F);
        assertEquals(0.0F, ConfigScreenMath.readOnlyFeedbackAlpha(1_700L, 1_000L));
    }

    @Test
    void searchTreatsSpacesUnderscoresAndHyphensAsEquivalent() {
        assertTrue(ConfigScreenDataManager.matchesConfigSearch("buildscape:smooth_sand", null, "smooth sand"));
        assertTrue(ConfigScreenDataManager.matchesConfigSearch("buildscape:smooth-sand", null, "smooth_sand"));
    }

    @Test
    void tagNamespacesIgnoreTheTagMarker() {
        assertEquals(List.of("buildscape", "c", "forge"),
                ConfigScreenDataManager.discoverNamespaces(
                        List.of("#forge:ores", "#c:gems", "#buildscape:pillars")));
    }

    @Test
    void compactToolbarLabelsDoNotContainVariableCounts() {
        assertEquals(List.of("All", "Inventory", "Active"), ConfigScreenMath.getCompactFilterLabels());
        assertEquals("All", ConfigScreenMath.getNamespaceSelectorLabel(-1, List.of("minecraft", "forge")));
        assertEquals("forge", ConfigScreenMath.getNamespaceSelectorLabel(1, List.of("minecraft", "forge")));
    }

    @Test
    void cycleDescriptionsStopBeforeTheirControls() {
        int available = ConfigScreenMath.calculateCycleDescriptionWidth(520, 138);
        assertTrue(available > 0);
        assertTrue(available + 138 + 20 <= 520);
    }

    @Test
    void compactToolbarControlsShareOneHeightAndFitInventory() {
        ConfigScreenMath.ItemToolbarGeometry toolbar = ConfigScreenMath.calculateItemToolbarGeometry(360);
        assertEquals(15, ConfigScreenMath.getItemToolbarControlHeight());
        assertTrue(toolbar.filterWidth() >= 60);
    }

    @Test
    void systemRowsReserveTwoLinesForCompleteDescriptions() {
        assertEquals(36, BuildScapeConfigScreen.getSystemSettingRowHeight());
        // Five rows: theme, background, animation, edit permissions and the preview opacity slider.
        assertEquals(192, ConfigScreenMath.calculateSystemContentHeight(3));
    }

    @Test
    void selectedSearchTextIsReplacedOrClearedInOneAction() {
        assertEquals("s", ConfigScreenMath.applySearchCharacter("smooth sand", true, 's'));
        assertEquals("", ConfigScreenMath.applySearchBackspace("smooth sand", true));
        assertEquals("smooth san", ConfigScreenMath.applySearchBackspace("smooth sand", false));
    }

    @Test
    void itemContentTransitionsFadeAndSettle() {
        assertTrue(ConfigScreenMath.calculateItemContentTransitionAlpha(0L, 0L, 200) < 1.0F);
        assertEquals(1.0F, ConfigScreenMath.calculateItemContentTransitionAlpha(250L, 0L, 200));
    }
}
