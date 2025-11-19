package com.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CommandInvokerTest {

    @Test
    void appendUndoRedoCycle() {
        TextEditor editor = new TextEditor();
        CommandInvoker invoker = new CommandInvoker();

        invoker.execute(new AppendCommand(editor, "Hello"));
        assertEquals("Hello", editor.show());

        invoker.undo();
        assertEquals("", editor.show());

        invoker.redo();
        assertEquals("Hello", editor.show());
    }

    @Test
    void insertAndDeleteCommandsRestoreState() {
        TextEditor editor = new TextEditor();
        CommandInvoker invoker = new CommandInvoker();

        invoker.execute(new AppendCommand(editor, "abcdef"));
        invoker.execute(new InsertCommand(editor, 1, 4, "_"));
        assertEquals("abc_def", editor.show());

        invoker.execute(new DeleteCommand(editor, 1, 4, 1));
        assertEquals("abcdef", editor.show());

        invoker.undo();
        assertEquals("abc_def", editor.show());
    }

    @Test
    void redoStackClearedAfterNewCommand() {
        TextEditor editor = new TextEditor();
        CommandInvoker invoker = new CommandInvoker();

        invoker.execute(new AppendCommand(editor, "foo"));
        invoker.undo();
        invoker.execute(new AppendCommand(editor, "bar"));

        assertFalse(invoker.canRedo());
        assertEquals("bar", editor.show());
    }

    @Test
    void replaceCommandSupportsUndo() {
        TextEditor editor = new TextEditor();
        CommandInvoker invoker = new CommandInvoker();

        invoker.execute(new AppendCommand(editor, "alpha beta"));
        invoker.execute(new ReplaceCommand(editor, 1, 7, 4, "gamma\ndelta"));

        assertEquals("alpha gamma" + System.lineSeparator() + "delta", editor.show());
        invoker.undo();
        assertEquals("alpha beta", editor.show());
    }

    @Test
    void invalidUndoRedoThrows() {
        CommandInvoker invoker = new CommandInvoker();
        assertThrows(IllegalStateException.class, invoker::undo);
        assertThrows(IllegalStateException.class, invoker::redo);
    }
}

