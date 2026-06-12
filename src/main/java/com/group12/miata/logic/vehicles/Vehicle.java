package com.group12.miata.logic.vehicles;

import com.group12.miata.engine.Direction;
import com.group12.miata.logic.transport.Stop;

import java.util.Queue;

public interface Vehicle {
    boolean tryMoving(long currentTick);
    void assignRoute(Queue<Stop> stops, boolean force); // Force flag to immediately start the new route. DESTRUCTIVE

    // fleetmanager
    void setCurrentLane(Lane lane);
    void idleAfterCurrentRoute();
    boolean hasPendingRoute();
    void forceIdleNow();

    void assignMaintenanceRoute(Queue<Lane> laneRoute);
    void startRepairing();
    void restoreRoute();

    int getId();
    Lane getCurrentPosition();
    Direction getDirection();
    VehicleState getState();

    String getModel();
    int getCapacity();
    VehicleType getType();
    long getAge();
    int getInitPrice();
    int getRunningCost();

    String getCarryingType();
    int getCarryingAmount();
}
