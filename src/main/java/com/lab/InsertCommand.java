package com.lab;

import java.util.Objects;

/**
 * 插入文本命令。
 */
public final class InsertCommand extends AbstractEditorCommand {

    private final int line;
    private final int col;
    private final String text;

    public InsertCommand(TextEditor editor, int line, int col, String text) {
        super(editor);
        this.line = line;
        this.col = col;
        this.text = Objects.requireNonNull(text, "text 不能为空");
    }

    @Override
    protected void doExecute() {
        editor.insert(line, col, text);
    }
}

