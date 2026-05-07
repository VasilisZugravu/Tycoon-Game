package com.group12.miata.logic.transport;

public abstract class StopClass implements Stop {
    protected boolean active;
    private final int x, y;
    private final CargoType cargoType;

    public StopClass(int x, int y, CargoType cargoType) {
        this.x = x;
        this.y = y;
        this.cargoType = cargoType;

        this.active = true;
    }

    @Override
    public int getX() {
        return x;
    }

    @Override
    public int getY() {
        return y;
    }

    @Override
    public CargoType getType() {
        return cargoType;
    }

    @Override
    public boolean isActive () { return active; }

    public void setActive(boolean active) {
        this.active = active;
    }
}
