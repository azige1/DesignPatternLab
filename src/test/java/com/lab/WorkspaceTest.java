package com.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorkspaceTest {

    @Test
    void loadEditSaveAndRestore(@TempDir Path tempDir) throws IOException {
        Workspace workspace = new Workspace(tempDir);
        workspace.attach(new Logger(tempDir));

        Path file = tempDir.resolve("doc.txt");
        workspace.init(file);
        workspace.append("Hello");
        workspace.saveCurrent();
        workspace.exit();

        Workspace restored = new Workspace(tempDir);
        assertEquals(List.of(file), restored.getOpenFiles());
    }

    @Test
    void switchingAndClosingEditors(@TempDir Path tempDir) throws IOException {
        Workspace workspace = new Workspace(tempDir);
        Path first = tempDir.resolve("a.txt");
        Path second = tempDir.resolve("b.txt");

        workspace.init(first);
        workspace.init(second);
        assertEquals(second, workspace.getCurrentFile());

        workspace.setCurrent(first);
        assertEquals(first, workspace.getCurrentFile());

        workspace.close(first);
        assertEquals(second, workspace.getCurrentFile());
        workspace.close(second);
        assertThrows(TextEditorException.class, workspace::getCurrentFile);
    }

    @Test
    void dirTreeProducesListing(@TempDir Path tempDir) throws IOException {
        Path nested = tempDir.resolve("nested");
        Files.createDirectories(nested);
        Files.createFile(nested.resolve("file.txt"));

        Workspace workspace = new Workspace(tempDir);
        String tree = workspace.dirTree();
        assertTrue(tree.contains("nested"));
        assertTrue(tree.contains("file.txt"));
    }
}

