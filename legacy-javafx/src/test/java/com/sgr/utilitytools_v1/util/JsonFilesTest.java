package com.sgr.utilitytools_v1.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class JsonFilesTest {

    @TempDir
    Path dir;

    @Test
    void missingOrBlankFileIsEmptyList() throws Exception {
        assertTrue(JsonFiles.readObjects(dir.resolve("nao-existe.json")).isEmpty());
        Path blank = dir.resolve("blank.json");
        Files.writeString(blank, "  \n");
        assertTrue(JsonFiles.readObjects(blank).isEmpty());
    }

    @Test
    void corruptedFileIsPreservedAndNotDestroyed() throws Exception {
        Path file = dir.resolve("notes.json");
        Files.writeString(file, "[{\"id\": \"1\", ");

        assertTrue(JsonFiles.readObjects(file).isEmpty());

        try (Stream<Path> files = Files.list(dir)) {
            List<Path> backups = files.filter(p -> p.getFileName().toString().startsWith("notes.json.corrompido-")).toList();
            assertEquals(1, backups.size());
            assertEquals("[{\"id\": \"1\", ", Files.readString(backups.get(0)));
        }
    }

    @Test
    void writeThenReadKeepsObjects() throws Exception {
        Path file = dir.resolve("x.json");
        JsonFiles.writeObjects(file, List.of(Map.of("a", "1 {2}")));
        assertEquals("1 {2}", JsonFiles.readObjects(file).get(0).get("a"));
    }
}
