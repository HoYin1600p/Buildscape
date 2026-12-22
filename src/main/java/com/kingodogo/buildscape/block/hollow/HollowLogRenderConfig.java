package com.kingodogo.buildscape.block.hollow;

import com.kingodogo.buildscape.block.entity.IBlockEntityReadData;
import com.kingodogo.buildscape.block.entity.IBlockEntityWriteData;
import com.kingodogo.buildscape.platform.Services;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.Direction;

/**
 * Optional per-hollow-log rendering configuration controlling scale, offsets,
 * rotation, interior alignment, wall-clip clamping, and lighting overrides.
 */
public class HollowLogRenderConfig {

    public static final int FULL_BRIGHT_LIGHT = 15728880;
    public static final float INTERIOR_MIN = 0.125F;
    public static final float INTERIOR_MAX = 0.875F;
    public static final float INTERIOR_SPAN = 0.75F;

    public enum Alignment {
        AUTO,
        FLOOR,
        CENTER,
        CEILING
    }

    private float scale = 0.0F;
    private float offsetX = 0.0F;
    private float offsetY = 0.0F;
    private float offsetZ = 0.0F;
    private float rotX = 0.0F;
    private float rotY = 0.0F;
    private float rotZ = 0.0F;
    private Alignment alignment = Alignment.AUTO;
    private boolean axisAligned = true;
    private boolean fullBright = false;
    private boolean clampToInterior = true;

    public float getScale() { return scale; }
    public void setScale(float scale) { this.scale = Math.max(0.0F, Math.min(1.5F, scale)); }

    public float getOffsetX() { return offsetX; }
    public float getOffsetY() { return offsetY; }
    public float getOffsetZ() { return offsetZ; }
    public void setOffsets(float x, float y, float z) {
        this.offsetX = clampOffset(x);
        this.offsetY = clampOffset(y);
        this.offsetZ = clampOffset(z);
    }

    public float getRotX() { return rotX; }
    public float getRotY() { return rotY; }
    public float getRotZ() { return rotZ; }
    public void setRotation(float x, float y, float z) {
        this.rotX = wrapDegrees(x);
        this.rotY = wrapDegrees(y);
        this.rotZ = wrapDegrees(z);
    }

    public void rotateY(float deltaDeg) {
        this.rotY = wrapDegrees(this.rotY + deltaDeg);
    }

    public Alignment getAlignment() { return alignment; }
    public void setAlignment(Alignment alignment) {
        this.alignment = alignment != null ? alignment : Alignment.AUTO;
    }

    public boolean isAxisAligned() { return axisAligned; }
    public void setAxisAligned(boolean axisAligned) { this.axisAligned = axisAligned; }

    public void copyFrom(HollowLogRenderConfig other) {
        if (other == null) return;
        this.scale = other.scale;
        this.offsetX = other.offsetX;
        this.offsetY = other.offsetY;
        this.offsetZ = other.offsetZ;
        this.rotX = other.rotX;
        this.rotY = other.rotY;
        this.rotZ = other.rotZ;
        this.alignment = other.alignment;
        this.axisAligned = other.axisAligned;
        this.fullBright = other.fullBright;
        this.clampToInterior = other.clampToInterior;
    }

    public boolean isFullBright() { return fullBright; }
    public void setFullBright(boolean fullBright) { this.fullBright = fullBright; }
    public boolean toggleFullBright() {
        this.fullBright = !this.fullBright;
        return this.fullBright;
    }

    public boolean isClampToInterior() { return clampToInterior; }
    public void setClampToInterior(boolean clampToInterior) { this.clampToInterior = clampToInterior; }

    public float cycleScalePreset() {
        if (scale <= 0.01F) scale = 0.36F;
        else if (scale < 0.45F) scale = 0.55F;
        else if (scale < 0.65F) scale = 0.75F;
        else scale = 0.0F;
        return scale;
    }

