package com.kingodogo.buildscape.data;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** NBT-only logic for the legacy persistent data copy and the respawn key copy (no game needed). */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class PersistentDataMigrationTest {
    @Test
    void legacyTagIsCopiedOnlyIntoAnEmptyAttachment() {
        CompoundTag legacy = new CompoundTag();
        legacy.putInt("BuildScapeFrameId", 7);

        CompoundTag empty = new CompoundTag();
        assertTrue(PersistentData.migrateLegacy(empty, legacy));
        assertEquals(7, empty.getInt("BuildScapeFrameId"));
        legacy.putInt("BuildScapeFrameId", 9);
        assertEquals(7, empty.getInt("BuildScapeFrameId"), "the copy must not alias the legacy tag");

        CompoundTag existing = new CompoundTag();
        existing.putInt("BuildScapeFrameId", 1);
        assertFalse(PersistentData.migrateLegacy(existing, legacy));
        assertEquals(1, existing.getInt("BuildScapeFrameId"));

        assertFalse(PersistentData.migrateLegacy(new CompoundTag(), null));
        assertFalse(PersistentData.migrateLegacy(new CompoundTag(), new CompoundTag()));
    }

    @Test
    void respawnCopiesOnlyTheModKeysAndKeepsWhatSurvived() {
        CompoundTag from = new CompoundTag();
        from.putLong("WanderingHomemakerCooldownRealTime", 5000L);
        from.putInt("BS_Base_columnist", 12);
        from.putInt("BS_PillarPlaced_oak", 3);
        from.putInt("FrostRoseStewDamageTicks", 80);
        from.putString("OtherModKey", "x");
        CompoundTag to = new CompoundTag();
        to.putInt("BS_Base_columnist", 30);

        int copied = PersistentData.copyPlayerKeys(
                List.of("WanderingHomemakerCooldownRealTime", "BS_Base_columnist", "BS_PillarPlaced_oak",
                        "FrostRoseStewDamageTicks", "OtherModKey", "BS_Missing"), from, to);

        assertEquals(2, copied);
        assertEquals(5000L, to.getLong("WanderingHomemakerCooldownRealTime"));
        assertEquals(3, to.getInt("BS_PillarPlaced_oak"));
        assertEquals(30, to.getInt("BS_Base_columnist"), "a key the new player already has is not overwritten");
        assertFalse(to.contains("FrostRoseStewDamageTicks"));
        assertFalse(to.contains("OtherModKey"));
        assertFalse(to.contains("BS_Missing"));
    }
}
