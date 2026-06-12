package com.group12.miata.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.engine.TrafficLight;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.garage.Garage;
import com.group12.miata.logic.garage.GarageClass;
import com.group12.miata.logic.industries.IndustryClass;
import com.group12.miata.logic.transport.BusStop;
import com.group12.miata.logic.transport.FreightStop;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.logic.transport.StopClass;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.logic.vehicles.BaseVehicle;
import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.logic.vehicles.VehicleSnapshot;
import com.group12.miata.logic.vehicles.VehicleSpecs;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.Tile;
import com.group12.miata.map.TileType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public final class SaveService {
    private static final int SAVE_VERSION = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private SaveService() { }

    public static void save(Path path, GameEngine engine, GameMap map, EconManager economy, TrafficLightManager trafficLightManager) throws IOException {
        save(path, engine, map, economy, trafficLightManager, List.of());
    }

    public static void save(Path path, GameEngine engine, GameMap map, EconManager economy, TrafficLightManager trafficLightManager, List<CityPlacement> cityPlacements) throws IOException {
        GameState state = capture(engine, map, economy, trafficLightManager, cityPlacements);
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        Files.writeString(path, GSON.toJson(state));
    }

    public static java.util.List<CityPlacement> load(Path path, GameEngine engine, GameMap map, EconManager economy, TrafficLightManager trafficLightManager) throws IOException {
        String json = Files.readString(path);
        GameState state = GSON.fromJson(json, GameState.class);
        if (state == null) {
            throw new IllegalStateException("Save file is empty or invalid.");
        }
        apply(state, engine, map, economy, trafficLightManager);
        return state.cityPlacements() == null ? List.of() : state.cityPlacements();
    }

    private static GameState capture(GameEngine engine, GameMap map, EconManager economy, TrafficLightManager trafficLightManager, List<CityPlacement> cityPlacements) {
        List<GameState.TileState> tiles = new ArrayList<>();
        for (int x = 0; x < map.getWidth(); x++) {
            for (int y = 0; y < map.getHeight(); y++) {
                Tile tile = map.getTile(x, y);
                tiles.add(new GameState.TileState(
                        x,
                        y,
                        tile.getType(),
                        tile.getIndustryType(),
                        tile.isCityDriveable()
                ));
            }
        }

        StopManager stopManager = engine.getStopManager();
        List<GameState.StopState> busStops = new ArrayList<>();
        List<GameState.StopState> freightStops = new ArrayList<>();
        if (stopManager != null) {
            for (Stop stop : stopManager.getBusStops().values()) {
                busStops.add(new GameState.StopState(stop.getX(), stop.getY(), stop.getType(), stop.isActive()));
            }
            for (Stop stop : stopManager.getFreightStops().values()) {
                freightStops.add(new GameState.StopState(stop.getX(), stop.getY(), stop.getType(), stop.isActive()));
            }
        }

        List<GameState.TrafficLightState> trafficLights = new ArrayList<>();
        if (trafficLightManager != null) {
            for (TrafficLight light : trafficLightManager.getAllTrafficLights()) {
                trafficLights.add(new GameState.TrafficLightState(
                        light.getX(),
                        light.getY(),
                        light.getPhaseDurationTicks(),
                        light.getTicksUntilSwitch(),
                        light.getCurrentPhase()
                ));
            }
        }

        FleetManager fleetManager = engine.getFleetManager();
        List<GameState.GarageState> garages = new ArrayList<>();
        List<VehicleSnapshot> vehicles = new ArrayList<>();
        if (fleetManager != null) {
            for (Garage garage : fleetManager.getAllGarages()) {
                Integer currentId = garage.getCurrentVehicle() == null ? null : garage.getCurrentVehicle().getId();
                List<Integer> waiting = new ArrayList<>();
                for (Vehicle v : garage.getWaitingVehicles()) {
                    waiting.add(v.getId());
                }
                garages.add(new GameState.GarageState(garage.getX(), garage.getY(), garage.getDirection(), currentId, waiting));
            }

            for (Vehicle v : fleetManager.getAllVehicles()) {
                if (v instanceof BaseVehicle base) {
                    vehicles.add(base.toSnapshot());
                }
            }
        }

        List<GameState.IndustryState> industries = collectIndustryStates(map);
        List<GameState.CityState> cities = collectCityStates(map);
        GameState.FinanceState finances = new GameState.FinanceState(
                economy.getIncomeThisYear(),
                economy.getExpensesThisYear(),
                economy.getIncomeLastYear(),
                economy.getExpensesLastYear());

        return new GameState(
                SAVE_VERSION,
                engine.getTickCount(),
                engine.getSpeed(),
                engine.getPendingForestX(),
                engine.getPendingForestY(),
                economy.getBalance(),
                economy.getLoanBalance(),
                new GameState.MapState(map.getWidth(), map.getHeight(), tiles),
                busStops,
                freightStops,
                trafficLights,
                garages,
                vehicles,
                industries,
                cityPlacements,
                cities,
                finances
        );
    }

    private static void apply(GameState state, GameEngine engine, GameMap map, EconManager economy, TrafficLightManager trafficLightManager) {
        if (state == null) {
            throw new IllegalStateException("Save file is empty or invalid.");
        }

        if (state.version() != SAVE_VERSION) {
            throw new IllegalStateException("Unsupported save version: " + state.version());
        }

        if (state.map() == null) {
            throw new IllegalStateException("Save file missing map data.");
        }

        List<GameState.TileState> tiles = state.map().tiles();
        if (tiles == null) {
            throw new IllegalStateException("Save file missing map tiles.");
        }

        int expectedTiles = state.map().width() * state.map().height();
        if (tiles.size() != expectedTiles) {
            throw new IllegalStateException("Save map tile count mismatch (expected " + expectedTiles + ", got " + tiles.size() + ").");
        }

        if (state.map().width() != map.getWidth() || state.map().height() != map.getHeight()) {
            throw new IllegalStateException("Save map size does not match current map.");
        }

        engine.setTickCount(state.tickCount());
        engine.setPendingForestPayment(state.pendingForestX(), state.pendingForestY());
        economy.setBalance(state.economyBalance());
        economy.setLoanBalance(state.loanBalance());

        for (GameState.TileState tileState : tiles) {
            Tile tile = map.getTile(tileState.x(), tileState.y());
            tile.setType(tileState.type());
            tile.setIndustryType(tileState.industryType());
            tile.setCityDriveable(tileState.cityDriveable());
        }

        engine.clearTickables();
        engine.setTrafficLightManager(trafficLightManager);
        engine.rebuildEntitiesFromMap();

        applyIndustryStates(map, state.industries());
        applyCityStates(map, state.cities());

        // Restore the yearly P&L so the finance panel matches the loaded game
        // (old saves have no finance block — start the year fresh).
        GameState.FinanceState finances = state.finances();
        if (finances != null) {
            economy.restoreFinances(finances.incomeThisYear(), finances.expensesThisYear(),
                    finances.incomeLastYear(), finances.expensesLastYear());
        } else {
            economy.restoreFinances(0, 0, 0, 0);
        }

        StopManager stopManager = engine.getStopManager();
        if (stopManager != null) {
            stopManager.clearStops();
            List<GameState.StopState> busStops = state.busStops() == null ? List.of() : state.busStops();
            for (GameState.StopState stop : busStops) {
                BusStop busStop = new BusStop(stop.x(), stop.y(), economy, map.getCityAt(stop.x(), stop.y()));
                if (busStop instanceof StopClass sc) {
                    sc.setActive(stop.active());
                }
                stopManager.addBusStopDirect(busStop);
            }
            List<GameState.StopState> freightStops = state.freightStops() == null ? List.of() : state.freightStops();
            for (GameState.StopState stop : freightStops) {
                FreightStop freightStop = new FreightStop(stop.x(), stop.y(), map);
                if (freightStop instanceof StopClass sc) {
                    sc.setActive(stop.active());
                }
                stopManager.addFreightStopDirect(freightStop);
            }
        }

        if (trafficLightManager != null) {
            trafficLightManager.clearTrafficLights();
            List<GameState.TrafficLightState> trafficLights = state.trafficLights() == null ? List.of() : state.trafficLights();
            for (GameState.TrafficLightState light : trafficLights) {
                TrafficLight restored = new TrafficLight(
                        light.x(),
                        light.y(),
                        light.phaseDurationTicks(),
                        light.ticksUntilSwitch(),
                        light.phase()
                );
                trafficLightManager.addTrafficLight(restored);
            }
        }

        FleetManager fleetManager = engine.getFleetManager();
        if (fleetManager != null) {
            fleetManager.clearTraffic();
            fleetManager.clearMaintenance();
            fleetManager.clearAllVehicles();
            fleetManager.clearGarages();

            Map<String, Garage> garageIndex = new HashMap<>();
            List<GameState.GarageState> garages = state.garages() == null ? List.of() : state.garages();
            for (GameState.GarageState gs : garages) {
                GarageClass garage = new GarageClass(gs.x(), gs.y(), gs.direction(), map, economy);
                fleetManager.registerGarage(garage);
                garageIndex.put(garageKey(gs.x(), gs.y(), gs.direction().name()), garage);
            }

            Map<Integer, Vehicle> vehicleIndex = new HashMap<>();
            List<VehicleSnapshot> vehicles = state.vehicles() == null ? List.of() : state.vehicles();
            for (VehicleSnapshot snapshot : vehicles) {
                VehicleModels model = resolveModel(snapshot);
                VehicleSpecs specs = model == null ? null : model.getSpecs();
                Vehicle vehicle = fleetManager.createVehicleForLoad(specs, snapshot.id());
                if (vehicle instanceof BaseVehicle base) {
                    base.restoreSnapshot(snapshot, stopManager);
                }

                if (vehicle != null) {
                    fleetManager.registerVehicleDirect(vehicle);
                    vehicleIndex.put(vehicle.getId(), vehicle);
                }
            }

            for (Vehicle vehicle : vehicleIndex.values()) {
                Lane lane = vehicle.getCurrentPosition();
                if (lane != null) {
                    fleetManager.placeVehicleOnLane(vehicle, lane);
                }
            }

            for (GameState.GarageState gs : garages) {
                Garage garage = garageIndex.get(garageKey(gs.x(), gs.y(), gs.direction().name()));
                if (garage instanceof GarageClass garageClass) {
                    Vehicle current = gs.currentVehicleId() == null ? null : vehicleIndex.get(gs.currentVehicleId());
                    Queue<Vehicle> waiting = new ArrayDeque<>();
                    if (gs.waitingVehicleIds() != null) {
                        for (Integer id : gs.waitingVehicleIds()) {
                            Vehicle v = vehicleIndex.get(id);
                            if (v != null) {
                                waiting.offer(v);
                            }
                        }
                    }

                    garageClass.restoreQueue(current, waiting);
                    if (current != null) {
                        fleetManager.markVehicleMaintained(current.getId(), garageClass);
                    }
                    for (Vehicle v : waiting) {
                        fleetManager.markVehicleMaintained(v.getId(), garageClass);
                    }
                }
            }
        }

        GameSpeed speed = state.speed() == null ? GameSpeed.NORMAL : state.speed();
        engine.setSpeed(speed);
    }

    /**
     * Records each city's population, keyed by the top-left (min x, min y) tile
     * of its contiguous region — the same flood-fill the engine uses to create
     * the city entities, so anchors match across save and load.
     */
    private static List<GameState.CityState> collectCityStates(GameMap map) {
        List<GameState.CityState> cities = new ArrayList<>();
        forEachCityRegion(map, (anchorX, anchorY, tile) -> {
            if (tile.getCity() != null) {
                cities.add(new GameState.CityState(anchorX, anchorY, tile.getCity().getPopulation()));
            }
        });
        return cities;
    }

    private static void applyCityStates(GameMap map, List<GameState.CityState> states) {
        if (states == null || states.isEmpty()) {
            return;
        }

        Map<String, GameState.CityState> byAnchor = new HashMap<>();
        for (GameState.CityState state : states) {
            byAnchor.put(state.anchorX() + ":" + state.anchorY(), state);
        }

        forEachCityRegion(map, (anchorX, anchorY, tile) -> {
            GameState.CityState saved = byAnchor.get(anchorX + ":" + anchorY);
            if (saved != null && tile.getCity() instanceof com.group12.miata.logic.city.CityClass city) {
                city.setPopulation(saved.population());
            }
        });
    }

    /** Visits every contiguous city region once, passing its anchor and a tile of the region. */
    private static void forEachCityRegion(GameMap map, CityRegionVisitor visitor) {
        int width = map.getWidth();
        int height = map.getHeight();
        boolean[][] visited = new boolean[width][height];

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (visited[x][y] || map.getTile(x, y).getType() != TileType.CITY) {
                    continue;
                }

                int minX = x;
                int minY = y;
                Queue<int[]> queue = new ArrayDeque<>();
                queue.add(new int[] { x, y });
                visited[x][y] = true;

                while (!queue.isEmpty()) {
                    int[] pos = queue.poll();
                    minX = Math.min(minX, pos[0]);
                    minY = Math.min(minY, pos[1]);

                    enqueueCityNeighbor(map, pos[0] - 1, pos[1], visited, queue);
                    enqueueCityNeighbor(map, pos[0] + 1, pos[1], visited, queue);
                    enqueueCityNeighbor(map, pos[0], pos[1] - 1, visited, queue);
                    enqueueCityNeighbor(map, pos[0], pos[1] + 1, visited, queue);
                }

                visitor.visit(minX, minY, map.getTile(x, y));
            }
        }
    }

    @FunctionalInterface
    private interface CityRegionVisitor {
        void visit(int anchorX, int anchorY, Tile regionTile);
    }

    private static void enqueueCityNeighbor(GameMap map, int x, int y, boolean[][] visited, Queue<int[]> queue) {
        if (!map.isInBounds(x, y) || visited[x][y]) {
            return;
        }
        if (map.getTile(x, y).getType() != TileType.CITY) {
            return;
        }
        visited[x][y] = true;
        queue.add(new int[] { x, y });
    }

    private static List<GameState.IndustryState> collectIndustryStates(GameMap map) {
        int width = map.getWidth();
        int height = map.getHeight();
        boolean[][] visited = new boolean[width][height];
        List<GameState.IndustryState> industries = new ArrayList<>();

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (visited[x][y]) {
                    continue;
                }

                Tile tile = map.getTile(x, y);
                if (tile.getType() != TileType.INDUSTRY) {
                    continue;
                }

                List<int[]> region = new ArrayList<>();
                Queue<int[]> queue = new ArrayDeque<>();
                queue.add(new int[] { x, y });
                visited[x][y] = true;

                int minX = x;
                int minY = y;
                while (!queue.isEmpty()) {
                    int[] pos = queue.poll();
                    region.add(pos);
                    minX = Math.min(minX, pos[0]);
                    minY = Math.min(minY, pos[1]);

                    enqueueIndustryNeighbor(map, pos[0] - 1, pos[1], tile.getIndustryType(), visited, queue);
                    enqueueIndustryNeighbor(map, pos[0] + 1, pos[1], tile.getIndustryType(), visited, queue);
                    enqueueIndustryNeighbor(map, pos[0], pos[1] - 1, tile.getIndustryType(), visited, queue);
                    enqueueIndustryNeighbor(map, pos[0], pos[1] + 1, tile.getIndustryType(), visited, queue);
                }

                IndustryClass industry = tile.getIndustry() instanceof IndustryClass ic ? ic : null;
                Map<com.group12.miata.logic.transport.FreightType, Integer> incoming = industry == null ? Map.of() : industry.exportIncomingStorage();
                Map<com.group12.miata.logic.transport.FreightType, Integer> outgoing = industry == null ? Map.of() : industry.exportOutgoingStorage();
                long nextTick = industry == null ? 0 : industry.getNextTick();

                industries.add(new GameState.IndustryState(minX, minY, tile.getIndustryType(), incoming, outgoing, nextTick));
            }
        }

        return industries;
    }

    private static void applyIndustryStates(GameMap map, List<GameState.IndustryState> states) {
        if (states == null || states.isEmpty()) {
            return;
        }

        Map<String, GameState.IndustryState> byAnchor = new HashMap<>();
        for (GameState.IndustryState state : states) {
            String key = industryKey(state.anchorX(), state.anchorY(), state.type().name());
            byAnchor.put(key, state);
        }

        int width = map.getWidth();
        int height = map.getHeight();
        boolean[][] visited = new boolean[width][height];

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (visited[x][y]) {
                    continue;
                }

                Tile tile = map.getTile(x, y);
                if (tile.getType() != TileType.INDUSTRY) {
                    continue;
                }

                List<int[]> region = new ArrayList<>();
                Queue<int[]> queue = new ArrayDeque<>();
                queue.add(new int[] { x, y });
                visited[x][y] = true;

                int minX = x;
                int minY = y;
                while (!queue.isEmpty()) {
                    int[] pos = queue.poll();
                    region.add(pos);
                    minX = Math.min(minX, pos[0]);
                    minY = Math.min(minY, pos[1]);

                    enqueueIndustryNeighbor(map, pos[0] - 1, pos[1], tile.getIndustryType(), visited, queue);
                    enqueueIndustryNeighbor(map, pos[0] + 1, pos[1], tile.getIndustryType(), visited, queue);
                    enqueueIndustryNeighbor(map, pos[0], pos[1] - 1, tile.getIndustryType(), visited, queue);
                    enqueueIndustryNeighbor(map, pos[0], pos[1] + 1, tile.getIndustryType(), visited, queue);
                }

                GameState.IndustryState saved = byAnchor.get(industryKey(minX, minY, tile.getIndustryType().name()));
                if (saved != null && tile.getIndustry() instanceof IndustryClass industry) {
                    industry.restoreStorage(saved.incoming(), saved.outgoing());
                    industry.setNextTick(saved.nextTick());
                }
            }
        }
    }

    private static void enqueueIndustryNeighbor(GameMap map, int x, int y, com.group12.miata.map.IndustryType type, boolean[][] visited, Queue<int[]> queue) {
        if (!map.isInBounds(x, y) || visited[x][y]) {
            return;
        }

        Tile tile = map.getTile(x, y);
        if (tile.getType() != TileType.INDUSTRY || tile.getIndustryType() != type) {
            return;
        }

        visited[x][y] = true;
        queue.add(new int[] { x, y });
    }

    private static VehicleModels resolveModel(VehicleSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }

        if (snapshot.modelKey() != null) {
            try {
                return VehicleModels.valueOf(snapshot.modelKey());
            } catch (IllegalArgumentException ignored) {
                // fall through
            }
        }

        if (snapshot.type() != null) {
            for (VehicleModels model : VehicleModels.values()) {
                if (model.getSpecs().type() == snapshot.type()) {
                    return model;
                }
            }
        }

        return null;
    }

    private static String garageKey(int x, int y, String direction) {
        return x + ":" + y + ":" + direction;
    }

    private static String industryKey(int x, int y, String type) {
        return x + ":" + y + ":" + type;
    }
}
