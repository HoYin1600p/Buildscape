package com.kingodogo.buildscape.block;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * Shape variants for {@link StarBlock} cycled or applied by the Saw.
 */
public enum StarShape implements StringRepresentable {
    CLASSIC("classic", "Classic Star", "classic_star", "classic_star_template"),
    NO_BASE("no_base", "No Base Star", "star_no_base", "star_no_base_template");

    private final String id;
    private final String displayName;
    private final String templateKey;
    private final String templateItemId;

    StarShape(String id, String displayName, String templateKey, String templateItemId) {
        this.id = id;
        this.displayName = displayName;
        this.templateKey = templateKey;
        this.templateItemId = templateItemId;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getTemplateKey() {
        return templateKey;
    }

    public String getTemplateItemId() {
        return templateItemId;
    }

    public StarShape nextShape() {
        return this == CLASSIC ? NO_BASE : CLASSIC;
    }

    public static StarShape fromId(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        for (StarShape shape : values()) {
            if (shape.id.equals(normalized)) {
                return shape;
            }
        }
        return null;
    }

    public static StarShape fromTemplateKey(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        String normalized = key.trim().toLowerCase(Locale.ROOT);
        for (StarShape shape : values()) {
            if (shape.templateKey.equals(normalized)) {
                return shape;
            }
        }
        return null;
    }
}
