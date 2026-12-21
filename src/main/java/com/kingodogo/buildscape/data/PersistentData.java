package com.kingodogo.buildscape.data;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Loader-owned attachments retain all reference tag keys and do not retain their owners globally. */
public final class PersistentData {
    public static final String ATTACHMENT_PATH = "persistent_data";
    // Copy at the serialization boundary so restored owners never share mutable tags.
    public static final Codec<CompoundTag> CODEC = CompoundTag.CODEC.xmap(CompoundTag::copy, CompoundTag::copy);
    public static final MapCodec<CompoundTag> MAP_CODEC = CODEC.fieldOf("data");
    private static volatile PersistentDataAccess access;

    private PersistentData() {}

    public static synchronized void install(PersistentDataAccess backend) {
        Objects.requireNonNull(backend, "backend");
        if (access != null) throw new IllegalStateException("Persistent data backend already installed");
        access = backend;
    }

    public static CompoundTag get(Object owner) {
        Objects.requireNonNull(owner, "owner");
        try {
            PersistentDataAccess backend = access;
            if (backend == null) throw new IllegalStateException("Loader did not install Buildscape persistent data attachments");
            return Objects.requireNonNull(backend.getOrCreate(owner), "owner attachment");
        } catch (RuntimeException exception) {
            BuildscapeCommon.LOGGER.error("Failed to access persistent data for {}", owner.getClass().getName(), exception);
            throw exception;
        }
    }

    /** Player data keys the mod keeps across death and respawn: milestone baselines/counters and the homemaker state. */
    private static final List<String> PLAYER_KEY_PREFIXES = List.of("BS_", "WanderingHomemaker");

    public static boolean isPlayerKey(String key) {
        if (key == null) return false;
        for (String prefix : PLAYER_KEY_PREFIXES) {
            if (key.startsWith(prefix)) return true;
        }
        return false;
    }

    /**
     * Copies the mod's player keys from the old player's data to the new player's data, leaving any key the new
     * player already has (kept by the loader, for example) untouched. Returns how many keys were copied.
     */
    public static int copyPlayerKeys(Iterable<String> sourceKeys, CompoundTag from, CompoundTag to) {
        List<String> keys = new ArrayList<>();
        for (String key : sourceKeys) keys.add(key);
        int copied = 0;
        for (String key : keys) {
            if (!isPlayerKey(key) || to.contains(key)) continue;
            net.minecraft.nbt.Tag value = from.get(key);
            if (value == null) continue;
            to.put(key, value.copy());
            copied++;
        }
        return copied;
    }

    /**
     * One-time upgrade copy for a worlds saved by 1.21.x or older, which kept this data in the loader's own tag
     * (ForgeData on Fabric and Forge, NeoForgeData on NeoForge). Called when the attachment is first created: if it is
     * still empty and the old tag has data, the old keys are copied across. Returns whether anything was copied.
     */
    public static boolean migrateLegacy(CompoundTag attachment, CompoundTag legacy) {
        if (attachment == null || legacy == null || legacy.isEmpty() || !attachment.isEmpty()) return false;
        attachment.merge(legacy.copy());
        return true;
    }
}
