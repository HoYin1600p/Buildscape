package com.kingodogo.buildscape.client.renderer;

import com.kingodogo.buildscape.block.hollow.HollowLogArmorStandData;
import com.kingodogo.buildscape.block.hollow.HollowLogRenderConfig;
import com.kingodogo.buildscape.platform.Services;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared client-side entity cache and helper for Hollow Log Armor Stands and display mobs.
 */
public final class HollowLogDisplayClient {

    private static final Map<BlockPos, ArmorStand> ARMOR_STAND_CACHE = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Integer> ARMOR_STAND_HASHES = new ConcurrentHashMap<>();
    private static final Map<BlockPos, ItemStack[]> ARMOR_STAND_SLOTS = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Entity> DISPLAY_ENTITY_CACHE = new ConcurrentHashMap<>();
    private static final Map<BlockPos, ItemStack> DISPLAY_ITEM_CACHE = new ConcurrentHashMap<>();

    private HollowLogDisplayClient() {}

    public static void applyTransformWithScale(HollowLogRenderConfig cfg, PoseStack poseStack, Direction.Axis axis,
                                               float scale, float defaultBaseY, boolean isBlock) {
        applyTransformInternal(cfg, poseStack, axis, scale, defaultBaseY, isBlock, -1.0F, true);
    }

    /**
     * Applies interior-safe scaling, alignment, axis orientation, rotation, and offsets.
     *
     * @param isBlock true if the rendered model spans [0..1] (e.g. BlockState),
     *                false if its origin is centered horizontally on (0,0) (e.g. Entity).
     */
    public static void applyTransform(HollowLogRenderConfig cfg, PoseStack poseStack, Direction.Axis axis,
                                      float defaultScale, float defaultBaseY, boolean isBlock) {
        applyTransformInternal(cfg, poseStack, axis, defaultScale, defaultBaseY, isBlock, -1.0F, false);
    }

    public static void applyTransform(HollowLogRenderConfig cfg, PoseStack poseStack, Direction.Axis axis,
                                      float defaultScale, float defaultBaseY) {
        applyTransform(cfg, poseStack, axis, defaultScale, defaultBaseY, true);
    }

    private static void applyTransformInternal(HollowLogRenderConfig cfg, PoseStack poseStack, Direction.Axis axis,
                                               float defaultScale, float defaultBaseY, boolean isBlockCentered,
                                               float maxScaleOverride, boolean forceDefaultScale) {
        float scale = cfg.getScale();
        boolean clampToInterior = cfg.isClampToInterior();
        float effectiveScale = (!forceDefaultScale && scale > 0.0F) ? scale : defaultScale;
        if (clampToInterior && !forceDefaultScale) {
            float maxSafeScale = maxScaleOverride > 0.0F
                    ? maxScaleOverride
                    : (isBlockCentered ? HollowLogRenderConfig.INTERIOR_SPAN : Math.max(defaultScale, 0.36F));
            effectiveScale = Math.min(effectiveScale, maxSafeScale);
        }

        float min = HollowLogRenderConfig.INTERIOR_MIN;
        float max = HollowLogRenderConfig.INTERIOR_MAX;
        HollowLogRenderConfig.Alignment alignment = cfg.getAlignment();
        float baseY = defaultBaseY;
        if (alignment == HollowLogRenderConfig.Alignment.FLOOR) {
            baseY = min;
        } else if (alignment == HollowLogRenderConfig.Alignment.CENTER) {
            baseY = isBlockCentered ? (0.5F - effectiveScale * 0.5F) : 0.25F;
        } else if (alignment == HollowLogRenderConfig.Alignment.CEILING) {
            baseY = isBlockCentered ? (max - effectiveScale) : (max - 0.55F);
        }

        float tx = 0.5F + cfg.getOffsetX();
        float ty = baseY + cfg.getOffsetY();
        float tz = 0.5F + cfg.getOffsetZ();
        if (clampToInterior) {
            float halfMargin = isBlockCentered ? (effectiveScale * 0.5F) : 0.18F;
            float minCenter = min + halfMargin;
            float maxCenter = max - halfMargin;
            if (minCenter <= maxCenter) {
                tx = Math.max(minCenter, Math.min(maxCenter, tx));
                tz = Math.max(minCenter, Math.min(maxCenter, tz));
            }
            float maxY = isBlockCentered ? (max - effectiveScale) : (max - 0.45F);
            if (min <= maxY) {
                ty = Math.max(min, Math.min(maxY, ty));
            }
        }

        poseStack.translate(tx, ty, tz);

        float totalRotY = cfg.getRotY() + (cfg.isAxisAligned() && axis == Direction.Axis.X ? 90.0F : 0.0F);
        if (totalRotY != 0.0F) Services.PLATFORM.rotateY(poseStack, totalRotY);
        if (cfg.getRotX() != 0.0F) Services.PLATFORM.rotateX(poseStack, cfg.getRotX());
        if (cfg.getRotZ() != 0.0F) Services.PLATFORM.rotateZ(poseStack, cfg.getRotZ());

        poseStack.scale(effectiveScale, effectiveScale, effectiveScale);

        if (isBlockCentered) {
            poseStack.translate(-0.5D, 0.0D, -0.5D);
        }
    }

