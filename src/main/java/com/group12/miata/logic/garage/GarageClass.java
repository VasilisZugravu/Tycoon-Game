package com.group12.miata.logic.garage;

import com.group12.miata.engine.Direction;
import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.map.GameMap;

import java.util.ArrayDeque;
import java.util.Queue;

public class GarageClass implements Garage{
    private boolean roadAccess;
    private final int x;
    private final int y;
    private final int capacity = 3; // 3 free slots per garage

    private final Direction direction;
    private final Lane entrance;
    private final GameMap map;

    private Queue<Vehicle> waitingVehicles = new ArrayDeque<>();
    private Vehicle currentVehicle;

    public GarageClass(int x, int y, Direction direction, GameMap map) {
        this.x = x;
        this.y = y;
        this.direction = direction;

        this.entrance = new Lane(x, y, direction);

        this.map = map;

        if (map.isRoad(x, y) && !map.isCrossroad(x, y)) {
            roadAccess = true;
        }
        else {
            roadAccess = false;
        }
    }

    @Override
    public boolean enqueueVehicle (Vehicle vehicle) {
        if (!roadAccess) {
            return false;
        }

        if (currentVehicle == null) {
            currentVehicle = vehicle;
        }
        else {
            waitingVehicles.offer(vehicle);
        }
        return true;
    }

    @Override
    public boolean nextVehicle () {
        if (currentVehicle == null) {
            return false;
        }

        if (waitingVehicles.isEmpty()) {
            currentVehicle = null;
        }
        else {
            currentVehicle = waitingVehicles.poll();
        }
        return true;

    }

    @Override
    public Vehicle getCurrentVehicle() {
        return currentVehicle;
    }

    @Override
    public int getX() {
        return x;
    }

    @Override
    public int getY() {
        return y;
    }

    @Override
    public Lane getEntrance (){
        return entrance;
    }

    @Override
    public boolean hasAccess (){
        if (map.isRoad(x, y) && !map.isCrossroad(x, y)) {
            roadAccess = true;
        }
        else {
            roadAccess = false;
        }
        return roadAccess;
    }
}
