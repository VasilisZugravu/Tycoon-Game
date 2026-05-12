package com.group12.miata.logic.vehicles;

import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.industries.Industry;
import com.group12.miata.logic.transport.*;
import com.group12.miata.map.GameMap;
import com.group12.miata.util.GameLog;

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

        if (fillLevel == 0 && (loaded == 0 || loaded == -1)) {
            FreightType availableMaterial = stop.offerMaterialType();
            if (availableMaterial != null && availableMaterial != freightCarrying) {
                freightCarrying = availableMaterial;
                loaded = stop.loadFreight(freightCarrying, this.getCapacity());
            }
        }

        if (loaded <= 0) {
            return;
        }

        fillLevel += loaded;
        Industry industry = stop.getAttachedIndustry();
        String source = industry != null ? industry.getType().toString() : "freight stop";
        GameLog.log("Truck #" + getId() + " picked up " + loaded + " " + freightCarrying
                + " from " + source + " at (" + stop.getX() + "," + stop.getY() + ").");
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