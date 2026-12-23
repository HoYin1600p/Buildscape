package com.kingodogo.buildscape.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildscapeClientConfigSaveTest {

    @Test
    void settersReportWhetherTheValueReachedDisk(@TempDir Path directory) throws IOException {
        BuildscapeClientConfig config = new BuildscapeClientConfig(directory, false);
        assertTrue(config.setMaxPipeNetworkSize(64));
        assertTrue(config.save());

        Files.writeString(directory.resolve("buildscape/buildscape.cfg"), "\n# edited by hand\n",
                StandardOpenOption.APPEND);
        assertFalse(config.setMaxPipeNetworkSize(128));
        assertFalse(config.setHomemakerCooldownMinutes(5));
        assertFalse(config.setHomemakerDespawnDelayMinutes(5));
    }

    @Test
    void anUnreadableConfigReportsThatNothingWasSaved(@TempDir Path directory) throws IOException {
        Files.createDirectories(directory.resolve("buildscape/buildscape.cfg"));

        assertFalse(new BuildscapeClientConfig(directory, false).save());
    }
}
