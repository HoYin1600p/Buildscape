package com.kingodogo.buildscape.adapter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import java.lang.reflect.Modifier;
import java.util.function.BiConsumer;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Registers special item model codecs before item definitions are decoded. */
@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
public final class SpecialItemRenderers {
    private static final BlockEntityItemRenderer GLASS_JAR_RENDERER = new BlockEntityItemRenderer(false);

    private static final BlockEntityItemRenderer COPPER_CHEST_RENDERER = new BlockEntityItemRenderer(true);

    private SpecialItemRenderers() {}

    public static void register(BiConsumer<ResourceLocation, MapCodec<? extends SpecialModelRenderer.Unbaked>> registrar) {
        registrar.accept(ResourceLocation.fromNamespaceAndPath("buildscape", "glass_jar"), GlassJarUnbaked.MAP_CODEC);
        registrar.accept(ResourceLocation.fromNamespaceAndPath("buildscape", "copper_chest"), CopperChestUnbaked.MAP_CODEC);
    }

    /** Inserts directly into SpecialModelRenderers' LateBoundIdMapper by type so it works across all mappings. */
    @SuppressWarnings("unchecked")
    public static void registerToIdMapper() {
        try {
            for (var field : SpecialModelRenderers.class.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) continue;
                if (!ExtraCodecs.LateBoundIdMapper.class.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                var mapper = (ExtraCodecs.LateBoundIdMapper<ResourceLocation, MapCodec<? extends SpecialModelRenderer.Unbaked>>) field.get(null);
                register(mapper::put);
                return;
            }
            throw new IllegalStateException("LateBoundIdMapper field not found on SpecialModelRenderers");
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot register Buildscape special item model codecs", exception);
        }
    }

    public record GlassJarUnbaked() implements SpecialModelRenderer.Unbaked {
        public static final MapCodec<GlassJarUnbaked> MAP_CODEC = MapCodec.unit(new GlassJarUnbaked());

        @Override
        public MapCodec<GlassJarUnbaked> type() {
            return MAP_CODEC;
        }

        @Override
        public SpecialModelRenderer<?> bake(EntityModelSet modelSet) {
            return new BlockEntitySpecialRenderer(GLASS_JAR_RENDERER);
        }
    }

    public record CopperChestUnbaked() implements SpecialModelRenderer.Unbaked {
        public static final MapCodec<CopperChestUnbaked> MAP_CODEC = MapCodec.unit(new CopperChestUnbaked());

        @Override
        public MapCodec<CopperChestUnbaked> type() {
            return MAP_CODEC;
        }

        @Override
        public SpecialModelRenderer<?> bake(EntityModelSet modelSet) {
            return new BlockEntitySpecialRenderer(COPPER_CHEST_RENDERER);
        }
    }

    private record BlockEntitySpecialRenderer(BlockEntityItemRenderer renderer)
            implements SpecialModelRenderer<ItemStack> {
        @Override
        public ItemStack extractArgument(ItemStack stack) {
            return stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        }

        @Override
        public void render(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
                MultiBufferSource bufferSource, int packedLight, int packedOverlay, boolean hasFoilType) {
            if (stack == null || stack.isEmpty()) return;
            renderer.renderByItem(stack, displayContext, poseStack, bufferSource, packedLight, packedOverlay);
        }
    }
}
