package com.kingodogo.buildscape.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.nbt.CompoundTag;

import java.io.File;
import java.io.FileReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class CosmeticsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static CosmeticsConfig INSTANCE;

    private final Map<String, Map<Integer, String>> playerCosmetics = new HashMap<>();
    private final Map<String, Map<String, String>> playerCosmeticColors = new HashMap<>();
    private final Map<String, Boolean> playerCreativeTreeBreaker = new HashMap<>();
    private final Map<String, Boolean> playerShulkerPreview = new HashMap<>();
    private final Map<String, Boolean> playerCushionEntities = new HashMap<>();
    private final Set<String> loadedPlayers = new HashSet<>();
    /** Players whose file failed to read; it is backed up before anything overwrites it. */
    private final Set<String> unreadablePlayers = new HashSet<>();

    private Integer colorPickerX = null;
    private Integer colorPickerY = null;

    private CosmeticsConfig() {
        File dataDir = getDataDir();
        if (!dataDir.exists()) dataDir.mkdirs();

        migrateLegacyData();
        loadGlobalSettings();
    }

    public static synchronized CosmeticsConfig get() {
        if (INSTANCE == null) {
            INSTANCE = new CosmeticsConfig();
        }
        return INSTANCE;
    }

    private File getDataDir() {
        return Services.PLATFORM.getGameDir().resolve("buildscape").resolve("data").toFile();
    }

    private File getPlayerFile(UUID playerUuid) {
        String fileName = (playerUuid != null ? playerUuid.toString() : "global") + "-cosmetic.dat";
        return new File(getDataDir(), fileName);
    }

    private File getGlobalSettingsFile() {
        return new File(getDataDir(), "global-settings.dat");
    }

    private void migrateLegacyData() {
        Path legacyConfigDir = ConfigPaths.root().resolve(BuildscapeCommon.MOD_ID);
        File legacyJson = legacyConfigDir.resolve("equipped-cosmetics.json").toFile();
        File legacyDataDir = legacyConfigDir.toFile();

        if (legacyDataDir.exists() && legacyDataDir.isDirectory()) {
            File[] files = legacyDataDir.listFiles((dir, name) -> name.endsWith(".dat"));
            if (files != null) {
                for (File oldFile : files) {
                    try {
                        File newFile = new File(getDataDir(), oldFile.getName());
                        if (!newFile.exists()) {
                            Files.move(oldFile.toPath(), newFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        } else {
                            oldFile.delete();
                        }
                    } catch (Exception e) {
                        BuildscapeCommon.logError("CosmeticsConfig: Failed to relocate " + oldFile.getName(), e);
                    }
                }
            }
        }

        if (legacyJson.exists()) {
            boolean loadedSuccessfully = false;
            try (FileReader reader = new FileReader(legacyJson)) {
                @SuppressWarnings("unchecked")
                Map<String, Object> loaded = GSON.fromJson(reader, Map.class);
                if (loaded != null) {
                    processLegacyJsonMap(loaded);
                }
                loadedSuccessfully = true;
            } catch (Exception ignored) {
                BuildscapeCommon.LOGGER.warn("Unable to read legacy cosmetics JSON", ignored);
            }

            if (loadedSuccessfully) {
                Path legacyPath = legacyJson.toPath();
                Path backupPath = legacyPath.resolveSibling(legacyJson.getName() + ".bak");
                try {
                    Files.move(legacyPath, backupPath, StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception e) {
                    BuildscapeCommon.LOGGER.warn("Unable to back up migrated legacy cosmetics JSON", e);
                    legacyJson.delete();
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void processLegacyJsonMap(Map<String, Object> loaded) {
        for (Map.Entry<String, Object> entry : loaded.entrySet()) {
            String key = entry.getKey();
            Object val = entry.getValue();

            if (key.equals("global_settings")) {
                if (val instanceof Map) {
                    Map<String, Object> globalData = (Map<String, Object>) val;
                    if (globalData.containsKey("colorPickerX") && globalData.get("colorPickerX") instanceof Number)
                        colorPickerX = ((Number) globalData.get("colorPickerX")).intValue();
                    if (globalData.containsKey("colorPickerY") && globalData.get("colorPickerY") instanceof Number)
                        colorPickerY = ((Number) globalData.get("colorPickerY")).intValue();
                }
                continue;
            }

            UUID uuid = null;
            if (!key.equals("global")) {
                try { uuid = UUID.fromString(key); } catch (Exception e) {
                    BuildscapeCommon.LOGGER.warn("Unrecognized legacy cosmetics player key {}", key, e);
                    // The reference retains the global fallback for unrecognized legacy player keys.
                }
            }

            Map<Integer, String> cosmetics = new HashMap<>();
            Map<String, String> colors = new HashMap<>();

            if (val instanceof Map) {
                Map<String, Object> playerData = (Map<String, Object>) val;

                Object cosObj = playerData.get("cosmetics");
                if (cosObj instanceof Map) {
                    for (Map.Entry<String, Object> cosEntry : ((Map<String, Object>) cosObj).entrySet()) {
                        try {
                            int slot = Integer.parseInt(cosEntry.getKey());
                            if (cosEntry.getValue() instanceof String) cosmetics.put(slot, (String) cosEntry.getValue());
                        } catch (Exception e) {
                            BuildscapeCommon.LOGGER.warn("Skipping malformed cosmetic slot key", e);
                            // The reference skips malformed cosmetic slot keys while retaining valid slots.
                        }
                    }
                }

                Object colObj = playerData.get("colors");
                if (colObj instanceof Map) {
                    for (Map.Entry<String, Object> colEntry : ((Map<String, Object>) colObj).entrySet()) {
                        if (colEntry.getValue() instanceof String) colors.put(colEntry.getKey(), (String) colEntry.getValue());
                    }
                }
            }

            ensureLoaded(uuid);
            playerCosmetics.put(key, cosmetics);
            playerCosmeticColors.put(key, colors);
            savePlayer(uuid);
        }
        saveGlobalSettings();
    }

    /**
     * Reads a player's file once, before anything reads or saves their settings, so saving one setting cannot
     * overwrite the others with blanks. Returns the map key; callers must hold this object's lock.
     */
    private String ensureLoaded(UUID playerUuid) {
        String uuidStr = playerUuid != null ? playerUuid.toString() : "global";
        if (loadedPlayers.add(uuidStr)) loadPlayer(playerUuid);
        return uuidStr;
    }

    private void loadPlayer(UUID playerUuid) {
        File file = getPlayerFile(playerUuid);
        String uuidStr = playerUuid != null ? playerUuid.toString() : "global";

        if (!file.exists()) {
            playerCosmetics.putIfAbsent(uuidStr, null);
            playerCosmeticColors.putIfAbsent(uuidStr, null);
            playerCreativeTreeBreaker.putIfAbsent(uuidStr, false);
            playerShulkerPreview.putIfAbsent(uuidStr, true);
            playerCushionEntities.putIfAbsent(uuidStr, com.kingodogo.buildscape.block.CushionBlock.USE_CUSHION_ENTITIES);
            return;
        }

        try {
            CompoundTag nbt = Services.PLATFORM.readCompressedTag(file);
            if (nbt != null) {
                if (playerUuid != null && Services.PLATFORM.hasTagUUID(nbt, "player_uuid")) {
                    UUID storedUuid = Services.PLATFORM.getTagUUID(nbt, "player_uuid");
                    if (storedUuid == null || !storedUuid.equals(playerUuid)) {
                        BuildscapeCommon.logError("CosmeticsConfig: SECURITY MISMATCH for " + file.getName());
                        unreadablePlayers.add(uuidStr);
                        playerCosmetics.putIfAbsent(uuidStr, null);
                        playerCosmeticColors.putIfAbsent(uuidStr, null);
                        playerCreativeTreeBreaker.putIfAbsent(uuidStr, false);
                        playerShulkerPreview.putIfAbsent(uuidStr, true);
                        playerCushionEntities.putIfAbsent(uuidStr, com.kingodogo.buildscape.block.CushionBlock.USE_CUSHION_ENTITIES);
                        return;
                    }
                }

                Map<Integer, String> cosmetics = new HashMap<>();
                CompoundTag equipped = Services.PLATFORM.getTagCompound(nbt, "equipped_cosmetics");
                if (equipped != null) {
                    for (String key : Services.PLATFORM.getTagKeys(equipped)) {
                        try {
                            cosmetics.put(Integer.parseInt(key), Services.PLATFORM.getTagString(equipped, key, ""));
                        } catch (Exception e) {
                            BuildscapeCommon.LOGGER.warn("Skipping malformed cosmetic slot key", e);
                            // The reference skips malformed cosmetic slot keys while retaining valid slots.
                        }
                    }
                }
                playerCosmetics.put(uuidStr, cosmetics);

                Map<String, String> colors = new HashMap<>();
                CompoundTag colorsTag = Services.PLATFORM.getTagCompound(nbt, "cosmetic_colors");
                if (colorsTag != null) {
                    for (String key : Services.PLATFORM.getTagKeys(colorsTag)) {
                        colors.put(key, Services.PLATFORM.getTagString(colorsTag, key, ""));
                    }
                }
                playerCosmeticColors.put(uuidStr, colors);

                if (nbt.contains("creative_tree_breaker")) {
                    playerCreativeTreeBreaker.put(uuidStr, Services.PLATFORM.getTagBoolean(nbt, "creative_tree_breaker", false));
                } else {
                    playerCreativeTreeBreaker.put(uuidStr, false);
                }

                if (nbt.contains("shulker_preview")) {
                    playerShulkerPreview.put(uuidStr, Services.PLATFORM.getTagBoolean(nbt, "shulker_preview", true));
                } else {
                    playerShulkerPreview.put(uuidStr, true);
                }

                if (nbt.contains("cushion_entities")) {
                    playerCushionEntities.put(uuidStr, Services.PLATFORM.getTagBoolean(nbt, "cushion_entities", false));
                } else {
                    playerCushionEntities.put(uuidStr, false);
                }
            }
        } catch (Exception e) {
            BuildscapeCommon.logError("CosmeticsConfig: Failed to read data for " + uuidStr, e);
            unreadablePlayers.add(uuidStr);
            playerCosmetics.putIfAbsent(uuidStr, null);
            playerCosmeticColors.putIfAbsent(uuidStr, null);
            playerCreativeTreeBreaker.putIfAbsent(uuidStr, false);
            playerShulkerPreview.putIfAbsent(uuidStr, true);
            playerCushionEntities.putIfAbsent(uuidStr, false);
        }
    }

    private void savePlayer(UUID playerUuid) {
        File file = getPlayerFile(playerUuid);
        String uuidStr = playerUuid != null ? playerUuid.toString() : "global";
        if (unreadablePlayers.contains(uuidStr) && !backUpUnreadable(file, uuidStr)) return;

        Map<Integer, String> cosmetics = playerCosmetics.get(uuidStr);
        Map<String, String> colors = playerCosmeticColors.get(uuidStr);

        CompoundTag nbt = new CompoundTag();
        if (playerUuid != null) {
            Services.PLATFORM.putTagUUID(nbt, "player_uuid", playerUuid);
        }

        CompoundTag equippedTag = new CompoundTag();
        if (cosmetics != null) {
            for (Map.Entry<Integer, String> entry : cosmetics.entrySet()) {
                equippedTag.putString(entry.getKey().toString(), entry.getValue());
            }
        }
        nbt.put("equipped_cosmetics", equippedTag);

        CompoundTag colorsTag = new CompoundTag();
        if (colors != null) {
            for (Map.Entry<String, String> entry : colors.entrySet()) {
                colorsTag.putString(entry.getKey(), entry.getValue());
            }
        }
        nbt.put("cosmetic_colors", colorsTag);

        Boolean treeBreaker = playerCreativeTreeBreaker.get(uuidStr);
        if (treeBreaker != null) {
            nbt.putBoolean("creative_tree_breaker", treeBreaker);
        }

        Boolean shulkerPreview = playerShulkerPreview.get(uuidStr);
        if (shulkerPreview != null) {
            nbt.putBoolean("shulker_preview", shulkerPreview);
        }

        Boolean cushionEntities = playerCushionEntities.get(uuidStr);
        if (cushionEntities != null) {
            nbt.putBoolean("cushion_entities", cushionEntities);
        }

        try {
            Services.PLATFORM.writeCompressedTag(file, nbt);
        } catch (Exception e) {
            BuildscapeCommon.logError("CosmeticsConfig: Failed to write data for " + uuidStr, e);
        }
    }

    /** False when the unreadable file could not be copied aside, so it must not be overwritten. */
    private boolean backUpUnreadable(File file, String uuidStr) {
        try {
            if (file.exists()) ConfigBackup.copyCorrupted(file.toPath());
            unreadablePlayers.remove(uuidStr);
            return true;
        } catch (java.io.IOException e) {
            BuildscapeCommon.logError("CosmeticsConfig: Not overwriting unreadable data for " + uuidStr, e);
            return false;
        }
    }

    private void loadGlobalSettings() {
        File file = getGlobalSettingsFile();
        if (file.exists()) {
            try {
                CompoundTag nbt = Services.PLATFORM.readCompressedTag(file);
                if (nbt != null) {
                    if (nbt.contains("colorPickerX")) colorPickerX = Services.PLATFORM.getTagInt(nbt, "colorPickerX", 0);
                    if (nbt.contains("colorPickerY")) colorPickerY = Services.PLATFORM.getTagInt(nbt, "colorPickerY", 0);
                }
            } catch (Exception ignored) {
                BuildscapeCommon.LOGGER.warn("Unable to read global cosmetic settings", ignored);
            }
        }
    }

    private void saveGlobalSettings() {
        File file = getGlobalSettingsFile();
        CompoundTag nbt = new CompoundTag();
        if (colorPickerX != null) nbt.putInt("colorPickerX", colorPickerX);
        if (colorPickerY != null) nbt.putInt("colorPickerY", colorPickerY);

        try {
            Services.PLATFORM.writeCompressedTag(file, nbt);
        } catch (Exception ignored) {
            BuildscapeCommon.LOGGER.warn("Unable to save global cosmetic settings", ignored);
        }
    }

    public synchronized Map<Integer, String> getEquippedCosmetics(UUID playerUuid) {
        String uuidStr = ensureLoaded(playerUuid);
        Map<Integer, String> cosmetics = playerCosmetics.get(uuidStr);
        return cosmetics != null ? new HashMap<>(cosmetics) : new HashMap<>();
    }

    public synchronized void setEquippedCosmetics(UUID playerUuid, Map<Integer, String> cosmeticsBySlot) {
        String uuidStr = ensureLoaded(playerUuid);
        playerCosmetics.put(uuidStr, new HashMap<>(cosmeticsBySlot));
        savePlayer(playerUuid);
    }

    public synchronized void equipCosmetic(UUID playerUuid, int slotIndex, String cosmeticId) {
        String uuidStr = ensureLoaded(playerUuid);

        updateMap(playerCosmetics.computeIfAbsent(uuidStr, k -> new HashMap<>()), slotIndex, cosmeticId);
        savePlayer(playerUuid);
    }

    private void updateMap(Map<Integer, String> map, int slot, String id) {
        map.values().remove(id);
        map.remove(slot);
        if (id != null && !id.isEmpty()) map.put(slot, id);
    }

    public synchronized void unequipCosmetic(UUID playerUuid, int slotIndex) {
        String uuidStr = ensureLoaded(playerUuid);

        Map<Integer, String> playerMap = playerCosmetics.get(uuidStr);
        if (playerMap != null) {
            playerMap.remove(slotIndex);
            savePlayer(playerUuid);
        }
    }

    public synchronized String getCosmeticColor(UUID playerUuid, String cosmeticId) {
        if (cosmeticId == null) return null;
        String uuidStr = ensureLoaded(playerUuid);
        Map<String, String> colors = playerCosmeticColors.get(uuidStr);
        if (colors != null && colors.containsKey(cosmeticId)) return colors.get(cosmeticId);
        Map<String, String> globalColors = playerCosmeticColors.get(ensureLoaded(null));
        return globalColors != null ? globalColors.get(cosmeticId) : null;
    }

    public synchronized void setCosmeticColor(UUID playerUuid, String cosmeticId, String hexColor) {
        if (cosmeticId == null) return;
        String uuidStr = ensureLoaded(playerUuid);

        Map<String, String> colors = playerCosmeticColors.computeIfAbsent(uuidStr, k -> new HashMap<>());
        if (hexColor == null || hexColor.isEmpty()) {
            colors.remove(cosmeticId);
        } else {
            colors.put(cosmeticId, hexColor);
        }
        savePlayer(playerUuid);
    }

    public synchronized boolean getCreativeTreeBreaker(UUID playerUuid) {
        return playerCreativeTreeBreaker.getOrDefault(ensureLoaded(playerUuid), false);
    }

    public synchronized void setCreativeTreeBreaker(UUID playerUuid, boolean enabled) {
        playerCreativeTreeBreaker.put(ensureLoaded(playerUuid), enabled);
        savePlayer(playerUuid);
    }

    public synchronized boolean getShulkerPreview(UUID playerUuid) {
        return playerShulkerPreview.getOrDefault(ensureLoaded(playerUuid), true);
    }

    public synchronized void setShulkerPreview(UUID playerUuid, boolean enabled) {
        playerShulkerPreview.put(ensureLoaded(playerUuid), enabled);
        savePlayer(playerUuid);
    }

    public synchronized boolean getCushionEntities(UUID playerUuid) {
        return playerCushionEntities.getOrDefault(ensureLoaded(playerUuid),
                com.kingodogo.buildscape.block.CushionBlock.USE_CUSHION_ENTITIES);
    }

    public synchronized void setCushionEntities(UUID playerUuid, boolean enabled) {
        String uuidStr = ensureLoaded(playerUuid);
        playerCushionEntities.put(uuidStr, enabled);
        com.kingodogo.buildscape.block.CushionBlock.USE_CUSHION_ENTITIES = enabled;
        savePlayer(playerUuid);
    }

    public int getColorPickerX(int defaultX) {
        return colorPickerX != null ? colorPickerX : defaultX;
    }

    public int getColorPickerY(int defaultY) {
        return colorPickerY != null ? colorPickerY : defaultY;
    }

    public synchronized void setColorPickerPos(int x, int y) {
        this.colorPickerX = x;
        this.colorPickerY = y;
        saveGlobalSettings();
    }
}
