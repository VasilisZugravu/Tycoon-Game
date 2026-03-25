package com.group12.miata.engine;

public record TickContext(long currentTick, GameSpeed speed) {
    public TickContext {
        if (currentTick < 0) {
            throw new IllegalArgumentException("currentTick cannot be negative.");
        }
    }
}