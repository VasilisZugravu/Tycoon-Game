package com.group12.miata.logic.garage;

import com.group12.miata.engine.Direction;
import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.map.GameMap;

import java.util.ArrayDeque;
import java.util.Queue;

public class GarageClass implements Garage{
    private boolean roadAccess;
    private final int x;
    private final int y;

    private final Direction direction;
    private final Lane entrance;
    private final GameMap map;
    private final Econ economy;

    private final Queue<Vehicle> waitingVehicles = new ArrayDeque<>();
    private Vehicle currentVehicle;

    public GarageClass(int x, int y, Direction direction, GameMap map, Econ economy) {
        this.x = x;
        this.y = y;
        this.direction = direction;

        this.entrance = new Lane(x, y, direction);

        this.map = map;
        this.economy = economy;

        roadAccess = map.isRoad(x, y) && !map.isCrossroad(x, y);
    }

    @Override
    public boolean enqueueVehicle (Vehicle vehicle) {
        if (!roadAccess) {
            return false;
        }

        if (currentVehicle == null) {
            currentVehicle = vehicle;
            incurCharges();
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
            incurCharges();
        }
        return true;

    }

    private void incurCharges() {
        int byType = switch (currentVehicle.getType()) {
            case CAR -> 80;
            case TRUCK -> 140;
            case BUS -> 170;
        };

        long age = currentVehicle.getAge();
        int ageSurcharge = (int) Math.min(150, age / 40); // Cap it at 150 to avoid overcharging
        int serviceCost = byType + ageSurcharge;

        economy.mandatoryCharge(serviceCost);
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
    public Direction getDirection() {
        return direction;
    }

    @Override
    public Lane getEntrance (){
        return entrance;
    }

    @Override
    public Queue<Vehicle> getWaitingVehicles() {
        return new ArrayDeque<>(waitingVehicles);
    }

    public void restoreQueue(Vehicle current, Queue<Vehicle> waiting) {
        this.currentVehicle = current;
        this.waitingVehicles.clear();
        if (waiting != null) {
            this.waitingVehicles.addAll(waiting);
        }
    }

    @Override
    public boolean hasAccess (){
        roadAccess = map.isRoad(x, y) && !map.isCrossroad(x, y);
        return roadAccess;
    }
}
