package com.kingodogo.buildscape.mixin;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The client mixin gate must read the loader's game version, never a class name that release runtimes remap.
 *
 * <p>Minecraft 1.18.2 and 1.19.2 ship their own BuildscapeMixinPlugin without the version parser, and the test source
 * set cannot exclude a shared file per version, so the parser is looked up reflectively and the tests are skipped
 * where it does not exist.
 */
class BuildscapeMixinPluginVersionTest {

    private static Boolean isPost118(String version) throws Exception {
        Method parser;
        try {
            parser = BuildscapeMixinPlugin.class.getDeclaredMethod("isPost118Version", String.class);
        } catch (NoSuchMethodException e) {
            Assumptions.abort("this version's BuildscapeMixinPlugin has no version parser");
            return null;
        }
        parser.setAccessible(true);
        return (Boolean) parser.invoke(null, version);
    }

    @Test
    void modernReleasesEnableClientMixins() throws Exception {
        for (String v : new String[]{"1.20.1", "1.20.4", "1.20.6", "1.21", "1.21.1", "1.21.4", "1.21.4-rc1", "26.2", "26.3", "26.4", "26.4-pre-1"}) {
            assertEquals(Boolean.TRUE, isPost118(v), v);
        }
    }

    @Test
    void oldReleasesKeepClientMixinsOff() throws Exception {
        for (String v : new String[]{"1.18.2", "1.19", "1.19.2"}) {
            assertEquals(Boolean.FALSE, isPost118(v), v);
        }
        assertEquals(Boolean.TRUE, isPost118("1.19.3"));
    }

    @Test
    void unknownVersionStringsFallBackToTheClassLookup() throws Exception {
        assertNull(isPost118(null));
        assertNull(isPost118("snapshot"));
        assertNull(isPost118(""));
    }
}