    public static void applyAmethystTransform(PoseStack poseStack, Direction facing, float scale) {
        float min = HollowLogRenderConfig.INTERIOR_MIN;
        float max = HollowLogRenderConfig.INTERIOR_MAX;
        float half = scale * 0.5F;
        switch (facing) {
            case UP -> poseStack.translate(0.5D - half, min, 0.5D - half);
            case DOWN -> poseStack.translate(0.5D - half, max - scale, 0.5D - half);
            case SOUTH -> poseStack.translate(0.5D - half, 0.5D - half, min);
            case NORTH -> poseStack.translate(0.5D - half, 0.5D - half, max - scale);
            case EAST -> poseStack.translate(min, 0.5D - half, 0.5D - half);
            case WEST -> poseStack.translate(max - scale, 0.5D - half, 0.5D - half);
        }
        poseStack.scale(scale, scale, scale);
    }

    public static ArmorStand getOrCreateArmorStand(Level level, BlockPos pos, HollowLogArmorStandData data) {
        if (level == null || pos == null || data == null || !data.isPresent()) return null;
        BlockPos key = pos.immutable();
        ArmorStand stand = ARMOR_STAND_CACHE.get(key);
        int hash = data.stateHash();
        Integer prev = ARMOR_STAND_HASHES.get(key);
        // A changed state rebuilds the stand, so nothing from the old contents lingers on it.
        if (stand == null || !stand.isAlive() || Services.PLATFORM.getEntityLevel(stand) != level
                || prev == null || prev != hash
                || !sameStacks(ARMOR_STAND_SLOTS.get(key), data.getAllSlots())) {
            if (stand != null) stand.discard();
            Entity created = Services.PLATFORM.createArmorStandEntity(level, key.getX() + 0.5, key.getY() + 0.125, key.getZ() + 0.5);
            if (!(created instanceof ArmorStand newStand)) return null;
            Services.PLATFORM.setupArmorStand(newStand);
            ARMOR_STAND_CACHE.put(key, newStand);
            stand = newStand;
            Services.PLATFORM.configureHollowArmorStand(
                    stand, data.isShowArms(), data.isNoBasePlate(), data.getPosePreset(), data.getAllSlots());
            ARMOR_STAND_HASHES.put(key, hash);
            ARMOR_STAND_SLOTS.put(key, copyStacks(data.getAllSlots()));
        }
        return stand;
    }

    static ItemStack[] copyStacks(ItemStack[] stacks) {
        ItemStack[] copies = new ItemStack[stacks.length];
        for (int i = 0; i < stacks.length; i++) {
            copies[i] = stacks[i].copy();
        }
        return copies;
    }

    /** Compares item, count and NBT or components, which the state hash does not cover. */
    static boolean sameStacks(ItemStack[] applied, ItemStack[] current) {
        if (applied == null || applied.length != current.length) return false;
        for (int i = 0; i < applied.length; i++) {
            if (!ItemStack.matches(applied[i], current[i])) return false;
        }
        return true;
    }

    public static Entity getOrCreateDisplayEntity(Level level, BlockPos pos, ItemStack spawnEgg) {
        if (level == null || pos == null || spawnEgg == null || spawnEgg.isEmpty()) return null;
        BlockPos key = pos.immutable();
        Entity cached = DISPLAY_ENTITY_CACHE.get(key);
        ItemStack prevEgg = DISPLAY_ITEM_CACHE.get(key);
        boolean needsRebuild = cached == null || !cached.isAlive()
                || Services.PLATFORM.getEntityLevel(cached) != level
                || prevEgg == null || !ItemStack.matches(prevEgg, spawnEgg);
        if (needsRebuild) {
            if (cached != null) cached.discard();
            Entity created = Services.PLATFORM.createMobPillarEntity(spawnEgg, level, key, new MobState());
            if (created == null) return null;
            DISPLAY_ENTITY_CACHE.put(key, created);
            DISPLAY_ITEM_CACHE.put(key, spawnEgg.copy());
            return created;
        }
        return cached;
    }

    public static void remove(BlockPos pos) {
        removeArmorStand(pos);
        removeDisplayEntity(pos);
    }

    public static void removeArmorStand(BlockPos pos) {
        ArmorStand stand = ARMOR_STAND_CACHE.remove(pos);
        if (stand != null) stand.discard();
        ARMOR_STAND_HASHES.remove(pos);
        ARMOR_STAND_SLOTS.remove(pos);
    }

    public static void removeDisplayEntity(BlockPos pos) {
        Entity entity = DISPLAY_ENTITY_CACHE.remove(pos);
        if (entity != null) entity.discard();
        DISPLAY_ITEM_CACHE.remove(pos);
    }

    public static void clear() {
        for (ArmorStand stand : ARMOR_STAND_CACHE.values()) {
            if (stand != null) stand.discard();
        }
        for (Entity entity : DISPLAY_ENTITY_CACHE.values()) {
            if (entity != null) entity.discard();
        }
        ARMOR_STAND_CACHE.clear();
        ARMOR_STAND_HASHES.clear();
        ARMOR_STAND_SLOTS.clear();
        DISPLAY_ENTITY_CACHE.clear();
        DISPLAY_ITEM_CACHE.clear();
        HollowLogBlockEntityRenderer.clearFailedRenderCache();
    }

    public static void zeroEntityRotations(Entity entity) {
        entity.setYRot(0.0F);
        entity.yRotO = 0.0F;
        if (entity instanceof LivingEntity living) {
            living.setYHeadRot(0.0F);
            living.yHeadRotO = 0.0F;
            living.yBodyRot = 0.0F;
            living.yBodyRotO = 0.0F;
        }
    }
}
