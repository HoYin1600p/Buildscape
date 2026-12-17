package com.kingodogo.buildscape.client.screen;

import com.kingodogo.buildscape.config.PillarParticleConfig.EditPermissionMode;
import com.kingodogo.buildscape.config.PillarParticleConfig.EditScope;
import org.junit.jupiter.api.Test;

import static com.kingodogo.buildscape.config.PillarParticleConfig.canEdit;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildScapeConfigPermissionTest {
    @Test
    void strictModeRequiresTheFullConfigurationLevel() {
        assertFalse(canEdit(EditPermissionMode.STRICT, 0, EditScope.GENERAL));
        assertFalse(canEdit(EditPermissionMode.STRICT, 2, EditScope.LIMITED));
        assertTrue(canEdit(EditPermissionMode.STRICT, 4, EditScope.GENERAL));
    }

    @Test
    void standardModeLetsOperatorsEditLimitedSettingsOnly() {
        assertFalse(canEdit(EditPermissionMode.STANDARD, 0, EditScope.LIMITED));
        assertTrue(canEdit(EditPermissionMode.STANDARD, 2, EditScope.LIMITED));
        assertFalse(canEdit(EditPermissionMode.STANDARD, 2, EditScope.GENERAL));
        assertTrue(canEdit(EditPermissionMode.STANDARD, 4, EditScope.GENERAL));
    }

    @Test
    void policySettingsAlwaysNeedTheFullConfigurationLevel() {
        for (EditPermissionMode mode : EditPermissionMode.values()) {
            assertFalse(canEdit(mode, 2, EditScope.POLICY), mode.name());
            assertTrue(canEdit(mode, 4, EditScope.POLICY), mode.name());
        }
        assertTrue(canEdit(EditPermissionMode.OPEN, 0, EditScope.GENERAL));
        assertTrue(canEdit(null, 4, EditScope.GENERAL));
        assertFalse(canEdit(null, 2, EditScope.GENERAL));
    }
}
