package com.lab;

/**
 * 删除文本命令。
 */
public final class DeleteCommand extends AbstractEditorCommand {

    private final int line;
    private final int col;
    private final int length;

    public DeleteCommand(TextEditor editor, int line, int col, int length) {
        super(editor);
        this.line = line;
        this.col = col;
        this.length = length;
    }

    @Override
    protected void doExecute() {
        editor.delete(line, col, length);
    }
}

