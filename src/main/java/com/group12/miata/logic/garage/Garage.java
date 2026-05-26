package com.group12.miata.logic.garage;
import com.group12.miata.engine.Direction;
import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;

import java.util.Queue;

public interface Garage {
    // The x,y are the building tile; the entrance lane is the adjacent road in the given direction.

    int getX();
    int getY();
    Direction getDirection();
    boolean hasAccess(); // Refresh road access

    Lane getEntrance();
    Vehicle getCurrentVehicle(); // Current vehicle being serviced
    Queue<Vehicle> getWaitingVehicles(); // Vehicles waiting for maintenance, in order of arrival

    boolean enqueueVehicle(Vehicle vehicle); // New vehicle has arrived, ONLY TO BE USED BY THE FLEET MANAGER
    boolean nextVehicle(); // The current vehicle will be released and the next one will begin maintenance
}
