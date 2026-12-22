package com.kingodogo.buildscape.block;

import com.kingodogo.buildscape.util.CommonId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * buildscape:copper_rod is retired on 1.20.x/1.21.x, so the vanilla lightning rod is stage 0 of the rod family for
 * honeycomb, axes and the Bottle of Mist (while returning -1 for neighbour ages). 1.18.2/1.19.2 use their own tables and 26.x weathers vanilla
 * lightning rods itself, so there the shared tables leave the rod family out.
 */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class CopperRodStageZeroTest {
    private static final String LIGHTNING_ROD = CopperOxidationHandler.LIGHTNING_ROD;

    @BeforeEach
    @AfterEach
    void emptyTables() {
        CopperOxidationHandler.resetTables();
    }

    @Test
    void theLightningRodIsStageZeroOfTheRestoredRodFamily() {
        CopperOxidationHandler.initTables(true);
        // Honeycomb waxes the lightning rod, an axe unwaxes back to it.
        assertEquals("waxed_copper_rod", CopperOxidationHandler.waxed(LIGHTNING_ROD));
        assertEquals(LIGHTNING_ROD, CopperOxidationHandler.unwaxed("waxed_copper_rod"));
        // An axe scrapes exposed rods back to the lightning rod.
        assertEquals(LIGHTNING_ROD, CopperOxidationHandler.previousStage("exposed_copper_rod"));
        // The Bottle of Mist ages the lightning rod, and the waxed rod through its unwaxed twin.
        assertEquals("exposed_copper_rod", CopperOxidationHandler.nextStage(LIGHTNING_ROD));
        assertEquals("waxed_exposed_copper_rod", CopperOxidationHandler.waxed(
                CopperOxidationHandler.nextStage(CopperOxidationHandler.unwaxed("waxed_copper_rod"))));
        assertNull(CopperOxidationHandler.previousStage(LIGHTNING_ROD));
        // Neighbour age for CopperWeathering.
        assertEquals(-1, CopperOxidationHandler.naturalAge(LIGHTNING_ROD));
        assertEquals(1, CopperOxidationHandler.naturalAge("exposed_copper_rod"));
        // The retired id names no stage.
        assertNull(CopperOxidationHandler.nextStage("copper_rod"));
        assertNull(CopperOxidationHandler.waxed("copper_rod"));
        assertEquals(-1, CopperOxidationHandler.naturalAge("copper_rod"));
        // The other restored families keep their own BuildScape stage 0.
        assertEquals("waxed_copper_bars", CopperOxidationHandler.waxed("copper_bars"));
        assertEquals("copper_lantern", CopperOxidationHandler.previousStage("exposed_copper_lantern"));
        assertEquals("waxed_oxidized_copper_rod", CopperOxidationHandler.waxed("oxidized_copper_rod"));
    }

    @Test
    void blockIdsMapToTableKeys() {
        assertEquals(LIGHTNING_ROD, CopperOxidationHandler.key(new CommonId("minecraft", "lightning_rod")));
        assertEquals("exposed_copper_rod", CopperOxidationHandler.key(new CommonId("buildscape", "exposed_copper_rod")));
        assertNull(CopperOxidationHandler.key(null));
    }

    @Test
    void otherVersionsLeaveTheLightningRodAlone() {
        CopperOxidationHandler.initTables(false);
        assertNull(CopperOxidationHandler.nextStage(LIGHTNING_ROD));
        assertNull(CopperOxidationHandler.waxed(LIGHTNING_ROD));
        assertNull(CopperOxidationHandler.unwaxed("waxed_copper_rod"));
        assertEquals(-1, CopperOxidationHandler.naturalAge(LIGHTNING_ROD));
    }
}
