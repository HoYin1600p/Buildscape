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
import net.minecraft.world.item.Item;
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
        long posLong;
        int displayEntityFingerprint;
        boolean displayIsArmorStand;
        Item displayEntityItem;
        int decorationLight;
        Direction.Axis axis;
        HollowLogBlockEntityRenderer.FluidDisplay fluid;
    }

    private record FailedDisplay(int generation, int fingerprint) {}

    private static final int MAX_FAILED_CACHE_SIZE = 512;
    private static final java.util.Map<Long, FailedDisplay> FAILED_ENTITY_RENDERS = new java.util.concurrent.ConcurrentHashMap<>();

    public static void clearFailedRenderCache() {
        FAILED_ENTITY_RENDERS.clear();
    }

    private static boolean hasRenderFailed(long posLong, int fingerprint) {
        FailedDisplay failed = FAILED_ENTITY_RENDERS.get(posLong);
        if (failed == null) {
            return false;
        }
        int gen = com.kingodogo.buildscape.client.workbench.ClientBlockColorCatalog.generation();
        if (failed.generation() == gen && failed.fingerprint() == fingerprint) {
            return true;
        }
        FAILED_ENTITY_RENDERS.remove(posLong, failed);
        return false;
    }

    private static void logEntityRenderFailure(long posLong, int fingerprint, boolean isArmorStand, Item item, Throwable e) {
        int gen = com.kingodogo.buildscape.client.workbench.ClientBlockColorCatalog.generation();
        if (FAILED_ENTITY_RENDERS.size() >= MAX_FAILED_CACHE_SIZE && !FAILED_ENTITY_RENDERS.containsKey(posLong)) {
            FAILED_ENTITY_RENDERS.clear();
        }
        FailedDisplay entry = new FailedDisplay(gen, fingerprint);
        FailedDisplay prev = FAILED_ENTITY_RENDERS.put(posLong, entry);
        if (!entry.equals(prev)) {
            Object what = isArmorStand ? "armor_stand" : (item == null ? "entity" : Services.PLATFORM.getItemId(item));
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to render {} at {} in a hollow log", what, posLong, e);
        }
    }

    private static int armorStandFingerprint(HollowLogArmorStandData standData) {
        int h = 31 + standData.stateHash();
        for (ItemStack stack : standData.getAllSlots()) {
            h = 31 * h + (stack.isEmpty() ? 0 : System.identityHashCode(stack.getItem()) * 31 + stack.getComponents().hashCode());
        }
        return h;
    }

    private static int spawnEggFingerprint(ItemStack displayItem) {
        int h = 17;
        h = 31 * h + System.identityHashCode(displayItem.getItem());
        h = 31 * h + displayItem.getComponents().hashCode();
        return h;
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
        state.posLong = entity.getBlockPos().asLong();
        state.displayEntityFingerprint = 0;
        state.displayIsArmorStand = false;
        state.displayEntityItem = null;
        state.entityTransform.identity();
        if (entity.getLevel() != null) {
            HollowLogArmorStandData standData = entity.getArmorStandData();
            ItemStack displayItem = entity.getDisplayItem();
            boolean hasArmorStand = standData != null && standData.isPresent();
            boolean hasDisplayItem = displayItem != null && !displayItem.isEmpty();
            // Contents can change in place, so drop cached entities that are no longer shown.
            if (!hasArmorStand) {
                HollowLogDisplayClient.removeArmorStand(entity.getBlockPos());
            }
            if (!hasDisplayItem || !Services.PLATFORM.isSpawnEgg(displayItem)) {
                HollowLogDisplayClient.removeDisplayEntity(entity.getBlockPos());
            }
            if (hasArmorStand) {
                int fingerprint = armorStandFingerprint(standData);
                extractDisplayEntity(state, partialTick, state.posLong, fingerprint, true, null,
                        () -> HollowLogDisplayClient.getOrCreateArmorStand(entity.getLevel(), entity.getBlockPos(), standData),
                        (stand, ePose) -> {
                            HollowLogDisplayClient.applyTransform(cfg, ePose, Direction.Axis.Y, 0.216F, HollowLogRenderConfig.INTERIOR_MIN, false);
                            Services.PLATFORM.rotateY(ePose, -standData.getYaw());
                        });
            } else if (hasDisplayItem && Services.PLATFORM.isSpawnEgg(displayItem)) {
                int fingerprint = spawnEggFingerprint(displayItem);
                extractDisplayEntity(state, partialTick, state.posLong, fingerprint, false, displayItem.getItem(),
                        () -> HollowLogDisplayClient.getOrCreateDisplayEntity(entity.getLevel(), entity.getBlockPos(), displayItem),
                        (mob, ePose) -> HollowLogDisplayClient.applyTransformWithScale(cfg, ePose, state.axis,
                                HollowLogDisplayHandler.resolveEntityScale(mob, cfg.getScale()),
                                HollowLogRenderConfig.INTERIOR_MIN, false));
            } else if (!FAILED_ENTITY_RENDERS.isEmpty()) {
                FAILED_ENTITY_RENDERS.remove(state.posLong);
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

    private void extractDisplayEntity(State state, float partialTick, long posLong, int fingerprint,
            boolean isArmorStand, Item item,
            java.util.function.Supplier<Entity> supplier,
            java.util.function.BiConsumer<Entity, PoseStack> applyPose) {
        if (!FAILED_ENTITY_RENDERS.isEmpty() && hasRenderFailed(posLong, fingerprint)) {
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
                state.displayEntityFingerprint = fingerprint;
                state.displayIsArmorStand = isArmorStand;
                state.displayEntityItem = item;
                state.displayEntity.lightCoords = state.decorationLight;
                state.displayEntity.shadowRadius = 0.0F;
                state.displayEntity.shadowPieces.clear();
            }
        } catch (Exception | LinkageError e) {
            state.displayEntity = null;
            logEntityRenderFailure(posLong, fingerprint, isArmorStand, item, e);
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
                && (FAILED_ENTITY_RENDERS.isEmpty() || !hasRenderFailed(state.posLong, state.displayEntityFingerprint))) {
            PoseStack entityPose = new PoseStack();
            entityPose.last().set(pose.last());
            entityPose.mulPose(state.entityTransform);
            try {
                Minecraft.getInstance().getEntityRenderDispatcher()
                        .submit(state.displayEntity, camera, 0, 0, 0, entityPose, collector);
            } catch (Exception | LinkageError e) {
                logEntityRenderFailure(state.posLong, state.displayEntityFingerprint, state.displayIsArmorStand, state.displayEntityItem, e);
            }
        }
        if (!state.negativeGlass.isEmpty()) {
            pose.pushPose();
            try {
                HollowLogBlockEntityRenderer.positionGlassCover(pose, state.axis, false);
                state.negativeGlass.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            } finally { pose.popPose(); }
        }
        if (!state.positiveGlass.isEmpty()) {
            pose.pushPose();
            try {
                HollowLogBlockEntityRenderer.positionGlassCover(pose, state.axis, true);
                state.positiveGlass.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            } finally { pose.popPose(); }
        }
    }
}
