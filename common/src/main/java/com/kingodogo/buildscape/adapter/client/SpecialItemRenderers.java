package com.kingodogo.buildscape.adapter.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

import java.util.function.BiConsumer;

/** Invoked exclusively from loader client entrypoints, before item definitions are decoded. */
public final class SpecialItemRenderers {
    private SpecialItemRenderers() {}

    public static void register(BiConsumer<Identifier, MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> registrar) {
        registrar.accept(Identifier.fromNamespaceAndPath("buildscape", "glass_jar"), GlassJarSpecialRenderer.Unbaked.MAP_CODEC);
    }

    /** Fabric 26.4 exposes a built-in client registry for special model renderer codecs. */
    public static void registerFabric() {
        register((id, codec) -> Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, id, codec));
    }
}
