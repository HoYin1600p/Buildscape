package com.kingodogo.buildscape.rewards;

/**
 * Metadata for a single account-bound DGA Code or DEV-only decor reward.
 */
public record RewardDefinition(
        String unlockId,
        String itemId,
        String displayName,
        String description,
        boolean devOnly
) {
}
