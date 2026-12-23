package com.kingodogo.buildscape.mixinsupport;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@Tag("needs-vanilla-minecraft")
class CushionEntityMigrationTest {
    private static Unsafe unsafe;
    private static Method addAdditionalSaveData;

    @BeforeAll
    static void bootstrap() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (DataComponentInitializers.PendingComponents<?> pending
                : BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())) {
            pending.apply();
        }

        Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
        theUnsafe.setAccessible(true);
        unsafe = (Unsafe) theUnsafe.get(null);

        addAdditionalSaveData = Cushion.class.getDeclaredMethod("addAdditionalSaveData", ValueOutput.class);
        addAdditionalSaveData.setAccessible(true);
    }

    @Test
    void allSixteenColorsMigrateLosslesslyAndReserializeToVanillaFormat() throws Exception {
        for (int id = 0; id < 16; id++) {
            DyeColor expected = DyeColor.byId(id);
            Cushion cushion = newTestCushion();
            cushion.setDeltaMovement(0.0, -0.028, 0.0);

            CompoundTag legacy = new CompoundTag();
            legacy.putString("id", "buildscape:cushion");
            legacy.putInt("Color", id);
            legacy.put("Pos", posList(10.5, 65.0, -4.5));

            assertTrue(CushionEntityMigration.migrateLegacySaveData(cushion, input(legacy)));
            assertEquals(expected, cushion.getColor());
            assertEquals(Vec3.ZERO, cushion.getDeltaMovement());

            TagValueOutput output = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
            addAdditionalSaveData.invoke(cushion, output);
            CompoundTag saved = output.buildResult();
            assertEquals(expected.getSerializedName(), saved.getStringOr("color", ""));
            assertArrayEquals(new int[]{10, 65, -5}, saved.getIntArray("block_pos").orElse(null));
        }
    }

    @Test
    void outOfRangeColorsDefaultToWhite() throws Exception {
        for (int invalid : new int[]{-5, 16, 999}) {
            Cushion cushion = newTestCushion();
            cushion.setColor(DyeColor.CYAN);

            CompoundTag legacy = new CompoundTag();
            legacy.putInt("Color", invalid);
            legacy.put("Pos", posList(0.5, 64.0, 0.5));

            assertTrue(CushionEntityMigration.migrateLegacySaveData(cushion, input(legacy)));
            assertEquals(DyeColor.WHITE, cushion.getColor());
        }
    }

    @Test
    void fullBlockPosSetsBlockPosBoundingBoxAndClearsVelocity() throws Exception {
        Cushion cushion = newTestCushion();
        cushion.setDeltaMovement(0.0, -0.028, 0.0);

        CompoundTag legacy = new CompoundTag();
        legacy.putInt("Color", DyeColor.RED.getId());
        legacy.put("Pos", posList(10.5, 65.0, -4.5));

        assertTrue(CushionEntityMigration.migrateLegacySaveData(cushion, input(legacy)));
        assertEquals(new BlockPos(10, 65, -5), cushion.getPos());
        assertEquals(Vec3.ZERO, cushion.getDeltaMovement());
        AABB box = cushion.getBoundingBox();
        assertEquals(10.0, box.minX, 1e-6);
        assertEquals(65.0, box.minY, 1e-6);
        assertEquals(-5.0, box.minZ, 1e-6);
        assertEquals(11.0, box.maxX, 1e-6);
        assertEquals(65.25, box.maxY, 1e-6);
        assertEquals(-4.0, box.maxZ, 1e-6);
    }

    @Test
    void bottomSlabPosPreservesHalfHeight() throws Exception {
        Cushion cushion = newTestCushion();

        CompoundTag legacy = new CompoundTag();
        legacy.putInt("Color", DyeColor.BLUE.getId());
        legacy.put("Pos", posList(10.5, 64.5, -4.5));

        assertTrue(CushionEntityMigration.migrateLegacySaveData(cushion, input(legacy)));
        assertEquals(64.5, cushion.getY(), 1e-6);
        assertEquals(new BlockPos(10, 64, -5), cushion.getPos());
    }

    @Test
    void missingPosDerivesPositionFromSupportPos() throws Exception {
        Cushion cushion = newTestCushion();
        BlockPos support = new BlockPos(10, 64, -5);

        CompoundTag legacy = new CompoundTag();
        legacy.putInt("Color", DyeColor.GREEN.getId());
        legacy.putLong("SupportPos", support.asLong());

        assertTrue(CushionEntityMigration.migrateLegacySaveData(cushion, input(legacy)));
        assertEquals(10.5, cushion.getX(), 1e-6);
        assertEquals(65.0, cushion.getY(), 1e-6);
        assertEquals(-4.5, cushion.getZ(), 1e-6);
        assertEquals(new BlockPos(10, 65, -5), cushion.getPos());
    }

    @Test
    void nativeVanillaCushionPayloadIsUntouched() throws Exception {
        Cushion cushion = newTestCushion();
        cushion.setColor(DyeColor.YELLOW);

        CompoundTag vanilla = new CompoundTag();
        vanilla.putString("color", "cyan");
        vanilla.putIntArray("block_pos", new int[]{10, 65, -5});

        assertFalse(CushionEntityMigration.migrateLegacySaveData(cushion, input(vanilla)));
        assertEquals(DyeColor.YELLOW, cushion.getColor());
    }

    @Test
    void entityTypeAliasMigrationResolvesRetired264Entities() {
        assertEquals(
                Identifier.parse("minecraft:cushion"),
                EntityTypeAliasMigration.resolveAliasId("buildscape:cushion", "minecraft264")
        );
        assertEquals(
                Identifier.parse("minecraft:poplar_boat"),
                EntityTypeAliasMigration.resolveAliasId("buildscape:poplar_boat", "minecraft264")
        );
        assertEquals(
                Identifier.parse("minecraft:mangrove_boat"),
                EntityTypeAliasMigration.resolveAliasId("buildscape:mangrove_boat", "minecraft264")
        );
        assertNull(EntityTypeAliasMigration.resolveAliasId("minecraft:cushion", "minecraft264"));
    }

    private static ValueInput input(CompoundTag tag) {
        return TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, tag);
    }

    private static ListTag posList(double x, double y, double z) {
        ListTag list = new ListTag();
        list.add(DoubleTag.valueOf(x));
        list.add(DoubleTag.valueOf(y));
        list.add(DoubleTag.valueOf(z));
        return list;
    }

    @SuppressWarnings("unchecked")
    private static Cushion newTestCushion() throws Exception {
        Cushion cushion = (Cushion) unsafe.allocateInstance(Cushion.class);
        setField(Entity.class, cushion, "type", EntityTypes.CUSHION);
        setField(Entity.class, cushion, "dimensions", EntityTypes.CUSHION.getDimensions());
        setField(Entity.class, cushion, "position", Vec3.ZERO);
        setField(Entity.class, cushion, "blockPosition", BlockPos.ZERO);
        setField(Entity.class, cushion, "chunkPosition", ChunkPos.ZERO);
        setField(Entity.class, cushion, "deltaMovement", Vec3.ZERO);
        setField(Entity.class, cushion, "bb", new AABB(0, 0, 0, 0, 0, 0));
        setField(Entity.class, cushion, "levelCallback", EntityInLevelCallback.NULL);
        setField(Entity.class, cushion, "packetPositionCodec", new VecDeltaCodec());
        setField(BlockAttachedEntity.class, cushion, "pos", BlockPos.ZERO);

        SynchedEntityData.Builder builder = new SynchedEntityData.Builder(cushion);
        builder.define(accessor(Entity.class, "DATA_SHARED_FLAGS_ID"), (byte) 0);
        builder.define(accessor(Entity.class, "DATA_AIR_SUPPLY_ID"), 300);
        builder.define(accessor(Entity.class, "DATA_CUSTOM_NAME_VISIBLE"), false);
        builder.define(accessor(Entity.class, "DATA_CUSTOM_NAME"), Optional.empty());
        builder.define(accessor(Entity.class, "DATA_SILENT"), false);
        builder.define(accessor(Entity.class, "DATA_NO_GRAVITY"), false);
        builder.define(accessor(Entity.class, "DATA_POSE"), Pose.STANDING);
        builder.define(accessor(Entity.class, "DATA_TICKS_FROZEN"), 0);
        builder.define(CushionEntityMigrationTest.<DyeColor>accessor(Cushion.class, "DATA_COLOR"), DyeColor.WHITE);
        setField(Entity.class, cushion, "entityData", builder.build());
        return cushion;
    }

    @SuppressWarnings("unchecked")
    private static <T> EntityDataAccessor<T> accessor(Class<?> owner, String fieldName) throws Exception {
        Field field = owner.getDeclaredField(fieldName);
        field.setAccessible(true);
        return (EntityDataAccessor<T>) field.get(null);
    }

    private static void setField(Class<?> owner, Object target, String fieldName, Object value) throws Exception {
        Field field = owner.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
