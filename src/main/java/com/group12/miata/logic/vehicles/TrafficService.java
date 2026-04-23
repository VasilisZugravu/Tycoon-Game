package com.group12.miata.logic.vehicles;

import java.util.Map;

public interface TrafficService { // Traffic light manager instance should
    void addVehicle(Vehicle vehicle, Lane spawnpoint);
    void removeVehicle(Vehicle vehicle);
    Vehicle getVehicle(Lane lane);
    Map<Lane, Vehicle> getAllDrivingVehs(); // All vehicles currently on the streets
}
