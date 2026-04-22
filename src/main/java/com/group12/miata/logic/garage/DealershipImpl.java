package com.group12.miata.logic.garage;

import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.logic.vehicles.VehicleSpecs;

/**
 * Handles vehicle purchases using the VehicleModels catalogue.
 * Charges the economy and returns the purchased specs (caller creates the vehicle).
 */
public class DealershipImpl implements Dealership {

    private final Econ econ;

    public DealershipImpl(Econ econ) {
        this.econ = econ;
    }

    /**
     * Attempt to buy a vehicle model.
     * @param model the VehicleModels entry to purchase
     * @return the VehicleSpecs if the purchase succeeded, null if insufficient funds
     */
    public VehicleSpecs buy(VehicleModels model) {
        VehicleSpecs specs = model.getSpecs();
        if (!econ.spendBalance(specs.price())) {
            return null; // not enough money
        }
        return specs;
    }

    /** Returns all available models from the catalogue. */
    public VehicleModels[] availableModels() {
        return VehicleModels.values();
    }
}
