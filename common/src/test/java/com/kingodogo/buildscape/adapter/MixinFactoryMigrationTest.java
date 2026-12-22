package com.kingodogo.buildscape.adapter;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Saved block entities of removed BuildScape types load as their vanilla replacements. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class MixinFactoryMigrationTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void legacyBambooSignKeepsItsTextAndFilteredText() {
        assertLegacySignMigrates("buildscape:bamboo_sign_block_entity", Blocks.BAMBOO_SIGN.defaultBlockState());
    }

    @Test
    void legacyMangroveWallSignKeepsItsTextAndFilteredText() {
        assertLegacySignMigrates("buildscape:mangrove_sign_block_entity",
                Blocks.MANGROVE_WALL_SIGN.defaultBlockState());
    }

    @Test
    void modernSignOnlyChangesItsId() {
        var tag = tag("buildscape:bamboo_sign_block_entity");
        var front = new CompoundTag();
        var messages = new ListTag();
        for (int line = 1; line <= 4; line++) messages.add(StringTag.valueOf(json("modern " + line)));
        front.put("messages", messages);
        front.putString("color", "blue");
        front.putBoolean("has_glowing_text", true);
        tag.put("front_text", front);
        // Stale legacy keys must not overwrite the modern text.
        tag.putString("Text1", json("stale"));
        tag.putString("Color", "red");

        var sign = assertInstanceOf(SignBlockEntity.class, load(Blocks.BAMBOO_WALL_SIGN.defaultBlockState(), tag));

        assertSame(BlockEntityType.SIGN, sign.getType());
        for (int line = 0; line < 4; line++) {
            assertEquals("modern " + (line + 1), sign.getFrontText().getMessage(line, false).getString());
        }
        assertEquals(DyeColor.BLUE, sign.getFrontText().getColor());
        assertTrue(sign.getFrontText().hasGlowingText());
    }

    @Test
    void emptyDecoratedPotBecomesTheVanillaPot() {
        var loaded = load(Blocks.DECORATED_POT.defaultBlockState(), tag("buildscape:decorated_pot_block_entity"));

        assertInstanceOf(DecoratedPotBlockEntity.class, loaded);
        assertSame(BlockEntityType.DECORATED_POT, loaded.getType());
    }

    @Test
    void filledDecoratedPotIsLeftAloneSoItsItemSurvives() {
        var tag = tag("buildscape:decorated_pot_block_entity");
        var item = new CompoundTag();
        item.putString("id", "minecraft:diamond");
        item.putByte("Count", (byte) 3);
        tag.put("StoredItem", item);

        assertNotMigrated(Blocks.DECORATED_POT.defaultBlockState(), tag);
    }

    @Test
    void unsupportedIdsAndMismatchedBlocksAreNotMigrated() {
        assertNotMigrated(Blocks.DECORATED_POT.defaultBlockState(), tag("buildscape:unknown_block_entity"));
        assertNotMigrated(Blocks.STONE.defaultBlockState(), tag("buildscape:decorated_pot_block_entity"));
        assertNotMigrated(Blocks.STONE.defaultBlockState(), tag("buildscape:bamboo_sign_block_entity"));
        assertNotMigrated(Blocks.OAK_SIGN.defaultBlockState(), tag("buildscape:mangrove_sign_block_entity"));
    }

    private static void assertLegacySignMigrates(String id, BlockState state) {
        var tag = tag(id);
        for (int line = 1; line <= 4; line++) {
            tag.putString("Text" + line, json("front " + line));
            tag.putString("FilteredText" + line, json("filtered " + line));
        }
        tag.putString("Color", "red");
        tag.putBoolean("GlowingText", true);

        var sign = assertInstanceOf(SignBlockEntity.class, load(state, tag));

        assertSame(BlockEntityType.SIGN, sign.getType());
        for (int line = 0; line < 4; line++) {
            assertEquals("front " + (line + 1), sign.getFrontText().getMessage(line, false).getString());
            assertEquals("filtered " + (line + 1), sign.getFrontText().getMessage(line, true).getString());
        }
        assertEquals(DyeColor.RED, sign.getFrontText().getColor());
        assertTrue(sign.getFrontText().hasGlowingText());
        assertEquals(id, tag.getString("id"), "The saved tag must not be modified");
    }

    private static CompoundTag tag(String id) {
        var tag = new CompoundTag();
        tag.putString("id", id);
        return tag;
    }

    private static String json(String text) {
        return "{\"text\":\"" + text + "\"}";
    }

    private static BlockEntity load(BlockState state, CompoundTag tag) {
        List<BlockEntity> results = new ArrayList<>();
        assertTrue(new MixinFactory().loadRemovedBlockEntity(BlockPos.ZERO, state, tag, null, results::add));
        assertEquals(1, results.size());
        assertNotNull(results.get(0), "The migrated tag did not load");
        return results.get(0);
    }

    private static void assertNotMigrated(BlockState state, CompoundTag tag) {
        assertFalse(new MixinFactory().loadRemovedBlockEntity(BlockPos.ZERO, state, tag, null,
                entity -> fail("Nothing should load for " + tag)));
    }
}
