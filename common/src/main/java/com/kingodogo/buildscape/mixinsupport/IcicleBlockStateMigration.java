package com.kingodogo.buildscape.mixinsupport;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapLike;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Rewrites retired {@code buildscape:icicle} blockstate payloads to {@code minecraft:icicle},
 * converting BuildScape's {@code sideless=true} toggle into vanilla's {@code attached=false}
 * so upgraded worlds keep capless icicles intact.
 *
 * <p>Handles both the 26.4 {@code id}/{@code properties} keys and legacy {@code Name}/{@code Properties} keys.</p>
 */
public final class IcicleBlockStateMigration {
    private static final String LEGACY_ID = "buildscape:icicle";
    private static final String VANILLA_ID = "minecraft:icicle";

    private IcicleBlockStateMigration() {}

    public static Codec<BlockState> wrapCodec(Codec<BlockState> delegate) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<BlockState, T>> decode(DynamicOps<T> ops, T input) {
                return delegate.decode(ops, normalizeDynamic(ops, input));
            }

            @Override
            public <T> DataResult<T> encode(BlockState input, DynamicOps<T> ops, T prefix) {
                return delegate.encode(input, ops, prefix);
            }
        };
    }

    public static <T> T normalizeDynamic(DynamicOps<T> ops, T input) {
        DataResult<String> directId = ops.getStringValue(input);
        if (directId.isSuccess() && LEGACY_ID.equals(directId.getOrThrow())) {
            Map<T, T> rewritten = new LinkedHashMap<>();
            rewritten.put(ops.createString("id"), ops.createString(VANILLA_ID));
            Map<T, T> defaultProps = new LinkedHashMap<>();
            defaultProps.put(ops.createString("vertical_direction"), ops.createString("down"));
            defaultProps.put(ops.createString("thickness"), ops.createString("tip"));
            defaultProps.put(ops.createString("waterlogged"), ops.createString("false"));
            defaultProps.put(ops.createString("attached"), ops.createString("false"));
            rewritten.put(ops.createString("properties"), ops.createMap(defaultProps));
            return ops.createMap(rewritten);
        }
        DataResult<MapLike<T>> mapResult = ops.getMap(input);
        if (mapResult.isError()) {
            return input;
        }
        MapLike<T> map = mapResult.getOrThrow();
        T idValue = map.get("id");
        if (idValue == null) {
            idValue = map.get("Name");
        }
        if (idValue == null) {
            return input;
        }
        DataResult<String> idStr = ops.getStringValue(idValue);
        if (idStr.isError() || !LEGACY_ID.equals(idStr.getOrThrow())) {
            return input;
        }

        Map<T, T> rewritten = new LinkedHashMap<>();
        map.entries().forEach(entry -> {
            DataResult<String> keyRes = ops.getStringValue(entry.getFirst());
            if (keyRes.isSuccess()) {
                String key = keyRes.getOrThrow();
                if ("id".equals(key) || "Name".equals(key) || "properties".equals(key) || "Properties".equals(key)) {
                    return;
                }
            }
            rewritten.put(entry.getFirst(), entry.getSecond());
        });
        rewritten.put(ops.createString("id"), ops.createString(VANILLA_ID));

        T propsValue = map.get("properties");
        if (propsValue == null) {
            propsValue = map.get("Properties");
        }
        Map<T, T> rewrittenProps = new LinkedHashMap<>();
        boolean hasVerticalDirection = false;
        boolean hasAttached = false;
        boolean forceUnattached = false;
        if (propsValue != null) {
            DataResult<MapLike<T>> propsResult = ops.getMap(propsValue);
            if (propsResult.isSuccess()) {
                MapLike<T> propsMap = propsResult.getOrThrow();
                T sidelessVal = propsMap.get("sideless");
                if (sidelessVal != null) {
                    DataResult<String> sidelessStr = ops.getStringValue(sidelessVal);
                    forceUnattached = sidelessStr.isSuccess() && "true".equals(sidelessStr.getOrThrow());
                }
                final boolean dropAttached = forceUnattached;
                final boolean[] seen = new boolean[2];
                propsMap.entries().forEach(entry -> {
                    DataResult<String> keyRes = ops.getStringValue(entry.getFirst());
                    if (keyRes.isSuccess()) {
                        String key = keyRes.getOrThrow();
                        if ("sideless".equals(key)) {
                            return;
                        }
                        if ("vertical_direction".equals(key)) {
                            seen[0] = true;
                        }
                        if ("attached".equals(key)) {
                            if (dropAttached) {
                                return;
                            }
                            seen[1] = true;
                        }
                    }
                    rewrittenProps.put(entry.getFirst(), entry.getSecond());
                });
                hasVerticalDirection = seen[0];
                hasAttached = seen[1];
            }
        }
        if (!hasVerticalDirection) {
            rewrittenProps.put(ops.createString("vertical_direction"), ops.createString("down"));
        }
        if (forceUnattached || !hasAttached) {
            rewrittenProps.put(ops.createString("attached"), ops.createString("false"));
        }
        rewritten.put(ops.createString("properties"), ops.createMap(rewrittenProps));

        return ops.createMap(rewritten);
    }

    public static CompoundTag normalizeCompoundTag(CompoundTag tag) {
        if (tag == null) {
            return null;
        }
        String id = tag.getStringOr("id", "");
        if (id.isEmpty()) {
            id = tag.getStringOr("Name", "");
        }
        if (!LEGACY_ID.equals(id)) {
            return tag;
        }

        CompoundTag copy = tag.copy();
        copy.remove("Name");
        copy.putString("id", VANILLA_ID);

        var propsOpt = copy.getCompound("properties");
        if (propsOpt.isEmpty()) {
            propsOpt = copy.getCompound("Properties");
        }
        copy.remove("Properties");

        CompoundTag props = propsOpt.map(CompoundTag::copy).orElseGet(CompoundTag::new);
        boolean sideless = "true".equals(props.getStringOr("sideless", ""));
        props.remove("sideless");
        if (!props.contains("vertical_direction")) {
            props.putString("vertical_direction", "down");
        }
        if (sideless || !props.contains("attached")) {
            props.putString("attached", "false");
        }
        copy.put("properties", props);
        return copy;
    }
}