    public float stepScaleUp() {
        if (scale <= 0.01F) scale = 0.26F;
        else if (scale < 0.29F) scale = 0.31F;
        else if (scale < 0.34F) scale = 0.36F;
        return scale;
    }

    public float stepScaleDown() {
        if (scale >= 0.34F) scale = 0.31F;
        else if (scale >= 0.29F) scale = 0.26F;
        else scale = 0.0F;
        return scale;
    }

    public float stepBlockScaleUp() {
        if (scale > 0.01F && scale < 0.30F) scale = 0.0F;
        else if (scale <= 0.01F) scale = 0.72F;
        return scale;
    }

    public float stepBlockScaleDown() {
        if (scale >= 0.30F) scale = 0.0F;
        else scale = 0.25F;
        return scale;
    }

    public Alignment cycleAlignment() {
        Alignment[] values = Alignment.values();
        alignment = values[(alignment.ordinal() + 1) % values.length];
        return alignment;
    }

    public void reset() {
        scale = 0.0F;
        offsetX = 0.0F;
        offsetY = 0.0F;
        offsetZ = 0.0F;
        rotX = 0.0F;
        rotY = 0.0F;
        rotZ = 0.0F;
        alignment = Alignment.AUTO;
        axisAligned = true;
        fullBright = false;
        clampToInterior = true;
    }

    public boolean isDefault() {
        return scale == 0.0F && offsetX == 0.0F && offsetY == 0.0F && offsetZ == 0.0F
                && rotX == 0.0F && rotY == 0.0F && rotZ == 0.0F
                && alignment == Alignment.AUTO && axisAligned && !fullBright && clampToInterior;
    }

    public int resolveLight(int worldLight) {
        return fullBright ? FULL_BRIGHT_LIGHT : worldLight;
    }

    /**
     * Applies interior-safe scaling, alignment, axis orientation, rotation, and offsets.
     *
     * @param isBlockCentered true if the rendered model spans [0..1] (e.g. BlockState),
     *                        false if its origin is centered horizontally on (0,0) (e.g. Entity).
     */
    public void applyTransformWithScale(PoseStack poseStack, Direction.Axis axis,
                                        float forcedScale, float defaultBaseY, boolean isBlockCentered) {
        applyTransformInternal(poseStack, axis, forcedScale, defaultBaseY, isBlockCentered, -1.0F, true);
    }

    public void applyTransform(PoseStack poseStack, Direction.Axis axis,
                               float defaultScale, float defaultBaseY, boolean isBlockCentered) {
        applyTransform(poseStack, axis, defaultScale, defaultBaseY, isBlockCentered, -1.0F);
    }

    public void applyTransform(PoseStack poseStack, Direction.Axis axis,
                               float defaultScale, float defaultBaseY, boolean isBlockCentered,
                               float maxScaleOverride) {
        applyTransformInternal(poseStack, axis, defaultScale, defaultBaseY, isBlockCentered, maxScaleOverride, false);
    }

