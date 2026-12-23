package com.kingodogo.buildscape.adapter.client;

import com.kingodogo.buildscape.item.BiomeBrushItem;
import com.mojang.serialization.MapCodec;
import java.lang.reflect.Modifier;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;

/** Tints the brush with the foliage colour of its captured biome. */
@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
public record BiomeBrushTintSource() implements ItemTintSource {
    public static final MapCodec<BiomeBrushTintSource> MAP_CODEC = MapCodec.unit(new BiomeBrushTintSource());

    public static void register(BiConsumer<ResourceLocation, MapCodec<? extends ItemTintSource>> registrar) {
        registrar.accept(ResourceLocation.fromNamespaceAndPath("buildscape", "biome_brush"), MAP_CODEC);
    }

    /** Inserts directly into ItemTintSources' LateBoundIdMapper by type so it works across all mappings. */
    @SuppressWarnings("unchecked")
    public static void registerToIdMapper() {
        try {
            for (var field : ItemTintSources.class.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) continue;
                if (!ExtraCodecs.LateBoundIdMapper.class.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                var mapper = (ExtraCodecs.LateBoundIdMapper<ResourceLocation, MapCodec<? extends ItemTintSource>>) field.get(null);
                register(mapper::put);
                return;
            }
            throw new IllegalStateException("LateBoundIdMapper field not found on ItemTintSources");
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot register Buildscape item tint source codecs", exception);
        }
    }

    @Override
    public int calculate(ItemStack stack, ClientLevel level, LivingEntity entity) {
        if (!(stack.getItem() instanceof BiomeBrushItem brush)) return -1;
        String biomeId = brush.getCapturedBiome(stack);
        if (biomeId == null || biomeId.isEmpty()) return -1;
        ResourceLocation key = ResourceLocation.tryParse(biomeId);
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
