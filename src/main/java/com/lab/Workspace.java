package com.lab;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 工作区控制器，负责编辑器生命周期、命令转发、观察者通知以及状态持久化。
 */
public class Workspace implements Subject {

    private final Path rootDir;
    private final Path stateFile;
    private final List<Observer> observers = new CopyOnWriteArrayList<>();
    private final List<EditorSession> sessions = new ArrayList<>();
    private final CommandInvoker invoker = new CommandInvoker();

    private int currentIndex = -1;
    private boolean loggingEnabled = true;

    public Workspace(Path rootDir) throws IOException {
        Objects.requireNonNull(rootDir, "rootDir 不能为空");
        this.rootDir = rootDir.toAbsolutePath().normalize();
        this.stateFile = this.rootDir.resolve(".workspace_state");
        Files.createDirectories(this.rootDir);
        restoreState();
    }

    public TextEditor init(Path file) throws IOException {
        Path resolved = resolveFile(file);
        Files.createDirectories(resolved.getParent());
        Files.deleteIfExists(resolved);
        Files.createFile(resolved);
        TextEditor editor = new TextEditor();
        editor.save(resolved);
        addSession(editor, resolved);
        notifyEvent(resolved, "action=init");
        return editor;
    }

    public TextEditor load(Path file) throws IOException {
        Path resolved = resolveFile(file);
        Files.createDirectories(resolved.getParent());
        TextEditor editor = new TextEditor();
        editor.load(resolved);
        addSession(editor, resolved);
        notifyEvent(resolved, "action=load");
        return editor;
    }

    public void close(Path file) {
        Path resolved = resolveFile(file);
        int index = indexOf(resolved);
        if (index < 0) {
            throw new TextEditorException("文件未在工作区中: " + resolved);
        }
        sessions.remove(index);
        if (currentIndex >= sessions.size()) {
            currentIndex = sessions.size() - 1;
        }
        if (sessions.isEmpty()) {
            currentIndex = -1;
        }
        notifyEvent(resolved, "action=close");
    }

    public void setCurrent(Path file) {
        Path resolved = resolveFile(file);
        int index = indexOf(resolved);
        if (index < 0) {
            throw new TextEditorException("文件未在工作区中: " + resolved);
        }
        this.currentIndex = index;
        notifyEvent(resolved, "action=switch");
    }

    public TextEditor getCurrentEditor() {
        if (currentIndex < 0 || currentIndex >= sessions.size()) {
            throw new TextEditorException("当前没有活跃的编辑器");
        }
        return sessions.get(currentIndex).editor();
    }

    public Path getCurrentFile() {
        if (currentIndex < 0 || currentIndex >= sessions.size()) {
            throw new TextEditorException("当前没有活跃的文件");
        }
        return sessions.get(currentIndex).file();
    }

    public List<Path> getOpenFiles() {
        return sessions.stream().map(EditorSession::file).toList();
    }

    public void append(String text) {
        executeEdit(new AppendCommand(getCurrentEditor(), text));
    }

    public void insert(int line, int col, String text) {
        executeEdit(new InsertCommand(getCurrentEditor(), line, col, text));
    }

    public void delete(int line, int col, int length) {
        executeEdit(new DeleteCommand(getCurrentEditor(), line, col, length));
    }

    public void replace(int line, int col, int length, String text) {
        executeEdit(new ReplaceCommand(getCurrentEditor(), line, col, length, text));
    }

    public void executeEdit(Command command) {
        invoker.execute(command);
        notifyEvent(getCurrentFile(), "action=edit command=" + command.getClass().getSimpleName());
    }

    public void undo() {
        invoker.undo();
        notifyEvent(getCurrentFile(), "action=undo");
    }

    public void redo() {
        invoker.redo();
        notifyEvent(getCurrentFile(), "action=redo");
    }

    public void saveCurrent() throws IOException {
        TextEditor editor = getCurrentEditor();
        Path file = getCurrentFile();
        editor.save(file);
        notifyEvent(file, "action=save");
    }

    public void enableLogging(boolean enabled) {
        this.loggingEnabled = enabled;
        notifyObservers("logging=" + enabled);
    }

