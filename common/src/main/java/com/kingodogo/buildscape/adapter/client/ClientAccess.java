package com.kingodogo.buildscape.adapter.client;

import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * Client-only helpers whose bodies assign client subtypes (LocalPlayer, DynamicTexture) to
 * common supertypes. The bytecode verifier loads such types, so they must not live in a class
 * that the dedicated server loads (PlatformAdapterBase).
 */
public final class ClientAccess {
    private ClientAccess() {}

    public static Player player() {
        return Minecraft.getInstance().player;
    }

    public static String getClipboardText() {
        return Minecraft.getInstance().keyboardHandler.getClipboard();
    }

    public static boolean hasControlDown() {
        return net.minecraft.client.gui.screens.Screen.hasControlDown();
    }

    public static void handleOnClientThread(com.kingodogo.buildscape.network.CommonPacket packet, Player player) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> packet.handle(player != null ? player : mc.player));
    }

    public static CommonId registerDynamicTexture(String name, DynamicTexture texture) {
        ResourceLocation id = Minecraft.getInstance().getTextureManager().register(name, texture);
        return CommonId.of(id.getNamespace(), id.getPath());
    }

    public static CommonId registerExternalTexture(String name, java.io.InputStream stream) {
        com.mojang.blaze3d.platform.NativeImage image = null;
        DynamicTexture texture = null;
        try {
            image = com.mojang.blaze3d.platform.NativeImage.read(stream);
            if (com.kingodogo.buildscape.client.screen.BackgroundImageLimits.oversized(image.getWidth(), image.getHeight())) {
                image.close();
                return null;
            }
            texture = new DynamicTexture(image);
            texture.upload();
            return registerDynamicTexture(name, texture);
        } catch (Throwable t) {
            if (texture != null) texture.close();
            else if (image != null) image.close();
            return null;
        }
    }

    public static int getWaterColor(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.client.renderer.BiomeColors.getAverageWaterColor(level, pos);
    }

    public static net.minecraft.client.renderer.texture.TextureAtlasSprite getBlockAtlasSprite(CommonId id) {
        return Minecraft.getInstance()
                .getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS)
                .apply(new ResourceLocation(id.getNamespace(), id.getPath()));
    }

    public static void renderPillarMarkers(com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.Camera camera) {
        var level = Minecraft.getInstance().level;
        Object buffer = com.kingodogo.buildscape.client.PillarMarkerRenderer.currentBuffer();
        if (level == null || buffer == null || camera == null) return;
        var cameraPos = camera.getPosition();
        var marks = com.kingodogo.buildscape.client.PillarMarkerManager.get()
                .getMarkedPillars(com.kingodogo.buildscape.platform.Services.PLATFORM.getDimensionId(level).toString());
        for (var mark : marks.values()) {
            net.minecraft.core.BlockPos pos = mark.pos;
            if (pos == null || !level.isLoaded(pos) || !isPillar(level, pos)
                    || pos.distToCenterSqr(cameraPos.x, cameraPos.y, cameraPos.z) > 64 * 64) continue;
            net.minecraft.core.BlockPos bottom = pos, top = pos;
            for (int i = 0; i < 256; i++) {
                net.minecraft.core.BlockPos next = bottom.below();
                if (!level.isLoaded(next) || !isPillar(level, next)) break;
                bottom = next;
            }
            for (int i = 0; i < 256; i++) {
                net.minecraft.core.BlockPos next = top.above();
                if (!level.isLoaded(next) || !isPillar(level, next)) break;
                top = next;
            }
            float alpha = mark.getBlinkAlpha();
            com.kingodogo.buildscape.platform.Services.PLATFORM.renderLineBox(poseStack, buffer,
                    bottom.getX() - cameraPos.x, bottom.getY() - cameraPos.y, bottom.getZ() - cameraPos.z,
                    top.getX() + 1 - cameraPos.x, top.getY() + 1 - cameraPos.y, top.getZ() + 1 - cameraPos.z,
                    1.0f, 1.0f - mark.getGradientProgress(), 0.0f, alpha);
        }
    }

    private static boolean isPillar(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof com.kingodogo.buildscape.block.PillarBlock;
    }
}
