package com.group12.miata.logic.garage;

import com.group12.miata.engine.Direction;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.logic.vehicles.*;
import com.group12.miata.map.GameMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Manages garages and the fleet of vehicles on the map.
 * Integrates with Giorgos' TrafficController / Pathfinder / BaseVehicle system.
 */
public class FleetManager {

    private final GameMap             gameMap;
    private final TrafficController   trafficController;
    private final Pathfinder          pathFinder;
    private final GameEngine          engine;

    private final List<GarageImpl>    garages  = new ArrayList<>();
    private final List<BaseVehicle>   vehicles = new ArrayList<>();

    public FleetManager(GameMap gameMap, TrafficController trafficController,
                        Pathfinder pathFinder, GameEngine engine) {
        this.gameMap           = gameMap;
        this.trafficController = trafficController;
        this.pathFinder        = pathFinder;
        this.engine            = engine;
    }

    // ── Garage placement ──────────────────────────────────────────────────────

    /** Place a garage on a road tile. Returns false if tile is not a road or already has a garage. */
    public boolean placeGarage(int x, int y) {
        if (!gameMap.isRoad(x, y)) return false;
        if (isGarageAt(x, y))     return false;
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
        if (spawnDir == null) return false;  // no adjacent road — shouldn't happen

        Lane spawnLane = new Lane(garageX, garageY, spawnDir);

        BaseVehicle v = switch (specs.type()) {
            case CAR   -> new Car  (specs, gameMap, trafficController, pathFinder);
            case BUS   -> new Bus  (specs, gameMap, trafficController, pathFinder);
            case TRUCK -> new Truck(specs, gameMap, trafficController, pathFinder);
        };

        v.spawn(spawnLane);
        engine.registerTickable(v);
        vehicles.add(v);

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
        if (gameMap.isRoad(x, y - 1)) return Direction.NORTH;
        if (gameMap.isRoad(x, y + 1)) return Direction.SOUTH;
        if (gameMap.isRoad(x + 1, y)) return Direction.EAST;
        if (gameMap.isRoad(x - 1, y)) return Direction.WEST;
        return null;
    }

    // ── Query ─────────────────────────────────────────────────────────────────

    /** Returns a snapshot of all active vehicle positions for rendering. */
    public Map<Lane, Vehicle> getAllVehicles() {
        return trafficController.getAllVehs();
    }
}
