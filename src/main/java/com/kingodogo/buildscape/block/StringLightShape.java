package com.kingodogo.buildscape.block;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * Shape variants for {@link StringLightBlock} cycled or applied by the Saw.
 */
public enum StringLightShape implements StringRepresentable {
    DEFAULT("default", "Default"),
    CUBE("cube", "Cube"),
    TINY_CUBE("tiny_cube", "Tiny Cube"),
    POINTED("pointed", "Pointed"),
    MEDIUM_POINTED("medium_pointed", "Medium Pointed"),
    TINY_POINTED("tiny_pointed", "Tiny Pointed");

    private final String id;
    private final String displayName;

    StringLightShape(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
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

    public String getTemplateItemId() {
        return switch (this) {
            case CUBE -> "cube_string_light_template";
            case TINY_CUBE -> "tiny_cube_string_light_template";
            case POINTED -> "pointed_string_light_template";
            case MEDIUM_POINTED -> "medium_pointed_string_light_template";
            case TINY_POINTED -> "tiny_pointed_string_light_template";
            case DEFAULT -> null;
        };
    }

    /**
     * Cycles through the 5 additional shapes in fixed order:
     * Cube -> Tiny Cube -> Pointed -> Medium Pointed -> Tiny Pointed -> Cube.
     */
    public StringLightShape nextSawShape() {
        return switch (this) {
            case DEFAULT -> CUBE;
            case CUBE -> TINY_CUBE;
            case TINY_CUBE -> POINTED;
            case POINTED -> MEDIUM_POINTED;
            case MEDIUM_POINTED -> TINY_POINTED;
            case TINY_POINTED -> DEFAULT;
        };
    }

    public static StringLightShape fromId(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        for (StringLightShape shape : values()) {
            if (shape.id.equals(normalized)) {
                return shape;
            }
        }
        return null;
    }
}
