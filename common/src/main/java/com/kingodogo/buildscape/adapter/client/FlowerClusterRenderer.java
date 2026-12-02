package com.kingodogo.buildscape.adapter.client;

import com.kingodogo.buildscape.block.FlowerClusterBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class FlowerClusterRenderer implements BlockEntityRenderer<FlowerClusterBlockEntity, FlowerClusterRenderer.State> {
    private static final float[][] OFFSETS = {
            {0.25f, 0.25f},
            {0.75f, 0.25f},
            {0.25f, 0.75f},
            {0.75f, 0.75f}
    };

    public static final class State extends BlockEntityRenderState {
        final BlockModelRenderState[] flowers = new BlockModelRenderState[FlowerClusterBlockEntity.MAX_SLOTS];

        State() {
            for (int i = 0; i < flowers.length; i++) {
                flowers[i] = new BlockModelRenderState();
            }
        }
    }

    private final BlockModelResolver models = new BlockModelResolver(Minecraft.getInstance().getModelManager());

    @Override public State createRenderState() { return new State(); }
    @Override public int getViewDistance() { return 48; }

    @Override
    public void extractRenderState(FlowerClusterBlockEntity entity, State state, float partialTick,
                                   Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderState.extractBase(entity, state, breaking);
        ItemStack[] slots = entity.getSlots();
        for (int i = 0; i < FlowerClusterBlockEntity.MAX_SLOTS; i++) {
            BlockModelRenderState model = state.flowers[i];
            model.clear();
            ItemStack stack = i < slots.length ? slots[i] : ItemStack.EMPTY;
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem bi)) continue;
            BlockState block = bi.getBlock().defaultBlockState();
            models.update(model, block, BlockDisplayContext.create());
            var view = new MovingBlockRenderState();
            view.blockState = block;
            view.blockPos = entity.getBlockPos().immutable();
            view.randomSeedPos = view.blockPos;
            if (entity.getLevel() != null) view.biome = entity.getLevel().getBiome(view.blockPos);
            var tints = model.tintLayers();
            tints.clear();
            for (var tint : Minecraft.getInstance().getBlockColors().getTintSources(block)) {
                tints.add(entity.getLevel() == null ? tint.color(block) : tint.colorInWorld(block, view, view.blockPos));
            }
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (int i = 0; i < OFFSETS.length; i++) {
            BlockModelRenderState model = state.flowers[i];
            if (model.isEmpty()) continue;
            pose.pushPose();
            try {
                pose.translate(OFFSETS[i][0], 0.0f, OFFSETS[i][1]);
                pose.scale(0.5f, 0.5f, 0.5f);
                pose.translate(-0.5f, 0.0f, -0.5f);
                model.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            } finally {
                pose.popPose();
            }
        }
    }
}
