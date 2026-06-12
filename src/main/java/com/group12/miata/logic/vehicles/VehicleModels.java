package com.group12.miata.logic.vehicles;

import com.group12.miata.logic.transport.CargoType;

public enum VehicleModels {
    MIATA("Miata", VehicleType.CAR, CargoType.PASSNGR, 200, 1, 8900, 2),
    SEDAN("Ordinary Sedan", VehicleType.CAR, CargoType.PASSNGR, 300, 4, 15000, 3),

    CITARO("MB Citaro", VehicleType.BUS, CargoType.PASSNGR, 150, 65, 25000, 9),
    IKARUS("Ikarus 260", VehicleType.BUS, CargoType.PASSNGR, 90, 55, 15000, 7),

    FH16("VV FH16", VehicleType.TRUCK, CargoType.FREIGHT, 130, 80, 30000, 12),
    TGA("huMAN TGA", VehicleType.TRUCK, CargoType.FREIGHT, 130, 45, 20000, 9);

    private final VehicleSpecs specs;

    VehicleModels (String name, VehicleType type, CargoType cargo, int maxWear, int capacity, int price, int runningCost){
        this.specs = new VehicleSpecs(name, type, cargo, maxWear, capacity, price, runningCost);
    }

    public VehicleSpecs getSpecs(){ // For safety, no direct access
        return specs;
    }
}
