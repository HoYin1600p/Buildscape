package com.kingodogo.buildscape.block;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
@Tag("needs-vanilla-minecraft")
class DecoratedPotAndCloverRegressionTest {

    @BeforeAll
    static void bootstrap() throws Exception {
        try {
            Class<?> testBootstrap = Class.forName("com.kingodogo.buildscape.TestBootstrap");
            testBootstrap.getMethod("initialize").invoke(null);
            return;
        } catch (ClassNotFoundException ignored) {
            // Older version clusters do not ship TestBootstrap.
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        try {
            Class<?> initClass = Class.forName("net.minecraft.core.component.DataComponentInitializers");
            Class<?> registries = Class.forName("net.minecraft.core.registries.BuiltInRegistries");
            Class<?> vanilla = Class.forName("net.minecraft.data.registries.VanillaRegistries");
            Object initializers = registries.getField("DATA_COMPONENT_INITIALIZERS").get(null);
            Object lookup = invokeCreateLookup(vanilla);
            Object built = initClass.getMethod("build", Class.forName("net.minecraft.core.HolderLookup$Provider"))
                    .invoke(initializers, lookup);
            Class<?> pendingClass = Class.forName("net.minecraft.core.component.DataComponentInitializers$PendingComponents");
            Method apply = pendingClass.getMethod("apply");
            for (Object pending : (Iterable<?>) built) {
                apply.invoke(pending);
            }
        } catch (ClassNotFoundException ignored) {
            // Pre-26.x versions do not require DataComponentInitializers.
        }
    }

    private static Object invokeCreateLookup(Class<?> vanilla) throws ReflectiveOperationException {
        try {
            return vanilla.getMethod("createLookup").invoke(null);
        } catch (NoSuchMethodException ignored) {
            return vanilla.getMethod("createWorldLookup").invoke(null);
        }
    }

    @Test
    void decoratedPotShattersOnlyWithAppropriateTool() throws Exception {
        DecoratedPotBlock pot = allocate(DecoratedPotBlock.class);

        List<ItemStack> toolDrops = pot.getReferenceDrops(true);
        assertEquals(1, toolDrops.size());
        assertTrue(toolDrops.get(0).is(Items.BRICK));
        assertEquals(4, toolDrops.get(0).getCount());

        assertNonBrickSingleDrop(pot.getReferenceDrops(false));
        assertNonBrickSingleDrop(pot.getReferenceDrops((ItemStack) null));
        assertNonBrickSingleDrop(pot.getReferenceDrops(ItemStack.EMPTY));
        assertNonBrickSingleDrop(pot.getReferenceDrops(new ItemStack(Items.TORCH)));
        assertNonBrickSingleDrop(pot.getReferenceDrops(new ItemStack(Items.DIRT)));

        // Damageable non-weapons must not shatter a pot: vanilla only shatters for the
        // breaks_decorated_pots tag (swords, axes, pickaxes, shovels, hoes, trident, mace).
        for (ItemStack tool : List.of(new ItemStack(Items.SHEARS), new ItemStack(Items.BOW),
                new ItemStack(Items.FLINT_AND_STEEL), new ItemStack(Items.ELYTRA))) {
            assertNonBrickSingleDrop(pot.getReferenceDrops(tool));
        }

        // Before 1.20 the adapter uses item classes, which work without a game; the unit-test platform stub
        // answers breaksDecoratedPot with the adapter's own rule. Later versions use the tag, which is not bound
        // in the unit-test bootstrap, so they are covered by breaksDecoratedPotTagMatchesVanillaData instead.
        String targetMc = System.getProperty("buildscape.targetMinecraft", "");
        if (Set.of("1.18.2", "1.19.2").contains(targetMc)) {
            for (ItemStack tool : List.of(new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.IRON_SWORD),
                    new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.IRON_HOE),
                    new ItemStack(Items.TRIDENT))) {
                List<ItemStack> drops = pot.getReferenceDrops(tool);
                assertEquals(1, drops.size());
                assertTrue(drops.get(0).is(Items.BRICK));
                assertEquals(4, drops.get(0).getCount());
            }
        }
    }

    @Test
    void breaksDecoratedPotTagMatchesVanillaData() throws Exception {
        String targetMc = System.getProperty("buildscape.targetMinecraft", "");
        org.junit.jupiter.api.Assumptions.assumeFalse(Set.of("1.18.2", "1.19.2").contains(targetMc),
                "No breaks_decorated_pots tag before 1.20");
        Object key = Class.forName("net.minecraft.tags.ItemTags").getField("BREAKS_DECORATED_POTS").get(null);
        assertEquals("minecraft:breaks_decorated_pots", String.valueOf(key.getClass().getMethod("location").invoke(key)));

        Set<String> items = new java.util.HashSet<>();
        collectTagItems("breaks_decorated_pots", items, new java.util.HashSet<>());
        for (String id : List.of("minecraft:iron_pickaxe", "minecraft:iron_sword", "minecraft:iron_axe",
                "minecraft:iron_shovel", "minecraft:iron_hoe")) {
            assertTrue(items.contains(id), id + " must break decorated pots");
        }
        for (String id : List.of("minecraft:shears", "minecraft:bow", "minecraft:flint_and_steel", "minecraft:elytra")) {
            assertFalse(items.contains(id), id + " must not break decorated pots");
        }

        // The tag is unbound in the unit-test JVM, so bind it to the items vanilla's data names and run the real
        // adapter rule and the pot drops against it; the original tag sets are restored afterwards.
        List<Runnable> restores = new java.util.ArrayList<>();
        try {
            for (String id : items) {
                bindTag(id, key, restores);
            }
            for (ItemStack tool : List.of(new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.IRON_SWORD),
                    new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.IRON_HOE))) {
                assertTrue(com.kingodogo.buildscape.adapter.PlatformAdapterBase.breaksDecoratedPotItem(tool),
                        tool + " must break a decorated pot");
            }
            for (ItemStack tool : List.of(new ItemStack(Items.SHEARS), new ItemStack(Items.BOW),
                    new ItemStack(Items.FLINT_AND_STEEL), new ItemStack(Items.ELYTRA))) {
                assertFalse(com.kingodogo.buildscape.adapter.PlatformAdapterBase.breaksDecoratedPotItem(tool),
                        tool + " must not break a decorated pot");
            }
            DecoratedPotBlock pot = allocate(DecoratedPotBlock.class);
            List<ItemStack> drops = pot.getReferenceDrops(new ItemStack(Items.IRON_PICKAXE));
            assertEquals(1, drops.size());
            assertTrue(drops.get(0).is(Items.BRICK));
            assertEquals(4, drops.get(0).getCount());
            assertNonBrickSingleDrop(pot.getReferenceDrops(new ItemStack(Items.SHEARS)));
        } finally {
            restores.forEach(Runnable::run);
        }
    }

    /** Binds {@code tagKey} to the vanilla item named by {@code id} (reflection: the holder API differs by version). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void bindTag(String id, Object tagKey, List<Runnable> restores) throws Exception {
        java.lang.reflect.Field itemField;
        try {
            itemField = Items.class.getField(id.substring(id.indexOf(':') + 1).toUpperCase(java.util.Locale.ROOT));
        } catch (NoSuchFieldException e) {
            return;
        }
        net.minecraft.world.item.Item item = (net.minecraft.world.item.Item) itemField.get(null);
        Object holder = null;
        for (String name : List.of("builtInRegistryHolder", "getItemHolder", "typeHolder")) {
            for (Object target : new Object[]{item, new ItemStack(item)}) {
                try {
                    holder = target.getClass().getMethod(name).invoke(target);
                    break;
                } catch (NoSuchMethodException ignored) {
                    // try the next name or target
                }
            }
            if (holder != null) break;
        }
        assertTrue(holder != null, "no item holder accessor for " + id);
        java.lang.reflect.Method bind = null;
        java.lang.reflect.Field tags = null;
        for (Class<?> c = holder.getClass(); c != null; c = c.getSuperclass()) {
            for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                if (bind == null && m.getName().equals("bindTags") && m.getParameterCount() == 1) bind = m;
            }
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (tags == null && f.getName().equals("tags")) tags = f;
            }
        }
        assertTrue(bind != null, "Holder.Reference.bindTags not found for " + id);
        bind.setAccessible(true);
        Object original = Set.of();
        if (tags != null) {
            tags.setAccessible(true);
            original = tags.get(holder);
        }
        final Object restoreTo = original;
        final java.lang.reflect.Method bindMethod = bind;
        final Object boundHolder = holder;
        java.util.HashSet<Object> merged = new java.util.HashSet<>((java.util.Collection) restoreTo);
        merged.add(tagKey);
        bind.invoke(holder, merged);
        restores.add(() -> {
            try {
                bindMethod.invoke(boundHolder, restoreTo);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private static void collectTagItems(String tag, Set<String> out, Set<String> seen) throws Exception {
        if (!seen.add(tag)) return;
        java.io.InputStream in = null;
        for (String dir : List.of("data/minecraft/tags/item/", "data/minecraft/tags/items/")) {
            in = DecoratedPotAndCloverRegressionTest.class.getClassLoader().getResourceAsStream(dir + tag + ".json");
            if (in != null) break;
        }
        assertTrue(in != null, "vanilla item tag data not on the test classpath: " + tag);
        try (java.io.Reader reader = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
            for (com.google.gson.JsonElement value : com.google.gson.JsonParser.parseReader(reader)
                    .getAsJsonObject().getAsJsonArray("values")) {
                String entry = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
                if (entry.startsWith("#minecraft:")) {
                    collectTagItems(entry.substring("#minecraft:".length()), out, seen);
                } else {
                    out.add(entry);
                }
            }
        }
    }

    @Test
    void cloverReturnsAirWhenSupportBelowIsRemoved() throws Exception {
        CloverBlock clover = allocate(resolveConcreteCloverClass());
        BlockState state = Blocks.GRASS_BLOCK.defaultBlockState();
        LevelReader emptyLevel = (LevelReader) Proxy.newProxyInstance(
                DecoratedPotAndCloverRegressionTest.class.getClassLoader(),
                new Class<?>[]{LevelReader.class},
                (proxy, method, args) -> {
                    if ("getBlockState".equals(method.getName())) {
                        return Blocks.AIR.defaultBlockState();
                    }
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    if (method.getReturnType() == int.class) {
                        return 0;
                    }
                    return null;
                });

        BlockState downUpdated = clover.onUpdateShape(
                state, Direction.DOWN, Blocks.AIR.defaultBlockState(), emptyLevel, BlockPos.ZERO, BlockPos.ZERO.below());
        assertTrue(downUpdated.isAir());

        BlockState sideUpdated = clover.onUpdateShape(
                state, Direction.NORTH, Blocks.AIR.defaultBlockState(), emptyLevel, BlockPos.ZERO, BlockPos.ZERO.north());
        assertSame(state, sideUpdated);
    }

    private static void assertNonBrickSingleDrop(List<ItemStack> drops) {
        assertEquals(1, drops.size());
        assertFalse(drops.get(0).is(Items.BRICK));
    }

    @SuppressWarnings("unchecked")
    private static Class<? extends CloverBlock> resolveConcreteCloverClass() throws ClassNotFoundException {
        for (int index = 1; index <= 5; index++) {
            String candidate = "com.kingodogo.buildscape.adapter.BlockFactory$" + index + "NativeCloverBlock";
            try {
                Class<?> loaded = Class.forName(candidate);
                if (CloverBlock.class.isAssignableFrom(loaded)) {
                    return (Class<? extends CloverBlock>) loaded;
                }
            } catch (ClassNotFoundException ignored) {
                // Keep scanning local class indices.
            }
        }
        throw new ClassNotFoundException("Unable to locate concrete NativeCloverBlock subclass");
    }

    private static <T> T allocate(Class<T> type) throws Exception {
        Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
        Field singleton = unsafeClass.getDeclaredField("theUnsafe");
        singleton.setAccessible(true);
        Object unsafe = singleton.get(null);
        return type.cast(unsafeClass.getMethod("allocateInstance", Class.class).invoke(unsafe, type));
    }
}
