package com.group12.miata.logic.vehicles;

import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.List;

public class TrafficController {
    private final Map<Lane, Vehicle> laneMap = new HashMap<>();

    protected TrafficController(/*GameMap map*/) {
    }

    // Functions on the Hashmap
    protected void addVehicle(Vehicle vehicle, Lane spawnpoint) {
        laneMap.put(spawnpoint, vehicle);
    }

    protected void removeVehicle(Vehicle vehicle) {
        laneMap.remove(vehicle.getCurrentPosition());
    }

    protected void updatePosition(Lane old, Lane updated, Vehicle vehicle) {
        laneMap.remove(old);
        laneMap.put(updated, vehicle);
    }

    protected Vehicle getVehicle(Lane lane) {
        return laneMap.get(lane);
        // null means the lane is empty
    }

    protected boolean enterIntersection(Vehicle vehicle, Lane intersection) {
        int x = intersection.x();
        int y = intersection.y();

        //Vehicles waiting to enter the crossroad (intersection really)
        List<Vehicle> waitingVehs = new ArrayList<>();

        Vehicle south = getVehicle(new Lane(x, y + 1, Direction.NORTH));
        if (south != null) {waitingVehs.add(south);}

        Vehicle north = getVehicle(new Lane(x, y - 1, Direction.SOUTH));
        if (north != null) {waitingVehs.add(north);}

        Vehicle east = getVehicle(new Lane(x + 1, y, Direction.WEST));
        if (east != null) {waitingVehs.add(east);}

        Vehicle west = getVehicle(new Lane(x - 1, y, Direction.EAST));
        if (west != null) {waitingVehs.add(west);}

        if  (waitingVehs.size() <= 1) { return true; } // The only vehicle in the intersection

        // Right hand priority
        Vehicle rightSide = switch (vehicle.getDirection()) {
            case NORTH -> east;
            case SOUTH -> west;
            case EAST -> south;
            case WEST -> north;
        };

        if (rightSide != null) {
            // Breaking gridlocks based on the vehicle that has the smallest id. Unfair, but should work.
            if (waitingVehs.size() == 4) {
                boolean lowestId = true;
                for (Vehicle v : waitingVehs) {
                    if (v.getId() < vehicle.getId()) {
                        lowestId = false; // Other car has priority
                        break;
                    }
                }
                return lowestId;
            }
            return false;
        }
        else {
            return true; // No vehicle on the right, so we can go
        }
    }
}