package com.kingodogo.buildscape.block.hollow;

/** Keeps a hollow log's stored glass covers on the ends its block state says are glazed. */
public final class HollowLogGlassCovers {

    private HollowLogGlassCovers() {
    }

    /**
     * Whether the two covers must trade places after the state was transformed. A single cover follows the end
     * flags; two covers leave both flags set, so only a change of the flipped polarity shows the ends traded.
     */
    public static boolean needsSwap(boolean coverOnNeg, boolean coverOnPos,
                                    boolean glassNeg, boolean glassPos, boolean flippedChanged) {
        if (coverOnNeg && coverOnPos) return flippedChanged;
        return (coverOnNeg || coverOnPos) && glassNeg != coverOnNeg && glassPos == coverOnNeg;
    }
}
