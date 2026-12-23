package com.kingodogo.buildscape.client.renderer;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.block.PillarBlockEntity;
import com.kingodogo.buildscape.client.workbench.ClientBlockColorCatalog;
import com.kingodogo.buildscape.platform.Services;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PillarBlockEntityRenderer {

    private static final Map<BlockPos, DisplayInfo> displayInfo = new ConcurrentHashMap<>();
    private static final java.util.Set<String> loggedRenderFailures = ConcurrentHashMap.newKeySet();

    private static final class DisplayInfo {
        final ItemStack stack;
        final long startTime;
        final boolean renderAsItem;
        final boolean isSpawnEgg;
        final boolean isFixed;
        final MobState mobState;
        // Resource generation in which the display mob failed to render; not retried until resources change.
        int failedGeneration = -1;
        net.minecraft.world.phys.AABB bounds;
        int boundsGeneration;

        DisplayInfo(ItemStack stack, long startTime, boolean renderAsItem, boolean isSpawnEgg,
                    boolean isFixed, MobState mobState) {
            this.stack = stack;
            this.startTime = startTime;
            this.renderAsItem = renderAsItem;
            this.isSpawnEgg = isSpawnEgg;
            this.isFixed = isFixed;
            this.mobState = mobState;
        }
    }

    private static final Map<Object, net.minecraft.world.phys.AABB> modelBoundsCache = new java.util.WeakHashMap<>();

    public PillarBlockEntityRenderer() {
    }

    public static void cleanupStaleEntities() {
        MobPillarRenderer.cleanupStaleEntities();
    }

    public static void clearEntityCache(BlockPos pos) {
        MobPillarRenderer.clearEntityCache(pos);
        ArmorPillarRenderer.clearCache(pos);
        displayInfo.remove(pos);
    }

    public static void clearEntityCache() {
        MobPillarRenderer.clearAllEntityCaches();
        displayInfo.clear();
    }

    public void render(
            PillarBlockEntity blockEntity,
            float partialTicks,
            PoseStack poseStack,
            Object bufferSource,
            int combinedLight,
            int combinedOverlay
    ) {

        if (blockEntity == null) {
            return;
        }

        ItemStack displayedItem = blockEntity.getDisplayedItem();
        if (displayedItem == null) {
            return;
        }

        BlockPos pos = blockEntity.getBlockPos();
        if (pos == null) {
            return;
        }

        if (displayedItem.isEmpty()) {
            if (displayInfo.containsKey(pos)) clearEntityCache(pos);
            return;
        }

        net.minecraft.world.entity.player.Player localPlayer = Services.PLATFORM.getClientPlayer();
        if (localPlayer != null) {
            int renderDistanceChunks = Services.PLATFORM.getRenderDistanceChunks();
            double maxRenderDistBlocks = renderDistanceChunks * 16.0;
            double dx = pos.getX() + 0.5 - localPlayer.getX();
            double dy = pos.getY() + 0.5 - localPlayer.getY();
            double dz = pos.getZ() + 0.5 - localPlayer.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq > maxRenderDistBlocks * maxRenderDistBlocks) {
                return;
            }
        }

        long currentRenderTime = System.currentTimeMillis();
        DisplayInfo info = displayInfo.get(pos);
        if (info == null || !ItemStack.matches(info.stack, displayedItem)) {
            // A swapped item must not reuse the mob or armor cached for the previous one.
            if (info != null) clearEntityCache(pos);
            info = createDisplayInfo(displayedItem, currentRenderTime);
            displayInfo.put(pos, info);
        }

        poseStack.pushPose();
        try {
            boolean isSpawnEgg = info.isSpawnEgg;

            boolean isAshenKing = blockEntity.getBlockState().getBlock()
                    instanceof com.kingodogo.buildscape.block.AshenKingPillarBlock;
            float hoverHeight = hoverHeight(isAshenKing, isSpawnEgg);
            poseStack.translate(0.5, hoverHeight, 0.5);

            boolean isFixed = info.isFixed;
            float rotationSpeed = rotationSpeed(isSpawnEgg, info.mobState != null && info.mobState.spin);

            float elapsedSeconds = (currentRenderTime - info.startTime) / 1000.0f;

            float rotation = (elapsedSeconds * rotationSpeed) % 360.0f;

            float gameTime = elapsedSeconds;

            if (!isSpawnEgg) {
                if (isFixed) {
                    float facingYaw = blockEntity.getFacingYaw();
                    Services.PLATFORM.rotateY(poseStack, facingYaw);
                } else {
                    Services.PLATFORM.rotateY(poseStack, rotation);
                }
            }

            if (!isFixed) {
                float bobAmount = (float) Math.sin(gameTime * 2.0f) * 0.05f;
                poseStack.translate(0, bobAmount, 0);
            }

            boolean renderAsItem = info.renderAsItem;

            boolean isArmor = Services.PLATFORM.isArmor(displayedItem);
            boolean isElytra = Services.PLATFORM.isElytra(displayedItem);
            boolean isArmorStand = Services.PLATFORM.isArmorStand(displayedItem);

            if (!isSpawnEgg && (isArmor || isElytra || isArmorStand) && !renderAsItem) {
                ArmorPillarRenderer.renderArmor(
                        displayedItem,
                        pos,
                        blockEntity.getLevel(),
                        partialTicks,
                        poseStack,
                        bufferSource,
                        combinedLight,
                        rotation,
                        gameTime,
                        blockEntity.getFacingYaw(),
                        isFixed
                );
                return;
            }

            if (isSpawnEgg) {
                int generation = ClientBlockColorCatalog.generation();
                poseStack.pushPose();
                try {
                    boolean failed = info.failedGeneration == generation;
                    if (!failed) {
                        try {
                            MobPillarRenderer.renderMob(
                                    displayedItem.getItem(),
                                    displayedItem,
                                    info.mobState,
                                    pos,
                                    blockEntity.getLevel(),
                                    partialTicks,
                                    poseStack,
                                    bufferSource,
                                    combinedLight,
                                    rotation,
                                    gameTime,
                                    blockEntity.getFacingYaw()
                            );
                        } catch (Exception | LinkageError e) {
                            logRenderFailure(displayedItem, e);
                            info.failedGeneration = generation;
                            failed = true;
                            poseStack.popPose();
                            poseStack.pushPose();
                        }
                    }
                    if (failed) {
                        poseStack.scale(0.5f, 0.5f, 0.5f);
                        Object model = modelForRendering(displayedItem, blockEntity.getLevel());
                        Services.PLATFORM.renderItemFixed(displayedItem, poseStack, bufferSource, combinedLight, combinedOverlay, model);
                    }
                } finally {
                    poseStack.popPose();
                }
            } else {
                if (isFixed) {
                    // Where the model is only needed for its bounds, resolve it once per item and resource load.
                    boolean needsModel = rendererNeedsModel();
                    int generation = ClientBlockColorCatalog.generation();
                    Object model = null;
                    net.minecraft.world.phys.AABB bounds = info.bounds;
                    if (needsModel || bounds == null || info.boundsGeneration != generation) {
                        model = Services.PLATFORM.getItemModel(displayedItem, blockEntity.getLevel(), 0);
                        // A fresh model object each call would only fill the shared bounds cache.
                        bounds = needsModel ? getOrCalculateBounds(model) : Services.PLATFORM.getModelBounds(model);
                        info.bounds = bounds;
                        info.boundsGeneration = generation;
                    }

                    double lenX = bounds.maxX - bounds.minX;
                    double lenY = bounds.maxY - bounds.minY;
                    boolean isSword = isSwordLike(displayedItem);
                    boolean isAxe = isAxeLike(displayedItem);

                    if (isSword || isAxe) {
                        var transform = PillarItemDisplay.fixedTool(isSword, lenX, lenY);
                        poseStack.translate(0, transform.translateY(), 0);
                        Services.PLATFORM.rotateZ(poseStack, transform.rotateZ());
                        poseStack.scale(transform.scale(), transform.scale(), transform.scale());
                    } else {
                        poseStack.scale(0.5f, 0.5f, 0.5f);
                    }
                    Services.PLATFORM.renderItemFixed(displayedItem, poseStack, bufferSource, combinedLight, combinedOverlay, model);
                } else {
                    poseStack.scale(0.5f, 0.5f, 0.5f);

                    Object model = modelForRendering(displayedItem, blockEntity.getLevel());

                    Services.PLATFORM.renderItemFixed(displayedItem, poseStack, bufferSource, combinedLight, combinedOverlay, model);
                }
            }

        } catch (Exception | LinkageError e) {
            logRenderFailure(displayedItem, e);
        } finally {
            poseStack.popPose();
        }
    }

    public static float hoverHeight(boolean ashenKing, boolean spawnEgg) {
        return ashenKing ? (spawnEgg ? 0.875F : 1) : (spawnEgg ? 1.125F : 1.4625F);
    }

    public static float rotationSpeed(boolean spawnEgg, boolean spin) {
        return spawnEgg ? (spin ? 22.5F : 0) : 90;
    }

    private DisplayInfo createDisplayInfo(ItemStack displayedItem, long startTime) {
        boolean renderAsItem = hasItemNameTag(displayedItem);
        boolean isSpawnEgg = Services.PLATFORM.isSpawnEgg(displayedItem) && !renderAsItem;
        boolean fixed = !isSpawnEgg && isFixed(displayedItem);
        MobState mobState = null;
        if (isSpawnEgg) {
            mobState = MobStateParser.parseStates(displayedItem);
        }
        return new DisplayInfo(displayedItem.copy(), startTime, renderAsItem, isSpawnEgg, fixed, mobState);
    }

    private static void logRenderFailure(ItemStack stack, Throwable e) {
        String key = String.valueOf(Services.PLATFORM.getItemId(stack.getItem()));
        if (loggedRenderFailures.add(key)) {
            BuildscapeCommon.LOGGER.warn("BuildScape: failed to render {} on a pillar: {}", key, e.getMessage());
        }
    }

    /** The 26.x item renderers resolve the model themselves and ignore the one passed in. */
    private static boolean rendererNeedsModel() {
        return !Services.isVersionCluster("minecraft262") && !Services.isVersionCluster("minecraft263");
    }

    private static Object modelForRendering(ItemStack stack, Level level) {
        return rendererNeedsModel() ? Services.PLATFORM.getItemModel(stack, level, 0) : null;
    }

    private net.minecraft.world.phys.AABB getOrCalculateBounds(Object model) {
        return modelBoundsCache.computeIfAbsent(model, key -> Services.PLATFORM.getModelBounds(key));
    }

    private boolean hasUpsideDownName(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (!(Services.PLATFORM.isSpawnEgg(stack))) return false;
        if (!Services.PLATFORM.hasCustomHoverName(stack)) return false;
        String name = net.minecraft.ChatFormatting.stripFormatting(stack.getHoverName().getString().trim().toLowerCase(java.util.Locale.ROOT));
        return name.contains("grum") || name.contains("dinnerbone");
    }

    private boolean hasItemNameTag(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (!Services.PLATFORM.hasCustomHoverName(stack)) return false;
        return PillarItemDisplay.parse(stack.getHoverName().getString(), false) == PillarItemDisplay.Mode.ITEM;
    }

    private boolean isFixed(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (!Services.PLATFORM.hasCustomHoverName(stack)) return false;
        return PillarItemDisplay.parse(stack.getHoverName().getString(), isWeaponOrTool(stack))
                == PillarItemDisplay.Mode.FIXED;
    }

    protected boolean isSwordLike(ItemStack stack) { return Services.PLATFORM.isSwordLike(stack); }

    protected boolean isAxeLike(ItemStack stack) { return Services.PLATFORM.isAxeLike(stack); }

    protected boolean isWeaponOrTool(ItemStack stack) { return Services.PLATFORM.isWeaponOrTool(stack); }
}
