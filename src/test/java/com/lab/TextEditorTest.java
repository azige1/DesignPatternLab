package com.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TextEditorTest {

    @Test
    void appendAndShowAll() {
        TextEditor editor = new TextEditor();
        editor.append("Hello");
        editor.append("\nWorld");

        assertTrue(editor.isModified());
        assertEquals("Hello" + System.lineSeparator() + "World", editor.show());
    }

    @Test
    void insertWithLineColumn() {
        TextEditor editor = new TextEditor();
        editor.append("Hello");
        editor.insert(1, 6, " World");

        assertEquals("Hello World", editor.show());
    }

    @Test
    void deleteRange() {
        TextEditor editor = new TextEditor();
        editor.append("abcdef");
        editor.delete(1, 2, 3);

        assertEquals("aef", editor.show());
    }

    @Test
    void replaceSupportsMultilineInsert() {
        TextEditor editor = new TextEditor();
        editor.append("alpha beta");
        editor.replace(1, 7, 4, "gamma\ndelta");

        assertEquals("alpha gamma" + System.lineSeparator() + "delta", editor.show());
    }

    @Test
    void showRangeReturnsPartialContent() {
        TextEditor editor = new TextEditor();
        editor.append("line1\nline2\nline3");

        assertEquals("line2", editor.show(2, 2));
    }

    @Test
    void invalidRangeThrowsException() {
        TextEditor editor = new TextEditor();
        assertThrows(TextEditorException.class, () -> editor.show(2, 1));
    }

    @Test
    void loadAndSaveResetsModified(@TempDir Path tempDir) throws IOException {
        TextEditor editor = new TextEditor();
        editor.append("abc");
        Path target = tempDir.resolve("doc.txt");

        editor.save(target);
        assertFalse(editor.isModified());
        String stored = Files.readString(target);
        assertEquals("abc", stored);

        editor.load(target);
        assertEquals("abc", editor.show());
        assertFalse(editor.isModified());
    }
}
