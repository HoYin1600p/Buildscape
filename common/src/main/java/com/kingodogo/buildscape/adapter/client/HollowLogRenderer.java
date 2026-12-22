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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class HollowLogRenderer implements BlockEntityRenderer<HollowLogBlockEntity, HollowLogRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final BlockModelRenderState decoration = new BlockModelRenderState();
        final BlockModelRenderState negativeGlass = new BlockModelRenderState();
        final BlockModelRenderState positiveGlass = new BlockModelRenderState();
        final Matrix4f decorationTransform = new Matrix4f();
        final Matrix4f entityTransform = new Matrix4f();
        EntityRenderState displayEntity;
        java.util.function.Supplier<String> displayEntityFailureKey;
        int decorationLight;
        Direction.Axis axis;
        HollowLogBlockEntityRenderer.FluidDisplay fluid;
    }

    private static final java.util.Map<String, Integer> FAILED_ENTITY_RENDERS = new java.util.concurrent.ConcurrentHashMap<>();

    public static void clearFailedRenderCache() {
        FAILED_ENTITY_RENDERS.clear();
    }

    private static boolean hasRenderFailed(String what) {
        Integer generation = FAILED_ENTITY_RENDERS.get(what);
        return generation != null && generation == com.kingodogo.buildscape.client.workbench.ClientBlockColorCatalog.generation();
    }

    private static void logEntityRenderFailure(String what, Throwable e) {
        int gen = com.kingodogo.buildscape.client.workbench.ClientBlockColorCatalog.generation();
        Integer prev = FAILED_ENTITY_RENDERS.put(what, gen);
        if (prev == null || prev != gen) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to render {} in a hollow log", what, e);
        }
    }

    private static int armorStandFingerprint(HollowLogArmorStandData standData) {
        int h = standData.stateHash();
        for (ItemStack stack : standData.getAllSlots()) {
            h = 31 * h + (stack.isEmpty() ? 0 : stack.getComponents().hashCode());
        }
        return h;
    }

    private static void pruneFailedKeysForPrefix(String prefix, String activeKey) {
        if (FAILED_ENTITY_RENDERS.isEmpty()) {
            return;
        }
        FAILED_ENTITY_RENDERS.keySet().removeIf(key -> key.startsWith(prefix) && !key.equals(activeKey));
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
        state.decorationLight = cfg.resolveLight(
                HollowLogDisplayHandler.resolveInteriorLight(entity.getLevel(), entity.getBlockPos(), block, state.lightCoords));
        state.decorationTransform.identity();
        if (decoration != null && !decoration.isAir()) {
            PoseStack decPose = new PoseStack();
            if (HollowLogDisplayHandler.isWallAmethyst(decoration)) {
                float s = cfg.getScale() > 0.0F ? cfg.getScale() : HollowLogDisplayHandler.defaultScaleForBlock(decoration);
                HollowLogDisplayClient.applyAmethystTransform(decPose,
                        decoration.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING), s);
            } else {
                HollowLogDisplayClient.applyTransform(cfg, decPose, state.axis,
                        HollowLogDisplayHandler.defaultScaleForBlock(decoration),
                        HollowLogDisplayHandler.defaultBaseYForBlock(decoration), true);
            }
            state.decorationTransform.set(decPose.last().pose());
        }
        extractModel(entity, decoration, state.decoration);

        state.displayEntity = null;
        state.displayEntityFailureKey = null;
        state.entityTransform.identity();
        if (entity.getLevel() != null) {
            HollowLogArmorStandData standData = entity.getArmorStandData();
            ItemStack displayItem = entity.getDisplayItem();
            boolean hasArmorStand = standData != null && standData.isPresent();
            boolean hasDisplayItem = displayItem != null && !displayItem.isEmpty();
            // Contents can change in place, so drop cached entities that are no longer shown.
            long posLong = entity.getBlockPos().asLong();
            boolean hasFailures = !FAILED_ENTITY_RENDERS.isEmpty();
            if (!hasArmorStand) {
                HollowLogDisplayClient.removeArmorStand(entity.getBlockPos());
                if (hasFailures) {
                    pruneFailedKeysForPrefix("armor_stand@" + posLong + ":", null);
                }
            }
            if (!hasDisplayItem || !Services.PLATFORM.isSpawnEgg(displayItem)) {
                HollowLogDisplayClient.removeDisplayEntity(entity.getBlockPos());
                if (hasFailures) {
                    pruneFailedKeysForPrefix(posLong + ":", null);
                }
            }
            if (hasArmorStand) {
                java.util.function.Supplier<String> standKey = () -> "armor_stand@" + posLong + ":" + armorStandFingerprint(standData);
                if (hasFailures) {
                    pruneFailedKeysForPrefix("armor_stand@" + posLong + ":", standKey.get());
                }
                extractDisplayEntity(state, partialTick, standKey,
                        () -> HollowLogDisplayClient.getOrCreateArmorStand(entity.getLevel(), entity.getBlockPos(), standData),
                        (stand, ePose) -> {
                            HollowLogDisplayClient.applyTransform(cfg, ePose, Direction.Axis.Y, 0.216F, HollowLogRenderConfig.INTERIOR_MIN, false);
                            Services.PLATFORM.rotateY(ePose, -standData.getYaw());
                        });
            } else if (hasDisplayItem && Services.PLATFORM.isSpawnEgg(displayItem)) {
                java.util.function.Supplier<String> itemKey = () -> posLong + ":" + Services.PLATFORM.getItemId(displayItem.getItem()) + ":" + displayItem.getComponents().hashCode();
                if (hasFailures) {
                    pruneFailedKeysForPrefix(posLong + ":", itemKey.get());
                }
                extractDisplayEntity(state, partialTick, itemKey,
                        () -> HollowLogDisplayClient.getOrCreateDisplayEntity(entity.getLevel(), entity.getBlockPos(), displayItem),
                        (mob, ePose) -> HollowLogDisplayClient.applyTransformWithScale(cfg, ePose, state.axis,
                                HollowLogDisplayHandler.resolveEntityScale(mob, cfg.getScale()),
                                HollowLogRenderConfig.INTERIOR_MIN, false));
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

    private void extractDisplayEntity(State state, float partialTick, java.util.function.Supplier<String> failureKey,
            java.util.function.Supplier<Entity> supplier,
            java.util.function.BiConsumer<Entity, PoseStack> applyPose) {
        if (!FAILED_ENTITY_RENDERS.isEmpty() && hasRenderFailed(failureKey.get())) {
            return;
        }
        try {
            Entity display = supplier.get();
            if (display != null) {
                HollowLogDisplayClient.zeroEntityRotations(display);
                PoseStack ePose = new PoseStack();
                applyPose.accept(display, ePose);
                state.entityTransform.set(ePose.last().pose());
                state.displayEntity = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(display, partialTick);
                state.displayEntityFailureKey = failureKey;
                state.displayEntity.lightCoords = state.decorationLight;
                state.displayEntity.shadowRadius = 0.0F;
                state.displayEntity.shadowPieces.clear();
            }
        } catch (Exception | LinkageError e) {
            state.displayEntity = null;
            state.displayEntityFailureKey = null;
            logEntityRenderFailure(failureKey.get(), e);
        }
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
        if (state.displayEntity != null
                && (FAILED_ENTITY_RENDERS.isEmpty() || state.displayEntityFailureKey == null || !hasRenderFailed(state.displayEntityFailureKey.get()))) {
            PoseStack entityPose = new PoseStack();
            entityPose.last().set(pose.last());
            entityPose.mulPose(state.entityTransform);
            try {
                Minecraft.getInstance().getEntityRenderDispatcher()
                        .submit(state.displayEntity, camera, 0, 0, 0, entityPose, collector);
            } catch (Exception | LinkageError e) {
                logEntityRenderFailure(state.displayEntityFailureKey != null ? state.displayEntityFailureKey.get() : "entity", e);
            }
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
