package com.kingodogo.buildscape.rewards;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kingodogo.buildscape.BuildscapeCommon;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;

/**
 * Asynchronous HTTP client for the Buildscape Rewards Cloudflare Worker API.
 */
public final class RewardApiClient {

    private static final String DEFAULT_BASE_URL = "https://buildscape.kyroxova.workers.dev";
    private static final int TIMEOUT_SECONDS = 10;
    private static final int MAX_BODY_BYTES = 1024 * 1024;
    private static final RewardApiClient INSTANCE = new RewardApiClient();

    private final HttpClient httpClient;
    private final Gson gson;

    private RewardApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .build();
        this.gson = new GsonBuilder().create();
    }

    public static RewardApiClient getInstance() {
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
            List<RewardDefinition> catalog,
            String errorCode,
            String errorMessage
    ) {}

    public record UnlocksResult(
            boolean ok,
            Set<String> unlocks,
            Set<String> devUnlocks,
            boolean isDev,
            List<RewardDefinition> catalog,
            String stateVersion,
            String errorCode,
            String errorMessage,
            /*
             * True when the API gave no answer for the player (network failure, 5xx, 408, 429, a 4xx without the
             * API's own JSON refusal, an unreadable body). Set only by
             * this client, never read from a response body; a failure with outage false is a positive answer.
             */
            boolean outage
    ) {}

    // Error codes this client sets on an outage. Informational only: the outage flag, not the code, decides.
    /** No connection or no response at all. */
    public static final String ERROR_OFFLINE = "OFFLINE";
    /** A 5xx, an unexpected non-4xx status or an unreadable 2xx body. */
    public static final String ERROR_UNAVAILABLE = "UNAVAILABLE";
    /** HTTP 429. */
    public static final String ERROR_RATE_LIMITED = "RATE_LIMITED";
    /** The rewards API is switched off in buildscape.cfg; nothing was sent. */
    public static final String ERROR_DISABLED = "DISABLED";
    private static final String DISABLED_MESSAGE = "The rewards API is turned off (RewardsApiEnabled in buildscape.cfg).";

    private static String resolveBaseUrl() {
        String override = System.getProperty("buildscape.codes.apiUrl");
        String url = (override != null && !override.isBlank()) ? override.trim() : DEFAULT_BASE_URL;
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    /**
     * https with a real host is always allowed; plain http only when the parsed host is exactly localhost,
     * 127.0.0.1 or [::1]. The host is compared after parsing, so {@code http://localhost.example.com} or
     * {@code http://127.0.0.1.example.com} do not pass as local addresses.
     */
    static boolean isAllowedUrl(String url) {
        if (url == null) return false;
        final URI uri;
        try {
            uri = new URI(url.trim());
        } catch (java.net.URISyntaxException e) {
            return false;
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || host == null || host.isEmpty() || uri.getUserInfo() != null) return false;
        if ("https".equalsIgnoreCase(scheme)) return true;
        if (!"http".equalsIgnoreCase(scheme)) return false;
        return "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "[::1]".equals(host);
    }

    /**
     * The serverId the API returns is passed to the Mojang session join, so it must look like a plain token: 8 to
     * 128 characters from letters, digits and . _ : + / = -. Anything else (whitespace, control characters, an
     * absurd length) is refused before the join.
     */
    static boolean isValidServerId(String serverId) {
        if (serverId == null) return false;
        int length = serverId.length();
        if (length < 8 || length > 128) return false;
        for (int i = 0; i < length; i++) {
            char c = serverId.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '.' || c == '_' || c == ':' || c == '+' || c == '/' || c == '=' || c == '-';
            if (!ok) return false;
        }
        return true;
    }

    /**
     * Server and client switch for every request to the rewards API (BuildscapeClientConfig
     * {@code RewardsApiEnabled}, default true). While off, no player UUID or name leaves the machine.
     */
    public static boolean isApiEnabled() {
        try {
            return com.kingodogo.buildscape.config.BuildscapeClientConfig.get().isRewardsApiEnabled();
        } catch (RuntimeException | LinkageError e) {
            return true;
        }
    }

    public CompletableFuture<ChallengeResult> fetchChallenge(UUID uuid, String username) {
        if (uuid == null || username == null || username.isBlank()) {
            return CompletableFuture.completedFuture(
                    new ChallengeResult(false, null, 0, "INVALID_REQUEST", "Player identity unavailable."));
        }
        if (!isApiEnabled()) {
            return CompletableFuture.completedFuture(
                    new ChallengeResult(false, null, 0, ERROR_DISABLED, DISABLED_MESSAGE));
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

        return send(request)
                .thenApply(res -> {
                    JsonObject obj = parseJsonObject(res.body());
                    if (res.statusCode() >= 200 && res.statusCode() < 300 && obj != null && getBool(obj, "ok", true)) {
                        String serverId = getString(obj, "serverId");
                        int expiresIn = getInt(obj, "expiresIn", 60);
                        if (isValidServerId(serverId)) {
                            return new ChallengeResult(true, serverId, expiresIn, null, null);
                        }
                        if (serverId != null && !serverId.isBlank()) {
                            return new ChallengeResult(false, null, 0, "INVALID_SERVER_ID",
                                    "The rewards API sent a malformed verification challenge.");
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
                    false, code, List.of(), Set.of(), Set.of(), false, null, "INVALID_REQUEST", "Missing claim fields."));
        }
        if (!isApiEnabled()) {
            return CompletableFuture.completedFuture(new ClaimResult(
                    false, code, List.of(), Set.of(), Set.of(), false, null, ERROR_DISABLED, DISABLED_MESSAGE));
        }
        String url = resolveBaseUrl() + "/claim";
        if (!isAllowedUrl(url)) {
            return CompletableFuture.completedFuture(new ClaimResult(
                    false, code, List.of(), Set.of(), Set.of(), false, null, "INSECURE_URL", "HTTPS is required."));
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

        return send(request)
                .thenApply(res -> {
                    JsonObject obj = parseJsonObject(res.body());
                    boolean ok = res.statusCode() >= 200 && res.statusCode() < 300 && obj != null && getBool(obj, "ok", false);
                    List<String> newlyUnlocked = getStringList(obj, "newlyUnlocked");
                    Set<String> unlocks = new LinkedHashSet<>(getStringList(obj, "unlocks"));
                    Set<String> devUnlocks = new LinkedHashSet<>(getStringList(obj, "devUnlocks"));
                    boolean isDev = getBool(obj, "isDev", false);
                    List<RewardDefinition> catalog = getCatalog(obj);
                    String errCode = getString(obj, "code");
                    String errMsg = getString(obj, "error");
                    if (ok) {
                        return new ClaimResult(true, getString(obj, "code"), newlyUnlocked, unlocks, devUnlocks, isDev, catalog, null, null);
                    }
                    return new ClaimResult(false, code, newlyUnlocked, unlocks, devUnlocks, isDev, catalog,
                            errCode != null ? errCode : "HTTP_" + res.statusCode(),
                            errMsg != null ? errMsg : "Code claim failed (" + res.statusCode() + ").");
                })
                .exceptionally(ex -> {
                    BuildscapeCommon.LOGGER.warn("Buildscape Insider Rewards /claim failed: {}", ex.getMessage());
                    return new ClaimResult(false, code, List.of(), Set.of(), Set.of(), false, null,
                            "OFFLINE", "Could not reach Buildscape Insider Rewards API.");
                });
    }

    public CompletableFuture<UnlocksResult> fetchUnlocks(UUID uuid, String username) {
        if (uuid == null) {
            return CompletableFuture.completedFuture(
                    new UnlocksResult(false, Set.of(), Set.of(), false, null, null, "INVALID_REQUEST", "UUID required.",
                            false));
        }
        if (!isApiEnabled()) {
            return CompletableFuture.completedFuture(networkFailure(DISABLED_MESSAGE, ERROR_DISABLED));
        }
        StringBuilder urlBuilder = new StringBuilder(resolveBaseUrl())
                .append("/unlocks?uuid=").append(encode(uuid.toString()));
        if (username != null && !username.isBlank()) {
            urlBuilder.append("&username=").append(encode(username.trim()));
        }
        String url = urlBuilder.toString();
        if (!isAllowedUrl(url)) {
            return CompletableFuture.completedFuture(
                    new UnlocksResult(false, Set.of(), Set.of(), false, null, null, "INSECURE_URL", "HTTPS is required.",
                            false));
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .header("Accept", "application/json")
                .header("User-Agent", "BuildScape-Mod/1.0")
                .GET()
                .build();

        return send(request)
                .thenApply(res -> classifyUnlocksResponse(res.statusCode(), res.body()))
                .exceptionally(ex -> {
                    BuildscapeCommon.LOGGER.debug("Buildscape Rewards /unlocks unavailable: {}", ex.getMessage());
                    return networkFailure(ex.getMessage());
                });
    }

    /**
     * Turns an /unlocks HTTP answer into a result. A 2xx with the API's JSON and ok not false is a success. A
     * refusal (outage false) is the API's own JSON answer, ok:false or its own error code, on a 2xx or a 4xx other
     * than 408 and 429. Anything else is an outage: 5xx, 408, 429, a 4xx page from a CDN or proxy without that JSON,
     * an unreadable body, or any other status.
     */
    static UnlocksResult classifyUnlocksResponse(int status, String body) {
        JsonObject obj = parseJsonObject(body);
        if (status >= 200 && status < 300 && obj != null && getBool(obj, "ok", true)) {
            Set<String> unlocks = new LinkedHashSet<>(getStringList(obj, "unlocks"));
            Set<String> devUnlocks = new LinkedHashSet<>(getStringList(obj, "devUnlocks"));
            boolean isDev = getBool(obj, "isDev", false);
            List<RewardDefinition> catalog = getCatalog(obj);
            String stateVersion = getString(obj, "stateVersion");
            return new UnlocksResult(true, unlocks, devUnlocks, isDev, catalog, stateVersion, null, null, false);
        }
        boolean apiJsonRefusal = obj != null
                && ((obj.has("ok") && !getBool(obj, "ok", true)) || getString(obj, "code") != null);
        boolean positiveAnswer = apiJsonRefusal
                && ((status >= 200 && status < 300)
                    || (status >= 400 && status < 500 && status != 408 && status != 429));
        if (!positiveAnswer) {
            String code = status == 429 ? ERROR_RATE_LIMITED : ERROR_UNAVAILABLE;
            return new UnlocksResult(false, Set.of(), Set.of(), false, null, null,
                    code, getString(obj, "error"), true);
        }
        return new UnlocksResult(false, Set.of(), Set.of(), false, null, null,
                getString(obj, "code"), getString(obj, "error"), false);
    }

    /** The result for a request that got no response at all (connection failure, timeout): an outage. */
    static UnlocksResult networkFailure(String message) {
        return networkFailure(message, ERROR_OFFLINE);
    }

    private static UnlocksResult networkFailure(String message, String code) {
        return new UnlocksResult(false, Set.of(), Set.of(), false, null, null, code, message, true);
    }

    public CompletableFuture<String> fetchStateVersion() {
        String url = resolveBaseUrl() + "/version";
        if (!isApiEnabled() || !isAllowedUrl(url)) {
            return CompletableFuture.completedFuture(null);
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(5))
                .header("Accept", "application/json")
                .header("User-Agent", "BuildScape-Mod/1.0")
                .GET()
                .build();
        return send(request)
                .thenApply(res -> {
                    JsonObject obj = parseJsonObject(res.body());
                    if (res.statusCode() >= 200 && res.statusCode() < 300 && obj != null && getBool(obj, "ok", true)) {
                        return getString(obj, "version");
                    }
                    return null;
                })
                .exceptionally(ex -> null);
    }

    /** Sends with a capped body, and cancels the exchange when it fails or takes too long. */
    private CompletableFuture<HttpResponse<String>> send(HttpRequest request) {
        CompletableFuture<HttpResponse<String>> sent = httpClient.sendAsync(request, boundedString(MAX_BODY_BYTES));
        CompletableFuture<HttpResponse<String>> result = sent.copy().orTimeout(15, TimeUnit.SECONDS);
        result.whenComplete((response, failure) -> {
            if (failure != null) sent.cancel(true);
        });
        return result;
    }

    static HttpResponse.BodyHandler<String> boundedString(int maxBytes) {
        return info -> new HttpResponse.BodySubscriber<String>() {
            private final CompletableFuture<String> body = new CompletableFuture<>();
            private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            private Flow.Subscription subscription;

            @Override
            public CompletionStage<String> getBody() {
                return body;
            }

            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                this.subscription = subscription;
                subscription.request(Long.MAX_VALUE);
            }

            @Override
            public void onNext(List<ByteBuffer> buffers) {
                if (body.isDone()) return;
                for (ByteBuffer buffer : buffers) {
                    if (buffer.remaining() > maxBytes - bytes.size()) {
                        subscription.cancel();
                        body.completeExceptionally(new IOException("Response body exceeds " + maxBytes + " bytes"));
                        return;
                    }
                    byte[] chunk = new byte[buffer.remaining()];
                    buffer.get(chunk);
                    bytes.write(chunk, 0, chunk.length);
                }
            }

            @Override
            public void onError(Throwable failure) {
                body.completeExceptionally(failure);
            }

            @Override
            public void onComplete() {
                body.complete(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            }
        };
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

    private static List<RewardDefinition> getCatalog(JsonObject obj) {
        if (obj == null || !obj.has("catalog") || !obj.get("catalog").isJsonArray()) {
            return null;
        }
        return RewardRegistry.parseCatalogJson(obj.getAsJsonArray("catalog"));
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
