package com.group12.miata.logic.garage;

import com.group12.miata.logic.transport.FreightStop;
import com.group12.miata.logic.transport.BusStop;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.logic.vehicles.Lane;

import java.util.List;

public interface Fleet {
    List<VehicleModels> listVehicleModels();
    List<Vehicle> getAllVehicles();
    Vehicle getVehicle(int vehicleId);

    Vehicle buyVehicle(VehicleModels model);
    int sellVehicle(int vehicleId);

    boolean registerGarage(Garage garage);
    boolean unregisterGarage(Lane entrance);
    List<Garage> getAllGarages();

    // force means that the vehicle abandons the current route and goes to the new one immediately
    boolean assignPassngrRoute(int vehicleId, List<BusStop> stops, boolean force);
    boolean assignFreightRoute(int vehicleId, List<FreightStop> stops, boolean force);

    boolean setVehicleIdle(int vehicleId, boolean force);
    boolean vehicleGoIdle(int vehicleId);

    boolean vehicleToMaintenance(int vehicleId);
    boolean vehicleArrivedAtGarage(int vehicleId);
    boolean repairCompleted(int vehicleId);
    Vehicle releaseCurrentVehicle(Lane entranceLane);
}
