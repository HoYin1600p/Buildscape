package com.kingodogo.buildscape.adapter;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.recipe.framework.parser.RecipeIR;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Content that 1.19.2 hands over to vanilla keeps its saved block entities and recipes. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class RetiredContentMigrationTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void blockFactoryAppliesThe1192RemovalTable() throws java.io.IOException {
        // Read as bytecode: initializing the factory needs mixins that a unit test does not apply.
        var factory = new org.objectweb.asm.tree.ClassNode();
        try (var stream = getClass().getClassLoader()
                .getResourceAsStream("com/kingodogo/buildscape/adapter/BlockFactory.class")) {
            new org.objectweb.asm.ClassReader(stream).accept(factory, org.objectweb.asm.ClassReader.SKIP_FRAMES);
        }
        assertTrue(factory.interfaces.contains("com/kingodogo/buildscape/registry/ContentRemovalPolicy$ScopedRemovals"));
        var scope = factory.methods.stream().filter(method -> method.name.equals("removalScope")).findFirst().orElseThrow();
        assertTrue(java.util.Arrays.stream(scope.instructions.toArray()).anyMatch(instruction ->
                instruction instanceof org.objectweb.asm.tree.LdcInsnNode constant && "minecraft1192".equals(constant.cst)));
    }

    @Test
    void mangroveSignBecomesTheVanillaSign() {
        for (BlockState state : List.of(Blocks.MANGROVE_SIGN.defaultBlockState(),
                Blocks.MANGROVE_WALL_SIGN.defaultBlockState())) {
            var loaded = load(state, tag("buildscape:mangrove_sign_block_entity"));
            assertSame(BlockEntityType.SIGN, loaded.getType());
        }
    }

    @Test
    void sculkCatalystBecomesTheVanillaCatalyst() {
        var loaded = load(Blocks.SCULK_CATALYST.defaultBlockState(), tag("buildscape:sculk_catalyst"));
        assertSame(BlockEntityType.SCULK_CATALYST, loaded.getType());
    }

    @Test
    void mismatchedBlocksAreNotMigrated() {
        assertNotMigrated(Blocks.OAK_SIGN.defaultBlockState(), tag("buildscape:mangrove_sign_block_entity"));
        assertNotMigrated(Blocks.STONE.defaultBlockState(), tag("buildscape:sculk_catalyst"));
    }

    @Test
    void retiredRecipeIngredientsResolveToVanillaItems() {
        Services.resolveItemIds = true;
        try {
            var recipe = RecipeFactory.createRecipe(new RecipeIR.CompiledRecipe("buildscape:test/retired",
                    "shapeless", "", 0, 0, List.of("{\"item\":\"buildscape:mud\"}",
                    "{\"item\":\"buildscape:sculk\"}", "{\"item\":\"buildscape:mangrove_planks\"}"),
                    "", "", "minecraft:stone", 1, "", 0, 0, 0));

            assertNotNull(recipe, "A recipe using retired ingredients must survive");
            var ingredients = recipe.getIngredients();
            assertSame(Items.MUD, ingredients.get(0).getItems()[0].getItem());
            assertSame(Items.SCULK, ingredients.get(1).getItems()[0].getItem());
            assertSame(Items.MANGROVE_PLANKS, ingredients.get(2).getItems()[0].getItem());
        } finally {
            Services.resolveItemIds = false;
        }
    }

    private static CompoundTag tag(String id) {
        var tag = new CompoundTag();
        tag.putString("id", id);
        return tag;
    }

    private static BlockEntity load(BlockState state, CompoundTag tag) {
        List<BlockEntity> results = new ArrayList<>();
        String saved = tag.getString("id");
        assertTrue(new MixinFactory().loadRemovedBlockEntity(BlockPos.ZERO, state, tag, null, results::add));
        assertEquals(1, results.size());
        assertNotNull(results.get(0), "The migrated tag did not load");
        assertEquals(saved, tag.getString("id"), "The saved tag must not be modified");
        return results.get(0);
    }

    private static void assertNotMigrated(BlockState state, CompoundTag tag) {
        assertFalse(new MixinFactory().loadRemovedBlockEntity(BlockPos.ZERO, state, tag, null,
                entity -> fail("Nothing should load for " + tag)));
    }
}
