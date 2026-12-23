package com.kingodogo.buildscape.adapter;

import com.google.gson.JsonParser;
import com.kingodogo.buildscape.block.BlockDefinition;
import com.kingodogo.buildscape.block.ModBlocks;
import com.kingodogo.buildscape.platform.Services;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.level.block.VineBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class BlockCodecDecodeTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        ModBlocks.init();
    }

    @Test
    void decodingBuildsANewBlockFromTheDecodedProperties() {
        assertDecodesNewBlock(ModBlocks.GLOW_LIGHTS.get());
        assertDecodesNewBlock(ModBlocks.MULTICOLOR_GLOW_LIGHTS.get());
    }

    private static void assertDecodesNewBlock(BlockDefinition definition) {
        Services.PLATFORM.wrapRegistryAction(() -> {
            var original = (VineBlock) new BlockFactory().createBlock(definition);
            var decoded = original.codec().codec()
                    .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"properties\":{}}"))
                    .getOrThrow();
            assertNotSame(original, decoded);
            assertSame(original.getClass(), decoded.getClass());
            // Decoded properties are the defaults (STONE, non-replaceable), which differ from glow lights (SLIME_BLOCK, replaceable).
            assertEquals(net.minecraft.world.level.block.SoundType.SLIME_BLOCK, original.defaultBlockState().getSoundType());
            assertEquals(net.minecraft.world.level.block.SoundType.STONE, decoded.defaultBlockState().getSoundType());
            assertTrue(original.defaultBlockState().canBeReplaced());
            assertFalse(decoded.defaultBlockState().canBeReplaced());
        });
    }
}
