package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.registry.ContentRemovalPolicy;
import com.kingodogo.buildscape.registry.VanillaReplacementAliases;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@Tag("needs-vanilla-minecraft")
class RemovedBlockEntityDataTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (DataComponentInitializers.PendingComponents<?> pending
                : BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())) {
            pending.apply();
        }
    }

    @Test
    void decoratedPotRenamesStoredItemToItemAndPreservesOtherData() {
        CompoundTag saved = saved("buildscape:decorated_pot_block_entity");
        CompoundTag stored = stack("minecraft:emerald", 5);
        saved.put("StoredItem", stored);
        saved.putLong("WobbleStartTick", 42L);
        saved.putString("LastWobbleStyle", "POSITIVE");
        saved.putString("LootTable", "minecraft:archaeology/ocean_ruin_warm");
        saved.putLong("LootTableSeed", 777L);

        var migration = RemovedBlockEntityData.prepare(Blocks.DECORATED_POT.defaultBlockState(), saved);
        assertNotNull(migration);
        CompoundTag converted = migration.tag();
        assertNotNull(converted);
        assertEquals("minecraft:decorated_pot", converted.getStringOr("id", ""));
        assertFalse(converted.contains("StoredItem"));
        assertEquals(stored, converted.get("item"));
        assertEquals(42L, converted.getLongOr("WobbleStartTick", 0L));
        assertEquals("POSITIVE", converted.getStringOr("LastWobbleStyle", ""));
        assertEquals("minecraft:archaeology/ocean_ruin_warm", converted.getStringOr("LootTable", ""));
        assertEquals(777L, converted.getLongOr("LootTableSeed", 0L));
        assertEquals("buildscape:decorated_pot_block_entity", saved.getStringOr("id", ""));
        assertTrue(saved.contains("StoredItem"), "Conversion must not mutate the chunk's original tag");
        assertNull(RemovedBlockEntityData.prepare(Blocks.DECORATED_POT.defaultBlockState(), converted),
                "Rewritten tags must bypass migration on the nested load");
    }

    @Test
    void decoratedPotDoesNotOverwriteExistingItemField() {
        CompoundTag saved = saved("buildscape:decorated_pot_block_entity");
        CompoundTag existing = stack("minecraft:diamond", 1);
        saved.put("item", existing);
        saved.put("StoredItem", stack("minecraft:coal", 3));

        CompoundTag converted = RemovedBlockEntityData.convertDecoratedPot(saved, "minecraft:decorated_pot");
        assertEquals("minecraft:decorated_pot", converted.getStringOr("id", ""));
        assertEquals(existing, converted.get("item"));
        assertTrue(converted.contains("StoredItem"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void poplarShelfSurvivesMigrationOn264() throws Exception {
        Field targetsField = RemovedBlockEntityData.class.getDeclaredField("RETIRED_BLOCK_TARGETS");
        targetsField.setAccessible(true);
        Set<String> targets = (Set<String>) targetsField.get(null);
        assertTrue(targets.contains("minecraft:poplar_shelf"),
                "26.4 RETIRED_BLOCK_TARGETS must include minecraft:poplar_shelf");
        assertTrue(VanillaReplacementAliases.forCluster("minecraft264").stream()
                .anyMatch(a -> a.block() && "minecraft:poplar_shelf".equals(a.target())));

        CompoundTag saved = saved("buildscape:shelf");
        ListTag items = new ListTag();
        items.add(shelfItem(1, stack("minecraft:emerald", 4)));
        saved.put("Items", items);
        saved.putBoolean("align_items_to_bottom", true);

        var migration = RemovedBlockEntityData.prepare(Blocks.POPLAR_SHELF.defaultBlockState(), saved);
        assertNotNull(migration);
        CompoundTag converted = migration.tag();
        assertNotNull(converted);
        assertEquals("minecraft:shelf", converted.getStringOr("id", ""));
        assertTrue(converted.getBooleanOr("align_items_to_bottom", false));
        ListTag migratedItems = converted.getListOrEmpty("Items");
        assertEquals(1, migratedItems.size());
        CompoundTag slot = migratedItems.getCompoundOrEmpty(0);
        assertEquals((byte) 1, slot.getByteOr("Slot", (byte) -1));
        assertEquals("minecraft:emerald", slot.getStringOr("id", ""));
        assertEquals(4, slot.getIntOr("count", 0));
        assertFalse(slot.contains("Item"));
    }

    private static final List<String> REMOVED_264_IDS = List.of(
            "snow_bricks_slab", "snow_bricks_stairs", "snow_bricks_wall",
            "packed_ice_bricks_slab", "packed_ice_bricks_stairs", "packed_ice_bricks_wall",
            "calcite_slab", "calcite_stairs", "calcite_wall",
            "chiseled_packed_ice", "ice_crystal", "packed_ice_bricks", "snow_bricks");

    private static void assertScopeRemoves264Ids(String scope) {
        for (String id : REMOVED_264_IDS) {
            assertTrue(ContentRemovalPolicy.removes(scope, id), "Expected " + scope + " to remove " + id);
        }
        assertFalse(ContentRemovalPolicy.removes(scope, "calcite_pillar"),
                "calcite_pillar must remain kept on " + scope);
        assertFalse(ContentRemovalPolicy.removes(scope, "polished_packed_ice"),
                "polished_packed_ice must remain kept on " + scope);
    }

    @Test
    void blockFactoryDeclaresMinecraft264RemovalScopeAndPolicyMatches() {
        BlockFactory factory = new BlockFactory();
        assertEquals("minecraft264", factory.removalScope());
        assertScopeRemoves264Ids("minecraft264");

        // The 26.4 build reports the minecraft263 cluster and rescopes it to the 26.4 table.
        assertEquals("minecraft264", ContentRemovalPolicy.removalScope("minecraft263"));
        assertScopeRemoves264Ids("minecraft263");
    }

    @Test
    void decoratedPotUpgradesLegacyStacks() {
        for (String key : new String[] {"StoredItem", "item"}) {
            CompoundTag saved = saved("buildscape:decorated_pot_block_entity");
            CompoundTag legacy = legacyStack();
            saved.put(key, legacy);
            CompoundTag converted = RemovedBlockEntityData.convertDecoratedPot(saved, "minecraft:decorated_pot");
            assertUpgraded(converted.getCompoundOrEmpty("item"));
            assertEquals(legacyStack(), legacy, "Conversion must not mutate the chunk's original tag");
        }
    }

    @Test
    void poplarShelfUpgradesLegacyStacksAndKeepsSlots() {
        CompoundTag saved = saved("buildscape:shelf");
        ListTag items = new ListTag();
        CompoundTag flat = legacyStack();
        flat.putByte("Slot", (byte) 2);
        items.add(flat);
        items.add(shelfItem(0, legacyStack()));
        saved.put("Items", items);
        var migration = RemovedBlockEntityData.prepare(Blocks.POPLAR_SHELF.defaultBlockState(), saved);
        assertNotNull(migration);
        assertNotNull(migration.tag());
        ListTag converted = migration.tag().getListOrEmpty("Items");
        assertEquals(2, converted.size());
        assertUpgraded(converted.getCompoundOrEmpty(0));
        assertEquals((byte) 2, converted.getCompoundOrEmpty(0).getByteOr("Slot", (byte) -1));
        assertUpgraded(converted.getCompoundOrEmpty(1));
        assertEquals((byte) 0, converted.getCompoundOrEmpty(1).getByteOr("Slot", (byte) -1));
    }

    @Test
    void chestUpgradesLegacyStacksAndKeepsSlots() {
        CompoundTag saved = saved("buildscape:copper_chest");
        ListTag items = new ListTag();
        CompoundTag stack = legacyStack();
        stack.putByte("Slot", (byte) 26);
        items.add(stack);
        saved.put("Items", items);
        CompoundTag upgraded = RemovedBlockEntityData.convertChest(saved, "minecraft:chest")
                .getListOrEmpty("Items").getCompoundOrEmpty(0);
        assertUpgraded(upgraded);
        assertEquals((byte) 26, upgraded.getByteOr("Slot", (byte) -1));
        assertTrue(stack.contains("Count"), "Conversion must not mutate the chunk's original tag");
    }

    @Test
    void oversizedLegacyStacksDistributeOverflowAndPreserveExtraRootFields() {
        CompoundTag saved = saved("buildscape:copper_chest");
        ListTag items = new ListTag();
        CompoundTag oversized = legacyStack();
        oversized.putByte("Slot", (byte) 0);
        oversized.putInt("RealCount", 150);
        CompoundTag caps = new CompoundTag();
        caps.putInt("energy", 5000);
        oversized.put("ForgeCaps", caps);
        items.add(oversized);
        saved.put("Items", items);

        ListTag converted = RemovedBlockEntityData.convertChest(saved, "minecraft:chest").getListOrEmpty("Items");
        assertEquals(2, converted.size());
        CompoundTag primary = converted.getCompoundOrEmpty(0);
        CompoundTag overflow = converted.getCompoundOrEmpty(1);
        assertEquals(99, primary.getIntOr("count", 0));
        assertEquals((byte) 0, primary.getByteOr("Slot", (byte) -1));
        assertEquals(caps, primary.get("ForgeCaps"));
        assertEquals(51, overflow.getIntOr("count", 0));
        assertEquals((byte) 1, overflow.getByteOr("Slot", (byte) -1));
        assertEquals(caps, overflow.get("ForgeCaps"));
    }

    @Test
    void staleRealCountIsIgnoredForLegacyAndModernStacks() {
        CompoundTag staleLegacy = legacyStack();
        staleLegacy.putByte("Count", (byte) 4);
        staleLegacy.putInt("RealCount", 12);
        RemovedBlockEntityData.UpgradedStack legacyResult = RemovedBlockEntityData.upgradeItemStack(
                staleLegacy, 3465, (input, dv) -> ValueInputData.upgradeStackTag(
                        input, SharedConstants.getCurrentVersion().dataVersion().version(), dv));
        assertEquals(4, legacyResult.tag().getIntOr("count", 0));
        assertEquals(0, legacyResult.overflowCount());
        assertFalse(legacyResult.tag().contains("RealCount"));

        CompoundTag staleModern = stack("minecraft:diamond", 4);
        staleModern.putInt("RealCount", 12);
        RemovedBlockEntityData.UpgradedStack modernResult = RemovedBlockEntityData.upgradeItemStack(
                staleModern, 0, (input, dv) -> input);
        assertEquals(4, modernResult.tag().getIntOr("count", 0));
        assertEquals(0, modernResult.overflowCount());
        assertFalse(modernResult.tag().contains("RealCount"));
    }

    private static CompoundTag legacyStack() {
        CompoundTag display = new CompoundTag();
        display.putString("Name", "{\"text\":\"Relic\"}");
        CompoundTag tag = new CompoundTag();
        tag.put("display", display);
        CompoundTag stack = new CompoundTag();
        stack.putString("id", "minecraft:diamond");
        stack.putByte("Count", (byte) 64);
        stack.put("tag", tag);
        return stack;
    }

    private static void assertUpgraded(CompoundTag stack) {
        assertEquals(64, stack.getIntOr("count", 0));
        assertFalse(stack.contains("Count"));
        assertTrue(stack.getCompoundOrEmpty("components").contains("minecraft:custom_name"));
    }

    private static CompoundTag saved(String type) {
        CompoundTag saved = new CompoundTag();
        saved.putString("id", type);
        saved.putInt("x", 13);
        saved.putInt("y", 64);
        saved.putInt("z", -2);
        return saved;
    }

    private static CompoundTag stack(String item, int count) {
        CompoundTag stack = new CompoundTag();
        stack.putString("id", item);
        stack.putInt("count", count);
        return stack;
    }

    private static CompoundTag shelfItem(int slot, CompoundTag stack) {
        CompoundTag child = new CompoundTag();
        child.putInt("Slot", slot);
        child.put("Item", stack);
        return child;
    }
}
