package com.kingodogo.buildscape.rewards;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kingodogo.buildscape.BuildscapeCommon;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous HTTP client for the Buildscape DGA Codes Cloudflare Worker API.
 */
public final class DgaCodesApiClient {

    private static final String DEFAULT_BASE_URL = "https://buildscape-apis.kyroxova.workers.dev";
    private static final int TIMEOUT_SECONDS = 10;
    private static final DgaCodesApiClient INSTANCE = new DgaCodesApiClient();

    private final HttpClient httpClient;
    private final Gson gson;

    private DgaCodesApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .build();
        this.gson = new GsonBuilder().create();
    }

    public static DgaCodesApiClient getInstance() {
        return INSTANCE;
    }

    public record ChallengeResult(boolean ok, String serverId, int expiresIn, String errorCode, String errorMessage) {}

    public record ClaimResult(
            boolean ok,
            String code,
            List<String> newlyUnlocked,
            Set<String> unlocks,
            Set<String> devUnlocks,
            boolean isDev,
            String errorCode,
            String errorMessage
    ) {}

    public record UnlocksResult(
            boolean ok,
            Set<String> unlocks,
            Set<String> devUnlocks,
            boolean isDev,
            String errorCode,
            String errorMessage
    ) {}

    private static String resolveBaseUrl() {
        String override = System.getProperty("buildscape.codes.apiUrl");
        String url = (override != null && !override.isBlank()) ? override.trim() : DEFAULT_BASE_URL;
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    private static boolean isAllowedUrl(String url) {
        return url.startsWith("https://")
                || url.startsWith("http://127.0.0.1")
                || url.startsWith("http://localhost");
    }

    public CompletableFuture<ChallengeResult> fetchChallenge(UUID uuid, String username) {
        if (uuid == null || username == null || username.isBlank()) {
            return CompletableFuture.completedFuture(
                    new ChallengeResult(false, null, 0, "INVALID_REQUEST", "Player identity unavailable."));
        }
        String url = resolveBaseUrl() + "/challenge?uuid=" + encode(uuid.toString())
                + "&username=" + encode(username.trim());
        if (!isAllowedUrl(url)) {
            return CompletableFuture.completedFuture(
                    new ChallengeResult(false, null, 0, "INSECURE_URL", "HTTPS is required."));
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .header("Accept", "application/json")
                .header("User-Agent", "BuildScape-Mod/1.0")
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> {
                    JsonObject obj = parseJsonObject(res.body());
                    if (res.statusCode() >= 200 && res.statusCode() < 300 && obj != null && getBool(obj, "ok", true)) {
                        String serverId = getString(obj, "serverId");
                        int expiresIn = getInt(obj, "expiresIn", 60);
                        if (serverId != null && !serverId.isBlank()) {
                            return new ChallengeResult(true, serverId, expiresIn, null, null);
                        }
                    }
                    String errCode = getString(obj, "code");
                    String errMsg = getString(obj, "error");
                    return new ChallengeResult(false, null, 0,
                            errCode != null ? errCode : "HTTP_" + res.statusCode(),
                            errMsg != null ? errMsg : "Failed to obtain verification challenge.");
                })
                .exceptionally(ex -> {
                    BuildscapeCommon.LOGGER.warn("Buildscape Insider Rewards /challenge failed: {}", ex.getMessage());
                    return new ChallengeResult(false, null, 0, "OFFLINE", "Could not reach Buildscape Insider Rewards API.");
                });
    }

    public CompletableFuture<ClaimResult> claimCode(UUID uuid, String username, String code, String serverId) {
        if (uuid == null || username == null || username.isBlank() || code == null || code.isBlank() || serverId == null) {
            return CompletableFuture.completedFuture(new ClaimResult(
                    false, code, List.of(), Set.of(), Set.of(), false, "INVALID_REQUEST", "Missing claim fields."));
        }
        String url = resolveBaseUrl() + "/claim";
        if (!isAllowedUrl(url)) {
            return CompletableFuture.completedFuture(new ClaimResult(
                    false, code, List.of(), Set.of(), Set.of(), false, "INSECURE_URL", "HTTPS is required."));
        }

        JsonObject body = new JsonObject();
        body.addProperty("uuid", uuid.toString());
        body.addProperty("username", username.trim());
        body.addProperty("code", code.trim());
        body.addProperty("serverId", serverId);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("User-Agent", "BuildScape-Mod/1.0")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> {
                    JsonObject obj = parseJsonObject(res.body());
                    boolean ok = res.statusCode() >= 200 && res.statusCode() < 300 && obj != null && getBool(obj, "ok", false);
                    List<String> newlyUnlocked = getStringList(obj, "newlyUnlocked");
                    Set<String> unlocks = new LinkedHashSet<>(getStringList(obj, "unlocks"));
                    Set<String> devUnlocks = new LinkedHashSet<>(getStringList(obj, "devUnlocks"));
                    boolean isDev = getBool(obj, "isDev", false);
                    String errCode = getString(obj, "code");
                    String errMsg = getString(obj, "error");
                    if (ok) {
                        return new ClaimResult(true, getString(obj, "code"), newlyUnlocked, unlocks, devUnlocks, isDev, null, null);
                    }
                    return new ClaimResult(false, code, newlyUnlocked, unlocks, devUnlocks, isDev,
                            errCode != null ? errCode : "HTTP_" + res.statusCode(),
                            errMsg != null ? errMsg : "Code claim failed (" + res.statusCode() + ").");
                })
                .exceptionally(ex -> {
                    BuildscapeCommon.LOGGER.warn("Buildscape Insider Rewards /claim failed: {}", ex.getMessage());
                    return new ClaimResult(false, code, List.of(), Set.of(), Set.of(), false,
                            "OFFLINE", "Could not reach Buildscape Insider Rewards API.");
                });
    }

    public CompletableFuture<UnlocksResult> fetchUnlocks(UUID uuid, String username) {
        if (uuid == null) {
            return CompletableFuture.completedFuture(
                    new UnlocksResult(false, Set.of(), Set.of(), false, "INVALID_REQUEST", "UUID required."));
        }
        StringBuilder urlBuilder = new StringBuilder(resolveBaseUrl())
                .append("/unlocks?uuid=").append(encode(uuid.toString()));
        if (username != null && !username.isBlank()) {
            urlBuilder.append("&username=").append(encode(username.trim()));
        }
        String url = urlBuilder.toString();
        if (!isAllowedUrl(url)) {
            return CompletableFuture.completedFuture(
                    new UnlocksResult(false, Set.of(), Set.of(), false, "INSECURE_URL", "HTTPS is required."));
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .header("Accept", "application/json")
                .header("User-Agent", "BuildScape-Mod/1.0")
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> {
                    JsonObject obj = parseJsonObject(res.body());
                    if (res.statusCode() >= 200 && res.statusCode() < 300 && obj != null && getBool(obj, "ok", true)) {
                        Set<String> unlocks = new LinkedHashSet<>(getStringList(obj, "unlocks"));
                        Set<String> devUnlocks = new LinkedHashSet<>(getStringList(obj, "devUnlocks"));
                        boolean isDev = getBool(obj, "isDev", false);
                        return new UnlocksResult(true, unlocks, devUnlocks, isDev, null, null);
                    }
                    return new UnlocksResult(false, Set.of(), Set.of(), false,
                            getString(obj, "code"), getString(obj, "error"));
                })
                .exceptionally(ex -> {
                    BuildscapeCommon.LOGGER.debug("DGA Codes /unlocks unavailable: {}", ex.getMessage());
                    return new UnlocksResult(false, Set.of(), Set.of(), false, "OFFLINE", ex.getMessage());
                });
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static JsonObject parseJsonObject(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            JsonElement el = JsonParser.parseString(raw);
            return el.isJsonObject() ? el.getAsJsonObject() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String getString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return null;
        try {
            return obj.get(key).getAsString();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static boolean getBool(JsonObject obj, String key, boolean fallback) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        try {
            return obj.get(key).getAsBoolean();
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private static int getInt(JsonObject obj, String key, int fallback) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        try {
            return obj.get(key).getAsInt();
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private static List<String> getStringList(JsonObject obj, String key) {
        List<String> list = new ArrayList<>();
        if (obj == null || !obj.has(key) || !obj.get(key).isJsonArray()) return list;
        JsonArray arr = obj.getAsJsonArray(key);
        for (JsonElement el : arr) {
            if (el.isJsonPrimitive()) {
                String s = el.getAsString().trim();
                if (!s.isEmpty()) list.add(s);
            }
        }
        return list;
    }
}
