package com.kingodogo.buildscape.adapter.client;

import com.kingodogo.buildscape.block.HollowLogBlock;
import com.kingodogo.buildscape.block.HollowLogBlockEntity;
import com.kingodogo.buildscape.block.hollow.HollowLogArmorStandData;
import com.kingodogo.buildscape.block.hollow.HollowLogDisplayHandler;
import com.kingodogo.buildscape.block.hollow.HollowLogRenderConfig;
import com.kingodogo.buildscape.client.renderer.HollowLogBlockEntityRenderer;
import com.kingodogo.buildscape.client.renderer.HollowLogDisplayClient;
import com.kingodogo.buildscape.platform.Services;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class HollowLogRenderer implements BlockEntityRenderer<HollowLogBlockEntity, HollowLogRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final BlockModelRenderState decoration = new BlockModelRenderState();
        final BlockModelRenderState plantedCrop = new BlockModelRenderState();
        final BlockModelRenderState negativeGlass = new BlockModelRenderState();
        final BlockModelRenderState positiveGlass = new BlockModelRenderState();
        final Matrix4f decorationTransform = new Matrix4f();
        final Matrix4f plantedTransform = new Matrix4f();
        final Matrix4f entityTransform = new Matrix4f();
        EntityRenderState displayEntity;
        int decorationLight;
        Direction.Axis axis;
        HollowLogBlockEntityRenderer.FluidDisplay fluid;
    }

    private final BlockModelResolver models = new BlockModelResolver(Minecraft.getInstance().getModelManager());

    @Override public State createRenderState() { return new State(); }
    @Override public int getViewDistance() { return 48; }

    @Override public void extractRenderState(HollowLogBlockEntity entity, State state, float partialTick,
            Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderState.extractBase(entity, state, breaking);
        BlockState block = entity.getBlockState();
        state.axis = block.hasProperty(HollowLogBlock.AXIS) ? block.getValue(HollowLogBlock.AXIS) : Direction.Axis.Y;
        BlockState decoration = entity.getDecorationState();
        HollowLogRenderConfig cfg = entity.getRenderConfig();
        state.decorationLight = cfg.resolveLight(state.lightCoords);
        state.decorationTransform.identity();
        if (decoration != null && !decoration.isAir()) {
            PoseStack decPose = new PoseStack();
            if (HollowLogDisplayHandler.isSoilPanel(decoration, state.axis)) {
                decPose.translate(0.125D, 0.75D, 0.125D);
                decPose.scale(0.75F, 0.25F, 0.75F);
            } else if (HollowLogDisplayHandler.isWallAmethyst(decoration)) {
                float s = cfg.getScale() > 0.0F ? cfg.getScale() : HollowLogDisplayHandler.defaultScaleForBlock(decoration);
                HollowLogDisplayHandler.applyAmethystTransform(decPose,
                        decoration.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING), s);
            } else {
                cfg.applyTransform(decPose, state.axis,
                        HollowLogDisplayHandler.defaultScaleForBlock(decoration),
                        HollowLogDisplayHandler.defaultBaseYForBlock(decoration), true);
            }
            state.decorationTransform.set(decPose.last().pose());
        }
        extractModel(entity, decoration, state.decoration);

        state.plantedCrop.clear();
        state.plantedTransform.identity();
        if (state.axis == Direction.Axis.Y && decoration != null
                && decoration.getBlock() == net.minecraft.world.level.block.Blocks.FARMLAND
                && entity.getDisplayItem() != null && !entity.getDisplayItem().isEmpty()
                && entity.getDisplayItem().getItem() instanceof net.minecraft.world.item.BlockItem cropBi) {
            PoseStack cropPose = new PoseStack();
            cropPose.translate(0.5D, 1.0D, 0.5D);
            cropPose.scale(0.65F, 0.65F, 0.65F);
            cropPose.translate(-0.5D, 0.0D, -0.5D);
            state.plantedTransform.set(cropPose.last().pose());
            BlockState cropState = (cropBi.getBlock() instanceof net.minecraft.world.level.block.CropBlock cropBlock)
                    ? cropBlock.getStateForAge(Math.min(entity.getCropAge(), cropBlock.getMaxAge()))
                    : cropBi.getBlock().defaultBlockState();
            extractModel(entity, cropState, state.plantedCrop);
        }

        state.displayEntity = null;
        state.entityTransform.identity();
        if (entity.getLevel() != null) {
            HollowLogArmorStandData standData = entity.getArmorStandData();
            ItemStack displayItem = entity.getDisplayItem();
            if (standData != null && standData.isPresent()) {
                ArmorStand stand = HollowLogDisplayClient.getOrCreateArmorStand(entity.getLevel(), entity.getBlockPos(), standData);
                if (stand != null) {
                    HollowLogDisplayClient.zeroEntityRotations(stand);
                    PoseStack ePose = new PoseStack();
                    cfg.applyTransform(ePose, Direction.Axis.Y, 0.216F, HollowLogRenderConfig.INTERIOR_MIN, false);
                    Services.PLATFORM.rotateY(ePose, -standData.getYaw());
                    state.entityTransform.set(ePose.last().pose());
                    state.displayEntity = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(stand, partialTick);
                    state.displayEntity.lightCoords = state.decorationLight;
                    state.displayEntity.shadowRadius = 0.0F;
                    state.displayEntity.shadowPieces.clear();
                }
            } else if (displayItem != null && !displayItem.isEmpty() && Services.PLATFORM.isSpawnEgg(displayItem)) {
                Entity mob = HollowLogDisplayClient.getOrCreateDisplayEntity(entity.getLevel(), entity.getBlockPos(), displayItem);
                if (mob != null) {
                    HollowLogDisplayClient.zeroEntityRotations(mob);
                    PoseStack ePose = new PoseStack();
                    cfg.applyTransform(ePose, state.axis, HollowLogDisplayHandler.defaultScaleForEntity(mob), HollowLogRenderConfig.INTERIOR_MIN, false);
                    state.entityTransform.set(ePose.last().pose());
                    state.displayEntity = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(mob, partialTick);
                    state.displayEntity.lightCoords = state.decorationLight;
                    state.displayEntity.shadowRadius = 0.0F;
                    state.displayEntity.shadowPieces.clear();
                }
            }
        }
        BlockState negative = entity.getGlassCoverNeg(), positive = entity.getGlassCoverPos();
        extractModel(entity, negative, state.negativeGlass);
        extractModel(entity, positive, state.positiveGlass);
        boolean glassNeg = negative != null && !negative.isAir()
                || block.hasProperty(HollowLogBlock.HAS_GLASS_NEG) && block.getValue(HollowLogBlock.HAS_GLASS_NEG);
        boolean glassPos = positive != null && !positive.isAir()
                || block.hasProperty(HollowLogBlock.HAS_GLASS_POS) && block.getValue(HollowLogBlock.HAS_GLASS_POS);
        state.fluid = HollowLogBlockEntityRenderer.extractFluid(entity, glassNeg, glassPos);
    }

    private void extractModel(HollowLogBlockEntity entity, BlockState block, BlockModelRenderState model) {
        model.clear();
        if (block == null || block.isAir()) return;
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

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.fluid != null) {
            var fluid = state.fluid;
            int light = state.lightCoords;
            collector.submitCustomGeometry(pose, RenderTypes.translucentMovingBlock(),
                    (transform, consumer) -> {
                        PoseStack drawing = new PoseStack();
                        drawing.mulPose(transform.pose());
                        HollowLogBlockEntityRenderer.submitFluid(fluid, drawing, consumer, light, OverlayTexture.NO_OVERLAY);
                    });
        }
        if (!state.decoration.isEmpty()) {
            pose.pushPose();
            try {
                pose.mulPose(state.decorationTransform);
                state.decoration.submit(pose, collector, state.decorationLight, OverlayTexture.NO_OVERLAY, 0);
            } finally { pose.popPose(); }
        }
        if (!state.plantedCrop.isEmpty()) {
            pose.pushPose();
            try {
                pose.mulPose(state.plantedTransform);
                state.plantedCrop.submit(pose, collector, state.decorationLight, OverlayTexture.NO_OVERLAY, 0);
            } finally { pose.popPose(); }
        }
        if (state.displayEntity != null) {
            pose.pushPose();
            try {
                pose.mulPose(state.entityTransform);
                Minecraft.getInstance().getEntityRenderDispatcher()
                        .submit(state.displayEntity, camera, 0, 0, 0, pose, collector);
            } finally { pose.popPose(); }
        }
        submitGlass(state.negativeGlass, state, false, pose, collector);
        submitGlass(state.positiveGlass, state, true, pose, collector);
    }

    private static void submitGlass(BlockModelRenderState glass, State state, boolean positive,
            PoseStack pose, SubmitNodeCollector collector) {
        if (glass.isEmpty()) return;
        pose.pushPose();
        try {
            HollowLogBlockEntityRenderer.positionGlassCover(pose, state.axis, positive);
            glass.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        } finally { pose.popPose(); }
    }
}
