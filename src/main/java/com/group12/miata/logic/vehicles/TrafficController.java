package com.group12.miata.logic.vehicles;

import java.util.ArrayList;
import java.util.HashMap; // Traffic lights
import java.util.List;
import java.util.Map;

import com.group12.miata.engine.Direction;
import com.group12.miata.engine.VehicleTrafficControl;

public class TrafficController {
    private final Map<Lane, Vehicle> laneMap = new HashMap<>();
    private VehicleTrafficControl trafficLights;

    public TrafficController(VehicleTrafficControl trafficLights) {
        this.trafficLights = trafficLights;
    }

    // Functions on the Hashmap
    protected void addVehicle(Vehicle vehicle, Lane spawnpoint) {
        laneMap.put(spawnpoint, vehicle);
    }

    /** Public alias used by FleetManager to register a newly spawned vehicle. */
    public void registerVehicle(Vehicle vehicle, Lane spawnpoint) {
        laneMap.put(spawnpoint, vehicle);
    }

    protected void removeVehicle(Vehicle vehicle) {
        laneMap.remove(vehicle.getCurrentPosition());
    }

    /** Public method to remove a vehicle by its current lane. Used by FleetManager when selling. */
    public void unregisterVehicle(Lane lane) {
        laneMap.remove(lane);
    }

    protected void updatePosition(Lane old, Lane updated, Vehicle vehicle) {
        laneMap.remove(old);
        laneMap.put(updated, vehicle);
    }

    public Vehicle getVehicle(Lane lane) {
        return laneMap.get(lane);
        // null means the lane is empty
    }

    public Map<Lane, Vehicle> getAllVehs() {
        return Map.copyOf(laneMap);
    }

    protected boolean enterIntersection(Vehicle vehicle, Lane intersection) {
        int x = intersection.x();
        int y = intersection.y();

        if (trafficLights != null && trafficLights.hasTrafficLight(x, y)) {
            int state = trafficLights.getDirectionTrafficLightState(x, y, vehicle.getDirection()); // Why not bool?? Inconsistency, probably should issue
            return state == 1; // 1 green 0 red, so returning false if red to make vehicle WAIT
        }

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
        Direction direction = vehicle.getDirection();
        Vehicle rightSide = switch (direction) {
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