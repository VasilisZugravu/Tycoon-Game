package com.group12.miata.logic.vehicles;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.map.GameMap;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicVehiclesTest {

    @Test
    void pathfinderFindsPathBetweenConnectedRoads() {
        GameMap map = new GameMap();
        Pathfinder pathfinder = new Pathfinder(map);

        // Cities 1 and 2 have their centers at y=13 (city anchor 11 + size/2 = 13)
        // so the horizontal connecting road runs along y=13 between the two cities.
        // Use coordinates outside both city footprints (city 1 ends at x=13, city 2
        // starts at x=63) so every tile on the route is ROAD (not city-driveable).
        Lane start = new Lane(15, 13, com.group12.miata.engine.Direction.EAST);
        Lane end = new Lane(60, 13, com.group12.miata.engine.Direction.WEST);

        Queue<Lane> route = pathfinder.findPath(start, end);

        assertFalse(route.isEmpty(), "Expected a route on the predefined road network.");
        Lane last = new ArrayList<>(route).get(route.size() - 1);
        assertTrue(last.x() == end.x() && last.y() == end.y());

        for (Lane lane : route) {
            assertTrue(map.isRoad(lane.x(), lane.y()),
                    "Route tile (" + lane.x() + "," + lane.y() + ") is not a road.");
        }
    }

    @Test
    void carAgingReducesSellPrice() {
        EconManager economy = new EconManager(100_000);
        GameMap map = new GameMap();
        GameEngine engine = new GameEngine(map);
        FleetManager fleet = new FleetManager(economy, map, engine);

        assertTrue(fleet.buyVehicle(VehicleModels.MIATA));
        List<Vehicle> vehicles = fleet.getAllVehicles();
        Vehicle car = vehicles.get(0);

        int initialPrice = car.getInitPrice();
        for (int tick = 1; tick <= 240; tick++) {
            car.tryMoving(tick);
        }

        car.forceIdleNow();
        int sellPrice = fleet.sellVehicle(car.getId());

        assertTrue(sellPrice > 0);
        assertTrue(sellPrice < initialPrice, "Older vehicle should sell for less than initial price.");
    }
}
