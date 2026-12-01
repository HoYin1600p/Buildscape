package com.kingodogo.buildscape.cfgscreen.ui;

import com.kingodogo.buildscape.config.PillarParticleConfig;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Pure math, color, search, preset, and permission helpers for {@code BuildScapeConfigScreen}.
 */
public final class ConfigScreenMath {

    private ConfigScreenMath() {}

    public static float easeOutSine(float t) {
        return (float) Math.sin(Math.max(0f, Math.min(1f, t)) * Math.PI / 2.0);
    }

    public static float easeInSine(float t) {
        return 1.0f - (float) Math.cos(Math.max(0f, Math.min(1f, t)) * Math.PI / 2.0);
    }

    public static float easeOutCubic(float t) {
        float clamped = Math.max(0f, Math.min(1f, t));
        return 1.0f - (float) Math.pow(1.0f - clamped, 3);
    }

    public static int firstVisibleRow(int viewportY, int startY, int step) {
        return Math.max(0, Math.floorDiv(viewportY - startY, step) - 1);
    }

    public static int endVisibleRow(int viewportY, int viewportHeight, int startY, int step, int count) {
        return Math.min(count, Math.max(0, Math.floorDiv(viewportY + viewportHeight - startY, step) + 1));
    }

    public static int cyclePresetIndex(int currentIndex, int direction, int presetCount) {
        return presetCount <= 0 ? 0 : Math.floorMod(currentIndex + Integer.signum(direction), presetCount);
    }

    public static float interpolatePresetDeleteReveal(long now, long startedAt, float from, float to, int durationMs) {
        float progress = durationMs <= 0 ? 1.0F : Math.min(1.0F, Math.max(0.0F, (now - startedAt) / (float) durationMs));
        return from + (to - from) * progress;
    }

    public static String applyPresetNamePaste(String currentValue, boolean selected, String clipboardValue) {
        String current = currentValue == null ? "" : currentValue;
        String pasted = clipboardValue == null ? "" : clipboardValue.replaceAll("[\\p{Cntrl}\\s]+", " ").trim();
        String combined = selected ? pasted : current + pasted;
        return combined.substring(0, Math.min(32, combined.length()));
    }

    public static String applyPresetNameBackspace(String currentValue, boolean selected) {
        String current = currentValue == null ? "" : currentValue;
        return selected || current.isEmpty() ? "" : current.substring(0, current.length() - 1);
    }

    public static String getNamespaceSelectorLabel(int selectedIndex, List<String> namespaces) {
        return selectedIndex >= 0 && selectedIndex < namespaces.size() ? namespaces.get(selectedIndex) : "All";
    }

    public static int calculateCycleDescriptionWidth(int rowWidth, int controlWidth) {
        return Math.max(1, rowWidth - controlWidth - 20);
    }

    public static String applySearchCharacter(String value, boolean selectAll, char character) {
        return selectAll ? String.valueOf(character) : value + character;
    }

    public static String applySearchBackspace(String value, boolean selectAll) {
        if (selectAll) return "";
        return value.isEmpty() ? value : value.substring(0, value.length() - 1);
    }

    public static float calculateItemContentTransitionAlpha(long now, long startedAt, int duration) {
        if (duration <= 0) return 1.0F;
        float progress = Math.min(1.0F, Math.max(0.0F, (now - startedAt) / (float) duration));
        return 0.45F + 0.55F * easeOutCubic(progress);
    }

    public static boolean shouldCacheTagDiscovery(Collection<String> tags) {
        return tags != null && !tags.isEmpty();
    }

    public static List<String> mergeDiscoveredTags(Collection<String> registryTags, Collection<String> holderTags) {
        Set<String> merged = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (registryTags != null) {
            for (String tag : registryTags) {
                if (tag != null && !tag.isBlank()) merged.add(tag.startsWith("#") ? tag : "#" + tag);
            }
        }
        if (holderTags != null) {
            for (String tag : holderTags) {
                if (tag != null && !tag.isBlank()) merged.add(tag.startsWith("#") ? tag : "#" + tag);
            }
        }
        return new ArrayList<>(merged);
    }

    public static int resolveClientPermissionLevel(int syncedLevel, boolean localLevelTwo, boolean localLevelFour) {
        if (syncedLevel >= 0) return Math.min(PillarParticleConfig.CONFIG_PERMISSION_LEVEL, syncedLevel);
        return localLevelFour ? PillarParticleConfig.CONFIG_PERMISSION_LEVEL : localLevelTwo ? 2 : 0;
    }

