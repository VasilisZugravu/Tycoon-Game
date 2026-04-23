package com.group12.miata.logic.garage;

import com.group12.miata.logic.transport.FreightStop;
import com.group12.miata.logic.transport.BusStop;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.logic.vehicles.Lane;

import java.util.List;

public interface Fleet {
    List<VehicleModels> listVehicleModels(); // The whole vehicle model catalogue for the player to decide
    List<Vehicle> getAllVehicles(); // All vehicles (instances) the player owns BOTH ON AND OFF THE ROAD
    Vehicle getVehicle(int vehicleId); // Get the specific vehicle recognised by its ID

    // Buy new/sell old cars. The buy operation returns success(1)/failure(0), the sell returns the price sold
    boolean buyVehicle(VehicleModels model);
    int sellVehicle(int vehicleId);

    boolean registerGarage(Garage garage); // New garage bought; the garage instance that was created should be passed in here, so the vehicles in need of maintenance become aware
    boolean unregisterGarage(Lane entrance); // The garage was removed by the player. Its entrance is the easiest way to identify it
    List<Garage> getAllGarages();

    // force means that the vehicle abandons the current route and goes to the new one immediately
    boolean assignPassngrRoute(int vehicleId, List<BusStop> stops, boolean force);
    boolean assignFreightRoute(int vehicleId, List<FreightStop> stops, boolean force);

    boolean setVehicleIdle(int vehicleId, boolean force); // Only this will be needed in the UI, the force flag is the same as before (0 finish route then go idle, 1 abandon route and go idle)
    boolean vehicleGoIdle(int vehicleId);

    // These are NOT needed in the UI, they are for the vehicles to use
    boolean vehicleToMaintenance(int vehicleId);
    boolean vehicleArrivedAtGarage(int vehicleId);
    boolean repairCompleted(int vehicleId);
    Vehicle releaseCurrentVehicle(Lane entranceLane);
}
