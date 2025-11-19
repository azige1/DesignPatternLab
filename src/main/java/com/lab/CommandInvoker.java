package com.lab;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * 管理命令执行，以及 undo/redo 栈。
 */
public class CommandInvoker {

    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    public void execute(Command command) {
        Objects.requireNonNull(command, "command 不能为空");
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public void undo() {
        if (!canUndo()) {
            throw new IllegalStateException("没有可撤销的命令");
        }
        Command command = undoStack.pop();
        command.undo();
        redoStack.push(command);
    }

    public void redo() {
        if (!canRedo()) {
            throw new IllegalStateException("没有可重做的命令");
        }
        Command command = redoStack.pop();
        command.execute();
        undoStack.push(command);
    }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}

