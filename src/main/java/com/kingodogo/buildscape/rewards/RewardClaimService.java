package com.kingodogo.buildscape.rewards;

import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.RequestUnlocksRefreshPacket;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Shared asynchronous claim & refresh pipeline used by both the Config Screen Rewards tab
 * and the {@code /buildscape code <code>} command.
 */
public final class RewardClaimService {

    public record ClaimOutcome(boolean success, String message, List<String> newlyUnlocked) {}

    private RewardClaimService() {}

    public static CompletableFuture<ClaimOutcome> claimCodeAsync(String rawCode) {
        String code = rawCode == null ? "" : rawCode.trim();
        if (code.isEmpty()) {
            return CompletableFuture.completedFuture(new ClaimOutcome(false, "Enter a code first.", List.of()));
        }

        if (!Services.PLATFORM.hasCurrentUser()) {
            return CompletableFuture.completedFuture(new ClaimOutcome(false, "No active Minecraft account.", List.of()));
        }

        UUID uuid = PlayerUnlockManager.parseUuid(Services.PLATFORM.getCurrentUserUuid());
        String username = Services.PLATFORM.getCurrentUserName();
        if (uuid == null || username == null || username.isBlank()) {
            return CompletableFuture.completedFuture(new ClaimOutcome(false, "Could not read Minecraft profile.", List.of()));
        }

        RewardApiClient api = RewardApiClient.getInstance();
        return api.fetchChallenge(uuid, username).thenCompose(challenge -> {
            if (challenge == null || !challenge.ok() || challenge.serverId() == null) {
                String err = challenge != null && challenge.errorMessage() != null
                        ? challenge.errorMessage() : "Could not reach Buildscape Insider Rewards API.";
                return CompletableFuture.completedFuture(new ClaimOutcome(false, err, List.of()));
            }

            return CompletableFuture.supplyAsync(() -> Services.PLATFORM.joinSessionServer(challenge.serverId()))
                    .thenCompose(joined -> {
                        if (!joined) {
                            String detail = ClientSessionBridge.getLastJoinError();
                            return CompletableFuture.completedFuture(new ClaimOutcome(
                                    false,
                                    detail != null && !detail.isBlank()
                                            ? detail
                                            : "Mojang session verification failed. Are you logged into a valid Minecraft account?",
                                    List.of()
                            ));
                        }

                        return api.claimCode(uuid, username, code, challenge.serverId()).thenApply(result -> {
                            if (result == null) {
                                return new ClaimOutcome(false, "API unreachable while claiming code.", List.of());
                            }

                            if (result.catalog() != null && RewardRegistry.applyRemoteCatalog(result.catalog())) {
                                PlayerUnlockManager.invalidateCreativeTabsCache();
                            }

                            if (!result.unlocks().isEmpty() || !result.devUnlocks().isEmpty() || result.isDev()) {
                                boolean dev = result.isDev() || RewardRegistry.isCoreDev(uuid);
                                PlayerUnlockManager.updateClientState(result.unlocks(), result.devUnlocks(), dev);
                            }

                            if (!result.ok()) {
                                String msg = result.errorMessage() != null ? result.errorMessage() : "Code claim failed.";
                                return new ClaimOutcome(false, msg, List.of());
                            }

                            notifyServerRefreshIfConnected();

                            List<String> names = new ArrayList<>();
                            for (String unlockId : result.newlyUnlocked()) {
                                RewardDefinition def = RewardRegistry.getByUnlockId(unlockId);
                                names.add(def != null ? def.displayName() : unlockId);
                            }
                            String msg = names.isEmpty()
                                    ? "Reward redeemed! Unlocks synced."
                                    : "Unlocked: " + String.join(", ", names);
                            return new ClaimOutcome(true, msg, result.newlyUnlocked());
                        });
                    });
        });
    }

    public static CompletableFuture<ClaimOutcome> refreshUnlocksAsync() {
        if (!Services.PLATFORM.hasCurrentUser()) {
            return CompletableFuture.completedFuture(new ClaimOutcome(false, "No active Minecraft account.", List.of()));
        }

        UUID uuid = PlayerUnlockManager.parseUuid(Services.PLATFORM.getCurrentUserUuid());
        String username = Services.PLATFORM.getCurrentUserName();
        if (uuid == null) {
            return CompletableFuture.completedFuture(new ClaimOutcome(false, "Could not read Minecraft UUID.", List.of()));
        }

        notifyServerRefreshIfConnected();

        return RewardApiClient.getInstance().fetchUnlocks(uuid, username).thenApply(res -> {
            if (res == null || !res.ok()) {
                String msg = (res != null && res.errorMessage() != null && !res.errorMessage().isBlank())
                        ? res.errorMessage() : "Offline — using cached unlocks.";
                return new ClaimOutcome(false, msg, List.of());
            }
            if (res.catalog() != null && RewardRegistry.applyRemoteCatalog(res.catalog())) {
                PlayerUnlockManager.invalidateCreativeTabsCache();
            }
            PlayerUnlockManager.noteRemoteStateVersion(res.stateVersion());
            boolean dev = res.isDev() || RewardRegistry.isCoreDev(uuid);
            PlayerUnlockManager.updateClientState(res.unlocks(), res.devUnlocks(), dev);
            return new ClaimOutcome(true, "Unlocks refreshed (" + res.unlocks().size() + " claimed).", List.of());
        });
    }

    private static void notifyServerRefreshIfConnected() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getConnection() != null) {
            mc.execute(() -> PacketFactory.sendToServer(new RequestUnlocksRefreshPacket()));
        }
    }
}
