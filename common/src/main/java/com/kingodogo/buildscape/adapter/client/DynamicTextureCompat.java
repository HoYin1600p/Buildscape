package com.kingodogo.buildscape.adapter.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

public final class DynamicTextureCompat implements AutoCloseable {
    private final String name;
    private final NativeImage image;
    private Identifier registeredId;
    private boolean registeredInManager;
    private TextureResources resources;

    public DynamicTextureCompat(String name, int width, int height, boolean clear) {
        this.name = name;
        this.image = new NativeImage(width, height, clear);
    }

    public DynamicTextureCompat(String name, NativeImage image) {
        this.name = name;
        this.image = image;
    }

    public NativeImage getPixels() {
        return image;
    }

    public void attachId(Identifier id) {
        this.registeredId = id;
    }

    public boolean isRegisteredInManager() {
        return registeredInManager;
    }

    public void detachId() {
        this.registeredId = null;
        this.registeredInManager = false;
    }

    /** True only when this wrapper still owns a manager entry that must be released on close. */
    public static boolean shouldReleaseOnClose(boolean hasRegisteredId, boolean registeredInManager) {
        return hasRegisteredId && registeredInManager;
    }

    /** True when a failed upload already registered itself and there is no previous texture to keep. */
    public static boolean shouldReleaseIdOnFailedUpload(boolean textureRegisteredInManager, boolean hasPrevious) {
        return textureRegisteredInManager && !hasPrevious;
    }

    public void upload() {
        if (registeredId == null) {
            registeredId = Identifier.fromNamespaceAndPath("buildscape", name);
        }
        var tm = Minecraft.getInstance().getTextureManager();
        TextureResources next = TextureResources.from2dImage(() -> name, image);
        try {
            tm.registerProvider(registeredId, new ExternalTextureProvider(next));
        } catch (Throwable error) {
            next.close();
            throw error;
        }
        TextureResources old = this.resources;
        this.resources = next;
        this.registeredInManager = true;
        if (old != null) {
            old.close();
        }
    }

    @Override
    public void close() {
        if (shouldReleaseOnClose(registeredId != null, registeredInManager)) {
            Minecraft.getInstance().getTextureManager().release(registeredId);
        }
        registeredInManager = false;
        closeResourcesAndImage();
    }

    /** Closes local image/resource handles without releasing a texture ID owned by a replacement. */
    public void closeWithoutReleasingId() {
        registeredInManager = false;
        closeResourcesAndImage();
    }

    private void closeResourcesAndImage() {
        if (resources != null) {
            resources.close();
            resources = null;
        }
        image.close();
    }
}
