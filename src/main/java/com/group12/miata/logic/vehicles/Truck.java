package com.group12.miata.logic.vehicles;

import com.group12.miata.map.GameMap;

public class Truck extends BaseVehicle {
    public Truck(VehicleSpecs specs, GameMap map, TrafficController trafficController, Pathfinder pathFinder, com.group12.miata.logic.economy.EconManager econManager) {
        super(specs, map, trafficController, pathFinder, econManager);
    }

}