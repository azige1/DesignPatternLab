package com.lab;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 简单日志观察者，将事件写入对应文件的隐藏日志中。
 */
public class Logger implements Observer {

    private static final Pattern FILE_PATTERN = Pattern.compile("file=\"([^\"]+)\"");

    private final Path defaultLogDir;

    public Logger(Path defaultLogDir) {
        Objects.requireNonNull(defaultLogDir, "defaultLogDir 不能为空");
        this.defaultLogDir = defaultLogDir.toAbsolutePath().normalize();
    }

    @Override
    public void update(String event) {
        Objects.requireNonNull(event, "event 不能为空");
        Path logFile = resolveLogFile(event);
        writeLog(logFile, formatLine(event));
    }

    private Path resolveLogFile(String event) {
        Matcher matcher = FILE_PATTERN.matcher(event);
        Path targetPath = matcher.find()
                ? Path.of(matcher.group(1))
                : defaultLogDir.resolve("workspace");
        Path parent = targetPath.getParent() != null ? targetPath.getParent() : defaultLogDir;
        String fileName = targetPath.getFileName() != null ? targetPath.getFileName().toString() : "workspace";
        String logName = "." + stripLeadingDot(fileName) + ".log";
        return parent.resolve(logName).normalize();
    }

    private String stripLeadingDot(String name) {
        return name.startsWith(".") ? name.substring(1) : name;
    }

    private String formatLine(String event) {
        return DateTimeFormatter.ISO_INSTANT.format(Instant.now()) + " " + event + System.lineSeparator();
    }

    private void writeLog(Path logFile, String line) {
        try {
            Files.createDirectories(logFile.getParent());
            Files.writeString(
                    logFile,
                    line,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new TextEditorException("写入日志失败: " + e.getMessage());
        }
    }
}

