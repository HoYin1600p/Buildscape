package com.kingodogo.buildscape.client.renderer;

import com.kingodogo.buildscape.block.hollow.HollowLogArmorStandData;
import com.kingodogo.buildscape.platform.Services;
import net.minecraft.core.BlockPos;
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
    private static final Map<BlockPos, Entity> DISPLAY_ENTITY_CACHE = new ConcurrentHashMap<>();
    private static final Map<BlockPos, ItemStack> DISPLAY_ITEM_CACHE = new ConcurrentHashMap<>();

    private HollowLogDisplayClient() {}

    public static ArmorStand getOrCreateArmorStand(Level level, BlockPos pos, HollowLogArmorStandData data) {
        if (level == null || pos == null || data == null || !data.isPresent()) return null;
        BlockPos key = pos.immutable();
        ArmorStand stand = ARMOR_STAND_CACHE.get(key);
        int hash = data.stateHash();
        Integer prev = ARMOR_STAND_HASHES.get(key);
        // A changed state rebuilds the stand, so nothing from the old contents lingers on it.
        if (stand == null || !stand.isAlive() || Services.PLATFORM.getEntityLevel(stand) != level
                || prev == null || prev != hash) {
            if (stand != null) stand.discard();
            Entity created = Services.PLATFORM.createArmorStandEntity(level, key.getX() + 0.5, key.getY() + 0.125, key.getZ() + 0.5);
            if (!(created instanceof ArmorStand newStand)) return null;
            Services.PLATFORM.setupArmorStand(newStand);
            ARMOR_STAND_CACHE.put(key, newStand);
            stand = newStand;
            Services.PLATFORM.configureHollowArmorStand(
                    stand, data.isShowArms(), data.isNoBasePlate(), data.getPosePreset(), data.getAllSlots());
            ARMOR_STAND_HASHES.put(key, hash);
        }
        return stand;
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
        DISPLAY_ENTITY_CACHE.clear();
        DISPLAY_ITEM_CACHE.clear();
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
