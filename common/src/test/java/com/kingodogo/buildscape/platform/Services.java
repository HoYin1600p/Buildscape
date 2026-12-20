package com.kingodogo.buildscape.platform;

import java.lang.reflect.Proxy;

/**
 * Loader-free stand-in for the service-loaded platform: the real {@code Services} needs the loader's providers and
 * the runtime mixins, neither of which exists in a plain unit-test JVM. Every platform call answers a neutral default.
 */
public final class Services {
    private Services() {}

    public static boolean isVersionCluster(String cluster) { return "minecraft1182".equals(cluster); }

    public static final IPlatformAdapter PLATFORM = (IPlatformAdapter) Proxy.newProxyInstance(
            Services.class.getClassLoader(), new Class<?>[]{IPlatformAdapter.class}, (proxy, method, args) -> {
                if ("breaksDecoratedPot".equals(method.getName())) {
                    return com.kingodogo.buildscape.adapter.PlatformAdapterBase.breaksDecoratedPotItem(
                            (net.minecraft.world.item.ItemStack) args[0]);
                }
                if (method.getReturnType() == java.nio.file.Path.class) {
                    // Anything the platform locates (game directory, config directory) lands in a scratch folder.
                    var scratch = java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "buildscape-unit-tests");
                    java.nio.file.Files.createDirectories(scratch);
                    return scratch;
                }
                if (method.getReturnType() == boolean.class) return false;
                if (method.getReturnType() == int.class) return 0;
                if (method.getReturnType() == long.class) return 0L;
                if (method.getReturnType() == float.class) return 0F;
                if (method.getReturnType() == double.class) return 0D;
                return null;
            });
}
