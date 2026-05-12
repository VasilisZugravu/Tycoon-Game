package com.group12.miata.util;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class GameLog {
    private static final List<Consumer<String>> listeners = new CopyOnWriteArrayList<>();

    private GameLog() { }

    public static void subscribe(Consumer<String> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public static void unsubscribe(Consumer<String> listener) {
        if (listener != null) {
            listeners.remove(listener);
        }
    }

    public static void log(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        if (listeners.isEmpty()) {
            System.out.println(message);
            return;
        }
        for (Consumer<String> listener : listeners) {
            listener.accept(message);
        }
    }
}
