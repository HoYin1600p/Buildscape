package com.kingodogo.buildscape.config;

import com.kingodogo.buildscape.network.SyncConfigPacket;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("needs-vanilla-minecraft")
class PillarUploadClampTest {

    @Test
    void anUnrelatedEditKeepsOutOfRangeServerValues(@TempDir Path directory) {
        PillarParticleConfig server = new PillarParticleConfig(directory);
        server.particle_speed = 100.0D;
        server.particle_lifetime = 20_000;
        server.pattern_intensity = 500.0D;
        server.establishBaseline();

        SyncConfigPacket upload = new SyncConfigPacket(server);
        upload.pattern_speed = 0.5D;
        assertTrue(server.applyUpload(upload, EnumSet.of(ConfigSetting.PARTICLES)));

        assertEquals(0.5D, server.pattern_speed);
        assertEquals(100.0D, server.particle_speed);
        assertEquals(20_000, server.particle_lifetime);
        assertEquals(500.0D, server.pattern_intensity);
    }

    @Test
    void anEditedOutOfRangeValueIsReplaced(@TempDir Path directory) {
        PillarParticleConfig server = new PillarParticleConfig(directory);
        server.particle_speed = 100.0D;
        server.establishBaseline();

        SyncConfigPacket upload = new SyncConfigPacket(server);
        upload.particle_speed = 2.0D;
        assertTrue(server.applyUpload(upload, EnumSet.of(ConfigSetting.PARTICLES)));

        assertEquals(2.0D, server.particle_speed);
    }
}
