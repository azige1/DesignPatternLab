package com.lab;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LoggerTest {

    @Test
    void writesEventToFileSpecificLog(@TempDir Path tempDir) throws IOException {
        Logger logger = new Logger(tempDir);
        Path file = tempDir.resolve("note.txt");
        Files.createFile(file);

        logger.update("file=\"" + file + "\" action=test");

        Path logFile = tempDir.resolve(".note.txt.log");
        assertTrue(Files.exists(logFile));
        String content = Files.readString(logFile);
        assertTrue(content.contains("action=test"));
    }

    @Test
    void fallsBackToDefaultLog(@TempDir Path tempDir) throws IOException {
        Logger logger = new Logger(tempDir);
        logger.update("action=workspace");

        Path logFile = tempDir.resolve(".workspace.log");
        assertTrue(Files.exists(logFile));
        String content = Files.readString(logFile);
        assertTrue(content.contains("action=workspace"));
    }
}

