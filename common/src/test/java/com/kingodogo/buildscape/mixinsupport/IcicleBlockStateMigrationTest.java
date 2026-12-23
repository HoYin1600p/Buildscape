package com.kingodogo.buildscape.mixinsupport;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@Tag("needs-vanilla-minecraft")
class IcicleBlockStateMigrationTest {
    private static Codec<BlockState> wrappedCodec;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (DataComponentInitializers.PendingComponents<?> pending
                : BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())) {
            pending.apply();
        }
        wrappedCodec = IcicleBlockStateMigration.wrapCodec(BlockState.CODEC);
    }

    @Test
    void legacyNamePropertiesSidelessTrueDecodesToAttachedFalse() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Name", "buildscape:icicle");
        CompoundTag props = new CompoundTag();
        props.putString("attached", "true");
        props.putString("sideless", "true");
        props.putString("vertical_direction", "down");
        props.putString("thickness", "tip");
        tag.put("Properties", props);

        DataResult<BlockState> codecResult = wrappedCodec.parse(NbtOps.INSTANCE, tag);
        assertTrue(codecResult.isSuccess(), () -> "Codec parse failed: " + codecResult.error());
        BlockState decoded = codecResult.getOrThrow();
        assertEquals(Blocks.ICICLE, decoded.getBlock());
        assertFalse(decoded.getValue(BlockStateProperties.ATTACHED));
        assertEquals(Direction.DOWN, decoded.getValue(SpeleothemBlock.TIP_DIRECTION));
        assertEquals(SpeleothemThickness.TIP, decoded.getValue(SpeleothemBlock.THICKNESS));

        CompoundTag normalized = IcicleBlockStateMigration.normalizeCompoundTag(tag);
        BlockState fromNbtUtils = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, normalized);
        assertEquals(Blocks.ICICLE, fromNbtUtils.getBlock());
        assertFalse(fromNbtUtils.getValue(BlockStateProperties.ATTACHED));
        assertEquals(Direction.DOWN, fromNbtUtils.getValue(SpeleothemBlock.TIP_DIRECTION));
        assertEquals(SpeleothemThickness.TIP, fromNbtUtils.getValue(SpeleothemBlock.THICKNESS));
    }

    @Test
    void currentIdPropertiesSidelessTrueDecodesToAttachedFalse() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "buildscape:icicle");
        CompoundTag props = new CompoundTag();
        props.putString("attached", "true");
        props.putString("sideless", "true");
        props.putString("vertical_direction", "down");
        props.putString("thickness", "tip");
        tag.put("properties", props);

        DataResult<BlockState> codecResult = wrappedCodec.parse(NbtOps.INSTANCE, tag);
        assertTrue(codecResult.isSuccess(), () -> "Codec parse failed: " + codecResult.error());
        BlockState decoded = codecResult.getOrThrow();
        assertEquals(Blocks.ICICLE, decoded.getBlock());
        assertFalse(decoded.getValue(BlockStateProperties.ATTACHED));
        assertEquals(Direction.DOWN, decoded.getValue(SpeleothemBlock.TIP_DIRECTION));
        assertEquals(SpeleothemThickness.TIP, decoded.getValue(SpeleothemBlock.THICKNESS));
    }

    @Test
    void sidelessFalsePreservesAttachedTrue() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "buildscape:icicle");
        CompoundTag props = new CompoundTag();
        props.putString("attached", "true");
        props.putString("sideless", "false");
        props.putString("vertical_direction", "down");
        props.putString("thickness", "base");
        tag.put("properties", props);

        BlockState decoded = wrappedCodec.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(Blocks.ICICLE, decoded.getBlock());
        assertTrue(decoded.getValue(BlockStateProperties.ATTACHED));
        assertEquals(SpeleothemThickness.BASE, decoded.getValue(SpeleothemBlock.THICKNESS));
    }

    @Test
    void plainStringLegacyIdDecodesWithBuildscapeDefaults() {
        DataResult<BlockState> codecResult = wrappedCodec.parse(NbtOps.INSTANCE, StringTag.valueOf("buildscape:icicle"));
        assertTrue(codecResult.isSuccess(), () -> "Codec parse failed: " + codecResult.error());
        BlockState decoded = codecResult.getOrThrow();
        assertEquals(Blocks.ICICLE, decoded.getBlock());
        assertEquals(Direction.DOWN, decoded.getValue(SpeleothemBlock.TIP_DIRECTION));
        assertEquals(SpeleothemThickness.TIP, decoded.getValue(SpeleothemBlock.THICKNESS));
        assertFalse(decoded.getValue(BlockStateProperties.ATTACHED));
    }

    @Test
    void partialLegacyMapFillsBuildscapeDefaults() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "buildscape:icicle");

        DataResult<BlockState> codecResult = wrappedCodec.parse(NbtOps.INSTANCE, tag);
        assertTrue(codecResult.isSuccess(), () -> "Codec parse failed: " + codecResult.error());
        BlockState decoded = codecResult.getOrThrow();
        assertEquals(Blocks.ICICLE, decoded.getBlock());
        assertEquals(Direction.DOWN, decoded.getValue(SpeleothemBlock.TIP_DIRECTION));
        assertEquals(SpeleothemThickness.TIP, decoded.getValue(SpeleothemBlock.THICKNESS));
        assertFalse(decoded.getValue(BlockStateProperties.ATTACHED));

        CompoundTag normalized = IcicleBlockStateMigration.normalizeCompoundTag(tag);
        BlockState fromNbtUtils = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, normalized);
        assertEquals(Blocks.ICICLE, fromNbtUtils.getBlock());
        assertEquals(Direction.DOWN, fromNbtUtils.getValue(SpeleothemBlock.TIP_DIRECTION));
        assertEquals(SpeleothemThickness.TIP, fromNbtUtils.getValue(SpeleothemBlock.THICKNESS));
        assertFalse(fromNbtUtils.getValue(BlockStateProperties.ATTACHED));
    }

    @Test
    void nonLegacyTagPassesThroughUnchanged() {
        CompoundTag stone = new CompoundTag();
        stone.putString("id", "minecraft:stone");
        assertSame(stone, IcicleBlockStateMigration.normalizeCompoundTag(stone));
        assertSame(stone, IcicleBlockStateMigration.normalizeDynamic(NbtOps.INSTANCE, stone));
    }
}
