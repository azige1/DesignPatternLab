package com.lab;

import java.util.Objects;

/**
 * 提供文本编辑命令的通用快照保存与恢复逻辑。
 */
abstract class AbstractEditorCommand implements Command {

    protected final TextEditor editor;
    private TextEditor.TextEditorSnapshot snapshot;
    private boolean executed;

    protected AbstractEditorCommand(TextEditor editor) {
        this.editor = Objects.requireNonNull(editor, "editor 不能为空");
    }

    @Override
    public final void execute() {
        snapshot = editor.snapshot();
        doExecute();
        executed = true;
    }

    @Override
    public final void undo() {
        if (!executed || snapshot == null) {
            throw new IllegalStateException("命令尚未执行，无法撤销");
        }
        editor.restore(snapshot);
        executed = false;
    }

    protected abstract void doExecute();
}

