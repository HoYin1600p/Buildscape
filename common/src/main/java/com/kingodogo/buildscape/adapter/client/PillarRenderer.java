package com.kingodogo.buildscape.adapter.client;

import com.kingodogo.buildscape.block.PillarBlockEntity;
import com.kingodogo.buildscape.client.workbench.ClientBlockColorCatalog;
import com.kingodogo.buildscape.client.renderer.PillarBlockEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Extracts a single resolved display, retaining the common reference placement/state rules. */
public final class PillarRenderer implements BlockEntityRenderer<PillarBlockEntity, PillarRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        final Matrix4f transform = new Matrix4f();
        EntityRenderState display;
        long posLong;
        int failureFingerprint;
        Item failureItem;
        int overlay = OverlayTexture.NO_OVERLAY;

        public void extractItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, int light, int overlay, int seed) {
            item.clear();
            display = null;
            this.lightCoords = light;
            this.overlay = overlay;
            transform.set(pose.last().pose());
            var client = Minecraft.getInstance();
            client.getItemModelResolver().updateForTopItem(item, stack, context, client.level, null, seed);
        }

        public void extractEntity(Entity entity, float partialTick, PoseStack pose, int light) {
            item.clear();
            display = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(entity, partialTick);
            display.lightCoords = light;
            display.shadowRadius = 0.0F;
            display.shadowPieces.clear();
            transform.set(pose.last().pose());
        }
    }

    private record FailedDisplay(int generation, int fingerprint) {}

    private static final int MAX_FAILED_CACHE_SIZE = 512;
    private static final java.util.Map<Long, FailedDisplay> FAILED_DISPLAY_RENDERS = new java.util.concurrent.ConcurrentHashMap<>();

    public static void clearFailedRenderCache() {
        FAILED_DISPLAY_RENDERS.clear();
    }

    private static boolean hasRenderFailed(long posLong, int fingerprint) {
        FailedDisplay failed = FAILED_DISPLAY_RENDERS.get(posLong);
        if (failed == null) {
            return false;
        }
        int gen = ClientBlockColorCatalog.generation();
        if (failed.generation() == gen && failed.fingerprint() == fingerprint) {
            return true;
        }
        FAILED_DISPLAY_RENDERS.remove(posLong, failed);
        return false;
    }

    private static void logDisplayRenderFailure(long posLong, int fingerprint, Item item, Throwable e) {
        int gen = ClientBlockColorCatalog.generation();
        if (FAILED_DISPLAY_RENDERS.size() >= MAX_FAILED_CACHE_SIZE && !FAILED_DISPLAY_RENDERS.containsKey(posLong)) {
            FAILED_DISPLAY_RENDERS.clear();
        }
        FailedDisplay entry = new FailedDisplay(gen, fingerprint);
        FailedDisplay prev = FAILED_DISPLAY_RENDERS.put(posLong, entry);
        if (!entry.equals(prev)) {
            Object itemDesc = item == null ? "empty" : com.kingodogo.buildscape.platform.Services.PLATFORM.getItemId(item);
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to render {} at {} on a pillar", itemDesc, posLong, e);
        }
    }

    private static int displayFingerprint(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        int h = System.identityHashCode(stack.getItem());
        h = 31 * h + stack.getCount();
        h = 31 * h + stack.getComponents().hashCode();
        return h;
    }

    private final PillarBlockEntityRenderer placement = new PillarBlockEntityRenderer() {
        @Override protected boolean isSwordLike(ItemStack stack) { return PillarToolDisplay.swordLike(stack); }
        @Override protected boolean isAxeLike(ItemStack stack) { return PillarToolDisplay.axeLike(stack); }
        @Override protected boolean isWeaponOrTool(ItemStack stack) { return isSwordLike(stack) || isAxeLike(stack); }
    };

    @Override public State createRenderState() { return new State(); }

    // Vanilla culls block entities by their section only; render pillars with a display off screen so the
    // expanded display bounds (up to 8 blocks above, 2 to each side) are not cut off at the screen edge.
    @Override public boolean shouldRenderOffScreen() { return true; }

    @Override public boolean shouldRender(PillarBlockEntity entity, Vec3 camera) {
        return entity.hasDisplayItem() && BlockEntityRenderer.super.shouldRender(entity, camera);
    }

    @Override public void extractRenderState(PillarBlockEntity entity, State state, float partialTick,
            Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderState.extractBase(entity, state, breaking);
        state.item.clear();
        state.display = null;
        state.transform.identity();
        long posLong = entity.getBlockPos().asLong();
        ItemStack stack = entity.getDisplayedItem();
        int fingerprint = displayFingerprint(stack);
        Item failureItem = (stack == null || stack.isEmpty()) ? null : stack.getItem();
        state.posLong = posLong;
        state.failureFingerprint = fingerprint;
        state.failureItem = failureItem;
        if (!FAILED_DISPLAY_RENDERS.isEmpty() && hasRenderFailed(posLong, fingerprint)) {
            return;
        }
        try {
            placement.render(entity, partialTick, new PoseStack(), state, state.lightCoords, OverlayTexture.NO_OVERLAY);
        } catch (Exception | LinkageError e) {
            state.item.clear();
            state.display = null;
            logDisplayRenderFailure(posLong, fingerprint, failureItem, e);
        }
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.display == null && state.item.isEmpty()) {
            return;
        }
        if (!FAILED_DISPLAY_RENDERS.isEmpty() && hasRenderFailed(state.posLong, state.failureFingerprint)) {
            return;
        }
        PoseStack isolated = new PoseStack();
        isolated.last().set(pose.last());
        isolated.mulPose(state.transform);
        try {
            if (state.display != null) {
                Minecraft.getInstance().getEntityRenderDispatcher()
                        .submit(state.display, camera, 0, 0, 0, isolated, collector);
            } else {
                state.item.submit(isolated, collector, state.lightCoords, state.overlay, 0);
            }
        } catch (Exception | LinkageError e) {
            logDisplayRenderFailure(state.posLong, state.failureFingerprint, state.failureItem, e);
        }
    }
}
