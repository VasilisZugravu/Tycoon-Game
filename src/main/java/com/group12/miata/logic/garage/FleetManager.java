package com.group12.miata.logic.garage;

import com.group12.miata.engine.Direction;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.Tickable;
import com.group12.miata.engine.VehicleTrafficControl;
import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.transport.*;
import com.group12.miata.logic.vehicles.*;
import com.group12.miata.map.GameMap;

import java.util.*;

public class FleetManager implements Fleet{
    private final GameEngine engine;
    private final Econ economy;
    private final GameMap map;
    private final TrafficController trafficController;
    private final Pathfinder pathfinder;

    // Hashmaps
    private final Map<Integer, Vehicle> allVehicles = new HashMap<>(); // All vehicles, indexed by ID
    private final Map<Lane, Garage> garageEntrances = new HashMap<>(); // faster lookup
    private final Map<Integer, Garage> vehiclesMaintained = new HashMap<>(); // In which garage is a vehicle being repaired (ID)

    public FleetManager(Econ economy, GameMap map, GameEngine engine) {
        this.engine = engine;
        this.economy = economy;
        this.map = map;
        this.trafficController = new TrafficController((VehicleTrafficControl) engine);
        this.pathfinder = new Pathfinder(map);
    }

    // Lists all available vehicles for purchase, for the UI (dealership
    public List<VehicleModels> listVehicleModels() {
        return List.of(VehicleModels.values());
    }

    public boolean buyVehicle(VehicleModels model) {
        if (model == null) {
            return false;
        }

        VehicleSpecs specs = model.getSpecs();
        if (!economy.spendBalance(specs.price())) {
            return false;
        }

        Vehicle vehicle = switch (specs.type()) {
            case CAR -> new Car(specs, map, trafficController, pathfinder, this);
            case BUS -> new Bus(specs, map, trafficController, pathfinder, this);
            case TRUCK -> new Truck(specs, map, trafficController, pathfinder, this);
        };

        allVehicles.put(vehicle.getId(), vehicle);
        engine.registerTickable((Tickable) vehicle);
        return true;
    }

    public Vehicle createVehicleForLoad(VehicleSpecs specs, int forcedId) {
        if (specs == null) {
            return null;
        }

        return switch (specs.type()) {
            case CAR -> new Car(specs, map, trafficController, pathfinder, this, forcedId);
            case BUS -> new Bus(specs, map, trafficController, pathfinder, this, forcedId);
            case TRUCK -> new Truck(specs, map, trafficController, pathfinder, this, forcedId);
        };
    }

    public List<Vehicle> getAllVehicles() {
        return List.copyOf(allVehicles.values());
    }

    public Vehicle getVehicle(int vehicleId) {
        return allVehicles.get(vehicleId);
    }

    public void clearAllVehicles() {
        for (Vehicle vehicle : allVehicles.values()) {
            engine.unregisterTickable((Tickable) vehicle);
        }
        allVehicles.clear();
    }

    public void registerVehicleDirect(Vehicle vehicle) {
        if (vehicle == null) {
            return;
        }
        allVehicles.put(vehicle.getId(), vehicle);
        engine.registerTickable((Tickable) vehicle);
    }

    public void clearGarages() {
        garageEntrances.clear();
    }

    public void clearMaintenance() {
        vehiclesMaintained.clear();
    }

    public void markVehicleMaintained(int vehicleId, Garage garage) {
        if (garage != null) {
            vehiclesMaintained.put(vehicleId, garage);
        }
    }

    public void clearTraffic() {
        trafficController.clearAll();
    }

    public void placeVehicleOnLane(Vehicle vehicle, Lane lane) {
        if (vehicle == null || lane == null) {
            return;
        }
        trafficController.addVehicle(vehicle, lane);
        vehicle.setCurrentLane(lane);
    }

    // The UI should register the garage here when a user adds one and a garage instance is created
    public boolean registerGarage(Garage garage) {
        if (garage == null) {
            return false; // An unregistered garage is an unusable garage
        }

        garageEntrances.put(garage.getEntrance(), garage);
        return true;
    }

    public boolean unregisterGarage(Lane entrance) {
        return garageEntrances.remove(entrance) != null;
    }

    public List<Garage> getAllGarages() {
        return List.copyOf(garageEntrances.values());
    }

    public boolean assignPassngrRoute(int vehicleId, List<BusStop> stops, boolean force) {
        if (stops == null) {
            return false;
        }

        List<Stop> givenStops = new ArrayList<>(stops);
        return assignRouteInternal(vehicleId, givenStops, CargoType.PASSNGR, force);
    }

    public boolean assignFreightRoute(int vehicleId, List<FreightStop> stops, boolean force) {
        if (stops == null) {
            return false;
        }

        List<Stop> givenStops = new ArrayList<>(stops);
        return assignRouteInternal(vehicleId, givenStops, CargoType.FREIGHT, force);
    }

    public boolean setVehicleIdle(int vehicleId, boolean force) {
        Vehicle vehicle = allVehicles.get(vehicleId);
        if (vehicle == null) {
            return false;
        }

        if (force) {
            trafficController.removeVehicle(vehicle);
            vehicle.forceIdleNow();
            return true;
        }

        vehicle.idleAfterCurrentRoute();
        return true;
    }

    // Called by the vehicle once it finishes its route and cleans up internally.
    public boolean vehicleGoIdle(int vehicleId) {
        Vehicle vehicle = allVehicles.get(vehicleId);
        if (vehicle == null) {
            return false;
        }

        trafficController.removeVehicle(vehicle);
        vehicle.setCurrentLane(null);

        return true;
    }

