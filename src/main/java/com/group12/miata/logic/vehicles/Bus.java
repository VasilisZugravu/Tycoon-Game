package com.group12.miata.logic.vehicles;

import com.group12.miata.logic.transport.BusStop;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.map.GameMap;

public class Bus extends BaseVehicle {
    VehicleSpecs specs;
    private int passengers = 0;

    public Bus(VehicleSpecs specs, GameMap map, TrafficController trafficController, Pathfinder pathFinder) {
        super(specs, map, trafficController, pathFinder);

        this.specs = specs;
    }

    @Override
    protected void onStop(Stop stop) {
        if (stop.getType() == CargoType.PASSNGR && stop instanceof BusStop busStop) {
            int passengerChange = busStop.busArrival(passengers, this.getCapacity());
            passengers += passengerChange;
        } else {
            // This should never happen but if it does we ignore it
        }
    }
}