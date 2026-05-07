package com.group12.miata.logic.transport;

import com.group12.miata.logic.economy.Econ;
import com.group12.miata.map.GameMap;

import java.util.HashMap;
import java.util.Map;

public class StopManager {

    private final Econ econ;
    private final GameMap map;
    public record Coord(int x, int y) {} // Used in hashmap

    // Storing coords here as well, when each bus stop has them and are immutable, makes sense for fast lookup i.e. by the ui
    private Map<Coord, Stop> busStops = new HashMap<>();
    private Map<Coord, Stop> freightStops = new HashMap<>();

    public StopManager(Econ econ, GameMap map) {
        this.map = map;
        this.econ = econ;
    }

    public Map<Coord, Stop> getBusStops() {
        return Map.copyOf(busStops);
    }

    public Map<Coord, Stop> getFreightStops() {
        return Map.copyOf(freightStops);
    }

    public boolean isCoordinateAvailable(int x, int y) {
        Coord coords = new Coord(x, y);
        return !busStops.containsKey(coords) && !freightStops.containsKey(coords);
    }

    public Stop getStopAt(int x, int y) {
        Coord coords = new Coord(x, y);
        if (busStops.containsKey(coords)) {
            return busStops.get(coords);
        }
        else if (freightStops.containsKey(coords)) {
            return freightStops.get(coords);
        }
        return null;
    }

    public boolean addStop(int x, int y, CargoType type) {
        Coord coords = new Coord(x, y);

        if (!busStops.containsKey(coords) && !freightStops.containsKey(coords)) {
            if (type == CargoType.FREIGHT && map.isValidStopPlacement(x, y) && map.isRoad(x, y)) {
                FreightStop newStop = new FreightStop(x, y, map);
                freightStops.put(new Coord(x, y), newStop);
                return true; // Success
            }
            else if (type == CargoType.PASSNGR && map.isRoad(x, y) && !map.isCrossroad(x, y)) {
                BusStop newStop = new BusStop(x, y, econ);
                busStops.put(new Coord(x, y), newStop);
                return true;
            }
        }

        return false; // Failure
    }

    public boolean removeStop(int x, int y) {
        Coord coords = new Coord(x, y);
        if (busStops.containsKey(coords)) {
            BusStop toRemove = (BusStop) busStops.get(coords);
            toRemove.active = false;
            busStops.remove(coords);
            return true;
        }
        else if (freightStops.containsKey(coords)) {
            FreightStop toRemove = (FreightStop) freightStops.get(coords);
            toRemove.active = false;
            freightStops.remove(coords);
            return true;
        }
        return false;
    }


    // Helper methods for the UI
    public int getBusStopCount() {
        return busStops.size();
    }

    public int getFreightStopCount() {
        return freightStops.size();
    }

    public int getTotalStopCount() {
        return busStops.size() + freightStops.size();
    }

    public void clearStops() {
        busStops.clear();
        freightStops.clear();
    }

    public void addBusStopDirect(BusStop stop) {
        if (stop == null) {
            return;
        }
        busStops.put(new Coord(stop.getX(), stop.getY()), stop);
    }

    public void addFreightStopDirect(FreightStop stop) {
        if (stop == null) {
            return;
        }
        freightStops.put(new Coord(stop.getX(), stop.getY()), stop);
    }

}
