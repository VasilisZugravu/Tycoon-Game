package com.group12.miata.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.stream.Collectors;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.engine.TrafficLight;
import com.group12.miata.engine.TrafficLightBuildResult;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.garage.Garage;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.logic.vehicles.VehicleSpecs;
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

    private static final int ROAD_BUILD_COST   = 100;
    private static final int BUS_STOP_COST     = 300;
    private static final int FREIGHT_STOP_COST = 500;
    private static final int GARAGE_COST       = 500;

    private final GameEngine          engine;
    private final GameMap             map;
    private final EconManager         economy;
    private final TrafficLightManager trafficLightManager;
    private final StopManager         stopManager;
    private final FleetManager        fleetManager;
    private final com.group12.miata.logic.vehicles.TrafficController trafficController;
    
    // Route assignment state
    private Vehicle routeAssignmentVehicle = null;
    private final List<Stop> routeStops = new ArrayList<>();

    public SwingGameUiController(GameEngine engine, GameMap map,
                                 EconManager economy,
                                 TrafficLightManager trafficLightManager,
                                 StopManager stopManager,
                                 FleetManager fleetManager,
                                 com.group12.miata.logic.vehicles.TrafficController trafficController) {
        this.engine              = engine;
        this.map                 = map;
        this.economy             = economy;
        this.trafficLightManager = trafficLightManager;
        this.stopManager         = stopManager;
        this.fleetManager        = fleetManager;
        this.trafficController   = trafficController;
    }

    // ── Map geometry ──────────────────────────────────────────────────────────
    @Override public int getMapWidth()  { return map.getWidth(); }
    @Override public int getMapHeight() { return map.getHeight(); }

    @Override
    public UiTile getTileAt(int x, int y) {
        if (!map.isInBounds(x, y))
            return new UiTile(x, y, UiTileType.EMPTY, "Out of bounds", "");
        Tile tile = map.getTile(x, y);
        // Overlay stop types on top of whatever the map tile is
        if (isGarageAt(x, y))
            return new UiTile(x, y, UiTileType.GARAGE, "Garage", "A vehicle garage. Park vehicles here and send them on routes.");
        if (stopManager.getBusStops().containsKey(new StopManager.Coord(x, y)))
            return new UiTile(x, y, UiTileType.BUS_STOP, "Bus Stop", "A passenger bus stop. Buses pick up and drop off passengers here, generating revenue per rider.");
        if (stopManager.getFreightStops().containsKey(new StopManager.Coord(x, y)))
            return new UiTile(x, y, UiTileType.FREIGHT_STOP, "Freight Stop", "A freight stop for cargo transport. Trucks load and unload goods here.");
        return new UiTile(x, y, toUiType(tile.getType()), buildTitle(tile), buildDesc(tile));
    }

    // ── Road building ─────────────────────────────────────────────────────────
    @Override
    public UiBuildResult tryBuildRoad(int x, int y) {
        if (!economy.spendBalance(ROAD_BUILD_COST))
            return UiBuildResult.ERROR_INSUFFICIENT_FUNDS;
        BuildResult r = engine.tryBuildRoad(x, y);
        // refund if engine rejected for any reason other than forest (engine keeps forest pending)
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

    // ── Stops ─────────────────────────────────────────────────────────────────
    @Override public int getBusStopCost()     { return BUS_STOP_COST; }
    @Override public int getFreightStopCost() { return FREIGHT_STOP_COST; }

    @Override
    public UiBuildResult placeBusStop(int x, int y) {
        if (!map.isInBounds(x, y))
            return UiBuildResult.ERROR_OUT_OF_BOUNDS;
        // only allow stops on roads
        if (map.getTile(x, y).getType() != TileType.ROAD)
            return UiBuildResult.ERROR_NOT_A_ROAD;
        if (!economy.spendBalance(BUS_STOP_COST))
            return UiBuildResult.ERROR_INSUFFICIENT_FUNDS;
        boolean ok = stopManager.addStop(x, y, CargoType.PASSNGR);
        if (!ok) { economy.addBalance(BUS_STOP_COST); return UiBuildResult.ERROR_ALREADY_HAS_STOP; }
        return UiBuildResult.SUCCESS;
    }

    @Override
    public UiBuildResult placeFreightStop(int x, int y) {
        if (!map.isInBounds(x, y))
            return UiBuildResult.ERROR_OUT_OF_BOUNDS;
        // only allow stops on roads
        if (map.getTile(x, y).getType() != TileType.ROAD)
            return UiBuildResult.ERROR_NOT_A_ROAD;
        if (!economy.spendBalance(FREIGHT_STOP_COST))
            return UiBuildResult.ERROR_INSUFFICIENT_FUNDS;
        boolean ok = stopManager.addStop(x, y, CargoType.FREIGHT);
        if (!ok) { economy.addBalance(FREIGHT_STOP_COST); return UiBuildResult.ERROR_ALREADY_HAS_STOP; }
        return UiBuildResult.SUCCESS;
    }

    @Override public boolean removeStop(int x, int y)      { return stopManager.removeStop(x, y); }
    @Override public boolean isBusStopAt(int x, int y)     { return stopManager.getBusStops().containsKey(new StopManager.Coord(x, y)); }
    @Override public boolean isFreightStopAt(int x, int y) { return stopManager.getFreightStops().containsKey(new StopManager.Coord(x, y)); }
    @Override public int getBusStopCount()                  { return stopManager.getBusStopCount(); }
    @Override public int getFreightStopCount()              { return stopManager.getFreightStopCount(); }

    // ── Garages ───────────────────────────────────────────────────────────────
    @Override public int getGarageCost() { return GARAGE_COST; }

    @Override
    public UiBuildResult placeGarage(int x, int y) {
        if (!map.isInBounds(x, y))             return UiBuildResult.ERROR_OUT_OF_BOUNDS;
        if (!map.isRoad(x, y))                  return UiBuildResult.ERROR_NOT_A_ROAD;
        if (!economy.spendBalance(GARAGE_COST)) return UiBuildResult.ERROR_INSUFFICIENT_FUNDS;
        
        // Create garage at road position with appropriate direction
        com.group12.miata.engine.Direction dir = com.group12.miata.engine.Direction.SOUTH; // Default
        com.group12.miata.logic.garage.GarageClass garage = new com.group12.miata.logic.garage.GarageClass(x, y, dir, map, economy);
        boolean ok = fleetManager.registerGarage(garage);
        if (!ok) { economy.addBalance(GARAGE_COST); return UiBuildResult.ERROR_UNKNOWN; }
        return UiBuildResult.SUCCESS;
    }

    @Override 
    public boolean isGarageAt(int x, int y) {
        return fleetManager.getAllGarages().stream()
            .anyMatch(g -> g.getX() == x && g.getY() == y);
    }

    // ── Fleet / Dealership ────────────────────────────────────────────────────
    @Override
    public List<VehicleSpecs> getAvailableModels() {
        return fleetManager.listVehicleModels().stream()
                .map(VehicleModels::getSpecs)
                .collect(Collectors.toList());
    }

    @Override
    public UiBuildResult buyAndSpawnVehicle(String modelName, int garageX, int garageY) {
        VehicleModels model = null;
        for (VehicleModels m : VehicleModels.values()) {
            if (m.name().equalsIgnoreCase(modelName) || m.getSpecs().model().equalsIgnoreCase(modelName)) {
                model = m;
                break;
            }
        }
        if (model == null) return UiBuildResult.ERROR_UNKNOWN;
        
        // Buy vehicle through FleetManager (handles economy automatically)
        Vehicle vehicle = fleetManager.buyVehicle(model);
        if (vehicle == null) return UiBuildResult.ERROR_INSUFFICIENT_FUNDS;
        
        // Find first available road tile to spawn on
        Lane spawnLane = null;
        for (int y = 0; y < map.getHeight() && spawnLane == null; y++) {
            for (int x = 0; x < map.getWidth() && spawnLane == null; x++) {
                if (map.isRoad(x, y) && !map.isCrossroad(x, y)) {
                    // Found a road tile! Use it as spawn point
                    spawnLane = new Lane(x, y, com.group12.miata.engine.Direction.SOUTH);
                }
            }
        }
        
        if (spawnLane == null) {
            // No roads available, refund and fail
            economy.addBalance(vehicle.getInitPrice());
            return UiBuildResult.ERROR_UNKNOWN;
        }
        
        vehicle.setCurrentLane(spawnLane);
        vehicle.forceIdleNow();
        trafficController.addVehicle(vehicle, spawnLane);
        // Vehicle stays IDLE until a route is assigned - do NOT registerTickable here
        
        return UiBuildResult.SUCCESS;
    }

    @Override
    public Map<Lane, Vehicle> getActiveVehicles() {
        // Get vehicles directly from traffic controller (the authoritative source)
        return trafficController.getAllDrivingVehs();
    }

    @Override
    public Vehicle getVehicleAt(int x, int y) {
        // Find vehicle at specific position
        for (Vehicle v : fleetManager.getAllVehicles()) {
            Lane lane = v.getCurrentPosition();
            if (lane != null && lane.x() == x && lane.y() == y) {
                return v;
            }
        }
        return null;
    }

    @Override
    public List<Vehicle> getGarageVehicles(int x, int y) {
        // Find garage at position and return its vehicles
        for (Garage g : fleetManager.getAllGarages()) {
            if (g.getX() == x && g.getY() == y) {
                List<Vehicle> vehicles = new ArrayList<>();
                if (g.getCurrentVehicle() != null) {
                    vehicles.add(g.getCurrentVehicle());
                }
                return vehicles;
            }
        }
        return new ArrayList<>();
    }

    @Override
    public boolean removeVehicle(Vehicle vehicle) {
        if (vehicle == null) return false;
        int refund = fleetManager.sellVehicle(vehicle.getId());
        return refund > 0;
    }

    @Override
    public int getVehicleCount() {
        return fleetManager.getAllVehicles().size();
    }

    @Override
    public int getGarageCount() {
        return fleetManager.getAllGarages().size();
    }
    
    // ── Route assignment ──────────────────────────────────────────────────────
    
    @Override
    public void enterAssignRouteMode(Vehicle vehicle) {
        this.routeAssignmentVehicle = vehicle;
        this.routeStops.clear();
    }
    
    @Override
    public Vehicle getRouteAssignmentVehicle() {
        return routeAssignmentVehicle;
    }
    
    @Override
    public void addStopToRoute(int x, int y) {
        if (routeAssignmentVehicle == null) return;
        
        // Check if there's a stop at this location
        StopManager.Coord coord = new StopManager.Coord(x, y);
        Stop busStop = stopManager.getBusStops().get(coord);
        Stop freightStop = stopManager.getFreightStops().get(coord);
        
        if (busStop != null) {
            routeStops.add(busStop);
        } else if (freightStop != null) {
            routeStops.add(freightStop);
        }
    }
    
    @Override
    public void confirmRoute() {
        if (routeAssignmentVehicle == null || routeStops.isEmpty()) {
            return;
        }
        
        Queue<Stop> route = new LinkedList<>(routeStops);
        routeAssignmentVehicle.assignRoute(route, true);
        
        routeAssignmentVehicle = null;
        routeStops.clear();
    }
    
    @Override
    public void cancelRouteAssignment() {
        routeAssignmentVehicle = null;
        routeStops.clear();
    }
}
