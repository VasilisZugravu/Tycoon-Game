package com.group12.miata.ui;

import java.util.HashMap;
import java.util.Map;

public class SwingGameUiController implements GameUiController {
    private static final int WIDTH              = 50;
    private static final int HEIGHT             = 50;
    private static final int ROAD_BUILD_COST    = 100;
    private static final int FOREST_EXTRA_COST  = 250;
    private static final int TRAFFIC_LIGHT_COST = 500;

    private final boolean[][] roads       = new boolean[WIDTH][HEIGHT];
    private final boolean[][] forestTiles = new boolean[WIDTH][HEIGHT];
    private final Map<String, Integer> trafficLights = new HashMap<>();

    private UiSpeed currentSpeed  = UiSpeed.NORMAL;
    private int funds      = 120_000;
    private int population = 1_240;
    private int monthIndex = 3;
    private int year       = 1975;
    private int tickCount  = 0;

    // pending forest payment
    private int pendingForestX = -1;
    private int pendingForestY = -1;

    public SwingGameUiController() {
        seedStarterRoads();
        seedForestTiles();
    }

    // ── Map geometry ──────────────────────────────────────────────────────────
    @Override public int getMapWidth()  { return WIDTH; }
    @Override public int getMapHeight() { return HEIGHT; }

    @Override
    public UiTile getTileAt(int x, int y) {
        if ((x >= 4  && x <= 6  && y >= 4  && y <= 6)
         || (x >= 20 && x <= 22 && y >= 10 && y <= 12)
         || (x >= 35 && x <= 37 && y >= 30 && y <= 32)) {
            return new UiTile(x, y, UiTileType.CITY, "City",
                    "A populated city zone. Cities generate transport demand, growth, and traffic.");
        }
        if ((x >= 10 && x <= 11 && y >= 25 && y <= 26)
         || (x >= 28 && x <= 29 && y >= 8  && y <= 9)
         || (x >= 40 && x <= 41 && y >= 18 && y <= 19)
         || (x >= 15 && x <= 16 && y >= 38 && y <= 39)) {
            return new UiTile(x, y, UiTileType.INDUSTRY, "Industry",
                    "An industry tile. Industries produce and receive resources through the transport network.");
        }
        if (roads[x][y]) {
            return new UiTile(x, y, UiTileType.ROAD, "Road",
                    "A constructed road segment. Supports traffic simulation and economic flow.");
        }
        if (forestTiles[x][y]) {
            return new UiTile(x, y, UiTileType.FOREST, "Forest",
                    "Dense forest. Building a road here costs an extra $" + FOREST_EXTRA_COST + " for clearing.");
        }
        return new UiTile(x, y, UiTileType.EMPTY, "Empty Land", "Open land available for construction.");
    }

    // ── Road building ─────────────────────────────────────────────────────────
    @Override
    public UiBuildResult tryBuildRoad(int x, int y) {
        if (x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT) return UiBuildResult.ERROR_OUT_OF_BOUNDS;
        UiTile tile = getTileAt(x, y);
        if (tile.getType() == UiTileType.CITY || tile.getType() == UiTileType.INDUSTRY)
            return UiBuildResult.ERROR_OCCUPIED_BY_CITY_OR_INDUSTRY;
        if (tile.getType() == UiTileType.ROAD) return UiBuildResult.ERROR_ALREADY_ROAD;
        if (tile.getType() == UiTileType.FOREST) {
            pendingForestX = x;
            pendingForestY = y;
            return UiBuildResult.REQUIRES_FOREST_PAYMENT;
        }
        if (funds < ROAD_BUILD_COST) return UiBuildResult.ERROR_INSUFFICIENT_FUNDS;
        roads[x][y] = true;
        funds -= ROAD_BUILD_COST;
        return UiBuildResult.SUCCESS;
    }

    // ── Forest payment ────────────────────────────────────────────────────────
    @Override public int getForestExtraCost() { return FOREST_EXTRA_COST; }

    @Override
    public UiBuildResult respondToForestRoadPayment(boolean pay) {
        if (pendingForestX < 0) return UiBuildResult.ERROR_UNKNOWN;
        if (!pay) { pendingForestX = -1; pendingForestY = -1; return UiBuildResult.ERROR_UNKNOWN; }
        int total = ROAD_BUILD_COST + FOREST_EXTRA_COST;
        if (funds < total) { pendingForestX = -1; pendingForestY = -1; return UiBuildResult.ERROR_INSUFFICIENT_FUNDS; }
        roads[pendingForestX][pendingForestY]       = true;
        forestTiles[pendingForestX][pendingForestY] = false;
        funds -= total;
        pendingForestX = -1;
        pendingForestY = -1;
        return UiBuildResult.SUCCESS;
    }

