package com.group12.miata.engine;

public interface Tickable {
    void onTick(TickContext context);

    default long getTickInterval() {
        return 1L;
    }

    long getNextTick();

    void setNextTick(long nextTick);

    default boolean isDue(long currentTick) {
        return currentTick >= getNextTick();
    }

    default void scheduleNext(long currentTick) {
        setNextTick(currentTick + Math.max(1L, getTickInterval()));
    }
}