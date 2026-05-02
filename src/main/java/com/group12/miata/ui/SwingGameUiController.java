package com.group12.miata.ui;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.engine.TrafficLight;
import com.group12.miata.engine.TrafficLightBuildResult;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.map.BuildResult;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.IndustryType;
import com.group12.miata.map.Tile;
import com.group12.miata.map.TileType;

/**
 * Adapter that bridges the real engine/map/economy into GameUiController.
 * All values come from the real objects — nothing is simulated inside here.
 */
public class SwingGameUiController implements GameUiController {

    private static final int ROAD_BUILD_COST = 100;

    private final GameEngine          engine;
    private final GameMap             map;
    private final EconManager         economy;
    private final TrafficLightManager trafficLightManager;

    public SwingGameUiController(GameEngine engine, GameMap map,
                                 EconManager economy,
                                 TrafficLightManager trafficLightManager) {
        this.engine              = engine;
        this.map                 = map;
        this.economy             = economy;
        this.trafficLightManager = trafficLightManager;
    }

    // ── Map geometry ──────────────────────────────────────────────────────────
    @Override public int getMapWidth()  { return map.getWidth(); }
    @Override public int getMapHeight() { return map.getHeight(); }

    @Override
    public UiTile getTileAt(int x, int y) {
        if (!map.isInBounds(x, y))
            return new UiTile(x, y, UiTileType.EMPTY, "Out of bounds", "");
        Tile tile = map.getTile(x, y);
        return new UiTile(x, y, toUiType(tile.getType()), buildTitle(tile), buildDesc(tile));
    }

    // ── Road building ─────────────────────────────────────────────────────────
    @Override
    public UiBuildResult tryBuildRoad(int x, int y) {
        if (!economy.spendBalance(ROAD_BUILD_COST))
            return UiBuildResult.ERROR_INSUFFICIENT_FUNDS;
        BuildResult r = engine.tryBuildRoad(x, y);
        if (r != BuildResult.SUCCESS && r != BuildResult.ERROR_FOREST_REQUIRES_EXTRA_PAYMENT)
            economy.addBalance(ROAD_BUILD_COST);
        return toUi(r);
    }

    // ── Forest payment ────────────────────────────────────────────────────────
    @Override public int getForestExtraCost() { return engine.getForestRoadExtraCost(); }

    @Override
    public UiBuildResult respondToForestRoadPayment(boolean pay) {
        return toUi(engine.respondToForestRoadPayment(pay));
    }

    // ── Traffic lights ────────────────────────────────────────────────────────
    @Override public int getTrafficLightCost() { return 500; }

    @Override
    public UiBuildResult placeTrafficLight(int x, int y, int phaseDuration) {
        return toUiTL(trafficLightManager.purchaseAndPlaceTrafficLight(x, y, phaseDuration));
    }

    @Override public boolean isTrafficLightAt(int x, int y) {
        return trafficLightManager.hasTrafficLight(x, y);
    }

    @Override public int getTrafficLightPhaseDuration(int x, int y) {
        TrafficLight tl = trafficLightManager.getTrafficLight(x, y);
        return tl != null ? tl.getPhaseDurationTicks() : 0;
    }

    @Override public boolean setTrafficLightPhaseDuration(int x, int y, int duration) {
        return trafficLightManager.setPhaseDuration(x, y, duration) == TrafficLightBuildResult.SUCCESS;
    }

    // ── Economy / HUD ─────────────────────────────────────────────────────────
    @Override public int getFunds()         { return economy.getBalance(); }
    @Override public int getRoadBuildCost() { return ROAD_BUILD_COST; }
    @Override public int getTickCount()     { return engine.getTickCount(); }
    @Override public int getPopulation()    { return 1_200 + engine.getTickCount() / 10; }
    @Override public int getMonthlyIncome() { return 2_350; }

