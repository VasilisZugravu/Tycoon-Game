package com.group12.miata.persistence;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.engine.TrafficLightBuildResult;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.city.CityClass;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.map.BuildResult;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Full save → load round trip through SaveService: builds a world, mutates it
 * (roads, stops, traffic light, vehicle, finances, city population), saves it,
 * loads it into a completely fresh world and verifies everything came back.
 */
class SaveServiceRoundTripTest {

    @TempDir
    Path tempDir;

    private record World(GameMap map, GameEngine engine, EconManager econ, TrafficLightManager lights) { }

    private static World newWorld() {
        GameMap map = new GameMap();
        GameEngine engine = new GameEngine(map);
        EconManager econ = new EconManager(75_000);
        engine.setEconomy(econ);
        TrafficLightManager lights = new TrafficLightManager(map, econ, 500);
        engine.setTrafficLightManager(lights);
        return new World(map, engine, econ, lights);
    }

    @Test
    void saveThenLoadRestoresFullGameState() throws Exception {
        World a = newWorld();

        // Build a road on the first empty tile.
        int roadX = -1, roadY = -1;
        outer:
        for (int x = 0; x < a.map().getWidth(); x++) {
            for (int y = 0; y < a.map().getHeight(); y++) {
                if (a.map().getTile(x, y).getType() == TileType.EMPTY) {
                    roadX = x;
                    roadY = y;
                    break outer;
                }
            }
        }
        assertNotEquals(-1, roadX, "map should have an empty tile");
        assertEquals(BuildResult.SUCCESS, a.engine().tryBuildRoad(roadX, roadY));

        // Place a bus stop on a road next to a city and a freight stop next to an industry.
        int busX = -1, busY = -1, frtX = -1, frtY = -1;
        for (int x = 0; x < a.map().getWidth(); x++) {
            for (int y = 0; y < a.map().getHeight(); y++) {
                if (!a.map().isRoad(x, y) || a.map().isCrossroad(x, y)) continue;
                if (busX < 0 && a.map().getCityAt(x, y) != null) { busX = x; busY = y; }
                if (frtX < 0 && a.map().getIndustryAt(x, y) != null
                        && a.map().isValidStopPlacement(x, y) && (x != busX || y != busY)) { frtX = x; frtY = y; }
            }
        }
        assertTrue(busX >= 0 && frtX >= 0, "expected road tiles adjacent to a city and an industry");
        assertTrue(a.engine().getStopManager().addStop(busX, busY, CargoType.PASSNGR));
        assertTrue(a.engine().getStopManager().addStop(frtX, frtY, CargoType.FREIGHT));

        // Traffic light on the first crossroad.
        int tlX = -1, tlY = -1;
        outer2:
        for (int x = 0; x < a.map().getWidth(); x++) {
            for (int y = 0; y < a.map().getHeight(); y++) {
                if (a.map().isRoad(x, y) && a.map().isCrossroad(x, y)) { tlX = x; tlY = y; break outer2; }
            }
        }
        assertNotEquals(-1, tlX, "map should have a crossroad");
        assertEquals(TrafficLightBuildResult.SUCCESS,
                a.lights().purchaseAndPlaceTrafficLight(tlX, tlY, 8));

        // A vehicle in the fleet.
        assertTrue(a.engine().getFleetManager().buyVehicle(VehicleModels.MIATA));
        Vehicle bought = a.engine().getFleetManager().getAllVehicles().get(0);

        // City population worth remembering.
        CityClass city = null;
        int cityX = -1, cityY = -1;
        outer3:
        for (int x = 0; x < a.map().getWidth(); x++) {
            for (int y = 0; y < a.map().getHeight(); y++) {
                if (a.map().getTile(x, y).getCity() instanceof CityClass c) {
                    city = c; cityX = x; cityY = y; break outer3;
                }
            }
        }
        assertNotNull(city, "engine should have created city entities");
        city.setPopulation(4321);

        // Game clock, speed and finances.
        a.engine().setTickCount(777);
        a.engine().setSpeed(GameSpeed.FAST);
        a.econ().addBalance(500);
        assertTrue(a.econ().spendBalance(200));

        int expectedBalance = a.econ().getBalance();
        long expectedIncome = a.econ().getIncomeThisYear();
        long expectedExpenses = a.econ().getExpensesThisYear();

        Path savePath = tempDir.resolve("roundtrip.json");
        SaveService.save(savePath, a.engine(), a.map(), a.econ(), a.lights(),
                List.of(new CityPlacement(cityX, cityY, "test-sprite", 0, 1)));

        // ── Load into a completely fresh world ──────────────────────────────
        World b = newWorld();
        List<CityPlacement> placements = SaveService.load(savePath, b.engine(), b.map(), b.econ(), b.lights());

        assertEquals(777, b.engine().getTickCount());
        assertEquals(GameSpeed.FAST, b.engine().getSpeed());
        assertEquals(expectedBalance, b.econ().getBalance());
        assertEquals(expectedIncome, b.econ().getIncomeThisYear());
        assertEquals(expectedExpenses, b.econ().getExpensesThisYear());

        assertEquals(TileType.ROAD, b.map().getTile(roadX, roadY).getType(), "built road must survive the load");
        assertNotNull(b.engine().getStopManager().getStopAt(busX, busY), "bus stop must survive the load");
        assertNotNull(b.engine().getStopManager().getStopAt(frtX, frtY), "freight stop must survive the load");
        assertTrue(b.lights().hasTrafficLight(tlX, tlY), "traffic light must survive the load");

        List<Vehicle> fleet = b.engine().getFleetManager().getAllVehicles();
        assertEquals(1, fleet.size(), "fleet must survive the load");
        assertEquals(bought.getId(), fleet.get(0).getId());
        assertEquals(bought.getModel(), fleet.get(0).getModel());

        assertEquals(4321, b.map().getTile(cityX, cityY).getCity().getPopulation(),
                "city population must survive the load");

        assertEquals(1, placements.size(), "manual sprite placements must survive the load");
        assertEquals("test-sprite", placements.get(0).sprite());
    }

    @Test
    void loadingOldSaveWithoutNewFieldsStillWorks() throws Exception {
        // Saves written before cities/finances were added have no such fields;
        // loading must not throw and must fall back to fresh defaults.
        World a = newWorld();
        Path savePath = tempDir.resolve("legacy.json");
        SaveService.save(savePath, a.engine(), a.map(), a.econ(), a.lights());

        String json = java.nio.file.Files.readString(savePath);
        com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
        obj.remove("cities");
        obj.remove("finances");
        java.nio.file.Files.writeString(savePath, obj.toString());

        World b = newWorld();
        assertDoesNotThrow(() -> SaveService.load(savePath, b.engine(), b.map(), b.econ(), b.lights()));
        assertEquals(0, b.econ().getIncomeThisYear());
    }
}
