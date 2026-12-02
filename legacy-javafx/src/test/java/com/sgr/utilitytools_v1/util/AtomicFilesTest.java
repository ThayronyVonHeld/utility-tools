package com.sgr.utilitytools_v1.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class AtomicFilesTest {

    @TempDir
    Path dir;

    @Test
    void createsParentFoldersAndReplacesContent() throws Exception {
        Path file = dir.resolve("a/b/data.json");
        AtomicFiles.writeString(file, "um");
        AtomicFiles.writeString(file, "dois ✓");
        assertEquals("dois ✓", Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void leavesNoTemporaryFilesBehind() throws Exception {
        Path file = dir.resolve("data.json");
        AtomicFiles.writeString(file, "x");
        try (Stream<Path> files = Files.list(dir)) {
            assertEquals(1, files.count());
        }
    }
}
