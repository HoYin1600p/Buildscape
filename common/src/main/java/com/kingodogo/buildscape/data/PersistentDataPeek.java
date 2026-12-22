package com.kingodogo.buildscape.data;

import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Function;

/**
 * Read-only, non-creating lookup for a loader-owned persistent data tag.
 * Callers must not mutate the returned tag.
 */
public final class PersistentDataPeek {
    private static volatile Function<Object, @Nullable CompoundTag> access;

    private PersistentDataPeek() {}

    public static synchronized void install(Function<Object, @Nullable CompoundTag> backend) {
        Objects.requireNonNull(backend, "backend");
        if (access != null) {
            throw new IllegalStateException("Persistent data peek backend already installed");
        }
        access = backend;
    }

    @Nullable
    public static CompoundTag peek(Object owner) {
        Objects.requireNonNull(owner, "owner");
        Function<Object, @Nullable CompoundTag> backend = access;
        if (backend == null) {
            throw new IllegalStateException("Loader did not install Buildscape persistent data peek backend");
        }
        return backend.apply(owner);
    }
}
