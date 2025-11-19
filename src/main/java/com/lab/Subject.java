package com.lab;

/**
 * 发布者接口，负责向已注册的观察者推送事件。
 */
public interface Subject {
    void attach(Observer observer);

    void detach(Observer observer);

    void notifyObservers(String event);
}
