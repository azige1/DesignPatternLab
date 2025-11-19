package com.lab;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 使用逐行数据结构的文本编辑器，实现基础的编辑与持久化操作。
 */
public class TextEditor implements Editor {

    private final List<String> lines = new ArrayList<>();
    private boolean modified;

    public TextEditor() {
        this.lines.add("");
    }

    @Override
    public void append(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        ensureInitialized();
        List<String> segments = splitToSegments(text);
        int lastIndex = lines.size() - 1;
        lines.set(lastIndex, lines.get(lastIndex) + segments.get(0));
        for (int i = 1; i < segments.size(); i++) {
            lines.add(segments.get(i));
        }
        markModified();
    }

    @Override
    public void insert(int line, int col, String text) {
        Objects.requireNonNull(text, "text 不能为空");
        ensureInitialized();
        int lineIndex = toLineIndex(line);
        int columnIndex = toColumnIndex(lineIndex, col);

        if (text.isEmpty()) {
            return;
        }

        String original = lines.get(lineIndex);
        String prefix = original.substring(0, columnIndex);
        String suffix = original.substring(columnIndex);

        List<String> segments = splitToSegments(text);
        if (segments.size() == 1) {
            lines.set(lineIndex, prefix + text + suffix);
        } else {
            List<String> replacement = new ArrayList<>();
            replacement.add(prefix + segments.get(0));
            for (int i = 1; i < segments.size() - 1; i++) {
                replacement.add(segments.get(i));
            }
            replacement.add(segments.get(segments.size() - 1) + suffix);

            lines.remove(lineIndex);
            lines.addAll(lineIndex, replacement);
        }
        markModified();
    }

    @Override
    public void delete(int line, int col, int length) {
        if (length < 0) {
            throw new TextEditorException("length 不能小于 0");
        }
        ensureInitialized();
        int lineIndex = toLineIndex(line);
        int columnIndex = toColumnIndex(lineIndex, col);

        String original = lines.get(lineIndex);
        if (columnIndex + length > original.length()) {
            throw new TextEditorException("删除范围越界");
        }
        String updated = original.substring(0, columnIndex) + original.substring(columnIndex + length);
        lines.set(lineIndex, updated);
        markModified();
    }

    @Override
    public void replace(int line, int col, int length, String text) {
        Objects.requireNonNull(text, "text 不能为空");
        ensureInitialized();
        int lineIndex = toLineIndex(line);
        int columnIndex = toColumnIndex(lineIndex, col);

        String original = lines.get(lineIndex);
        if (length < 0 || columnIndex + length > original.length()) {
            throw new TextEditorException("替换范围越界");
        }

        String prefix = original.substring(0, columnIndex);
        String suffix = original.substring(columnIndex + length);
        List<String> segments = splitToSegments(text);
        if (segments.size() == 1) {
            lines.set(lineIndex, prefix + text + suffix);
        } else {
            List<String> replacement = new ArrayList<>();
            replacement.add(prefix + segments.get(0));
            for (int i = 1; i < segments.size() - 1; i++) {
                replacement.add(segments.get(i));
            }
            replacement.add(segments.get(segments.size() - 1) + suffix);

            lines.remove(lineIndex);
            lines.addAll(lineIndex, replacement);
        }
        markModified();
    }

    @Override
    public String show() {
        return String.join(System.lineSeparator(), lines);
    }

    @Override
    public String show(int startLine, int endLine) {
        if (startLine < 1 || endLine < 1 || startLine > endLine) {
            throw new TextEditorException("行区间非法");
        }
        if (lines.isEmpty()) {
            return "";
        }
        int startIndex = toLineIndex(startLine);
        int endIndex = toLineIndex(endLine);
        String separator = System.lineSeparator();
        return lines.subList(startIndex, endIndex + 1).stream()
                .collect(Collectors.joining(separator));
    }

    @Override
    public void save(Path target) throws IOException {
        Objects.requireNonNull(target, "target 不能为空");
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String content = show();
        Files.writeString(target, content, StandardCharsets.UTF_8);
        this.modified = false;
    }

    @Override
    public void load(Path source) throws IOException {
        Objects.requireNonNull(source, "source 不能为空");
        String content = Files.exists(source)
                ? Files.readString(source, StandardCharsets.UTF_8)
                : "";
        List<String> loaded = toLines(content);
        lines.clear();
        lines.addAll(loaded);
        if (lines.isEmpty()) {
            lines.add("");
        }
        this.modified = false;
    }

    public boolean isModified() {
        return modified;
    }

    TextEditorSnapshot snapshot() {
        return new TextEditorSnapshot(lines, modified);
    }

    void restore(TextEditorSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot 不能为空");
        lines.clear();
        lines.addAll(snapshot.lines);
        if (lines.isEmpty()) {
            lines.add("");
        }
        this.modified = snapshot.modified;
    }

    private void ensureInitialized() {
        if (lines.isEmpty()) {
            lines.add("");
        }
    }

    private int toLineIndex(int line) {
        if (line < 1 || line > lines.size()) {
            throw new TextEditorException("行号越界: " + line);
        }
        return line - 1;
    }

    private int toColumnIndex(int lineIndex, int col) {
        if (col < 1) {
            throw new TextEditorException("列号必须从 1 开始");
        }
        String lineValue = lines.get(lineIndex);
        if (col - 1 > lineValue.length()) {
            throw new TextEditorException("列号越界: " + col);
        }
        return col - 1;
    }

    private List<String> splitToSegments(String text) {
        return new ArrayList<>(Arrays.asList(normalizeNewlines(text).split("\n", -1)));
    }

    private String normalizeNewlines(String text) {
        return text.replace("\r\n", "\n").replace('\r', '\n');
    }

    private List<String> toLines(String text) {
        return new ArrayList<>(Arrays.asList(normalizeNewlines(text).split("\n", -1)));
    }

    private void markModified() {
        this.modified = true;
    }

    static final class TextEditorSnapshot {
        private final List<String> lines;
        private final boolean modified;

        private TextEditorSnapshot(List<String> lines, boolean modified) {
            this.lines = List.copyOf(lines);
            this.modified = modified;
        }
    }
}
