package com.group12.miata.logic.transport;

import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.map.GameMap;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicTransportStopsTest {

    @Test
    void addAndRemoveBusAndFreightStops() {
        GameMap map = new GameMap();
        StopManager manager = new StopManager(new EconManager(10_000), map);

        Coord busCoord = findBusRoadCoordinate(map);
        Coord freightCoord = findFreightRoadCoordinate(map, busCoord);

        assertTrue(manager.addStop(busCoord.x, busCoord.y, CargoType.PASSNGR));
        assertTrue(manager.addStop(freightCoord.x, freightCoord.y, CargoType.FREIGHT));

        assertEquals(1, manager.getBusStopCount());
        assertEquals(1, manager.getFreightStopCount());
        assertEquals(2, manager.getTotalStopCount());

        Stop busStop = manager.getStopAt(busCoord.x, busCoord.y);
        Stop freightStop = manager.getStopAt(freightCoord.x, freightCoord.y);
        assertNotNull(busStop);
        assertNotNull(freightStop);
        assertInstanceOf(BusStop.class, busStop);
        assertInstanceOf(FreightStop.class, freightStop);

        assertFalse(manager.addStop(busCoord.x, busCoord.y, CargoType.PASSNGR));

        assertTrue(manager.removeStop(busCoord.x, busCoord.y));
        assertFalse(busStop.isActive());
        assertEquals(1, manager.getTotalStopCount());
    }

    private static Coord findBusRoadCoordinate(GameMap map) {
        for (int x = 0; x < map.getWidth(); x++) {
            for (int y = 0; y < map.getHeight(); y++) {
                if (map.isRoad(x, y) && !map.isCrossroad(x, y)) {
                    return new Coord(x, y);
                }
            }
        }
        throw new IllegalStateException("No valid bus stop road coordinate found.");
    }

    private static Coord findFreightRoadCoordinate(GameMap map, Coord avoid) {
        for (int x = 0; x < map.getWidth(); x++) {
            for (int y = 0; y < map.getHeight(); y++) {
                if ((x != avoid.x || y != avoid.y)
                        && map.isRoad(x, y)
                        && map.isValidStopPlacement(x, y)) {
                    return new Coord(x, y);
                }
            }
        }
        throw new IllegalStateException("No valid freight stop road coordinate found.");
    }

    private record Coord(int x, int y) {
    }
}
