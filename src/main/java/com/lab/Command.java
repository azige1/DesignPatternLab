package com.lab;

/**
 * 命令模式接口，负责封装可执行操作及撤销行为。
 */
public interface Command {
    void execute();

    void undo();
}
