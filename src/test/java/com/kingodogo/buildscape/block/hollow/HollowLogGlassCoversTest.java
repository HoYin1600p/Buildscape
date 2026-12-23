package com.kingodogo.buildscape.block.hollow;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A rotation that trades a log's ends must take the stored glass with it, so no cover can be taken twice. */
class HollowLogGlassCoversTest {

    /** The end flags of the block state next to the covers its block entity stores. */
    private static final class Log {
        private String coverNeg;
        private String coverPos;
        private boolean glassNeg;
        private boolean glassPos;
        private boolean flipped;

        private Log(String coverNeg, String coverPos) {
            this.coverNeg = coverNeg;
            this.coverPos = coverPos;
            this.glassNeg = coverNeg != null;
            this.glassPos = coverPos != null;
        }

        /** Makes the flag changes of {@code HollowLogBlock.carryGlass}, then lets the covers follow. */
        private void tradeEnds() {
            boolean wasFlipped = flipped;
            if (glassNeg && glassPos) flipped = !flipped;
            boolean neg = glassNeg;
            glassNeg = glassPos;
            glassPos = neg;
            follow(wasFlipped);
        }

        private void follow(boolean wasFlipped) {
            if (HollowLogGlassCovers.needsSwap(coverNeg != null, coverPos != null,
                    glassNeg, glassPos, flipped != wasFlipped)) {
                String swapped = coverNeg;
                coverNeg = coverPos;
                coverPos = swapped;
            }
        }

        private void assertEnds(String neg, String pos) {
            assertEquals(neg, coverNeg);
            assertEquals(pos, coverPos);
            // An unglazed end holding a cover (or the reverse) is what lets glass be duplicated or lost.
            assertEquals(neg != null, glassNeg);
            assertEquals(pos != null, glassPos);
        }
    }

    @Test
    void singleCoverFollowsItsEnd() {
        Log log = new Log("red", null);
        log.tradeEnds();
        log.assertEnds(null, "red");
        log.tradeEnds();
        log.assertEnds("red", null);
    }

    @Test
    void twoCoversTradeColours() {
        Log log = new Log("red", "blue");
        log.tradeEnds();
        log.assertEnds("blue", "red");
        assertTrue(log.flipped);
        log.tradeEnds();
        log.assertEnds("red", "blue");
        assertFalse(log.flipped);
    }

    @Test
    void rotationThatKeepsTheEndsMovesNothing() {
        for (Log log : new Log[]{new Log("red", null), new Log(null, "blue"), new Log("red", "blue")}) {
            String neg = log.coverNeg;
            String pos = log.coverPos;
            log.follow(log.flipped);
            log.assertEnds(neg, pos);
        }
    }

    @Test
    void unglazedLogNeverSwaps() {
        for (boolean flippedChanged : new boolean[]{false, true}) {
            assertFalse(HollowLogGlassCovers.needsSwap(false, false, false, false, flippedChanged));
        }
    }
}
