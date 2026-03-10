package com.group12.miata.engine;

import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;
// import ui.StatusWindow;

public class GameEngine implements Runnable {
    private GameSpeed currentSpeed = GameSpeed.NORMAL;
    private boolean isRunning = true;
    private final GameMap map;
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
        // statusWindow.update(tickCount, currentSpeed);
    }
}
