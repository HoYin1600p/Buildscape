package com.kingodogo.buildscape.rewards;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.network.PacketFactory;
import com.kingodogo.buildscape.network.RequestUnlocksRefreshPacket;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Shared asynchronous claim & refresh pipeline used by both the Config Screen Rewards tab
 * and the {@code /buildscape code <code>} command.
 */
public final class RewardClaimService {

    public record ClaimOutcome(boolean success, String message, List<String> newlyUnlocked) {}

    private static final AtomicBoolean LAUNCH_FETCH_STARTED = new AtomicBoolean();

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
                                applyOnClientThread(() ->
                                        PlayerUnlockManager.updateClientStateFromApi(uuid, result.unlocks(), result.devUnlocks(), dev));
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
            applyOnClientThread(() -> PlayerUnlockManager.updateClientStateFromApi(uuid, res.unlocks(), res.devUnlocks(), dev));
            return new ClaimOutcome(true, "Unlocks refreshed (" + res.unlocks().size() + " claimed).", List.of());
        });
    }

    /**
     * Fetches this account's own unlocks from the rewards API once per launch and saves them to the client cache, so
     * the cache fills when the player launches Minecraft while the API is up, not only after a claim or refresh.
     * It does not change the unlocks shown in game (a server sends those) and fails silently when the API is down.
     */
    public static void refreshClientCacheOnce() {
        if (!LAUNCH_FETCH_STARTED.compareAndSet(false, true)) return;
        try {
            if (!Services.PLATFORM.hasCurrentUser()) return;
            UUID uuid = PlayerUnlockManager.parseUuid(Services.PLATFORM.getCurrentUserUuid());
            if (uuid == null) return;
            String username = Services.PLATFORM.getCurrentUserName();
            RewardApiClient.getInstance().fetchUnlocks(uuid, username).thenAccept(res -> {
                if (res == null || !res.ok()) return;
                if (res.catalog() != null && RewardRegistry.applyRemoteCatalog(res.catalog())) {
                    PlayerUnlockManager.invalidateCreativeTabsCache();
                }
                PlayerUnlockManager.saveClientCacheFromApi(uuid, res.unlocks());
                // A shown state the server sent without an API answer merged the older cache; merge the fresh one
                // too, so recording the version below cannot leave that state stale until the version changes.
                // Runs on the client thread so it cannot overwrite a sync packet applied meanwhile.
                Minecraft mc = Minecraft.getInstance();
                if (mc != null) {
                    mc.execute(() -> {
                        PlayerUnlockManager.PlayerUnlockState cs = PlayerUnlockManager.getClientState();
                        if (cs != PlayerUnlockManager.PlayerUnlockState.EMPTY && !cs.isApiVerified()) {
                            PlayerUnlockManager.updateClientState(cs.getUnlocks(), cs.getDevUnlocks(), cs.isDev(), false);
                        }
                    });
                }
                // Record the version so the first stale check (a tooltip hover) does not refetch unchanged state.
                PlayerUnlockManager.noteRemoteStateVersionIfUnknown(res.stateVersion());
            });
        } catch (RuntimeException e) {
            BuildscapeCommon.LOGGER.debug("Buildscape: launch rewards fetch skipped: {}", e.getMessage());
        }
    }

    /**
     * The API answer arrives on the HTTP client's thread, while a sync packet from the server applies state on the
     * client thread. Both read, rebuild and write the client state, so the API answer is applied on the client
     * thread too and cannot interleave with (or be overwritten halfway by) a packet.
     */
    private static void applyOnClientThread(Runnable apply) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.isSameThread()) {
            apply.run();
        } else {
            mc.execute(apply);
        }
    }

    private static void notifyServerRefreshIfConnected() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getConnection() != null) {
            mc.execute(() -> PacketFactory.sendToServer(new RequestUnlocksRefreshPacket()));
        }
    }
}