    private void applyTransformInternal(PoseStack poseStack, Direction.Axis axis,
                                        float defaultScale, float defaultBaseY, boolean isBlockCentered,
                                        float maxScaleOverride, boolean forceDefaultScale) {
        float effectiveScale = (!forceDefaultScale && scale > 0.0F) ? scale : defaultScale;
        if (clampToInterior && !forceDefaultScale) {
            float maxSafeScale = maxScaleOverride > 0.0F
                    ? maxScaleOverride
                    : (isBlockCentered ? INTERIOR_SPAN : Math.max(defaultScale, 0.36F));
            effectiveScale = Math.min(effectiveScale, maxSafeScale);
        }

        float baseY = defaultBaseY;
        if (alignment == Alignment.FLOOR) {
            baseY = INTERIOR_MIN;
        } else if (alignment == Alignment.CENTER) {
            baseY = isBlockCentered ? (0.5F - effectiveScale * 0.5F) : 0.25F;
        } else if (alignment == Alignment.CEILING) {
            baseY = isBlockCentered ? (INTERIOR_MAX - effectiveScale) : (INTERIOR_MAX - 0.55F);
        }

        float tx = 0.5F + offsetX;
        float ty = baseY + offsetY;
        float tz = 0.5F + offsetZ;
        if (clampToInterior) {
            float halfMargin = isBlockCentered ? (effectiveScale * 0.5F) : 0.18F;
            float minCenter = INTERIOR_MIN + halfMargin;
            float maxCenter = INTERIOR_MAX - halfMargin;
            if (minCenter <= maxCenter) {
                tx = Math.max(minCenter, Math.min(maxCenter, tx));
                tz = Math.max(minCenter, Math.min(maxCenter, tz));
            }
            float maxY = isBlockCentered ? (INTERIOR_MAX - effectiveScale) : (INTERIOR_MAX - 0.45F);
            if (INTERIOR_MIN <= maxY) {
                ty = Math.max(INTERIOR_MIN, Math.min(maxY, ty));
            }
        }

        poseStack.translate(tx, ty, tz);

        float totalRotY = rotY + (axisAligned && axis == Direction.Axis.X ? 90.0F : 0.0F);
        if (totalRotY != 0.0F) Services.PLATFORM.rotateY(poseStack, totalRotY);
        if (rotX != 0.0F) Services.PLATFORM.rotateX(poseStack, rotX);
        if (rotZ != 0.0F) Services.PLATFORM.rotateZ(poseStack, rotZ);

        poseStack.scale(effectiveScale, effectiveScale, effectiveScale);

        if (isBlockCentered) {
            poseStack.translate(-0.5D, 0.0D, -0.5D);
        }
    }

    public void writeData(IBlockEntityWriteData data) {
        if (scale != 0.0F) data.putFloat("Scale", scale);
        if (offsetX != 0.0F) data.putFloat("OffsetX", offsetX);
        if (offsetY != 0.0F) data.putFloat("OffsetY", offsetY);
        if (offsetZ != 0.0F) data.putFloat("OffsetZ", offsetZ);
        if (rotX != 0.0F) data.putFloat("RotX", rotX);
        if (rotY != 0.0F) data.putFloat("RotY", rotY);
        if (rotZ != 0.0F) data.putFloat("RotZ", rotZ);
        if (alignment != Alignment.AUTO) data.putString("Alignment", alignment.name());
        if (!axisAligned) data.putBoolean("AxisAligned", false);
        if (fullBright) data.putBoolean("FullBright", true);
        if (!clampToInterior) data.putBoolean("ClampToInterior", false);
    }

    public void readData(IBlockEntityReadData data) {
        scale = data.getFloatOr("Scale", 0.0F);
        offsetX = data.getFloatOr("OffsetX", 0.0F);
        offsetY = data.getFloatOr("OffsetY", 0.0F);
        offsetZ = data.getFloatOr("OffsetZ", 0.0F);
        rotX = data.getFloatOr("RotX", 0.0F);
        rotY = data.getFloatOr("RotY", 0.0F);
        rotZ = data.getFloatOr("RotZ", 0.0F);
        String alignName = data.getStringOr("Alignment", Alignment.AUTO.name());
        try {
            alignment = Alignment.valueOf(alignName);
        } catch (IllegalArgumentException ignored) {
            alignment = Alignment.AUTO;
        }
        axisAligned = data.getBooleanOr("AxisAligned", true);
        fullBright = data.getBooleanOr("FullBright", false);
        clampToInterior = data.getBooleanOr("ClampToInterior", true);
    }

    private static float clampOffset(float v) {
        return Math.max(-0.375F, Math.min(0.375F, v));
    }

    private static float wrapDegrees(float deg) {
        float wrapped = deg % 360.0F;
        return wrapped < 0.0F ? wrapped + 360.0F : wrapped;
    }
}
