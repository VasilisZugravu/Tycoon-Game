package com.group12.miata.logic.garage;

import com.group12.miata.engine.Direction;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleState;
import com.group12.miata.logic.vehicles.VehicleType;
import com.group12.miata.map.GameMap;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.Queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicGarageTest {

    @Test
    void garageQueueAndChargesWorkAsExpected() {
        GameMap map = new GameMap();
        EconManager econ = new EconManager(2_000);
        Coord coord = findGarageAccessRoad(map);

        GarageClass garage = new GarageClass(coord.x, coord.y, Direction.NORTH, map, econ);

        FakeVehicle car = new FakeVehicle(1, VehicleType.CAR, 80);
        FakeVehicle bus = new FakeVehicle(2, VehicleType.BUS, 0);

        assertTrue(garage.hasAccess());
        assertTrue(garage.enqueueVehicle(car));
        assertEquals(car, garage.getCurrentVehicle());
        assertEquals(1_918, econ.getBalance()); // 80 + age surcharge 2

        assertTrue(garage.enqueueVehicle(bus));
        assertEquals(1, garage.getWaitingVehicles().size());

        assertTrue(garage.nextVehicle());
        assertEquals(bus, garage.getCurrentVehicle());
        assertEquals(1_748, econ.getBalance()); // bus maintenance 170
    }

    private static Coord findGarageAccessRoad(GameMap map) {
        for (int x = 0; x < map.getWidth(); x++) {
            for (int y = 0; y < map.getHeight(); y++) {
                if (map.isRoad(x, y) && !map.isCrossroad(x, y)) {
                    return new Coord(x, y);
                }
            }
        }
        throw new IllegalStateException("No suitable garage access road found.");
    }

    private record Coord(int x, int y) {
    }

    private static final class FakeVehicle implements Vehicle {
        private final int id;
        private final VehicleType type;
        private final long age;

        private FakeVehicle(int id, VehicleType type, long age) {
            this.id = id;
            this.type = type;
            this.age = age;
        }

        @Override
        public boolean tryMoving(long currentTick) {
            return false;
        }

        @Override
        public void assignRoute(Queue<com.group12.miata.logic.transport.Stop> stops, boolean force) {
        }

        @Override
        public void setCurrentLane(Lane lane) {
        }

        @Override
        public void idleAfterCurrentRoute() {
        }

        @Override
        public boolean hasPendingRoute() {
            return false;
        }

        @Override
        public void forceIdleNow() {
        }

        @Override
        public void assignMaintenanceRoute(Queue<Lane> laneRoute) {
        }

        @Override
        public void startRepairing() {
        }

        @Override
        public void restoreRoute() {
        }

        @Override
        public int getId() {
            return id;
        }

        @Override
        public Lane getCurrentPosition() {
            return null;
        }

        @Override
        public Direction getDirection() {
            return Direction.NORTH;
        }

        @Override
        public VehicleState getState() {
            return VehicleState.IDLE;
        }

        @Override
        public String getModel() {
            return "fake";
        }

        @Override
        public int getCapacity() {
            return 0;
        }

        @Override
        public VehicleType getType() {
            return type;
        }

        @Override
        public long getAge() {
            return age;
        }

        @Override
        public int getInitPrice() {
            return 0;
        }

        @Override
        public String getCarryingType() {
            return "";
        }

        @Override
        public int getCarryingAmount() {
            return 0;
        }
    }
}
