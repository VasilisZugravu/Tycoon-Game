package com.group12.miata.logic.vehicles;

import com.group12.miata.engine.Tickable;
import com.group12.miata.engine.Direction;

import java.util.Queue;

public interface Vehicle {
    boolean tryMoving(long currentTick);
    void assignRoute(Queue<Lane> stops);

    int getId();
    Lane getCurrentPosition();
    Direction getDirection();
    VehicleState getState();

    String getModel();
    int getCapacity();
    VehicleType getType();
}
