package com.group12.miata.engine;

import com.group12.miata.logic.city.City;
import com.group12.miata.logic.city.CityClass;
import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.industries.Industry;
import com.group12.miata.logic.industries.IndustryClass;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.map.BuildResult;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.IndustryType;
import com.group12.miata.map.Tile;
import com.group12.miata.map.TileType;
import com.group12.miata.map.TileTypeQueryService;
import com.group12.miata.util.GameCalendar;
import com.group12.miata.util.GameLog;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class GameEngine implements Runnable, VehicleTrafficControl {
    private GameSpeed currentSpeed = GameSpeed.NORMAL;
    private boolean isRunning = true;
    private final GameMap map;
    private TrafficLightManager trafficLightManager;
    private StopManager stopManager;
    private FleetManager fleetManager;
    private Econ economy;
    private final int forestRoadExtraCost = 200;
    private Integer pendingForestX;
    private Integer pendingForestY;
    private int tickCount = 0;
    private boolean entitiesInitialized = false;
    private final List<Tickable> tickables = new CopyOnWriteArrayList<>();

    public GameEngine(GameMap map) {
        this.map = map;
    }

    public void setSpeed(GameSpeed speed) {
        this.currentSpeed = speed;
    }

    public void stopEngine() {
        this.isRunning = false;
    }

    public void setEconomy(Econ economy) {
        this.economy = economy;

        // Managers are created once when the game economy becomes available.
        if (this.stopManager == null) {
            this.stopManager = new StopManager(economy, map);
            registerTickable(this.stopManager);
        }
        if (this.fleetManager == null) {
            this.fleetManager = new FleetManager(economy, map, this);
        }

        initializeEntitiesFromMap();
    }

    public StopManager getStopManager() {
        return stopManager;
    }

    // Fleet operations are exposed through the engine so UI/game flow can access a single entry point.
    public FleetManager getFleetManager() {
        return fleetManager;
    }

    public Econ getEconomy() {
        return economy;
    }

    public TrafficLightManager getTrafficLightManager() {
        return trafficLightManager;
    }

    public void setTrafficLightManager(TrafficLightManager trafficLightManager) {
        if (this.trafficLightManager != null) {
            unregisterTickable(this.trafficLightManager);
        }

        this.trafficLightManager = trafficLightManager;

        if (this.trafficLightManager != null) {
            registerTickable(this.trafficLightManager);
        }
    }

    public void registerTickable(Tickable tickable) {
        if (tickable == null) {
            return;
        }

        tickable.setNextTick(tickCount);
        tickables.add(tickable);
    }

    public void unregisterTickable(Tickable tickable) {
        tickables.remove(tickable);
    }

    public void clearTickables() {
        tickables.clear();
    }

    public int getForestRoadExtraCost() {
        return forestRoadExtraCost;
    }

    public synchronized BuildResult tryBuildRoad(int x, int y) {
        if (!map.isInBounds(x, y)) {
            return BuildResult.ERROR_OUT_OF_BOUNDS;
        }

        if (map.getTile(x, y).getType() == TileType.FOREST) {
            pendingForestX = x;
            pendingForestY = y;
            GameLog.log("Forest tile at (" + x + "," + y + ") requires extra $" + forestRoadExtraCost + ".");
            return BuildResult.ERROR_FOREST_REQUIRES_EXTRA_PAYMENT;
        }

        return map.tryBuildRoad(x, y);
    }

    public synchronized BuildResult respondToForestRoadPayment(boolean shouldPay) {
        if (pendingForestX == null || pendingForestY == null) {
            return BuildResult.ERROR_NO_PENDING_FOREST_PAYMENT;
        }

        int x = pendingForestX;
        int y = pendingForestY;
        pendingForestX = null;
        pendingForestY = null;

        if (!shouldPay) {
            return BuildResult.CANCELLED;
        }

        if (economy == null || !economy.spendBalance(forestRoadExtraCost)) {
            return BuildResult.ERROR_NOT_ENOUGH_MONEY;
        }

        return map.forceBuildRoadOnForest(x, y);
    }

    @Override
    public void run() {
        while (isRunning) {
            if (currentSpeed != GameSpeed.PAUSE) {
                tick();
            }

            try {
                Thread.sleep(currentSpeed == GameSpeed.PAUSE ? 100 : currentSpeed.tickIntervalMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                GameLog.log("Engine thread interrupted.");
            }
        }
    }

    public int getTickCount() { return tickCount; }
    public GameSpeed getSpeed() { return currentSpeed; }

    public void setTickCount(int tickCount) {
        this.tickCount = Math.max(0, tickCount);
    }

    public void setPendingForestPayment(Integer x, Integer y) {
        this.pendingForestX = x;
        this.pendingForestY = y;
    }

    public Integer getPendingForestX() {
        return pendingForestX;
    }

    public Integer getPendingForestY() {
        return pendingForestY;
    }

    public void rebuildEntitiesFromMap() {
        map.clearEntities();
        entitiesInitialized = false;
        initializeEntitiesFromMap();

        // clearTickables() (save load) also dropped the stop manager's demand
        // accrual — re-register it so bus stops keep generating passengers.
        if (stopManager != null && !tickables.contains(stopManager)) {
            registerTickable(stopManager);
        }
    }

    public TileTypeQueryService getTileTypeQueryService() {
        return map;
    }

    @Override
    public boolean hasTrafficLight(int x, int y) {
        return trafficLightManager != null && trafficLightManager.hasTrafficLight(x, y);
    }

    @Override
    public int getDirectionTrafficLightState(int x, int y, Direction direction) {
        // Default to green when no traffic light exists, matching previous uncontrolled intersection behavior.
        if (trafficLightManager == null || !trafficLightManager.hasTrafficLight(x, y)) {
            return 1;
        }
        return trafficLightManager.getDirectionTrafficLightState(x, y, direction);
    }

    private void initializeEntitiesFromMap() {
        if (entitiesInitialized || economy == null) {
            return;
        }

        int width = map.getWidth();
        int height = map.getHeight();

        boolean[][] cityVisited = new boolean[width][height];
        int cityCounter = 0;

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (cityVisited[x][y]) {
                    continue;
                }

                Tile tile = map.getTile(x, y);
                if (tile.getType() != TileType.CITY) {
                    continue;
                }

                List<int[]> cityRegion = collectCityRegion(x, y, cityVisited);
                City city = new CityClass("City " + (++cityCounter), economy);
                for (int[] pos : cityRegion) {
                    map.getTile(pos[0], pos[1]).setCity(city);
                }

                if (city instanceof Tickable) {
                    registerTickable((Tickable) city);
                }
            }
        }

        boolean[][] industryVisited = new boolean[width][height];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (industryVisited[x][y]) {
                    continue;
                }

                Tile tile = map.getTile(x, y);
                if (tile.getType() != TileType.INDUSTRY) {
                    continue;
                }

                IndustryType type = tile.getIndustryType();
                List<int[]> industryRegion = collectIndustryRegion(x, y, type, industryVisited);
                Industry industry = new IndustryClass(type);
                for (int[] pos : industryRegion) {
                    map.getTile(pos[0], pos[1]).setIndustry(industry);
                }

                if (industry instanceof Tickable) {
                    registerTickable((Tickable) industry);
                }
            }
        }

        entitiesInitialized = true;
    }

    private List<int[]> collectCityRegion(int startX, int startY, boolean[][] visited) {
        List<int[]> region = new ArrayList<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] { startX, startY });
        visited[startX][startY] = true;

        while (!queue.isEmpty()) {
            int[] pos = queue.poll();
            int x = pos[0];
            int y = pos[1];
            region.add(pos);

            enqueueCityNeighbor(x - 1, y, visited, queue);
            enqueueCityNeighbor(x + 1, y, visited, queue);
            enqueueCityNeighbor(x, y - 1, visited, queue);
            enqueueCityNeighbor(x, y + 1, visited, queue);
        }

        return region;
    }

    private void enqueueCityNeighbor(int x, int y, boolean[][] visited, ArrayDeque<int[]> queue) {
        if (!map.isInBounds(x, y) || visited[x][y]) {
            return;
        }

        Tile tile = map.getTile(x, y);
        if (tile.getType() != TileType.CITY) {
            return;
        }

        visited[x][y] = true;
        queue.add(new int[] { x, y });
    }

    private List<int[]> collectIndustryRegion(int startX, int startY, IndustryType type, boolean[][] visited) {
        List<int[]> region = new ArrayList<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] { startX, startY });
        visited[startX][startY] = true;

        while (!queue.isEmpty()) {
            int[] pos = queue.poll();
            int x = pos[0];
            int y = pos[1];
            region.add(pos);

            enqueueIndustryNeighbor(x - 1, y, type, visited, queue);
            enqueueIndustryNeighbor(x + 1, y, type, visited, queue);
            enqueueIndustryNeighbor(x, y - 1, type, visited, queue);
            enqueueIndustryNeighbor(x, y + 1, type, visited, queue);
        }

        return region;
    }

    private void enqueueIndustryNeighbor(int x, int y, IndustryType type, boolean[][] visited, ArrayDeque<int[]> queue) {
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

    private void tick() {
        tickCount++;

        if (economy != null && tickCount % GameCalendar.ticksPerYear() == 0) {
            economy.accrueLoanInterest();
            economy.rollFinancialYear();
        }

        TickContext context = new TickContext(tickCount, currentSpeed);
        for (Tickable tickable : tickables) {
            if (tickable.isDue(tickCount)) {
                tickable.onTick(context);
                tickable.scheduleNext(tickCount);
            }
        }
        // statusWindow.update(tickCount, currentSpeed);
    }
}
