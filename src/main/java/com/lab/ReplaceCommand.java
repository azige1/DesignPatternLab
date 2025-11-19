package com.lab;

import java.util.Objects;

/**
 * 替换文本命令。
 */
public final class ReplaceCommand extends AbstractEditorCommand {

    private final int line;
    private final int col;
    private final int length;
    private final String text;

    public ReplaceCommand(TextEditor editor, int line, int col, int length, String text) {
        super(editor);
        this.line = line;
        this.col = col;
        this.length = length;
        this.text = Objects.requireNonNull(text, "text 不能为空");
    }

    @Override
    protected void doExecute() {
        editor.replace(line, col, length, text);
    }
}