    public String dirTree() throws IOException {
        StringBuilder builder = new StringBuilder();
        builder.append(rootDir).append(System.lineSeparator());
        buildTree(rootDir, "", builder);
        String output = builder.toString();
        notifyObservers("action=dir-tree root=\"" + rootDir + "\"");
        return output;
    }

    public void exit() throws IOException {
        saveState();
        notifyObservers("action=exit");
    }

    @Override
    public void attach(Observer observer) {
        observers.add(Objects.requireNonNull(observer, "observer 不能为空"));
    }

    @Override
    public void detach(Observer observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(String event) {
        if (!loggingEnabled) {
            return;
        }
        for (Observer observer : observers) {
            observer.update(event);
        }
    }

    private void notifyEvent(Path file, String details) {
        if (file == null) {
            notifyObservers(details);
            return;
        }
        String event = "file=\"" + file + "\" " + details;
        notifyObservers(event);
    }

    private void addSession(TextEditor editor, Path file) {
        EditorSession existing = sessions.stream()
                .filter(session -> session.file().equals(file))
                .findFirst()
                .orElse(null);
        if (existing != null) {
            currentIndex = sessions.indexOf(existing);
            sessions.set(currentIndex, new EditorSession(editor, file));
        } else {
            sessions.add(new EditorSession(editor, file));
            currentIndex = sessions.size() - 1;
        }
    }

    private int indexOf(Path file) {
        for (int i = 0; i < sessions.size(); i++) {
            if (sessions.get(i).file().equals(file)) {
                return i;
            }
        }
        return -1;
    }

    private Path resolveFile(Path file) {
        Objects.requireNonNull(file, "file 不能为空");
        Path resolved = file.isAbsolute() ? file : rootDir.resolve(file);
        return resolved.normalize();
    }

    private void buildTree(Path directory, String indent, StringBuilder builder) throws IOException {
        List<Path> children = Files.list(directory)
                .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                .toList();
        for (int i = 0; i < children.size(); i++) {
            Path child = children.get(i);
            boolean last = (i == children.size() - 1);
            builder.append(indent)
                    .append(last ? "`-- " : "|-- ")
                    .append(child.getFileName())
                    .append(System.lineSeparator());
            if (Files.isDirectory(child)) {
                buildTree(child, indent + (last ? "    " : "|   "), builder);
            }
        }
    }

    private void saveState() throws IOException {
        List<Path> files = getOpenFiles();
        WorkspaceMemento memento = new WorkspaceMemento(files, currentIndex, loggingEnabled);
        Properties props = new Properties();
        props.setProperty("activeIndex", Integer.toString(memento.activeFileIndex()));
        props.setProperty("loggingEnabled", Boolean.toString(memento.loggingEnabled()));
        props.setProperty("fileCount", Integer.toString(memento.openFiles().size()));
        for (int i = 0; i < memento.openFiles().size(); i++) {
            props.setProperty("file." + i, memento.openFiles().get(i).toString());
        }
        Files.createDirectories(stateFile.getParent());
        try (Writer writer = Files.newBufferedWriter(stateFile, StandardCharsets.UTF_8)) {
            props.store(writer, "workspace-state");
        }
    }

    private void restoreState() throws IOException {
        if (!Files.exists(stateFile)) {
            return;
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(stateFile, StandardCharsets.UTF_8)) {
            props.load(reader);
        }
        int fileCount = Integer.parseInt(props.getProperty("fileCount", "0"));
        for (int i = 0; i < fileCount; i++) {
            String filePath = props.getProperty("file." + i);
            if (filePath == null) {
                continue;
            }
            Path path = Path.of(filePath);
            if (Files.exists(path)) {
                TextEditor editor = new TextEditor();
                editor.load(path);
                sessions.add(new EditorSession(editor, path));
            }
        }
        if (!sessions.isEmpty()) {
            this.currentIndex = Math.min(
                    Integer.parseInt(props.getProperty("activeIndex", "0")),
                    sessions.size() - 1);
        } else {
            this.currentIndex = -1;
        }
        this.loggingEnabled = Boolean.parseBoolean(props.getProperty("loggingEnabled", "true"));
        notifyObservers("action=restore count=" + sessions.size());
    }

    private record EditorSession(TextEditor editor, Path file) {}
}

