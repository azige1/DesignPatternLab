package com.lab;

import java.util.Objects;

/**
 * 追加文本命令。
 */
public final class AppendCommand extends AbstractEditorCommand {

    private final String text;

    public AppendCommand(TextEditor editor, String text) {
        super(editor);
        this.text = Objects.requireNonNull(text, "text 不能为空");
    }

    @Override
    protected void doExecute() {
        editor.append(text);
    }
}

