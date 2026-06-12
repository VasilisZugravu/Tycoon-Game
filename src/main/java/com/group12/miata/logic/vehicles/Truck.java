package com.group12.miata.logic.vehicles;

import com.group12.miata.logic.city.City;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.industries.Industry;
import com.group12.miata.logic.transport.*;
import com.group12.miata.map.GameMap;
import com.group12.miata.util.GameLog;

public class Truck extends BaseVehicle {
    private FreightType freightCarrying;
    private int fillLevel;
    private int pickupX = -1;
    private int pickupY = -1;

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
       this.pickupX = -1;
       this.pickupY = -1;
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
        // If we're already carrying something, top up with the same type if possible.
        // Don't dump existing cargo at this stop — we'd lose what we picked up.
        if (freightCarrying != null && fillLevel < this.getCapacity()) {
            int topup = stop.loadFreight(freightCarrying, this.getCapacity() - fillLevel);
            if (topup > 0) {
                fillLevel += topup;
                logPickup(stop, topup);
            }
            return;
        }
        if (freightCarrying != null) {
            // Already full of current cargo; nothing more to do here.
            return;
        }

        // Empty truck — pick up whatever this stop has the most of.
        FreightType offered = stop.offerMaterialType();
        if (offered == null) {
            return;
        }
        int loaded = stop.loadFreight(offered, this.getCapacity());
        if (loaded > 0) {
            freightCarrying = offered;
            fillLevel = loaded;
            pickupX = stop.getX();
            pickupY = stop.getY();
            logPickup(stop, loaded);
        }
    }

    private void unloadFreight(FreightStop stop) {
        if (freightCarrying == null || fillLevel <= 0) {
            return;
        }
        int unloaded = stop.unloadFreight(freightCarrying, fillLevel, distancePayMultiplier(stop));
        if (unloaded <= 0) {
            return;
        }
        unloaded = Math.min(unloaded, fillLevel);
        FreightType delivered = freightCarrying;
        fillLevel -= unloaded;

        Industry industry = stop.getAttachedIndustry();
        City city = stop.getAttachedCity();
        String dest;
        if (industry != null) dest = industry.getType().toString();
        else if (city != null) dest = "city " + city.getName();
        else dest = "freight stop";
        GameLog.log("Truck #" + getId() + " delivered " + unloaded + " " + delivered
                + " to " + dest + " at (" + stop.getX() + "," + stop.getY() + ").");

        // Fully empty -> ready to take whatever this (or the next) stop offers next.
        // This is what makes Lumber → Paper Mill → City supply chains work cleanly:
        // after delivering WOOD at the Paper Mill, the truck can immediately pick up
        // PAPER on the same stop, instead of needing to revisit on a later cycle.
        if (fillLevel == 0) {
            freightCarrying = null;
            pickupX = -1;
            pickupY = -1;
        }
    }

    /**
     * Longer hauls pay more (Transport Tycoon style): 1.0× at ~15 tiles,
     * scaling from a 0.6× floor for door-to-door trips up to a 2.5× cap for
     * cross-map deliveries. Unknown pickup (e.g. right after loading a save)
     * pays the base rate.
     */
    private double distancePayMultiplier(FreightStop stop) {
        if (pickupX < 0 || pickupY < 0) {
            return 1.0;
        }
        int distance = Math.abs(stop.getX() - pickupX) + Math.abs(stop.getY() - pickupY);
        return Math.max(0.6, Math.min(2.5, 0.5 + distance / 30.0));
    }

    private void logPickup(FreightStop stop, int amount) {
        Industry industry = stop.getAttachedIndustry();
        String source = industry != null ? industry.getType().toString() : "freight stop";
        GameLog.log("Truck #" + getId() + " picked up " + amount + " " + freightCarrying
                + " from " + source + " at (" + stop.getX() + "," + stop.getY() + ").");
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