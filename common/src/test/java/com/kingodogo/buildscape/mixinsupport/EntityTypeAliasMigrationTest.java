package com.kingodogo.buildscape.mixinsupport;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EntityTypeAliasMigrationTest {
    @Test
    void resolvesRetiredEntityAliasesForMinecraft262() {
        assertEquals(
                Identifier.parse("minecraft:mangrove_boat"),
                EntityTypeAliasMigration.resolveAliasId("buildscape:mangrove_boat", "minecraft262")
        );
        assertNull(EntityTypeAliasMigration.resolveAliasId("buildscape:poplar_boat", "minecraft262"));
        assertNull(EntityTypeAliasMigration.resolveAliasId("buildscape:cushion", "minecraft262"));
        assertNull(EntityTypeAliasMigration.resolveAliasId("minecraft:pig", "minecraft262"));
        assertNull(EntityTypeAliasMigration.resolveAliasId("", "minecraft262"));
    }
}
