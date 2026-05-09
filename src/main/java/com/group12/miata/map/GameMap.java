package com.group12.miata.map;

import com.group12.miata.logic.city.City;
import com.group12.miata.logic.industries.Industry;
import java.util.Random;

public class GameMap implements TileTypeQueryService {
    private final int width = 50;
    private final int height = 50;
    private final Tile[][] grid;

    public GameMap() {
        this.grid = new Tile[width][height];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                grid[x][y] = new Tile(x, y);
            }
        }
        initializeMap();
    }

    private void initializeMap() {
        // Place 3 cities in a triangle layout (3x3 each)
        placeCity(10, 10, 3, 3);
        placeCity(37, 10, 3, 3);
        placeCity(23, 37, 3, 3);

        // Place 4 specific industries (2x2 each)
        placeIndustry(4, 18, 2, 2, IndustryType.IRON_MINE);
        placeIndustry(45, 32, 2, 2, IndustryType.STEEL_MILL);
        placeIndustry(8, 42, 2, 2, IndustryType.LUMBER_CAMP);
        placeIndustry(40, 7, 2, 2, IndustryType.PAPER_MILL);

        // Add extra industries in each corner for road connection variety
        addCornerIndustries();

        // Connect only the primary cities and initial industries with roads
        connectWithRoads();

        // Spread forests across the map using stratified zone sampling
        placeForests();
    }

    /**
     * Stratified grid forest placement.
     *
     * The map is divided into (width/zoneSize) x (height/zoneSize) equal zones.
     * Each zone gets at most one forest seed at a random position inside it, so
     * forests are guaranteed to be evenly spread — no bare half of the map.
     *
     * Cluster shape: for every tile within radius r of the seed the placement
     * probability follows a linear falloff:
     *
     *   P = 1 - (distance / radius)
     *
     * Tiles near the centre are almost always forest; tiles at the rim are rare,
     * producing natural-looking rounded clusters.
     */
    private void placeForests() {
        Random rand = new Random();

        final int zoneSize  = 10;   // divides 50x50 into a 5x5 grid of zones
        final int minRadius = 2;
        final int maxRadius = 4;
        final double density = 0.65; // probability that a zone spawns a forest

        int zonesX = width  / zoneSize; // 5
        int zonesY = height / zoneSize; // 5

        for (int zi = 0; zi < zonesX; zi++) {
            for (int zj = 0; zj < zonesY; zj++) {

                // 65 % of zones get a forest — the other 35 % stay open
                if (rand.nextDouble() > density) continue;

                // Random seed position inside this zone
                int seedX = zi * zoneSize + rand.nextInt(zoneSize);
                int seedY = zj * zoneSize + rand.nextInt(zoneSize);

                // Cluster radius varies so forests are not all the same size
                int radius = minRadius + rand.nextInt(maxRadius - minRadius + 1);

                for (int x = seedX - radius; x <= seedX + radius; x++) {
                    for (int y = seedY - radius; y <= seedY + radius; y++) {
                        if (x < 0 || x >= width || y < 0 || y >= height) continue;
                        if (grid[x][y].getType() != TileType.EMPTY) continue;

                        // P = 1 - (d / radius)  →  centre always forest, edge rarely
                        double d    = Math.sqrt((x - seedX) * (x - seedX)
                                              + (y - seedY) * (y - seedY));
                        double prob = 1.0 - (d / radius);
                        if (rand.nextDouble() < prob) {
                            grid[x][y].setType(TileType.FOREST);
                        }
                    }
                }
            }
        }
    }

    private void addCornerIndustries() {
        // Top-Left: Steel Mill
        placeIndustry(0, 0, 2, 2, IndustryType.STEEL_MILL);

        // Top-Right: Lumber Camp
        placeIndustry(48, 0, 2, 2, IndustryType.LUMBER_CAMP);

        // Bottom-Left: Paper Mill
        placeIndustry(0, 48, 2, 2, IndustryType.PAPER_MILL);

        // Bottom-Right: Iron Mine
        placeIndustry(48, 48, 2, 2, IndustryType.IRON_MINE);
    }

    private void connectWithRoads() {
        // City centers
        int[] c1 = {11, 11};
        int[] c2 = {38, 11};
        int[] c3 = {24, 38};

        // Industry centers
        int[] iIron = {5, 19};
        int[] iSteel = {46, 33};
        int[] iLumber = {9, 43};
        int[] iPaper = {41, 8};

        // 1. Connect cities 
        drawRoad(c1[0], c1[1], c2[0], c2[1]); // North road
        drawRoad(c2[0], c2[1], c3[0], c3[1]); // East road
        drawRoad(c3[0], c3[1], c1[0], c1[1]); // West road

        // 2. Connect industries to the nearest city or road 
        drawRoad(iIron[0], iIron[1], c1[0], c1[1]);   // Iron Mine to City 1
        drawRoad(iSteel[0], iSteel[1], c2[0], c2[1]); // Steel Mill to City 2
        drawRoad(iLumber[0], iLumber[1], c3[0], c3[1]); // Lumber Camp to City 3
        drawRoad(iPaper[0], iPaper[1], c2[0], c2[1]);   // Paper Mill to City 2
    }

    private void drawRoad(int x1, int y1, int x2, int y2) {
        int currX = x1;
        int currY = y1;

        
        while (currX != x2) {
            placeRoadIfEmpty(currX, currY);
            currX += (x2 > currX) ? 1 : -1;
        }
        while (currY != y2) {
            placeRoadIfEmpty(currX, currY);
            currY += (y2 > currY) ? 1 : -1;
        }
        placeRoadIfEmpty(x2, y2);
    }

    private void placeRoadIfEmpty(int x, int y) {
        if (grid[x][y].getType() == TileType.EMPTY) {
            grid[x][y].setType(TileType.ROAD);
        }
    }

    public BuildResult tryBuildRoad(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) return BuildResult.ERROR_OUT_OF_BOUNDS;

        Tile tile = grid[x][y];

        if (tile.getType() == TileType.CITY || tile.getType() == TileType.INDUSTRY) {
            return BuildResult.ERROR_OCCUPIED_BY_CITY_OR_INDUSTRY;
        }

        if (tile.getType() == TileType.ROAD) {
            return BuildResult.ERROR_ALREADY_ROAD;
        }

        if (tile.getType() == TileType.FOREST) {
            return BuildResult.ERROR_FOREST_REQUIRES_EXTRA_PAYMENT;
        }

        tile.setType(TileType.ROAD);
        return BuildResult.SUCCESS;
    }

    public BuildResult forceBuildRoadOnForest(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) return BuildResult.ERROR_OUT_OF_BOUNDS;

        Tile tile = grid[x][y];
        if (tile.getType() != TileType.FOREST) {
            return BuildResult.CANCELLED;
        }

        tile.setType(TileType.ROAD);
        return BuildResult.SUCCESS;
    }

    public void placeCity(int startX, int startY, int cityWidth, int cityHeight) {
        int midX = startX + cityWidth / 2;
        int midY = startY + cityHeight / 2;
        for (int i = startX; i < Math.min(startX + cityWidth, width); i++) {
            for (int j = startY; j < Math.min(startY + cityHeight, height); j++) {
                Tile tile = grid[i][j];
                tile.setType(TileType.CITY);
                tile.setCityDriveable(i == midX || j == midY);
            }
        }
    }

    public void placeIndustry(int startX, int startY, int indWidth, int indHeight, IndustryType iType) {
        for (int i = startX; i < Math.min(startX + indWidth, width); i++) {
            for (int j = startY; j < Math.min(startY + indHeight, height); j++) {
                grid[i][j].setType(TileType.INDUSTRY);
                grid[i][j].setIndustryType(iType);
            }
        }
    }

    public Tile getTile(int x, int y) {
        return grid[x][y];
    }

    public void clearEntities() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                grid[x][y].setCity(null);
                grid[x][y].setIndustry(null);
            }
        }
    }

    public boolean isInBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    public boolean isRoad(int x, int y) {
        return isInBounds(x, y) && grid[x][y].getType() == TileType.ROAD;
    }

    public boolean isDriveable(int x, int y) {
        if (!isInBounds(x, y)) {
            return false;
        }

        Tile tile = grid[x][y];
        if (tile.getType() == TileType.ROAD) {
            return true;
        }

        return tile.getType() == TileType.CITY && tile.isCityDriveable();
    }

    public boolean isCrossroad(int x, int y) {
        if (!isDriveable(x, y)) {
            return false;
        }

        int driveableNeighbors = 0;
        if (isDriveable(x - 1, y)) driveableNeighbors++;
        if (isDriveable(x + 1, y)) driveableNeighbors++;
        if (isDriveable(x, y - 1)) driveableNeighbors++;
        if (isDriveable(x, y + 1)) driveableNeighbors++;

        return driveableNeighbors >= 3;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    @Override
    public AdjacentTileType[] getAdjacentTileTypes(int x, int y) {
        AdjacentTileType[] adjacent = new AdjacentTileType[4];
        adjacent[0] = classifyTile(x, y - 1);
        adjacent[1] = classifyTile(x, y + 1);
        adjacent[2] = classifyTile(x - 1, y);
        adjacent[3] = classifyTile(x + 1, y);
        return adjacent;
    }

    @Override
    public boolean isValidStopPlacement(int x, int y) {
        if (!isInBounds(x, y)) {
            return false;
        }
        AdjacentTileType[] adjacent = getAdjacentTileTypes(x, y);
        for (AdjacentTileType type : adjacent) {
            if (type == AdjacentTileType.CITY || type == AdjacentTileType.FACILITY) {
                return true;
            }
        }
        return false;
    }

    private AdjacentTileType classifyTile(int x, int y) {
        if (!isInBounds(x, y)) {
            return AdjacentTileType.NONE;
        }
        TileType type = grid[x][y].getType();
        if (type == TileType.CITY) {
            return AdjacentTileType.CITY;
        } else if (type == TileType.INDUSTRY) {
            return AdjacentTileType.FACILITY;
        }
        return AdjacentTileType.NONE;
    }

    @Override
    public City getCityAt(int x, int y) {
        if (!isInBounds(x, y) || !isRoad(x, y)) {
            return null;
        }

        City city = isInBounds(x, y - 1) ? grid[x][y - 1].getCity() : null;
        if (city != null) return city;

        city = isInBounds(x, y + 1) ? grid[x][y + 1].getCity() : null;
        if (city != null) return city;

        city = isInBounds(x - 1, y) ? grid[x - 1][y].getCity() : null;
        if (city != null) return city;

        return isInBounds(x + 1, y) ? grid[x + 1][y].getCity() : null;
    }

    @Override
    public Industry getIndustryAt(int x, int y) {
        if (!isInBounds(x, y) || !isRoad(x, y)) {
            return null;
        }

        Industry industry = isInBounds(x, y - 1) ? grid[x][y - 1].getIndustry() : null;
        if (industry != null) return industry;

        industry = isInBounds(x, y + 1) ? grid[x][y + 1].getIndustry() : null;
        if (industry != null) return industry;

        industry = isInBounds(x - 1, y) ? grid[x - 1][y].getIndustry() : null;
        if (industry != null) return industry;

        return isInBounds(x + 1, y) ? grid[x + 1][y].getIndustry() : null;
    }
}


