package com.group12.miata.logic.vehicles;

import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.BusStop;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.map.GameMap;

public class Bus extends BaseVehicle {
    private int passengers = 0;
    private int boardedAtX = -1;
    private int boardedAtY = -1;

    public Bus(VehicleSpecs specs, GameMap map, TrafficController trafficController, Pathfinder pathFinder, FleetManager fleetManager) {
        super(specs, map, trafficController, pathFinder, fleetManager);
    }

    public Bus(VehicleSpecs specs, GameMap map, TrafficController trafficController, Pathfinder pathFinder, FleetManager fleetManager, int forcedId) {
        super(specs, map, trafficController, pathFinder, fleetManager, forcedId);
    }

    @Override
    protected void onStop(Stop stop) {
        if (stop.getType() == CargoType.PASSNGR && stop instanceof BusStop busStop && stop.isActive()) {
            if (passengers > 0) {
                // Everyone rides to the next stop on the line; fare scales with distance.
                int fromX = boardedAtX >= 0 ? boardedAtX : stop.getX();
                int fromY = boardedAtY >= 0 ? boardedAtY : stop.getY();
                busStop.alightPassengers(passengers, fromX, fromY, this.getType());
                passengers = 0;
            }
            int boarded = busStop.boardPassengers(this.getCapacity());
            if (boarded > 0) {
                passengers = boarded;
                boardedAtX = stop.getX();
                boardedAtY = stop.getY();
            }
        } else {
            // Stop probably removed, skip...
        }
    }

    @Override
    protected void resetCargo() {
        this.passengers = 0;
        this.boardedAtX = -1;
        this.boardedAtY = -1;
    }

    @Override
    public String getCarryingType() { return "PASSENGERS"; }

    @Override
    public int getCarryingAmount() { return passengers; }


    @Override
    protected VehicleSnapshot.CargoSnapshot exportCargo() {
        return new VehicleSnapshot.CargoSnapshot(passengers, null, null);
    }

    @Override
    protected void restoreCargo(VehicleSnapshot.CargoSnapshot cargo) {
        if (cargo == null || cargo.passengers() == null) {
            this.passengers = 0;
        } else {
            this.passengers = Math.max(0, cargo.passengers());
        }
    }
}