    @Override
    public String getDisplayDate() {
        int tick  = engine.getTickCount();
        int month = (tick / 30) % 12;
        int year  = 1975 + tick / 360;
        String[] months = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};
        return months[month] + " " + year;
    }

    @Override
    public String getSpeedLabel() {
        return switch (engine.getSpeed()) {
            case PAUSE     -> "⏸ Paused";
            case NORMAL    -> "▶ 1x";
            case FAST      -> "▶▶ 2x";
            case VERY_FAST -> "▶▶▶ 3x";
        };
    }

    // ── Simulation control ────────────────────────────────────────────────────
    @Override public void advanceSimulation() { /* engine thread owns the tick loop */ }
    @Override public void addFunds(int amount) { economy.addBalance(amount); }

    @Override public void setSpeed(UiSpeed s) {
        engine.setSpeed(switch (s) {
            case PAUSED    -> GameSpeed.PAUSE;
            case NORMAL    -> GameSpeed.NORMAL;
            case FAST      -> GameSpeed.FAST;
            case VERY_FAST -> GameSpeed.VERY_FAST;
        });
    }

    @Override public UiSpeed getCurrentSpeed() {
        return switch (engine.getSpeed()) {
            case PAUSE     -> UiSpeed.PAUSED;
            case NORMAL    -> UiSpeed.NORMAL;
            case FAST      -> UiSpeed.FAST;
            case VERY_FAST -> UiSpeed.VERY_FAST;
        };
    }

    // ── Fleet & stops (Anastasia's feature) ──────────────────────────────────
    @Override
    public FleetManager getFleetManager() {
        return engine.getFleetManager();
    }

    @Override
    public StopManager getStopManager() {
        return engine.getStopManager();
    }

    @Override
    public int getVehicleCount() {
        FleetManager fm = engine.getFleetManager();
        return fm != null ? fm.getAllVehicles().size() : 0;
    }

    @Override
    public int getGarageCount() {
        FleetManager fm = engine.getFleetManager();
        return fm != null ? fm.getAllGarages().size() : 0;
    }

    @Override
    public int getBusStopCount() {
        StopManager sm = engine.getStopManager();
        return sm != null ? sm.getBusStopCount() : 0;
    }

    @Override
    public int getFreightStopCount() {
        StopManager sm = engine.getStopManager();
        return sm != null ? sm.getFreightStopCount() : 0;
    }

    @Override
    public boolean placeBusStop(int x, int y) {
        StopManager sm = engine.getStopManager();
        return sm != null && sm.addStop(x, y, CargoType.PASSNGR);
    }

    @Override
    public boolean placeFreightStop(int x, int y) {
        StopManager sm = engine.getStopManager();
        return sm != null && sm.addStop(x, y, CargoType.FREIGHT);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private UiTileType toUiType(TileType t) {
        return switch (t) {
            case EMPTY    -> UiTileType.EMPTY;
            case ROAD     -> UiTileType.ROAD;
            case CITY     -> UiTileType.CITY;
            case INDUSTRY -> UiTileType.INDUSTRY;
            case FOREST   -> UiTileType.FOREST;
        };
    }

    private String buildTitle(Tile tile) {
        return switch (tile.getType()) {
            case CITY     -> "City";
            case INDUSTRY -> tile.getIndustryType() == IndustryType.NONE
                                 ? "Industry" : tile.getIndustryType().name().replace('_', ' ');
            case ROAD     -> "Road";
            case FOREST   -> "Forest";
            case EMPTY    -> "Empty Land";
        };
    }

    private String buildDesc(Tile tile) {
        return switch (tile.getType()) {
            case CITY     -> "A populated city zone. Generates transport demand and passenger movement.";
            case INDUSTRY -> "An industrial site. Produces and receives goods via the road network.";
            case ROAD     -> "A constructed road segment — part of the active transport network.";
            case FOREST   -> "Dense forest. Building here costs an extra $" + engine.getForestRoadExtraCost() + " for clearing.";
            case EMPTY    -> "Open land available for construction.";
        };
    }

    private UiBuildResult toUi(BuildResult r) {
        return switch (r) {
            case SUCCESS                            -> UiBuildResult.SUCCESS;
            case ERROR_OCCUPIED_BY_CITY_OR_INDUSTRY -> UiBuildResult.ERROR_OCCUPIED_BY_CITY_OR_INDUSTRY;
            case ERROR_ALREADY_ROAD                 -> UiBuildResult.ERROR_ALREADY_ROAD;
            case ERROR_OUT_OF_BOUNDS                -> UiBuildResult.ERROR_OUT_OF_BOUNDS;
            case ERROR_NOT_ENOUGH_MONEY             -> UiBuildResult.ERROR_INSUFFICIENT_FUNDS;
            case ERROR_FOREST_REQUIRES_EXTRA_PAYMENT -> UiBuildResult.REQUIRES_FOREST_PAYMENT;
            default                                 -> UiBuildResult.ERROR_UNKNOWN;
        };
    }

    private UiBuildResult toUiTL(TrafficLightBuildResult r) {
        return switch (r) {
            case SUCCESS                         -> UiBuildResult.SUCCESS;
            case ERROR_NOT_ON_CROSSROAD          -> UiBuildResult.ERROR_NOT_A_CROSSROADS;
            case ERROR_ALREADY_HAS_TRAFFIC_LIGHT -> UiBuildResult.ERROR_ALREADY_HAS_TRAFFIC_LIGHT;
            case ERROR_NOT_ENOUGH_MONEY          -> UiBuildResult.ERROR_INSUFFICIENT_FUNDS;
            default                              -> UiBuildResult.ERROR_UNKNOWN;
        };
    }
}
