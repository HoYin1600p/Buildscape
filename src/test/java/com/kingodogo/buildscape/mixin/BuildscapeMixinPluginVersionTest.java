package com.kingodogo.buildscape.mixin;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The client mixin gate must read the loader's game version, never a class name that release runtimes remap. */
class BuildscapeMixinPluginVersionTest {

    @Test
    void modernReleasesEnableClientMixins() {
        for (String v : new String[]{"1.20.1", "1.20.4", "1.20.6", "1.21", "1.21.1", "1.21.4", "1.21.4-rc1", "26.2", "26.3", "26.4", "26.4-pre-1"}) {
            assertEquals(Boolean.TRUE, BuildscapeMixinPlugin.isPost118Version(v), v);
        }
    }

    @Test
    void oldReleasesKeepClientMixinsOff() {
        for (String v : new String[]{"1.18.2", "1.19", "1.19.2"}) {
            assertEquals(Boolean.FALSE, BuildscapeMixinPlugin.isPost118Version(v), v);
        }
        assertEquals(Boolean.TRUE, BuildscapeMixinPlugin.isPost118Version("1.19.3"));
    }

    @Test
    void unknownVersionStringsFallBackToTheClassLookup() {
        assertNull(BuildscapeMixinPlugin.isPost118Version(null));
        assertNull(BuildscapeMixinPlugin.isPost118Version("snapshot"));
        assertNull(BuildscapeMixinPlugin.isPost118Version(""));
    }
}
