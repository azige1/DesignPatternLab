package com.lab;

import java.io.IOException;
import java.nio.file.Path;

/**
 * 文本编辑器接口，抽象基本编辑与持久化操作。
 */
public interface Editor {
    void append(String text);

    void insert(int line, int col, String text);

    void delete(int line, int col, int length);

    void replace(int line, int col, int length, String text);

    String show();

    String show(int startLine, int endLine);

    void save(Path target) throws IOException;

    void load(Path source) throws IOException;
}