    public static float readOnlyFeedbackAlpha(long now, long startedAt) {
        if (startedAt < 0L) return 0.0F;
        long elapsed = Math.max(0L, now - startedAt);
        return elapsed >= 600L ? 0.0F : 1.0F - elapsed / 600.0F;
    }

    public static boolean matchesConfigSearch(String id, String displayName, String query) {
        String normalizedQuery = normalizeSearchText(query);
        if (normalizedQuery.isEmpty()) return true;
        return normalizeSearchText(id).contains(normalizedQuery)
                || normalizeSearchText(displayName).contains(normalizedQuery);
    }

    public static String normalizeSearchText(String value) {
        if (value == null) return "";
        String lower = value.toLowerCase(Locale.ROOT);
        if (lower.startsWith("#")) lower = lower.substring(1);
        return lower.replace('_', ' ').trim();
    }

    public static double adjustConfigValue(double value, int direction, double fineStep, boolean accelerate, double min, double max) {
        double step = accelerate ? fineStep * 5.0D : fineStep;
        double adjusted = Math.round((value + (direction * step)) * 100.0D) / 100.0D;
        return Math.max(min, Math.min(max, adjusted));
    }

    public static int lerpColor(int c1, int c2, float t) {
        int a1 = (c1 >> 24) & 0xFF;
        int r1 = (c1 >> 16) & 0xFF;
        int g1 = (c1 >> 8) & 0xFF;
        int b1 = c1 & 0xFF;

        int a2 = (c2 >> 24) & 0xFF;
        int r2 = (c2 >> 16) & 0xFF;
        int g2 = (c2 >> 8) & 0xFF;
        int b2 = c2 & 0xFF;

        int a = Math.round(a1 + (a2 - a1) * t);
        int r = Math.round(r1 + (r2 - r1) * t);
        int g = Math.round(g1 + (g2 - g1) * t);
        int b = Math.round(b1 + (b2 - b1) * t);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int hsbToRgb(float hue, float saturation, float brightness) {
        int r, g, b;
        if (saturation <= 0.0001f) {
            r = g = b = (int) (brightness * 255.0f + 0.5f);
        } else {
            float h = (hue - (float) Math.floor(hue / 360.0f) * 360.0f) / 60.0f;
            int i = (int) Math.floor(h);
            float f = h - i;
            float p = brightness * (1.0f - saturation);
            float q = brightness * (1.0f - saturation * f);
            float t = brightness * (1.0f - (saturation * (1.0f - f)));
            switch (i) {
                case 0 -> { r = Math.round(brightness * 255); g = Math.round(t * 255); b = Math.round(p * 255); }
                case 1 -> { r = Math.round(q * 255); g = Math.round(brightness * 255); b = Math.round(p * 255); }
                case 2 -> { r = Math.round(p * 255); g = Math.round(brightness * 255); b = Math.round(t * 255); }
                case 3 -> { r = Math.round(p * 255); g = Math.round(q * 255); b = Math.round(brightness * 255); }
                case 4 -> { r = Math.round(t * 255); g = Math.round(p * 255); b = Math.round(brightness * 255); }
                default -> { r = Math.round(brightness * 255); g = Math.round(p * 255); b = Math.round(q * 255); }
            }
        }
        return 0xFF000000 | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    public static void rgbToHsb(int rgb, float[] hsb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float brightness = max / 255.0f;
        float saturation = max == 0 ? 0 : delta / (float) max;
        float hue = 0;
        if (delta > 0.0001f) {
            if (max == r) {
                hue = ((g - b) / delta) % 6.0f;
            } else if (max == g) {
                hue = ((b - r) / delta) + 2.0f;
            } else {
                hue = ((r - g) / delta) + 4.0f;
            }
            hue *= 60.0f;
            if (hue < 0) hue += 360.0f;
        }
        hsb[0] = hue;
        hsb[1] = saturation;
        hsb[2] = brightness;
    }

    public static int parseHexColor(String value) {
        if (value == null) return -1;
        String normalized = value.trim();
        if (normalized.startsWith("#")) normalized = normalized.substring(1);
        if (normalized.length() != 6) return -1;
        try {
            return Integer.parseInt(normalized, 16);
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    public static int scaleBrightness(int color, float ratio) {
        int red = Math.round(((color >> 16) & 0xFF) * ratio);
        int green = Math.round(((color >> 8) & 0xFF) * ratio);
        int blue = Math.round((color & 0xFF) * ratio);
        return 0xFF000000 | (clamp255(red) << 16) | (clamp255(green) << 8) | clamp255(blue);
    }

    public static int clamp255(int val) {
        return Math.max(0, Math.min(255, val));
    }

    public record PresetSideTabGeometry(int x, int y, int width, int height, int centerX, int centerY) {}
    public record PresetPanelGeometry(int x, int y, int width) {}
    public record SidePanelContentGeometry(int headerX, int headerY, int headerWidth,
                                           int contentX, int contentY, int contentWidth, int contentHeight) {}
    public record ItemToolbarGeometry(int filterWidth, int searchWidth, int namespaceWidth, int gap, int totalWidth) {}

    public static PresetSideTabGeometry calculatePresetSideTabGeometry(int frameRight, int tabY, boolean hovered) {
        int width = hovered ? 32 : 30;
        int height = 30;
        int x = frameRight - 2;
        return new PresetSideTabGeometry(x, tabY, width, height, x + width / 2, tabY + height / 2);
    }

    public static PresetPanelGeometry calculatePresetPanelGeometry(int contentX, int contentY, int contentWidth,
                                                                    int contentHeight, int groupHeight, int maximumWidth) {
        int width = Math.min(Math.max(1, maximumWidth), Math.max(1, contentWidth - 16));
        int x = contentX + (contentWidth - width) / 2;
        int y = contentY + Math.max(8, (contentHeight - groupHeight) / 2);
        return new PresetPanelGeometry(x, y, width);
    }

    public static SidePanelContentGeometry calculateSidePanelContentGeometry(int panelX, int panelY, int panelWidth, int panelHeight) {
        int inset = 8;
        int headerY = panelY + 9;
        int headerHeight = 22;
        int contentY = headerY + headerHeight + 4;
        return new SidePanelContentGeometry(panelX + inset, headerY, panelWidth - inset * 2,
                panelX + inset, contentY, panelWidth - inset * 2, panelY + panelHeight - inset - contentY);
    }

    public static ItemToolbarGeometry calculateItemToolbarGeometry(int availableWidth) {
        int gap = 3;
        int safeWidth = Math.max(120, availableWidth);
        int filterWidth = safeWidth >= 255 ? Math.max(60, Math.min(92, safeWidth / 8))
                : Math.max(24, (safeWidth - 51) / 4);
        int namespaceWidth = safeWidth >= 255 ? Math.max(62, Math.min(128, safeWidth / 6)) : Math.max(30, filterWidth);
        int searchWidth = Math.max(1, safeWidth - filterWidth * 3 - namespaceWidth - gap * 4);
        return new ItemToolbarGeometry(filterWidth, searchWidth, namespaceWidth, gap,
                filterWidth * 3 + searchWidth + namespaceWidth + gap * 4);
    }

    public static List<String> getCompactFilterLabels() {
        return List.of("All", "Inventory", "Active");
    }

    public static int getItemToolbarControlHeight() {
        return 15;
    }

    public static int calculateSystemContentHeight(int gap) {
        return 5 * (36 + gap) - gap;
    }

    public static boolean isConfirmedAction(String pendingAction, String requestedAction) {
        return requestedAction != null && requestedAction.equals(pendingAction);
    }

    public static int moveSelection(int current, int direction, int count) {
        if (count <= 0) return 0;
        return Math.floorMod(current + direction, count);
    }

    public static String normalizePresetName(String value) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty()) normalized = "Custom Preset";
        return normalized.substring(0, Math.min(32, normalized.length()));
    }

    public static String formatDimensionName(String dimension) {
        if (dimension == null || dimension.isEmpty()) {
            return "Overworld";
        }
        String dim = dimension.toLowerCase(Locale.ROOT);
        if (dim.contains("overworld")) return "Overworld";
        if (dim.contains("the_nether") || dim.contains("nether")) return "The Nether";
        if (dim.contains("the_end") || dim.contains("end")) return "The End";
        int idx = dim.lastIndexOf(':');
        if (idx >= 0 && idx < dim.length() - 1) {
            dim = dim.substring(idx + 1);
        }
        dim = dim.replace('_', ' ');
        if (dim.isEmpty()) return "";
        return Character.toUpperCase(dim.charAt(0)) + dim.substring(1);
    }
}
