package com.group12.miata.logic.vehicles;

import java.util.Map;
import java.util.HashMap;

public class TrafficController {
    private final Map<Lane, Vehicle> laneMap = new HashMap<>();

    protected TrafficController(/*GameMap map*/) {
    }

    // Functions on the Hashmap
    protected void addVehicle(Vehicle vehicle, Lane spawnpoint) {
        laneMap.put(spawnpoint, vehicle);
    }

    protected void removeVehicle(Vehicle vehicle) {
        //laneMap.remove(vehicle.getPosition())
    }

    protected void updatePosition(Lane old, Lane updated, Vehicle vehicle) {
        laneMap.remove(old);
        laneMap.put(updated, vehicle);
    }

    protected Vehicle getVehicle(Lane lane) {
        return laneMap.get(lane);
        // null means the lane is empty
    }


}