package com.kingodogo.buildscape.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class BuildscapeMixinPlugin implements IMixinConfigPlugin {

    private static final Set<String> OVERLAPPING_CACHE_MIXINS = Set.of(
            "com.kingodogo.buildscape.mixin.BuildscapeBlockModelMixin",
            "com.kingodogo.buildscape.mixin.BuildscapeBlockStateCacheMixin",
            "com.kingodogo.buildscape.mixin.BuildscapeForgeRegistryMixin",
            "com.kingodogo.buildscape.mixin.BuildscapeModelBakeryMixin"
    );

    private static final Set<String> OBSOLETE_118_MIXINS = Set.of(
            "com.kingodogo.buildscape.mixin.BuildscapeBlockModelMixin",
            "com.kingodogo.buildscape.mixin.BuildscapeBlockStateCacheMixin",
            "com.kingodogo.buildscape.mixin.BuildscapeForgeRegistryMixin",
            "com.kingodogo.buildscape.mixin.BuildscapeModelBakeryMixin",
            "com.kingodogo.buildscape.mixin.RenderBuffersMixin"
    );

    private boolean standaloneLaunchFasterPresent;
    private boolean isPost118;
    private boolean usesModernIdentifiers;

    @Override
    public void onLoad(String mixinPackage) {
        standaloneLaunchFasterPresent = classExists("com.ruben.launchfaster.Launchfaster");
        isPost118 = detectPost118();
        usesModernIdentifiers = classExists("net.minecraft.resources.Identifier");
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".BuildscapeForgeRegistryMixin")
                && !classExists("net.minecraftforge.registries.ForgeRegistry")) return false;
        if (mixinClassName.endsWith(".BlockEntityMigrationMixin")) return usesModernIdentifiers;
        if (mixinClassName.startsWith("com.kingodogo.buildscape.mixin.client.")) return isPost118 || mixinClassName.endsWith(".SoundMuffMixin");
        if (usesModernIdentifiers && (mixinClassName.endsWith(".ScreenMixin") || mixinClassName.endsWith(".RenderBuffersMixin")
                || mixinClassName.endsWith(".AdvancementWidgetMixin") || mixinClassName.endsWith(".GeneralStatisticsListMixin")
                || mixinClassName.endsWith(".GeneralStatisticsListEntryMixin"))) return true;
        if (mixinClassName.endsWith(".WorldOverlayExtractionMixin")) return usesModernIdentifiers;
        if (mixinClassName.endsWith(".EmbeddiumPipeSpillMixin")) {
            // No Sodium for 26.2 is cached; the legacy renderer API is incompatible.
            if (usesModernIdentifiers) return false;
            return classExists("me.jellysquid.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuilder");
        }
        if (standaloneLaunchFasterPresent && OVERLAPPING_CACHE_MIXINS.contains(mixinClassName)) {
            return false;
        }
        if (usesModernIdentifiers && mixinClassName.endsWith(".CreativeModeTabMixin")) return true;
        if (isPost118 && OBSOLETE_118_MIXINS.contains(mixinClassName)) {
            return false;
        }
        if (usesModernIdentifiers && mixinClassName.endsWith(".LiquidBlockRendererMixin")) {
            return true;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    /**
     * True for Minecraft 1.19.3 and newer (including the 26.x line), where the client mixins apply.
     * <p>
     * Do not decide this from a Mojang class name: Fabric release runtimes before 26.1 use intermediary
     * names, so a lookup such as {@code net.minecraft.world.flag.FeatureFlagSet} fails there and every
     * client mixin would be rejected. The loader's game version is the same on every runtime, so it is
     * asked first and the class lookup is only a fallback when no loader answers.
     */
    private static boolean detectPost118() {
        Boolean byVersion = isPost118Version(loaderGameVersion());
        if (byVersion != null) {
            return byVersion;
        }
        return classExists("net.minecraft.world.flag.FeatureFlagSet");
    }

    /**
     * Classifies a Minecraft version string ("1.20.1", "1.21.4-rc1", "26.2") as 1.19.3 or newer.
     * Snapshot names such as "25w14a" are not understood (null), so the caller falls back to the class lookup.
     *
     * @return null when the string cannot be understood
     */
    static Boolean isPost118Version(String version) {
        if (version == null) {
            return null;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?").matcher(version.trim());
        if (!m.find()) {
            return null;
        }
        int major = Integer.parseInt(m.group(1));
        if (major >= 2) {
            // The 26.x calendar versions.
            return Boolean.TRUE;
        }
        if (major != 1) {
            return null;
        }
        int minor = Integer.parseInt(m.group(2));
        int patch = m.group(3) == null ? 0 : Integer.parseInt(m.group(3));
        return minor > 19 || (minor == 19 && patch >= 3);
    }

    /** The game version reported by the loader, or null when it cannot be read. Uses reflection so shared stays loader-free. */
    private static String loaderGameVersion() {
        String fabric = fabricGameVersion();
        if (fabric != null) {
            return fabric;
        }
        return forgeGameVersion();
    }

    private static String fabricGameVersion() {
        try {
            Class<?> loaderClass = Class.forName("net.fabricmc.loader.api.FabricLoader", false, BuildscapeMixinPlugin.class.getClassLoader());
            Object loader = loaderClass.getMethod("getInstance").invoke(null);
            Object container = ((java.util.Optional<?>) loaderClass.getMethod("getModContainer", String.class).invoke(loader, "minecraft")).orElse(null);
            if (container == null) {
                return null;
            }
            Object metadata = container.getClass().getMethod("getMetadata").invoke(container);
            Object version = metadata.getClass().getMethod("getVersion").invoke(metadata);
            return (String) version.getClass().getMethod("getFriendlyString").invoke(version);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String forgeGameVersion() {
        for (String loaderClassName : new String[]{"net.neoforged.fml.loading.FMLLoader", "net.minecraftforge.fml.loading.FMLLoader"}) {
            try {
                Class<?> loaderClass = Class.forName(loaderClassName, false, BuildscapeMixinPlugin.class.getClassLoader());
                Object info = loaderClass.getMethod("versionInfo").invoke(null);
                return (String) info.getClass().getMethod("mcVersion").invoke(info);
            } catch (Throwable ignored) {
                // try the next loader
            }
        }
        return null;
    }

    private static boolean classExists(String className) {
        ClassLoader loader = BuildscapeMixinPlugin.class.getClassLoader();
        if (loader == null) {
            loader = Thread.currentThread().getContextClassLoader();
        }
        // Loading even without initialization can prevent other mods' mixins from applying.
        return loader != null && loader.getResource(className.replace('.', '/') + ".class") != null;
    }
}
