package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.config.PillarParticleConfig;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("needs-vanilla-minecraft")
class UpdateConfigRefusalTest {

    @Test
    void anAuthorizedSenderWithoutAnAssemblyIsToldTheUploadWasIncomplete() {
        String reason = UpdateConfigPacket.missingAssemblyReason(PillarParticleConfig.EditPermissionMode.STRICT, 4);

        assertTrue(reason.contains("incomplete"), reason);
    }

    @Test
    void anUnauthorizedSenderIsToldTheSettingIsLocked() {
        String reason = UpdateConfigPacket.missingAssemblyReason(PillarParticleConfig.EditPermissionMode.STRICT, 0);

        assertTrue(reason.contains("locked"), reason);
    }
}
