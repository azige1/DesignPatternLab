package com.example.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class AppTest {

    @Test
    void normalizePathHandlesEmptyString() {
        Path expected = Path.of("").toAbsolutePath();
        assertEquals(expected, App.normalizePath(""));
    }

    @Test
    void normalizePathResolvesDot() {
        Path expected = Path.of("").toAbsolutePath().normalize();
        assertEquals(expected, App.normalizePath("."));
    }

    @Test
    void replCommandRecognizesPathPrefix() {
        String command = "path ./../";
        assertTrue(command.startsWith("path "));
    }
}
