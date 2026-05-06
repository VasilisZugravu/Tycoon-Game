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

        Lane start = new Lane(12, 11, com.group12.miata.engine.Direction.EAST);
        Lane end = new Lane(36, 11, com.group12.miata.engine.Direction.WEST);

        Queue<Lane> route = pathfinder.findPath(start, end);

        assertFalse(route.isEmpty(), "Expected a route on the predefined road network.");
        Lane last = new ArrayList<>(route).get(route.size() - 1);
        assertTrue(last.x() == end.x() && last.y() == end.y());

        for (Lane lane : route) {
            assertTrue(map.isRoad(lane.x(), lane.y()));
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
