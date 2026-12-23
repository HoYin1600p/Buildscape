package com.kingodogo.buildscape.item;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertFalse;

@Tag("needs-vanilla-minecraft")
class BuildersPouchNestingTest {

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
    }

    @Test
    void neitherPouchesNorShulkerBoxesFitInsideContainerItems() throws Exception {
        // The registries are frozen, so the item is allocated without running its constructor.
        Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
        Field singleton = unsafeClass.getDeclaredField("theUnsafe");
        singleton.setAccessible(true);
        BuildersPouchItem pouch = (BuildersPouchItem) unsafeClass.getMethod("allocateInstance", Class.class)
                .invoke(singleton.get(null), BuildersPouchItem.class);

        assertFalse(pouch.canFitInsideContainerItems());
        // The pouch slots reject on the same predicate.
        assertFalse(Items.SHULKER_BOX.canFitInsideContainerItems());
    }
}
