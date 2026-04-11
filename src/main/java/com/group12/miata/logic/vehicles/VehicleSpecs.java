package com.group12.miata.logic.vehicles;

public record VehicleSpecs(
        String model,
        VehicleType type,
        long maxWear,
        int capacity
) {
}
