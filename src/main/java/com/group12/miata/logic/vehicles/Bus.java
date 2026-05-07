package com.group12.miata.logic.vehicles;

import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.BusStop;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.map.GameMap;

public class Bus extends BaseVehicle {
    private int passengers = 0;

    public Bus(VehicleSpecs specs, GameMap map, TrafficController trafficController, Pathfinder pathFinder, FleetManager fleetManager) {
        super(specs, map, trafficController, pathFinder, fleetManager);
    }

    @Override
    protected void onStop(Stop stop) {
        if (stop.getType() == CargoType.PASSNGR && stop instanceof BusStop busStop && stop.isActive()) {
            int passengerChange = busStop.busArrival(passengers, this.getCapacity(), this.getType());
            passengers += passengerChange;
        } else {
            // Stop probably removed, skip...
        }
    }

    @Override
    protected void resetCargo() {
        this.passengers = 0;
    }
}