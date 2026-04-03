package com.group12.miata.logic.vehicles;

//import com.group12.miata.map.TileType;
//import com.group12.miata.map.GameMap;

import java.util.Map;
import java.util.List;
import java.util.HashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class TrafficController {
    //private final GameMap map;
    private final Map<Lane, Vehicle> laneMap = new HashMap<>();
    private final List<Vehicle> vehicles = new CopyOnWriteArrayList<>();

    protected TrafficController(/*GameMap map*/) {
        //this.map = map;
    }

    // Functions on the Hashmap
    protected void addVehicle(Vehicle vehicle, Lane spawnpoint) {
        vehicles.add(vehicle);
        laneMap.put(spawnpoint, vehicle);
    }

    protected void removeVehicle(Vehicle vehicle) {
        vehicles.remove(vehicle);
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


    /*
    protected boolean isRoad(int x, int y) {
        if (!map.isRoad(x, y)) return false;
        return map.getTile(x, y).getType() == TileType.ROAD;
    }
    */

}