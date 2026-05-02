package com.group12.miata.engine;

import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.map.AdjacentTileType;
import com.group12.miata.map.BuildResult;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;
import com.group12.miata.map.TileTypeQueryService;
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

    /** Initialize fleet and stop managers. Call after setEconomy. */
    public void initializeManagers() {
        if (this.economy == null) {
            throw new IllegalStateException("Set economy before initializing managers");
        }
        if (this.stopManager == null) {
            this.stopManager = new StopManager(economy, map);
        }
        if (this.fleetManager == null) {
            this.fleetManager = new FleetManager(economy, map, this);
        }
    }

    public StopManager getStopManager() {
        return stopManager;
    }

    public FleetManager getFleetManager() {
        return fleetManager;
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
            System.out.println("Forest tile at (" + x + "," + y + ") requires extra $"
                    + forestRoadExtraCost + ". Type: payforest yes | payforest no");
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

    // ── VehicleTrafficControl implementation ────────────────────────────
    @Override
    public boolean hasTrafficLight(int x, int y) {
        return trafficLightManager != null && trafficLightManager.hasTrafficLight(x, y);
    }

    @Override
    public int getDirectionTrafficLightState(int x, int y, Direction direction) {
        if (trafficLightManager == null || !trafficLightManager.hasTrafficLight(x, y)) {
            return 1; // No light = green
        }
        return trafficLightManager.getDirectionTrafficLightState(x, y, direction);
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
                System.out.println("Engine thread interrupted.");
            }
        }
    }

    public int getTickCount() { return tickCount; }
    public GameSpeed getSpeed() { return currentSpeed; }

    public TileTypeQueryService getTileTypeQueryService() {
        return map;
    }

    private void tick() {
        tickCount++;

        TickContext context = new TickContext(tickCount, currentSpeed);
        for (Tickable tickable : tickables) {
            if (tickable.isDue(tickCount)) {
                tickable.onTick(context);
                tickable.scheduleNext(tickCount);
            }
        }
    }
}
