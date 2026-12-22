package com.kingodogo.buildscape.event;

import com.kingodogo.buildscape.cfgscreen.panels.SidePanelHelper;
import com.kingodogo.buildscape.config.PillarIdManager;
import com.kingodogo.buildscape.config.PillarParticleConfig;
import com.kingodogo.buildscape.config.PillarResetHandler;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Headless regression tests for pillar colour counting and reset bookkeeping. */
@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
class Round5AuditFixesTest {

    private static final String ID = "S-P0001";
    private static final String DIMENSION = "minecraft:overworld";

    @BeforeEach
    @AfterEach
    void resetPillarRecords() {
        PillarIdManager.resetWorldCache();
    }

    @Test
    void shownColorCountPrefersPillarThenDyesThenGlobalWithinFive() throws Exception {
        Method shown = SidePanelHelper.class.getDeclaredMethod(
                "shownColorCount", PillarIdManager.PillarData.class, PillarParticleConfig.class);
        shown.setAccessible(true);
        PillarParticleConfig global = new PillarParticleConfig();
        PillarIdManager.PillarData data = pillar(BlockPos.ZERO);

        global.max_particle_color = 3;
        assertEquals(3, shown.invoke(null, data, global));
        global.max_particle_color = 0;
        assertEquals(5, shown.invoke(null, data, global));

        data.dyeColors = new ArrayList<>(List.of("#111111", "#222222"));
        assertEquals(2, shown.invoke(null, data, global));
        data.max_particle_color = 4;
        assertEquals(4, shown.invoke(null, data, global));
        data.max_particle_color = 9;
        assertEquals(5, shown.invoke(null, data, global));
        data.max_particle_color = 0;
        assertEquals(1, shown.invoke(null, data, global));
    }

    @Test
    void seedDyeColorsKeepsExistingDyesAndDoesNotAliasTheGlobalPalette() throws Exception {
        Method seed = SidePanelHelper.class.getDeclaredMethod(
                "seedDyeColors", PillarIdManager.PillarData.class, int.class);
        seed.setAccessible(true);
        Field serverConfig = PillarParticleConfig.class.getDeclaredField("SERVER_CONFIG");
        serverConfig.setAccessible(true);
        Object previous = serverConfig.get(null);
        PillarParticleConfig global = new PillarParticleConfig();
        global.max_particle_color = 3;
        List<String> palette = List.copyOf(global.particle_color);
        serverConfig.set(null, global);
        try {
            PillarIdManager.PillarData fresh = pillar(BlockPos.ZERO);
            seed.invoke(null, fresh, 1);
            assertEquals(palette.subList(0, 3), fresh.dyeColors);
            assertEquals(3, fresh.max_particle_color);
            fresh.dyeColors.set(0, "#000000");
            assertEquals(palette, global.particle_color, "Editing a pillar must not change the global palette");

            PillarIdManager.PillarData dyed = pillar(BlockPos.ZERO);
            dyed.dyeColors = new ArrayList<>(List.of("#123456"));
            seed.invoke(null, dyed, 4);
            assertEquals(4, dyed.max_particle_color);
            assertEquals(List.of("#123456", PillarParticleConfig.DEFAULT_COLORS[1],
                    PillarParticleConfig.DEFAULT_COLORS[2], PillarParticleConfig.DEFAULT_COLORS[3]), dyed.dyeColors);
        } finally {
            serverConfig.set(null, previous);
        }
    }

    @Test
    void resetWithoutAServerLeavesTheRecordUntouched() {
        assertNull(PillarIdManager.getCurrentServer(), "Test requires no running server");
        PillarIdManager.PillarData data = pillar(BlockPos.ZERO);
        data.pattern = "ring";

        assertDoesNotThrow(() -> PillarResetHandler.resetPillarFromData(data));
        assertDoesNotThrow(() -> PillarResetHandler.resetPillarFromData(null, null));
        assertEquals("ring", data.pattern);
        assertNull(data.pillarResetPending);
    }

    @Test
    void removingAnUnreachablePillarLeavesATombstone() {
        PillarIdManager manager = PillarIdManager.get();
        PillarIdManager.PillarData data = pillar(BlockPos.ZERO);
        manager.updatePillarData(data);

        assertTrue(manager.removePillars(List.of(ID)));
        assertNull(manager.getPillarData(ID));
        assertTrue(manager.isIdTaken(ID), "Unloaded pillar ID must stay reserved until its blocks reset");
        assertEquals(Boolean.TRUE, data.removed);
    }

    @Test
    void deferredResetOfTheLiveRecordStaysPending() throws Exception {
        PillarIdManager manager = PillarIdManager.get();
        PillarIdManager.PillarData live = pillar(BlockPos.ZERO);
        manager.updatePillarData(live);

        defer(manager, live);

        assertEquals(Boolean.TRUE, live.pillarResetPending);
        assertNull(live.removed);
    }

    @Test
    void deferredResetFromAStaleCopyAtTheSamePositionClearsTheLiveOverrides() throws Exception {
        PillarIdManager manager = PillarIdManager.get();
        PillarIdManager.PillarData live = pillar(BlockPos.ZERO);
        live.pattern = "ring";
        manager.updatePillarData(live);

        defer(manager, pillar(BlockPos.ZERO));

        assertNull(live.pattern);
        assertEquals(Boolean.TRUE, live.pillarResetPending);
    }

    @Test
    void deferredResetNeverShadowsAReusedIdElsewhere() throws Exception {
        PillarIdManager manager = PillarIdManager.get();
        PillarIdManager.PillarData live = pillar(BlockPos.ZERO);
        live.pattern = "ring";
        manager.updatePillarData(live);

        defer(manager, pillar(new BlockPos(8, 0, 0)));

        assertEquals("ring", live.pattern);
        assertNull(live.pillarResetPending);
        manager.removePillarRecordOnly(ID);
        assertFalse(manager.isIdTaken(ID), "A distinct live pillar's ID must not gain a tombstone");
    }

    @Test
    void deferredResetOfAMissingRecordReservesItsId() throws Exception {
        PillarIdManager manager = PillarIdManager.get();
        PillarIdManager.PillarData orphan = pillar(BlockPos.ZERO);

        defer(manager, orphan);

        assertTrue(manager.isIdTaken(ID));
        assertEquals(Boolean.TRUE, orphan.removed);
    }

    private static PillarIdManager.PillarData pillar(BlockPos pos) {
        return new PillarIdManager.PillarData(ID, DIMENSION, pos);
    }

    private static void defer(PillarIdManager manager, PillarIdManager.PillarData data) throws Exception {
        Method defer = PillarIdManager.class.getDeclaredMethod("deferPillarReset", PillarIdManager.PillarData.class);
        defer.setAccessible(true);
        defer.invoke(manager, data);
    }
}
