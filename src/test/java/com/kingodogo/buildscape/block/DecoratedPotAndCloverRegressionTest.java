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

        // The tag is only bound in a running game; the unit-test bootstrap can check shattering
        // only where the adapter falls back to item classes (no tag before 1.20).
        String targetMc = System.getProperty("buildscape.targetMinecraft", "");
        if (Set.of("1.18.2", "1.19.2").contains(targetMc)) {
            for (ItemStack tool : List.of(new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.IRON_SWORD))) {
                List<ItemStack> drops = pot.getReferenceDrops(tool);
                assertEquals(1, drops.size());
                assertTrue(drops.get(0).is(Items.BRICK));
                assertEquals(4, drops.get(0).getCount());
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
