package com.group12.miata.logic.garage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.group12.miata.engine.Direction;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.logic.vehicles.BaseVehicle;
import com.group12.miata.logic.vehicles.Bus;
import com.group12.miata.logic.vehicles.Car;
import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Pathfinder;
import com.group12.miata.logic.vehicles.TrafficController;
import com.group12.miata.logic.vehicles.Truck;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleSpecs;
import com.group12.miata.map.GameMap;

/**
 * Manages garages and the fleet of vehicles on the map.
 * Integrates with Giorgos' TrafficController / Pathfinder / BaseVehicle system.
 */
public class FleetManager {

    private final GameMap             gameMap;
    private final TrafficController   trafficController;
    private final Pathfinder          pathFinder;
    private final GameEngine          engine;
    private final com.group12.miata.logic.economy.EconManager econManager;

    private final List<GarageImpl>    garages  = new ArrayList<>();
    private final List<BaseVehicle>   vehicles = new ArrayList<>();

    public FleetManager(GameMap gameMap, TrafficController trafficController,
                        Pathfinder pathFinder, GameEngine engine, com.group12.miata.logic.economy.EconManager econManager) {
        this.gameMap           = gameMap;
        this.trafficController = trafficController;
        this.pathFinder        = pathFinder;
        this.engine            = engine;
        this.econManager       = econManager;
    }

    // ── Garage placement ──────────────────────────────────────────────────────

    /** Place a garage on a road tile. Returns false if tile is not a road or already has a garage. */
    public boolean placeGarage(int x, int y) {
        if (!gameMap.isRoad(x, y)) return false;
        if (isGarageAt(x, y))     return false;
        // Require at least one adjacent road so the vehicle has somewhere to go
        boolean hasNeighbour = gameMap.isRoad(x, y - 1) || gameMap.isRoad(x, y + 1)
                             || gameMap.isRoad(x + 1, y) || gameMap.isRoad(x - 1, y);
        if (!hasNeighbour) return false;
        garages.add(new GarageImpl(x, y));
        return true;
    }

    public boolean isGarageAt(int x, int y) {
        for (GarageImpl g : garages) {
            if (g.getX() == x && g.getY() == y) return true;
        }
        return false;
    }

    public List<GarageImpl> getGarages() {
        return Collections.unmodifiableList(garages);
    }

    // ── Vehicle purchase / spawn ───────────────────────────────────────────────

    /**
     * Buy and spawn a vehicle at the given garage.
     * The specs must come from DealershipImpl.buy() (which already deducted funds).
     * Returns false if the garage position is invalid or there is no road adjacent.
     */
    public boolean spawnVehicle(VehicleSpecs specs, int garageX, int garageY) {
        // Pick a spawn lane: the garage tile itself in a direction that has a road
        Direction spawnDir = pickSpawnDirection(garageX, garageY);
        Lane spawnLane = new Lane(garageX, garageY, spawnDir);

        System.out.println("[FleetManager] spawnVehicle: " + specs.model() + " at (" + garageX + "," + garageY + ") dir=" + spawnDir);

        BaseVehicle v = switch (specs.type()) {
            case CAR   -> new Car  (specs, gameMap, trafficController, pathFinder, econManager);
            case BUS   -> new Bus  (specs, gameMap, trafficController, pathFinder, econManager);
            case TRUCK -> new Truck(specs, gameMap, trafficController, pathFinder, econManager);
        };

        v.spawn(spawnLane);
        engine.registerTickable(v);
        vehicles.add(v);
        System.out.println("[FleetManager] spawned OK. Total in laneMap: " + trafficController.getAllVehs().size());

        // Attach to garage record
        for (GarageImpl g : garages) {
            if (g.getX() == garageX && g.getY() == garageY) {
                g.addVehicle(v);
                break;
            }
        }
        return true;
    }

    private Direction pickSpawnDirection(int x, int y) {
        // Prefer a direction that leads to a road neighbour so the vehicle can wander
        if (gameMap.isRoad(x, y - 1)) return Direction.NORTH;
        if (gameMap.isRoad(x, y + 1)) return Direction.SOUTH;
        if (gameMap.isRoad(x + 1, y)) return Direction.EAST;
        if (gameMap.isRoad(x - 1, y)) return Direction.WEST;
        // Garage tile itself is a road — spawn there facing east as a fallback
        return Direction.EAST;
    }

    // ── Query ─────────────────────────────────────────────────────────────────

    /** Returns a snapshot of all active vehicle positions for rendering. */
    public Map<Lane, Vehicle> getAllVehicles() {
        return trafficController.getAllVehs();
    }

    /** Find a vehicle at the given tile (any direction). */
    public BaseVehicle getVehicleAt(int x, int y) {
        Map<Lane, Vehicle> all = trafficController.getAllVehs();
        for (Map.Entry<Lane, Vehicle> entry : all.entrySet()) {
            Lane lane = entry.getKey();
            if (lane.x() == x && lane.y() == y) {
                return (BaseVehicle) entry.getValue();
            }
        }
        return null;
    }

    /** Get all vehicles owned by the garage at (x,y). */
    public List<BaseVehicle> getGarageVehicles(int x, int y) {
        for (GarageImpl g : garages) {
            if (g.getX() == x && g.getY() == y) {
                List<BaseVehicle> result = new ArrayList<>();
                for (Vehicle v : g.getVehicles()) {
                    if (v instanceof BaseVehicle) result.add((BaseVehicle) v);
                }
                return result;
            }
        }
        return Collections.emptyList();
    }

    /** Remove/sell a vehicle. Unregisters from engine and removes from garage. */
    public boolean removeVehicle(BaseVehicle vehicle) {
        if (vehicle == null) return false;
        engine.unregisterTickable(vehicle);
        vehicles.remove(vehicle);
        // Remove from TrafficController laneMap
        Map<Lane, Vehicle> all = trafficController.getAllVehs();
        Lane toRemove = null;
        for (Map.Entry<Lane, Vehicle> entry : all.entrySet()) {
            if (entry.getValue() == vehicle) {
                toRemove = entry.getKey();
                break;
            }
        }
        if (toRemove != null) {
            trafficController.unregisterVehicle(toRemove);
        }
        // Remove from garage
        for (GarageImpl g : garages) {
            g.getVehicles().remove(vehicle);
        }
        return true;
    }

    public int getVehicleCount() {
        return vehicles.size();
    }

    public int getGarageCount() {
        return garages.size();
    }
}
