package com.group12.miata;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.logic.vehicles.Pathfinder;
import com.group12.miata.logic.vehicles.TrafficController;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;
import com.group12.miata.ui.SwingGameUiController;
import com.group12.miata.ui.UiBuildResult;
import com.group12.miata.ui.UiSpeed;
import com.group12.miata.ui.UiTile;
import com.group12.miata.ui.UiTileType;

/**
 * Headless wiring test — no Swing window opened.
 * Verifies that SwingGameUiController delegates correctly to the real engine/map/economy.
 */
public class WiringTest {

    static int pass = 0;
    static int fail = 0;

    public static void main(String[] args) throws InterruptedException {
        GameMap map = new GameMap();
        GameEngine engine = new GameEngine(map);
        EconManager economy = new EconManager(10_000);
        engine.setEconomy(economy);
        TrafficLightManager tlm = new TrafficLightManager(map, economy, 500);
        engine.setTrafficLightManager(tlm);
        StopManager stopManager = new StopManager(economy, map);
        
        // Initialize FleetManager
        TrafficController trafficController = new TrafficController(tlm);
        Pathfinder pathfinder = new Pathfinder(map);
        FleetManager fleetManager = new FleetManager(economy, map, trafficController, pathfinder);

        // Start the engine thread
        Thread engineThread = new Thread(engine);
        engineThread.setDaemon(true);
        engineThread.start();

        SwingGameUiController ctrl = new SwingGameUiController(engine, map, economy, tlm, stopManager, fleetManager, trafficController);

        // ── Test 1: map dimensions come from real GameMap ──────────────────
        check("Map width == 50",  ctrl.getMapWidth()  == 50);
        check("Map height == 50", ctrl.getMapHeight() == 50);

        // ── Test 2: initial funds from real EconManager ────────────────────
        check("Initial funds == 10000", ctrl.getFunds() == 10_000);

        // ── Test 3: tick counter advances with real engine ─────────────────
        int tickBefore = ctrl.getTickCount();
        Thread.sleep(1500); // engine ticks every 1000ms at NORMAL speed
        int tickAfter = ctrl.getTickCount();
        check("Tick count advances (engine is running)", tickAfter > tickBefore);

        // ── Test 4: speed label reflects real engine speed ─────────────────
        check("Speed label at NORMAL", ctrl.getSpeedLabel().contains("1x"));
        ctrl.setSpeed(UiSpeed.FAST);
        check("Speed label at FAST", ctrl.getSpeedLabel().contains("2x"));
        ctrl.setSpeed(UiSpeed.PAUSED);
        check("Speed label at PAUSE", ctrl.getSpeedLabel().contains("Paused"));
        ctrl.setSpeed(UiSpeed.NORMAL);

        // ── Test 5: setSpeed actually pauses ticking ───────────────────────
        ctrl.setSpeed(UiSpeed.PAUSED);
        int tickPausedBefore = ctrl.getTickCount();
        Thread.sleep(800);
        int tickPausedAfter = ctrl.getTickCount();
        check("Ticks stop when paused", tickPausedBefore == tickPausedAfter);
        ctrl.setSpeed(UiSpeed.NORMAL);

        // ── Test 6: road building deducts from real EconManager ────────────
        // Find an empty tile on the map
        int emptyX = -1, emptyY = -1;
        outer:
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.getTile(x, y).getType() == TileType.EMPTY) {
                    emptyX = x; emptyY = y;
                    break outer;
                }
            }
        }
        int fundsBeforeRoad = ctrl.getFunds();
        UiBuildResult roadResult = ctrl.tryBuildRoad(emptyX, emptyY);
        check("Road build returns SUCCESS on empty tile", roadResult == UiBuildResult.SUCCESS);
        check("Balance deducted $100 after road build", ctrl.getFunds() == fundsBeforeRoad - 100);
        check("Tile is now ROAD in real map", map.getTile(emptyX, emptyY).getType() == TileType.ROAD);

        // ── Test 7: building road on same tile again returns ALREADY_ROAD ──
        UiBuildResult dupResult = ctrl.tryBuildRoad(emptyX, emptyY);
        check("Duplicate road returns ERROR_ALREADY_ROAD", dupResult == UiBuildResult.ERROR_ALREADY_ROAD);
        check("Balance NOT deducted on duplicate road", ctrl.getFunds() == fundsBeforeRoad - 100);

        // ── Test 8: insufficient funds ─────────────────────────────────────
        // Drain the economy
        economy.spendBalance(economy.getBalance() - 50); // leave only $50
        UiBuildResult brokeResult = ctrl.tryBuildRoad(emptyX + 1, emptyY);
        check("Returns ERROR_INSUFFICIENT_FUNDS when broke", brokeResult == UiBuildResult.ERROR_INSUFFICIENT_FUNDS);

        // ── Test 9: getTileAt reflects real map ────────────────────────────
        economy.addBalance(10_000); // refill
        UiTile roadTile = ctrl.getTileAt(emptyX, emptyY);
        check("getTileAt returns ROAD type", roadTile.getType() == UiTileType.ROAD);

        // ── Test 10: forest extra cost comes from engine ───────────────────
        check("Forest extra cost == 200", ctrl.getForestExtraCost() == 200);

        // ── Tests 11-14: bus/freight stops ─────────────────────────────────
        check("Bus stop cost == 300",     ctrl.getBusStopCost()     == 300);
        check("Freight stop cost == 500", ctrl.getFreightStopCost() == 500);

        int fundsBeforeStop = ctrl.getFunds();
        UiBuildResult busResult = ctrl.placeBusStop(emptyX + 2, emptyY);
        check("Bus stop placed successfully", busResult == UiBuildResult.SUCCESS);
        check("Balance deducted $300 for bus stop", ctrl.getFunds() == fundsBeforeStop - 300);

        UiTile stopTile = ctrl.getTileAt(emptyX + 2, emptyY);
        check("getTileAt returns BUS_STOP after placement", stopTile.getType() == UiTileType.BUS_STOP);

        check("isBusStopAt returns true",  ctrl.isBusStopAt(emptyX + 2, emptyY));
        check("Stop count incremented",    ctrl.getBusStopCount() == 1);

        UiBuildResult freightResult = ctrl.placeFreightStop(emptyX + 3, emptyY);
        check("Freight stop placed successfully", freightResult == UiBuildResult.SUCCESS);
        check("getTileAt returns FREIGHT_STOP", ctrl.getTileAt(emptyX + 3, emptyY).getType() == UiTileType.FREIGHT_STOP);
        check("isFreightStopAt returns true", ctrl.isFreightStopAt(emptyX + 3, emptyY));
        check("Freight stop count == 1", ctrl.getFreightStopCount() == 1);

        // ── Summary ────────────────────────────────────────────────────────
        engine.stopEngine();
        System.out.println("\n============================");
        System.out.println("  PASSED: " + pass + " / " + (pass + fail));
        System.out.println("  FAILED: " + fail);
        System.out.println("============================");
        System.exit(fail > 0 ? 1 : 0);
    }

    static void check(String label, boolean condition) {
        if (condition) {
            System.out.println("  ✅ PASS: " + label);
            pass++;
        } else {
            System.out.println("  ❌ FAIL: " + label);
            fail++;
        }
    }
}
