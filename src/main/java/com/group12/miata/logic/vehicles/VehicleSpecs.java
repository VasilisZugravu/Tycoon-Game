package com.group12.miata.logic.vehicles;

import com.group12.miata.logic.transport.CargoType;

public record VehicleSpecs(
        String model,
        VehicleType type,
        CargoType cargoType,
        int maxWear,
        int capacity,
        int price,
        int runningCost
) {
}
