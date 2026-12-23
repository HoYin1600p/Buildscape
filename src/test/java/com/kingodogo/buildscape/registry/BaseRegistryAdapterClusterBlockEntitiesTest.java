package com.kingodogo.buildscape.registry;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
@Tag("needs-vanilla-minecraft")
class BaseRegistryAdapterClusterBlockEntitiesTest {

    /**
     * Allocating a BlockEntityType initialises Blocks and the built-in registries, which need the game bootstrapped.
     * Another test class bootstrapping first in the same JVM is not guaranteed, so do it here.
     */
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
    void mergesClusterBlockEntitiesWithoutOverwritingOrAddingNulls() throws Exception {
        BlockEntityType<?> existingPillar = allocateBlockEntityType();
        BlockEntityType<?> existingMangroveSign = allocateBlockEntityType();
        BlockEntityType<?> sculkCatalyst = allocateBlockEntityType();
        BlockEntityType<?> copperChest = allocateBlockEntityType();
        BlockEntityType<?> potentSulfur = allocateBlockEntityType();
        BlockEntityType<?> replacementPillar = allocateBlockEntityType();
        BlockEntityType<?> replacementMangroveSign = allocateBlockEntityType();

        Map<String, BlockEntityType<?>> target = new LinkedHashMap<>();
        target.put("pillar_block_entity", existingPillar);
        target.put("mangrove_sign_block_entity", existingMangroveSign);

        Map<String, BlockEntityType<?>> clusterTypes = new LinkedHashMap<>();
        clusterTypes.put("sculk_catalyst", sculkCatalyst);
        clusterTypes.put("copper_chest", copperChest);
        clusterTypes.put("potent_sulfur", potentSulfur);
        clusterTypes.put("null_entry", null);
        clusterTypes.put("pillar_block_entity", replacementPillar);
        clusterTypes.put("mangrove_sign_block_entity", replacementMangroveSign);

        BaseRegistryAdapter.mergeClusterBlockEntities(target, clusterTypes);

        assertSame(sculkCatalyst, target.get("sculk_catalyst"));
        assertSame(copperChest, target.get("copper_chest"));
        assertSame(potentSulfur, target.get("potent_sulfur"));
        assertFalse(target.containsKey("null_entry"));
        assertSame(existingPillar, target.get("pillar_block_entity"));
        assertSame(existingMangroveSign, target.get("mangrove_sign_block_entity"));
        assertEquals(5, target.size());
    }

    @Test
    void ignoresNullOrEmptyClusterMaps() throws Exception {
        BlockEntityType<?> existing = allocateBlockEntityType();
        Map<String, BlockEntityType<?>> target = new LinkedHashMap<>();
        target.put("pillar_block_entity", existing);

        BaseRegistryAdapter.mergeClusterBlockEntities(target, null);
        BaseRegistryAdapter.mergeClusterBlockEntities(target, Map.of());

        assertEquals(1, target.size());
        assertSame(existing, target.get("pillar_block_entity"));
        assertTrue(target.containsKey("pillar_block_entity"));
    }

    @Test
    void skipsANullMangroveSignType() throws Exception {
        BlockEntityType<?> bambooSign = allocateBlockEntityType();
        Map<String, BlockEntityType<?>> clusterTypes = new LinkedHashMap<>();
        clusterTypes.put("mangrove_sign_block_entity", null);
        clusterTypes.put("bamboo_sign_block_entity", bambooSign);
        Map<String, BlockEntityType<?>> target = new LinkedHashMap<>();

        BaseRegistryAdapter.mergeClusterBlockEntity(target, clusterTypes, "mangrove_sign_block_entity");
        BaseRegistryAdapter.mergeClusterBlockEntity(target, clusterTypes, "bamboo_sign_block_entity");
        BaseRegistryAdapter.mergeClusterBlockEntities(target, clusterTypes);

        assertFalse(target.containsKey("mangrove_sign_block_entity"));
        assertSame(bambooSign, target.get("bamboo_sign_block_entity"));
        assertEquals(1, target.size());
    }

    private static BlockEntityType<?> allocateBlockEntityType() throws Exception {
        Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
        Field singleton = unsafeClass.getDeclaredField("theUnsafe");
        singleton.setAccessible(true);
        Object unsafe = singleton.get(null);
        return (BlockEntityType<?>) unsafeClass.getMethod("allocateInstance", Class.class)
                .invoke(unsafe, BlockEntityType.class);
    }
}
