package com.lab;

/**
 * 观察者接口，用于接收工作流事件并记录日志等。
 */
public interface Observer {
    void update(String event);
}
