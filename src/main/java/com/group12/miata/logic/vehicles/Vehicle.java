package com.group12.miata.logic.vehicles;

import com.group12.miata.engine.Tickable;

public interface Vehicle {
    boolean tryMoving(long currentTick);

}
