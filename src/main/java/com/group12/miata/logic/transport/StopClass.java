package com.group12.miata.logic.transport;

public abstract class StopClass {
    private final int x, y;
    private final CargoType cargoType;

    public StopClass(int x, int y, CargoType cargoType) {
        this.x = x;
        this.y = y;
        this.cargoType = cargoType;

        // Logic to make sure stop is placed adjacent to facility
    }
}
