package com.kingodogo.buildscape.config;

import com.kingodogo.buildscape.BuildscapeCommon;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class BuildscapeClientConfig {
    public static final String KEY_HIDE_CONFIG_BUTTON = "HideBuildscapeConfig";
    public static final String KEY_PARALLEL_MODEL_LOADING = "OptimizeBuildscapeModelLoading";
    public static final String KEY_CACHE_MODEL_MATERIALS = "OptimizeBuildscapeModelMaterials";
    public static final String KEY_PARALLEL_MODEL_BAKING = "OptimizeBuildscapeModelBaking";
    public static final String KEY_PARALLEL_BLOCK_STATE_CACHE = "OptimizeBuildscapeBlockStateCache";
    public static final String KEY_MAX_PIPE_NETWORK_SIZE = "MaxPipeNetworkSize";
    public static final String KEY_REWARDS_API_ENABLED = "RewardsApiEnabled";
    public static final String KEY_HOMEMAKER_COOLDOWN_MINUTES = "HomemakerCooldownMinutes";
    public static final String KEY_HOMEMAKER_DESPAWN_DELAY_MINUTES = "HomemakerDespawnDelayMinutes";
    public static final int DEFAULT_MAX_PIPE_NETWORK_SIZE = 512;
    public static final int DEFAULT_HOMEMAKER_COOLDOWN_MINUTES = 30;
    public static final int DEFAULT_HOMEMAKER_DESPAWN_DELAY_MINUTES = 4;
    public static final String KEY_CAKE_STACKING = "isCakeStack";
    public static final String KEY_WATER_BOTTLE_STACKING = "isWaterbottleStack";
    public static final String KEY_UI_THEME = "UITheme";
    public static final String KEY_UI_BACKGROUND = "UIBackground";
    public static final String KEY_SIDE_PANEL_EXPANDED = "SidePanelExpanded";
    public static final String KEY_ANIMATION_SPEED = "AnimationSpeed";
    public static final String KEY_LAST_ACTIVE_TAB = "LastActiveTab";
    public static final String KEY_LAST_PRESET = "LastPreset";
    public static final String KEY_MAX_CUSTOM_PRESETS = "MaxCustomPresets";
    public static final String KEY_PLACEMENT_PREVIEW_OPACITY = "PlacementPreviewOpacity";
    public static final int DEFAULT_CUSTOM_PRESETS = 4;
    public static final int MIN_CUSTOM_PRESETS = 1;
    public static final int MAX_CUSTOM_PRESETS = 32;

    private static final String UNRECOGNIZED = "Unrecognized setting retained with its original value.";
    private static final String[] SECTIONS =
            {"Gameplay", "Performance", "Visuals & particles", "Interface", "Network", "Other"};
    private static final LinkedHashMap<String, String> DEFAULTS = new LinkedHashMap<>();
    private static volatile BuildscapeClientConfig INSTANCE;

    static {
        DEFAULTS.put(KEY_HIDE_CONFIG_BUTTON, "false");
        DEFAULTS.put(KEY_PARALLEL_MODEL_LOADING, "true");
        DEFAULTS.put(KEY_CACHE_MODEL_MATERIALS, "true");
        DEFAULTS.put(KEY_PARALLEL_MODEL_BAKING, "true");
        DEFAULTS.put(KEY_PARALLEL_BLOCK_STATE_CACHE, "true");
        DEFAULTS.put(KEY_MAX_PIPE_NETWORK_SIZE, String.valueOf(DEFAULT_MAX_PIPE_NETWORK_SIZE));
        DEFAULTS.put(KEY_REWARDS_API_ENABLED, "true");
        DEFAULTS.put(KEY_HOMEMAKER_COOLDOWN_MINUTES, String.valueOf(DEFAULT_HOMEMAKER_COOLDOWN_MINUTES));
        DEFAULTS.put(KEY_HOMEMAKER_DESPAWN_DELAY_MINUTES, String.valueOf(DEFAULT_HOMEMAKER_DESPAWN_DELAY_MINUTES));
        DEFAULTS.put(KEY_CAKE_STACKING, "true");
        DEFAULTS.put(KEY_WATER_BOTTLE_STACKING, "true");
        DEFAULTS.put(KEY_UI_THEME, "dark");
        DEFAULTS.put(KEY_UI_BACKGROUND, "none");
        DEFAULTS.put(KEY_SIDE_PANEL_EXPANDED, "false");
        DEFAULTS.put(KEY_ANIMATION_SPEED, "0");
        DEFAULTS.put(KEY_LAST_ACTIVE_TAB, "0");
        DEFAULTS.put(KEY_LAST_PRESET, "");
        DEFAULTS.put(KEY_MAX_CUSTOM_PRESETS, String.valueOf(DEFAULT_CUSTOM_PRESETS));
        DEFAULTS.put(KEY_PLACEMENT_PREVIEW_OPACITY, "60");
    }

    private final Map<String, String> values;
    private volatile int cachedPlacementPreviewOpacity = -1;
    private final Path configDirectory;
    private final boolean client;
    private final Map<String, String> uiValues = new LinkedHashMap<>();
    private boolean readOnly;
    private boolean uiReadOnly;
    private String source;
    private String uiSource;
    private static final Set<String> UI_STATE = Set.of(KEY_LAST_ACTIVE_TAB, KEY_SIDE_PANEL_EXPANDED, KEY_LAST_PRESET);

    private BuildscapeClientConfig() {
        this(ConfigPaths.root());
    }

    BuildscapeClientConfig(Path configDirectory) {
        this(configDirectory, com.kingodogo.buildscape.platform.Services.PLATFORM.isClient());
    }

    BuildscapeClientConfig(Path configDirectory, boolean client) {
        this.configDirectory = configDirectory;
        this.client = client;
        this.values = new LinkedHashMap<>(DEFAULTS);
        load();
    }

    public static BuildscapeClientConfig get() {
        BuildscapeClientConfig config = INSTANCE;
        if (config == null) {
            synchronized (BuildscapeClientConfig.class) {
                config = INSTANCE;
                if (config == null) {
                    config = new BuildscapeClientConfig();
                    INSTANCE = config;
                }
            }
        }
        return config;
    }

    public static synchronized void reload() {
        INSTANCE = new BuildscapeClientConfig();
    }

    private File getConfigFile() {
        File dir = configDirectory.resolve("buildscape").toFile();
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, "buildscape.cfg");
    }

    private File getLegacyConfigFile() {
        return configDirectory.resolve("buildscape.cfg").toFile();
    }

    private void load() {
        File file = getConfigFile();
        File legacyFile = getLegacyConfigFile();

        if (legacyFile.exists() && !file.exists()) {
            try {
                Files.copy(legacyFile.toPath(), file.toPath());
            } catch (IOException e) {
                readOnly = true;
                BuildscapeCommon.LOGGER.warn("BuildscapeClientConfig: Failed to copy legacy config", e);
                file = legacyFile;
            }
        }

        try {
            if (file.exists()) {
                source = ConfigLayoutIO.readText(file.toPath());
                readOnly |= ConfigLayoutIO.protectInvalidEncoding(file.toPath());
                values.putAll(ConfigLayoutIO.readEntries(source));
            }
        } catch (IOException e) {
            readOnly = true;
            // Keep usable entries available, but never rewrite a partially parsed file.
            if (source != null) {
                for (String line : source.split("\\R")) {
                    try { values.putAll(ConfigLayoutIO.readEntries(line)); }
                    catch (IOException ignored) { }
                }
            }
            BuildscapeCommon.LOGGER.warn("BuildscapeClientConfig: Config is read-only because it could not be parsed", e);
        }
        if (client) {
            Path uiFile = configDirectory.resolve("buildscape/ui-state.cfg");
            try {
                if (Files.exists(uiFile)) {
                    uiSource = ConfigLayoutIO.readText(uiFile);
                    uiReadOnly |= ConfigLayoutIO.protectInvalidEncoding(uiFile);
                    uiValues.putAll(ConfigLayoutIO.readEntries(uiSource));
                }
                for (String key : UI_STATE) {
                    uiValues.putIfAbsent(key, values.get(key));
                    values.put(key, uiValues.get(key));
                }
            } catch (IOException e) {
                uiReadOnly = true;
                BuildscapeCommon.LOGGER.warn("BuildscapeClientConfig: UI state is read-only because it could not be parsed", e);
            }
        }
        if (!file.exists()) save();
    }

    /** Returns whether the settings are on disk; false when the file is read-only or could not be written. */
    public synchronized boolean save() {
        if (readOnly) return false;
        try {
            boolean moveState = client && saveUiState();
            StringBuilder text = new StringBuilder("# BuildScape Configuration\n# Changes take effect on the next game launch.\n");
            for (String section : SECTIONS) {
                StringBuilder body = new StringBuilder();
                for (Map.Entry<String, String> entry : values.entrySet()) {
                    String key = entry.getKey();
                    if (moveState && UI_STATE.contains(key)) continue;
                    if (!section.equals(section(key))) continue;
                    body.append("# ").append(description(key)).append('\n');
                    body.append(key).append(" = ").append(entry.getValue()).append('\n');
                }
                // A header with no setting under it would be re-attached to the top of the file on every save.
                if (!body.isEmpty()) text.append("\n# --- ").append(section).append(" ---\n").append(body);
            }
            if (source != null && !hasStaleDescription(source) && ConfigLayoutIO.readEntries(source)
                    .equals(ConfigLayoutIO.readEntries(text.toString()))) return true;
            String retained = source == null ? null : withoutGeneratedComments(source);
            String output = ConfigLayoutIO.retainComments(retained, text.toString(), false);
            ConfigLayoutIO.write(getConfigFile().toPath(), output, source, true);
            source = output;
            return true;
        } catch (IOException e) {
            BuildscapeCommon.LOGGER.warn("BuildscapeClientConfig: Failed to write config", e);
            return false;
        }
    }

    public synchronized String getSaveFailureReason() {
        return readOnly
                ? "the config file is protected because it could not be read safely"
                : "the config file changed on disk or could not be written; check the server log";
    }

    private boolean saveUiState() {
        if (!client || readOnly || uiReadOnly) return false;
        try {
            for (String key : UI_STATE) uiValues.put(key, values.get(key));
            StringBuilder text = new StringBuilder("# BuildScape screen state\n");
            for (Map.Entry<String, String> entry : uiValues.entrySet()) {
                text.append(entry.getKey()).append(" = ").append(entry.getValue()).append('\n');
            }
            String output = ConfigLayoutIO.retainComments(uiSource, text.toString(), false);
            ConfigLayoutIO.write(configDirectory.resolve("buildscape/ui-state.cfg"), output, uiSource, false);
            uiSource = output;
            return true;
        } catch (IOException e) {
            BuildscapeCommon.LOGGER.warn("BuildscapeClientConfig: Failed to save UI state; retaining the old location", e);
            return false;
        }
    }

    private void saveState() {
        if (!client || readOnly) return;
        // One layout migration may be needed; subsequent clicks only touch ui-state.cfg.
        if (source == null || hasOldState()) save();
        else saveUiState();
    }

    private boolean hasOldState() {
        try {
            Map<String, String> old = ConfigLayoutIO.readEntries(source);
            return old.keySet().stream().anyMatch(UI_STATE::contains);
        } catch (IOException e) { return false; }
    }

    private static boolean hasStaleDescription(String text) {
        boolean pending = false;
        for (String line : text.split("\\R")) {
            line = line.trim();
            if (line.equals("# " + UNRECOGNIZED)) {
                pending = true;
            } else if (!line.startsWith("#") && line.indexOf('=') > 0) {
                if (pending && DEFAULTS.containsKey(line.substring(0, line.indexOf('=')).trim())) return true;
                pending = false;
            }
        }
        return false;
    }

    /** Leaves only the user's own comments, so the generated ones are rebuilt in the right places. */
    private static String withoutGeneratedComments(String text) {
        Set<String> generated = new HashSet<>();
        generated.add("# " + UNRECOGNIZED);
        for (String section : SECTIONS) generated.add("# --- " + section + " ---");
        for (String key : DEFAULTS.keySet()) generated.add("# " + description(key));
        return text.lines().filter(line -> !generated.contains(line.trim())).collect(Collectors.joining("\n"));
    }

    private static String section(String key) {
        return switch (key) {
            case KEY_CAKE_STACKING, KEY_WATER_BOTTLE_STACKING, KEY_MAX_PIPE_NETWORK_SIZE,
                    KEY_HOMEMAKER_COOLDOWN_MINUTES, KEY_HOMEMAKER_DESPAWN_DELAY_MINUTES -> "Gameplay";
            case KEY_PLACEMENT_PREVIEW_OPACITY -> "Visuals & particles";
            case KEY_REWARDS_API_ENABLED -> "Network";
            case KEY_PARALLEL_MODEL_LOADING, KEY_CACHE_MODEL_MATERIALS,
                    KEY_PARALLEL_MODEL_BAKING, KEY_PARALLEL_BLOCK_STATE_CACHE -> "Performance";
            case KEY_HIDE_CONFIG_BUTTON, KEY_UI_THEME, KEY_UI_BACKGROUND, KEY_ANIMATION_SPEED,
                    KEY_LAST_ACTIVE_TAB, KEY_SIDE_PANEL_EXPANDED, KEY_LAST_PRESET, KEY_MAX_CUSTOM_PRESETS -> "Interface";
            default -> "Other";
        };
    }

    private static String description(String key) {
        return switch (key) {
            case KEY_CAKE_STACKING -> "Default cake-stacking game rule (stacks of 64).";
            case KEY_WATER_BOTTLE_STACKING -> "Default water-bottle-stacking game rule (stacks of 16).";
            case KEY_MAX_PIPE_NETWORK_SIZE -> "Maximum number of pipes in one network.";
            case KEY_REWARDS_API_ENABLED -> "Contact the BuildScape rewards API (sends each player's UUID and name; servers on join, clients once per launch and when claiming a code). Set false to send nothing: rewards then rely on the local cache only, unverified players are trusted as during an API outage, and code claiming is unavailable. Applies to servers and clients; takes effect on the next game launch.";
            case KEY_PARALLEL_MODEL_LOADING -> "Load bundled block models in parallel.";
            case KEY_CACHE_MODEL_MATERIALS -> "Cache block-model material lookups.";
            case KEY_PARALLEL_MODEL_BAKING -> "Bake bundled block models in parallel.";
            case KEY_PARALLEL_BLOCK_STATE_CACHE -> "Build block-state caches in parallel.";
            case KEY_HIDE_CONFIG_BUTTON -> "Hide the BuildScape button on client screens.";
            case KEY_UI_THEME -> "Color theme for the configuration screen.";
            case KEY_UI_BACKGROUND -> "Background for the configuration screen.";
            case KEY_ANIMATION_SPEED -> "Screen animation speed: 0 smooth, 1 snappy, 2 instant.";
            case KEY_LAST_ACTIVE_TAB -> "Last selected configuration tab (client screen state).";
            case KEY_LAST_PRESET -> "Last preset explicitly applied from the configuration screen.";
            case KEY_SIDE_PANEL_EXPANDED -> "Whether the presets side panel is expanded (client screen state).";
            case KEY_HOMEMAKER_COOLDOWN_MINUTES -> "Minutes between Wandering Homemaker summons (0 to 240).";
            case KEY_HOMEMAKER_DESPAWN_DELAY_MINUTES -> "Minutes before the Wandering Homemaker despawns once sold out (1 to 60).";
            case KEY_MAX_CUSTOM_PRESETS -> "Number of custom preset slots (1 to 32).";
            case KEY_PLACEMENT_PREVIEW_OPACITY -> "Opacity of the placement preview in percent (0 to 100).";
            default -> UNRECOGNIZED;
        };
    }

    // The server thread writes settings while the client thread reads them.
    private synchronized String value(String key, String fallback) {
        return values.getOrDefault(key, fallback);
    }

    private boolean getBoolean(String key) {
        return Boolean.parseBoolean(value(key, DEFAULTS.getOrDefault(key, "false")));
    }

    private int getInt(String key, int fallback) {
        try {
            return Integer.parseInt(value(key, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            // The reference treats malformed numeric settings as their defaults.
            return fallback;
        }
    }

    public boolean isConfigButtonHidden() {
        return getBoolean(KEY_HIDE_CONFIG_BUTTON);
    }

    public boolean isParallelModelLoadingEnabled() {
        return getBoolean(KEY_PARALLEL_MODEL_LOADING);
    }

    public boolean isModelMaterialCacheEnabled() {
        return getBoolean(KEY_CACHE_MODEL_MATERIALS);
    }

    public boolean isParallelModelBakingEnabled() {
        return getBoolean(KEY_PARALLEL_MODEL_BAKING);
    }

    public boolean isParallelBlockStateCacheEnabled() {
        return getBoolean(KEY_PARALLEL_BLOCK_STATE_CACHE);
    }

    public boolean isRewardsApiEnabled() {
        return getBoolean(KEY_REWARDS_API_ENABLED);
    }

    public int getMaxPipeNetworkSize() {
        return Math.max(16, Math.min(1024, getInt(KEY_MAX_PIPE_NETWORK_SIZE, DEFAULT_MAX_PIPE_NETWORK_SIZE)));
    }

    public synchronized boolean setMaxPipeNetworkSize(int size) {
        values.put(KEY_MAX_PIPE_NETWORK_SIZE, String.valueOf(Math.max(16, Math.min(1024, size))));
        return save();
    }

    public int getHomemakerCooldownMinutes() {
        return Math.max(0, Math.min(240, getInt(KEY_HOMEMAKER_COOLDOWN_MINUTES, DEFAULT_HOMEMAKER_COOLDOWN_MINUTES)));
    }

    public synchronized boolean setHomemakerCooldownMinutes(int minutes) {
        values.put(KEY_HOMEMAKER_COOLDOWN_MINUTES, String.valueOf(Math.max(0, Math.min(240, minutes))));
        return save();
    }

    public int getHomemakerDespawnDelayMinutes() {
        return Math.max(1, Math.min(60, getInt(KEY_HOMEMAKER_DESPAWN_DELAY_MINUTES, DEFAULT_HOMEMAKER_DESPAWN_DELAY_MINUTES)));
    }

    public synchronized boolean setHomemakerDespawnDelayMinutes(int minutes) {
        values.put(KEY_HOMEMAKER_DESPAWN_DELAY_MINUTES, String.valueOf(Math.max(1, Math.min(60, minutes))));
        return save();
    }

    public boolean isCakeStackingEnabled() {
        return getBoolean(KEY_CAKE_STACKING);
    }

    public boolean isWaterBottleStackingEnabled() {
        return getBoolean(KEY_WATER_BOTTLE_STACKING);
    }

    public String getUiTheme() {
        return value(KEY_UI_THEME, "dark");
    }

    public synchronized void setUiTheme(String theme) {
        values.put(KEY_UI_THEME, theme != null ? theme : "dark");
        save();
    }

    public String getUiBackground() {
        return value(KEY_UI_BACKGROUND, "none");
    }

    public synchronized void setUiBackground(String background) {
        values.put(KEY_UI_BACKGROUND, background != null ? background : "none");
        save();
    }

    public boolean isSidePanelExpanded() {
        return getBoolean(KEY_SIDE_PANEL_EXPANDED);
    }

    public synchronized void setSidePanelExpanded(boolean expanded) {
        values.put(KEY_SIDE_PANEL_EXPANDED, String.valueOf(expanded));
        saveState();
    }

    public int getAnimationSpeedIndex() {
        return getInt(KEY_ANIMATION_SPEED, 0);
    }

    public synchronized void setAnimationSpeedIndex(int index) {
        values.put(KEY_ANIMATION_SPEED, String.valueOf(index));
        save();
    }

    public int getPlacementPreviewOpacity() {
        int cached = cachedPlacementPreviewOpacity;
        if (cached >= 0) return cached;
        int val = Math.max(0, Math.min(100, getInt(KEY_PLACEMENT_PREVIEW_OPACITY, 60)));
        cachedPlacementPreviewOpacity = val;
        return val;
    }

    /** Changes the value in memory only; call {@link #save()} when the adjustment ends. */
    public synchronized void setPlacementPreviewOpacity(int opacity) {
        int clamped = Math.max(0, Math.min(100, opacity));
        cachedPlacementPreviewOpacity = clamped;
        values.put(KEY_PLACEMENT_PREVIEW_OPACITY, String.valueOf(clamped));
    }

    public int getLastActiveTab() {
        return getInt(KEY_LAST_ACTIVE_TAB, 0);
    }

    public String getLastPreset() {
        return value(KEY_LAST_PRESET, "");
    }

    public synchronized void setLastPreset(String key) {
        String normalized = key == null || key.isBlank() ? "default" : key;
        if (normalized.equals(getLastPreset())) return;
        values.put(KEY_LAST_PRESET, normalized);
        saveState();
    }

    public int getMaxCustomPresets() {
        return clampCustomPresets(getInt(KEY_MAX_CUSTOM_PRESETS, DEFAULT_CUSTOM_PRESETS));
    }

    public static int clampCustomPresets(int slots) {
        return Math.max(MIN_CUSTOM_PRESETS, Math.min(MAX_CUSTOM_PRESETS, slots));
    }

    public synchronized void setLastActiveTab(int tab) {
        values.put(KEY_LAST_ACTIVE_TAB, String.valueOf(tab));
        saveState();
    }
}
