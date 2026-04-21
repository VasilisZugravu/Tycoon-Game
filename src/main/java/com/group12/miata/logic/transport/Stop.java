package com.group12.miata.logic.transport;

public interface Stop {
    boolean isActive();
    int getX();
    int getY();
    CargoType getType();
}
