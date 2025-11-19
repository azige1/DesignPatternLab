package com.lab;

import java.nio.file.Path;
import java.util.List;

/**
 * 工作区快照，记录当前打开文件列表、活动文件索引及日志状态。
 */
public record WorkspaceMemento(
        List<Path> openFiles,
        int activeFileIndex,
        boolean loggingEnabled) {
}
