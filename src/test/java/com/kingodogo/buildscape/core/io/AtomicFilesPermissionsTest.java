package com.kingodogo.buildscape.core.io;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AtomicFilesPermissionsTest {

    @BeforeEach
    void requirePosix() {
        assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
    }

    @Test
    void replacingKeepsTheExistingMode(@TempDir Path directory) throws IOException {
        assertModeAfterReplace(directory.resolve("config.json"), "rw-r--r--", "rw-r--r--");
    }

    @Test
    void keyFilesAreReplacedOwnerOnly(@TempDir Path directory) throws IOException {
        assertModeAfterReplace(directory.resolve("cache.key"), "rw-r--r--", "rw-------");
    }

    @Test
    void newFilesAreOwnerOnly(@TempDir Path directory) throws IOException {
        Path target = directory.resolve("new.json");

        AtomicFiles.write(target, "new".getBytes(StandardCharsets.UTF_8));

        assertEquals(PosixFilePermissions.fromString("rw-------"), Files.getPosixFilePermissions(target));
    }

    private static void assertModeAfterReplace(Path target, String before, String after) throws IOException {
        Set<PosixFilePermission> original = PosixFilePermissions.fromString(before);
        Files.writeString(target, "old");
        Files.setPosixFilePermissions(target, original);

        AtomicFiles.write(target, "new".getBytes(StandardCharsets.UTF_8));

        assertEquals(PosixFilePermissions.fromString(after), Files.getPosixFilePermissions(target));
    }
}
