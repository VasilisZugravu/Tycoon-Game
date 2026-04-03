package com.group12.miata.logic.vehicles;

import com.group12.miata.engine.Tickable;
import com.group12.miata.engine.TickContext;

public abstract class BaseVehicle implements Vehicle,  Tickable {
    protected long age;
    protected long wear;
    protected VehicleState state;

    private long nextTick;

    public BaseVehicle(long initialWear) {
        this.state = VehicleState.IDLE;
        this.age = 0;
        this.wear = initialWear;

    }

    @Override
    public long getNextTick() {
        return this.nextTick; //Notifies the engine when asked that it needs to run
    }

    @Override
    public void setNextTick(long nextTick) {
        this.nextTick = nextTick; //Schedules it to run again
    }

    @Override
    public void onTick(TickContext context) {
        this.age++;

    }
}
