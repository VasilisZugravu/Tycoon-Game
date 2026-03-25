package com.group12.miata.engine;

import com.group12.miata.logic.economy.Econ;
import com.group12.miata.map.BuildResult;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;
// import ui.StatusWindow;

public class GameEngine implements Runnable {
    private GameSpeed currentSpeed = GameSpeed.NORMAL;
    private boolean isRunning = true;
    private final GameMap map;
    private TrafficLightManager trafficLightManager;
    private Econ economy;
    private final int forestRoadExtraCost = 200;
    private Integer pendingForestX;
    private Integer pendingForestY;
    private int tickCount = 0;
    // private final StatusWindow statusWindow;

    public GameEngine(GameMap map/*, StatusWindow statusWindow*/) {
        this.map = map;
        // this.statusWindow = statusWindow;
    }

    public void setSpeed(GameSpeed speed) {
        this.currentSpeed = speed;
        // statusWindow.update(tickCount, currentSpeed);
    }

    public void stopEngine() {
        this.isRunning = false;
    }

    public void setEconomy(Econ economy) {
        this.economy = economy;
    }

    public void setTrafficLightManager(TrafficLightManager trafficLightManager) {
        this.trafficLightManager = trafficLightManager;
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

    private void tick() {
        tickCount++;
        if (trafficLightManager != null) {
            trafficLightManager.tickAll();
        }
        // statusWindow.update(tickCount, currentSpeed);
    }
}