    // ── Traffic lights ────────────────────────────────────────────────────────
    @Override public int getTrafficLightCost() { return TRAFFIC_LIGHT_COST; }

    @Override
    public UiBuildResult placeTrafficLight(int x, int y, int phaseDuration) {
        if (x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT) return UiBuildResult.ERROR_OUT_OF_BOUNDS;
        if (getTileAt(x, y).getType() != UiTileType.ROAD) return UiBuildResult.ERROR_NOT_A_ROAD;
        if (!isCrossroads(x, y)) return UiBuildResult.ERROR_NOT_A_CROSSROADS;
        if (trafficLights.containsKey(key(x, y))) return UiBuildResult.ERROR_ALREADY_HAS_TRAFFIC_LIGHT;
        if (funds < TRAFFIC_LIGHT_COST) return UiBuildResult.ERROR_INSUFFICIENT_FUNDS;
        trafficLights.put(key(x, y), Math.max(1, phaseDuration));
        funds -= TRAFFIC_LIGHT_COST;
        return UiBuildResult.SUCCESS;
    }

    @Override public boolean isTrafficLightAt(int x, int y) { return trafficLights.containsKey(key(x, y)); }
    @Override public int getTrafficLightPhaseDuration(int x, int y) { return trafficLights.getOrDefault(key(x, y), 0); }

    @Override
    public boolean setTrafficLightPhaseDuration(int x, int y, int duration) {
        String k = key(x, y);
        if (!trafficLights.containsKey(k) || duration < 1) return false;
        trafficLights.put(k, duration);
        return true;
    }

    // ── Economy / HUD ─────────────────────────────────────────────────────────
    @Override public int getFunds()         { return funds; }
    @Override public int getPopulation()    { return population; }
    @Override public int getMonthlyIncome() { return 2_350 - getRoadCount() * 3; }
    @Override public int getRoadBuildCost() { return ROAD_BUILD_COST; }
    @Override public int getTickCount()     { return tickCount; }

    @Override
    public String getSpeedLabel() {
        return switch (currentSpeed) {
            case PAUSED    -> "⏸ Paused";
            case NORMAL    -> "▶ 1×";
            case FAST      -> "▶▶ 2×";
            case VERY_FAST -> "▶▶▶ 3×";
        };
    }

    @Override
    public String getDisplayDate() {
        String[] months = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};
        return months[monthIndex] + " " + year;
    }

    @Override
    public void advanceSimulation() {
        if (currentSpeed == UiSpeed.PAUSED) return;
        tickCount++;
        monthIndex++;
        if (monthIndex >= 12) { monthIndex = 0; year++; }
        funds      += getMonthlyIncome();
        population += 8 + getRoadCount() / 6;
    }

    @Override public void addFunds(int amount)    { funds += amount; }
    @Override public void setSpeed(UiSpeed speed) { currentSpeed = speed; }
    @Override public UiSpeed getCurrentSpeed()    { return currentSpeed; }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private boolean isCrossroads(int x, int y) {
        int n = 0;
        if (isRoadAt(x, y-1)) n++; if (isRoadAt(x, y+1)) n++;
        if (isRoadAt(x-1, y)) n++; if (isRoadAt(x+1, y)) n++;
        return n >= 3;
    }

    private boolean isRoadAt(int x, int y) {
        return x >= 0 && y >= 0 && x < WIDTH && y < HEIGHT && roads[x][y];
    }

    private String key(int x, int y) { return x + "," + y; }

    private int getRoadCount() {
        int c = 0;
        for (int x = 0; x < WIDTH; x++) for (int y = 0; y < HEIGHT; y++) if (roads[x][y]) c++;
        return c;
    }

    private void seedStarterRoads() {
        for (int x = 7;  x <= 12; x++) roads[x][5]  = true;
        for (int y = 13; y <= 17; y++) roads[22][y]  = true;
        for (int x = 30; x <= 34; x++) roads[x][31]  = true;
    }

    private void seedForestTiles() {
        int[][] clusters = {
            {14,14},{15,14},{14,15},{16,14},{14,16},
            {32,6}, {33,6}, {32,7}, {33,7},
            {8,20}, {9,20}, {8,21}, {10,20},
            {42,36},{43,36},{42,37},{43,37},{44,37},
            {25,24},{26,24},{25,25},{27,24},
            {18,33},{19,33},{18,34},{20,33}
        };
        for (int[] c : clusters) forestTiles[c[0]][c[1]] = true;
    }
}
