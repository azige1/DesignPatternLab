package com.example.app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import com.lab.AppendCommand;
import com.lab.Command;
import com.lab.DeleteCommand;
import com.lab.InsertCommand;
import com.lab.Logger;
import com.lab.ReplaceCommand;
import com.lab.TextEditor;
import com.lab.TextEditorException;
import com.lab.Workspace;

/**
 * 应用入口：负责启动 Workspace、解析用户输入并分发命令。
 */
public class App {

    private final Workspace workspace;

    private App(Workspace workspace) {
        this.workspace = workspace;
    }

    public static void main(String[] args) {
        Path root = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
        System.out.println("DesignPatternLab REPL 已启动，工作目录: " + root);
        try {
            Workspace workspace = new Workspace(root);
            workspace.attach(new Logger(root));
            App app = new App(workspace);
            app.run();
        } catch (IOException e) {
            System.err.println("初始化 Workspace 失败: " + e.getMessage());
        }
    }

    private void run() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
            while (true) {
                printPrompt();
                String line = reader.readLine();
                if (line == null) {
                    workspace.exit();
                    break;
                }
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                try {
                    if (!handleCommand(line)) {
                        break;
                    }
                } catch (TextEditorException | IllegalArgumentException e) {
                    System.err.println("指令错误: " + e.getMessage());
                } catch (IOException e) {
                    System.err.println("I/O 错误: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("读取输入时发生错误: " + e.getMessage());
        }
    }

    private void printPrompt() {
        String prefix = "(no-file)";
        try {
            Path current = workspace.getCurrentFile();
            prefix = current.getFileName() != null ? current.getFileName().toString() : current.toString();
        } catch (TextEditorException ignored) {
        }
        System.out.print(prefix + " > ");
    }

    private boolean handleCommand(String line) throws IOException {
        List<String> tokens = parseArguments(line);
        if (tokens.isEmpty()) {
            return true;
        }
        String verb = tokens.get(0).toLowerCase();
        switch (verb) {
            case "help" -> printHelp();
            case "list" -> listOpenFiles();
            case "current" -> showCurrentFile();
            case "init" -> workspace.init(resolve(tokens, 1));
            case "load" -> workspace.load(resolve(tokens, 1));
            case "close" -> workspace.close(resolve(tokens, 1));
            case "switch" -> workspace.setCurrent(resolve(tokens, 1));
            case "append" -> executeEditorCommand(new AppendCommand(workspace.getCurrentEditor(), require(tokens, 1)));
            case "insert" -> {
                int lineNumber = parseInt(tokens, 1);
                int column = parseInt(tokens, 2);
                String text = require(tokens, 3);
                executeEditorCommand(new InsertCommand(workspace.getCurrentEditor(), lineNumber, column, text));
            }
            case "delete" -> {
                int lineNumber = parseInt(tokens, 1);
                int column = parseInt(tokens, 2);
                int length = parseInt(tokens, 3);
                executeEditorCommand(new DeleteCommand(workspace.getCurrentEditor(), lineNumber, column, length));
            }
            case "replace" -> {
                int lineNumber = parseInt(tokens, 1);
                int column = parseInt(tokens, 2);
                int length = parseInt(tokens, 3);
                String text = require(tokens, 4);
                executeEditorCommand(new ReplaceCommand(workspace.getCurrentEditor(), lineNumber, column, length, text));
            }
            case "show" -> showContent(tokens);
            case "save" -> {
                if (tokens.size() > 1) {
                    Path target = resolve(tokens, 1);
                    TextEditor editor = workspace.getCurrentEditor();
                    editor.save(target);
                    System.out.println("已保存到: " + target);
                } else {
                    workspace.saveCurrent();
                    System.out.println("已保存当前文件。");
                }
            }
            case "undo" -> {
                workspace.undo();
                System.out.println("已撤销。");
            }
            case "redo" -> {
                workspace.redo();
                System.out.println("已重做。");
            }
            case "dir-tree" -> System.out.println(workspace.dirTree());
            case "log" -> {
                boolean enabled = Boolean.parseBoolean(require(tokens, 1));
                workspace.enableLogging(enabled);
                System.out.println("日志状态: " + enabled);
            }
            case "exit" -> {
                workspace.exit();
                System.out.println("再见！");
                return false;
            }
            default -> System.out.println("未知指令: " + verb + "，输入 help 查看支持的命令。");
        }
        return true;
    }

    private void executeEditorCommand(Command command) {
        workspace.executeEdit(command);
        System.out.println("命令执行完毕: " + command.getClass().getSimpleName());
    }

    private void showContent(List<String> tokens) {
        TextEditor editor = workspace.getCurrentEditor();
        if (tokens.size() == 1) {
            System.out.println(editor.show());
            return;
        }
        int start = parseInt(tokens, 1);
        int end = tokens.size() > 2 ? parseInt(tokens, 2) : start;
        System.out.println(editor.show(start, end));
    }

    private void listOpenFiles() {
        List<Path> files = workspace.getOpenFiles();
        if (files.isEmpty()) {
            System.out.println("当前没有打开的文件。");
            return;
        }
        for (int i = 0; i < files.size(); i++) {
            String marker = (workspace.getCurrentFile().equals(files.get(i))) ? "*" : " ";
            System.out.printf("%s[%d] %s%n", marker, i, files.get(i));
        }
    }

    private void showCurrentFile() {
        try {
            System.out.println("当前文件: " + workspace.getCurrentFile());
        } catch (TextEditorException e) {
            System.out.println("当前没有选中的文件。");
        }
    }

    private void printHelp() {
        System.out.println("""
                可用命令:
                  help                              显示帮助
                  init <path>                       初始化新文件
                  load <path>                       加载已有文件
                  close <path>                      关闭文件
                  switch <path>                     切换当前文件
                  list                              列出当前打开的文件
                  append "text"                     追加文本
                  insert <line> <col> "text"        在指定位置插入
                  delete <line> <col> <len>         删除指定长度
                  replace <line> <col> <len> "text" 替换指定区域
                  show [startLine [endLine]]        查看内容
                  save [path]                       保存当前文件
                  undo | redo                       撤销 / 重做
                  dir-tree                          打印目录树
                  log <true|false>                  开关日志
                  exit                              保存状态并退出
                """);
    }

    private List<String> parseArguments(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\') {
                if (i + 1 < line.length()) {
                    char next = line.charAt(i + 1);
                    if (next == '"' || next == '\\') {
                        current.append(next);
                        i++;
                        continue;
                    }
                }
                current.append(c);
                continue;
            }
            if (c == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (Character.isWhitespace(c) && !inQuotes) {
                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }
        if (inQuotes) {
            throw new IllegalArgumentException("引号未闭合: " + line);
        }
        if (current.length() > 0) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private Path resolve(List<String> tokens, int index) {
        return Paths.get(require(tokens, index));
    }

    private String require(List<String> tokens, int index) {
        if (tokens.size() <= index) {
            throw new IllegalArgumentException("缺少参数，位置: " + index);
        }
        return tokens.get(index);
    }

    private int parseInt(List<String> tokens, int index) {
        return Integer.parseInt(require(tokens, index));
    }

    static Path normalizePath(String pathArg) {
        if (pathArg == null || pathArg.isEmpty()) {
            return Paths.get("").toAbsolutePath().normalize();
        }
        return Paths.get(pathArg).toAbsolutePath().normalize();
    }
}
