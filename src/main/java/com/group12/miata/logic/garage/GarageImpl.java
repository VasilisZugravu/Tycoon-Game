package com.group12.miata.logic.garage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.group12.miata.logic.vehicles.Vehicle;

/**
 * A placed garage on the map.
 * Owns the vehicles that were bought and assigned to it.
 */
public class GarageImpl implements Garage {

    private final int x;
    private final int y;
    private final List<Vehicle> vehicles = new ArrayList<>();

    public GarageImpl(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() { return x; }
    public int getY() { return y; }

    public void addVehicle(Vehicle v) { vehicles.add(v); }

    public List<Vehicle> getVehicles() { return Collections.unmodifiableList(vehicles); }
}