    public boolean vehicleToMaintenance(int vehicleId) {
        Vehicle vehicle = allVehicles.get(vehicleId);
        if (vehicle == null) {
            return false; // Just in case (is it really needed?)
        }

        Lane currentPosition = vehicle.getCurrentPosition();
        if (currentPosition == null) {
            return false;
        }

        Garage garage = closestGarage(currentPosition);
        if (garage == null) {
            return false; // There are no (accessible) garages
        }

        Queue<Lane> directRoute = pathfinder.findPath(currentPosition, garage.getEntrance());
        if (directRoute.isEmpty()) {
            return false;
        }

        vehiclesMaintained.put(vehicleId, garage);
        vehicle.assignMaintenanceRoute(directRoute);
        return true;
    }

    public boolean vehicleArrivedAtGarage(int vehicleId) {
        Vehicle vehicle = allVehicles.get(vehicleId);
        if (vehicle == null || !vehiclesMaintained.containsKey(vehicleId)) {
            return false;
        }

        Garage garage = vehiclesMaintained.get(vehicleId);

        if (!garage.enqueueVehicle(vehicle)) {
            return false;
        }

        trafficController.removeVehicle(vehicle);
        vehicle.setCurrentLane(null);

        if (garage.getCurrentVehicle() == vehicle) {
            vehicle.startRepairing();
        }

        return true;
    }

    // Called by the vehicle when it reaches max health while REPAIRING.
    public boolean repairCompleted(int vehicleId) {
        if (!vehiclesMaintained.containsKey(vehicleId)) {
            return false;
        }

        Vehicle released = releaseCurrentVehicle(vehiclesMaintained.get(vehicleId).getEntrance());
        return released != null;
    }

    public Vehicle releaseCurrentVehicle(Lane entranceLane) {
        Garage garage = garageEntrances.get(entranceLane);
        if (garage == null || !garage.hasAccess()) {
            return null;
        }

        Vehicle current = garage.getCurrentVehicle();
        if (current == null) {
            return null;
        }

        if (trafficController.getVehicle(garage.getEntrance()) != null) {
            return null;
        }

        trafficController.addVehicle(current, garage.getEntrance());
        current.setCurrentLane(garage.getEntrance());
        current.restoreRoute();
        vehiclesMaintained.remove(current.getId());

        garage.nextVehicle();
        Vehicle next = garage.getCurrentVehicle();
        if (next != null) {
            next.startRepairing();
        }

        return current;
    }

    public int sellVehicle(int vehicleId) {
        Vehicle vehicle = allVehicles.get(vehicleId);
        if (vehicle == null) {
            return -1; // not found
        }

        if (vehicle.getState() != VehicleState.IDLE) {
            return -1; // Cannot be sold
        }

        int initPrice = vehicle.getInitPrice();
        long age = vehicle.getAge();
        int sellPrice = calculateSellPrice(initPrice, age);

        engine.unregisterTickable((Tickable) vehicle);
        allVehicles.remove(vehicleId);
        economy.addBalance(sellPrice);

        return sellPrice; // Feedback for the UI
    }

    private int calculateSellPrice(int initPrice, long age) {
        // 600 ticks ~10 mins to reach minimum 20%
        double t = Math.min(1.0, age / 600.0);
        double ratio = Math.max(0.2, 1.0 - 0.8 * t); // 100% -> 20%
        return (int) Math.round(initPrice * ratio);
    }


    private boolean assignRouteInternal(int vehicleId, List<Stop> stops, CargoType type, boolean force) {
        Vehicle vehicle = allVehicles.get(vehicleId);

        Queue<Stop> queue = new LinkedList<>();
        for (Stop stop : stops) {
            if (stop == null || stop.getType() != type) {
                return false;
            }
            queue.add(stop);
        }

        // If idle, the vehicle gets placed on a random empty lane
        if (vehicle.getState() == VehicleState.IDLE && !spawnVehicle(vehicle)) {
            return false;
        }

        vehicle.assignRoute(queue, force);
        return true;
    }

    private boolean spawnVehicle(Vehicle vehicle) {
        Map<Lane, Vehicle> occupied = trafficController.getAllDrivingVehs();

        for (int x = 0; x < map.getWidth(); x++) {
            for (int y = 0; y < map.getHeight(); y++) {
                if (!map.isRoad(x, y) || map.isCrossroad(x, y)) {
                    continue; // Avoid crossroads
                }

                for (Direction direction : Direction.values()) {
                    Lane candidate = new Lane(x, y, direction);
                    if (!occupied.containsKey(candidate)) {
                        trafficController.addVehicle(vehicle, candidate);
                        vehicle.setCurrentLane(candidate);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private Garage closestGarage(Lane from) {
        Garage bestGarage = null;
        int bestDistance = Integer.MAX_VALUE;

        for (Garage garage : garageEntrances.values()) {
            if (!garage.hasAccess()) {
                continue;
            }

            Lane entrance = garage.getEntrance();

            int distance = Math.abs(from.x() - entrance.x()) + Math.abs(from.y() - entrance.y());
            Queue<Lane> routeToGarage = pathfinder.findPath(from, entrance);
            if (routeToGarage.isEmpty()) {
                continue;
            }

            if (distance < bestDistance) {
                bestDistance = distance;
                bestGarage = garage;
            }
        }

        return bestGarage;
    }
}
