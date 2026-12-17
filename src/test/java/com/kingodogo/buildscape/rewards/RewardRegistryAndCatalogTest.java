package com.kingodogo.buildscape.rewards;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RewardRegistryAndCatalogTest {

    private final List<RewardDefinition> baseline = RewardRegistry.getAllRewards();

    @AfterEach
    void restoreBaselineCatalog() {
        RewardRegistry.applyRemoteCatalog(baseline);
    }

    @Test
    void bundledDefaultsLoadAllInitialRewards() {
        assertFalse(baseline.isEmpty(), "Bundled data/buildscape/rewards.json should load rewards");
        assertNotNull(RewardRegistry.getByUnlockId("decor_test_1"));
        assertNotNull(RewardRegistry.getByUnlockId("decor_test_2"));
        RewardDefinition dev = RewardRegistry.getByUnlockId("decor_test_3");
        assertNotNull(dev);
        assertTrue(dev.devOnly());
    }

    @Test
    void applyRemoteCatalogDeduplicatesAndFiltersDevVisibility() {
        List<RewardDefinition> custom = List.of(
                new RewardDefinition("custom_a", "buildscape:custom_item_a", "Custom A", "Reward A", false),
                new RewardDefinition("custom_a", "other:ignored", "Duplicate", "Ignored", true),
                new RewardDefinition("custom_b", "minecraft:lantern", "Custom B", "Dev B", true)
        );

        assertTrue(RewardRegistry.applyRemoteCatalog(custom));
        assertEquals(2, RewardRegistry.getAllRewards().size());
        assertEquals(1, RewardRegistry.getVisibleRewards(false).size());
        assertEquals(2, RewardRegistry.getVisibleRewards(true).size());
        assertEquals("buildscape:custom_item_a", RewardRegistry.getByUnlockId("CUSTOM_A").itemId());
        assertTrue(RewardRegistry.isDevOnlyItemId("minecraft:lantern"));

        // Re-applying identical deduplicated catalog should be a no-op
        assertFalse(RewardRegistry.applyRemoteCatalog(RewardRegistry.getAllRewards()));
    }

    @Test
    void applyRemoteCatalogSupportsEmptyListAndIncrementsVersion() {
        int before = RewardRegistry.getCatalogVersion();
        assertTrue(RewardRegistry.applyRemoteCatalog(List.of()));
        assertTrue(RewardRegistry.getAllRewards().isEmpty());
        assertTrue(RewardRegistry.getCatalogVersion() > before);
    }
}
