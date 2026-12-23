package com.kingodogo.buildscape.adapter.client;

import com.kingodogo.buildscape.item.BiomeBrushItem;
import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;

/** Tints the brush with the foliage colour of its captured biome. */
public record BiomeBrushTintSource() implements ItemTintSource {
    public static final MapCodec<BiomeBrushTintSource> MAP_CODEC = MapCodec.unit(new BiomeBrushTintSource());

    public static void register(BiConsumer<Identifier, MapCodec<? extends ItemTintSource>> registrar) {
        registrar.accept(Identifier.fromNamespaceAndPath("buildscape", "biome_brush"), MAP_CODEC);
    }

    /** Fabric 26.4 exposes a built-in client registry for item tint source codecs. */
    public static void registerFabric() {
        register((id, codec) -> Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, id, codec));
    }

    @Override
    public int calculate(ItemStack stack, ClientLevel level, LivingEntity entity) {
        if (!(stack.getItem() instanceof BiomeBrushItem brush)) return -1;
        String biomeId = brush.getCapturedBiome(stack);
        if (biomeId == null || biomeId.isEmpty()) return -1;
        Identifier key = Identifier.tryParse(biomeId);
        ClientLevel world = level != null ? level : Minecraft.getInstance().level;
        if (key == null || world == null) return -1;
        Biome biome = world.registryAccess().lookupOrThrow(Registries.BIOME).getValue(key);
        return biome != null ? 0xFF000000 | biome.getFoliageColor() : -1;
    }

    @Override
    public MapCodec<BiomeBrushTintSource> type() {
        return MAP_CODEC;
    }
}
