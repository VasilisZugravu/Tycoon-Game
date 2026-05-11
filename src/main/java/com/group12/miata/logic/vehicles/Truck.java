package com.group12.miata.logic.vehicles;

import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.*;
import com.group12.miata.map.GameMap;

public class Truck extends BaseVehicle {
    private FreightType freightCarrying;
    private int fillLevel;

    public Truck(VehicleSpecs specs, GameMap map, TrafficController trafficController, Pathfinder pathFinder, FleetManager fleetManager) {
        super(specs, map, trafficController, pathFinder, fleetManager);
    }

    public Truck(VehicleSpecs specs, GameMap map, TrafficController trafficController, Pathfinder pathFinder, FleetManager fleetManager, int forcedId) {
        super(specs, map, trafficController, pathFinder, fleetManager, forcedId);
    }

    @Override
    protected void onStop(Stop stop){
        if (stop.getType() == CargoType.FREIGHT && stop instanceof FreightStop freightStop && stop.isActive()) {
            // First empty if possible
            unloadFreight(freightStop);
            loadFreight(freightStop);
        } else {
            // Stop probably removed, skip...
        }
    }

   @Override
   protected void resetCargo() {
       this.freightCarrying = null;
       this.fillLevel = 0;
   }

   @Override
   public String getCarryingType() {
        if (freightCarrying == null) {
            return "EMPTY";
        }
        return freightCarrying.toString();
   }

   @Override
   public int getCarryingAmount() {
        return fillLevel;
   }

    private void loadFreight(FreightStop stop) {
        // If not carrying anything, get the first available material from this stop
        if (freightCarrying == null) {
            FreightType availableMaterial = stop.offerMaterialType();
            if (availableMaterial != null) {
                freightCarrying = availableMaterial;
            }
        }

        int loaded = stop.loadFreight(freightCarrying, this.getCapacity() - fillLevel);

        if (loaded == 0 || (loaded == -1 && fillLevel>0)) { // City or empty industry
            return;
        }
        else if (loaded == -1 && fillLevel==0) {
            // The material we were carrying was not offered here, change to the first available
            FreightType availableMaterial = stop.offerMaterialType();
            if (availableMaterial != null) {
                freightCarrying = availableMaterial;
                loaded = stop.loadFreight(freightCarrying, this.getCapacity());
            }
        }

        fillLevel += loaded;
    }

    private void unloadFreight(FreightStop stop) {
        if (freightCarrying != null && fillLevel > 0) {
            int unloaded = stop.unloadFreight(freightCarrying, fillLevel);
            if (unloaded > 0) {
                unloaded = Math.min(unloaded, fillLevel);
                fillLevel -= unloaded;
            }
        }
    }


    @Override
    protected VehicleSnapshot.CargoSnapshot exportCargo() {
        return new VehicleSnapshot.CargoSnapshot(null, freightCarrying, fillLevel);
    }

    @Override
    protected void restoreCargo(VehicleSnapshot.CargoSnapshot cargo) {
        if (cargo == null) {
            this.freightCarrying = null;
            this.fillLevel = 0;
            return;
        }

        this.freightCarrying = cargo.freightType();
        this.fillLevel = cargo.fillLevel() == null ? 0 : Math.max(0, cargo.fillLevel());
    }
}