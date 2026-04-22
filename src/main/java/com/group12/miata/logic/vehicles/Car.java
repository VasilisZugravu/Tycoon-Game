package com.group12.miata.logic.vehicles;

import com.group12.miata.map.GameMap;

public class Car extends BaseVehicle {
    public Car(VehicleSpecs specs, GameMap map, TrafficController trafficController, Pathfinder pathFinder, com.group12.miata.logic.economy.EconManager econManager) {
        super(specs, map, trafficController, pathFinder, econManager);
    }

}