package com.group12.miata.logic.transport;

import java.util.Map;

public interface StopService {
    Map<StopManager.Coord, Stop> getBusStops();
    Map<StopManager.Coord, Stop> getFreightStops();

    boolean isCoordinateAvailable(int x, int y);
    Stop getStopAt(int x, int y);
    boolean addStop(int x, int y, CargoType type);
    boolean removeStop(int x, int y);

    int getBusStopCount();
    int getFreightStopCount();
    int getTotalStopCount();
}
