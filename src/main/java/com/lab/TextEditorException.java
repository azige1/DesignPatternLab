package com.lab;

/**
 * 自定义异常，用于处理文本编辑器的越界与非法操作。
 */
public class TextEditorException extends RuntimeException {
    public TextEditorException(String message) {
        super(message);
    }
}
