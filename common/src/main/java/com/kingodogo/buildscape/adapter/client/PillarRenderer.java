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
        ItemStack displayStack = ItemStack.EMPTY;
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

    private static final java.util.Map<String, Integer> FAILED_DISPLAY_RENDERS = new java.util.concurrent.ConcurrentHashMap<>();

    public static void clearFailedRenderCache() {
        FAILED_DISPLAY_RENDERS.clear();
    }

    private static boolean hasRenderFailed(String key) {
        Integer generation = FAILED_DISPLAY_RENDERS.get(key);
        return generation != null && generation == ClientBlockColorCatalog.generation();
    }

    private static void logDisplayRenderFailure(String key, Throwable e) {
        int gen = ClientBlockColorCatalog.generation();
        Integer prev = FAILED_DISPLAY_RENDERS.put(key, gen);
        if (prev == null || prev != gen) {
            com.kingodogo.buildscape.BuildscapeCommon.LOGGER.warn("Failed to render {} on a pillar", key, e);
        }
    }

    private static String displayFailureKey(long posLong, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return posLong + ":empty";
        }
        return posLong + ":" + com.kingodogo.buildscape.platform.Services.PLATFORM.getItemId(stack.getItem())
                + ":" + stack.getComponents().hashCode();
    }

    private static void pruneFailedKeysForPos(long posLong, String activeKey) {
        if (FAILED_DISPLAY_RENDERS.isEmpty()) {
            return;
        }
        String prefix = posLong + ":";
        FAILED_DISPLAY_RENDERS.keySet().removeIf(key -> key.startsWith(prefix) && !key.equals(activeKey));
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
        state.posLong = posLong;
        state.displayStack = stack == null ? ItemStack.EMPTY : stack;
        if (!FAILED_DISPLAY_RENDERS.isEmpty()) {
            String key = displayFailureKey(posLong, state.displayStack);
            pruneFailedKeysForPos(posLong, key);
            if (hasRenderFailed(key)) {
                return;
            }
        }
        try {
            placement.render(entity, partialTick, new PoseStack(), state, state.lightCoords, OverlayTexture.NO_OVERLAY);
        } catch (Exception | LinkageError e) {
            state.item.clear();
            state.display = null;
            logDisplayRenderFailure(displayFailureKey(posLong, state.displayStack), e);
        }
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.display == null && state.item.isEmpty()) {
            return;
        }
        if (!FAILED_DISPLAY_RENDERS.isEmpty() && hasRenderFailed(displayFailureKey(state.posLong, state.displayStack))) {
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
            logDisplayRenderFailure(displayFailureKey(state.posLong, state.displayStack), e);
        }
    }
}
