package com.group12.miata.map;

import com.group12.miata.logic.city.City;
import com.group12.miata.logic.industries.Industry;
import java.util.Random;

public class GameMap implements TileTypeQueryService {
    private static final int MAP_SIZE = 75;
    private final int width = MAP_SIZE;
    private final int height = MAP_SIZE;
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
        final int citySize = 5;
        final int industrySize = 2;

        int c1x = 9, c1y = 11;
        int c2x = 63, c2y = 11;
        int c3x = 63, c3y = 48;
        int c4x = 35, c4y = 63;
        int c5x = 10, c5y = 48;
        int c6x = 35, c6y = 33;

        // Place 6 cities across the map (3x3 each)
        placeCity(c1x, c1y, citySize, citySize);
        placeCity(c2x, c2y, citySize, citySize);
        placeCity(c3x, c3y, citySize, citySize);
        placeCity(c4x, c4y, citySize, citySize);
        placeCity(c5x, c5y, citySize, citySize);
        placeCity(c6x, c6y, citySize, citySize);

        int ironX = 5, ironY = 40;
        int steelX = 69, steelY = 35;
        int lumberX = 15, lumberY = 68;
        int paperX = 53, paperY = 5;

        // Place 4 specific industries (2x2 each)
        placeIndustry(ironX, ironY, industrySize, industrySize, IndustryType.IRON_MINE);
        placeIndustry(steelX, steelY, industrySize, industrySize, IndustryType.STEEL_MILL);
        placeIndustry(lumberX, lumberY, industrySize, industrySize, IndustryType.LUMBER_CAMP);
        placeIndustry(paperX, paperY, industrySize, industrySize, IndustryType.PAPER_MILL);

        // Add extra industries in each corner for road connection variety
        addCornerIndustries();

        // Connect only the primary cities and initial industries with roads
        int[] c1 = centerOf(c1x, c1y, citySize, citySize);
        int[] c2 = centerOf(c2x, c2y, citySize, citySize);
        int[] c3 = centerOf(c3x, c3y, citySize, citySize);
        int[] c4 = centerOf(c4x, c4y, citySize, citySize);
        int[] c5 = centerOf(c5x, c5y, citySize, citySize);
        int[] c6 = centerOf(c6x, c6y, citySize, citySize);

        int[] iIron = centerOf(ironX, ironY, industrySize, industrySize);
        int[] iSteel = centerOf(steelX, steelY, industrySize, industrySize);
        int[] iLumber = centerOf(lumberX, lumberY, industrySize, industrySize);
        int[] iPaper = centerOf(paperX, paperY, industrySize, industrySize);

        int[][] ringCities = new int[][] { c1, c2, c3, c4, c5 };
        int[] hubCity = c6;
        int[][] industries = new int[][] { iIron, iSteel, iLumber, iPaper };

        connectWithRoads(ringCities, hubCity, industries);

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

        final int zoneSize  = 10;   // divides the map into equal zones
        final int minRadius = 2;
        final int maxRadius = 4;
        final double density = 0.65; // probability that a zone spawns a forest

        int zonesX = width  / zoneSize;
        int zonesY = height / zoneSize;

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
        placeIndustry(width - 2, 0, 2, 2, IndustryType.LUMBER_CAMP);

        // Bottom-Left: Paper Mill
        placeIndustry(0, height - 2, 2, 2, IndustryType.PAPER_MILL);

        // Bottom-Right: Iron Mine
        placeIndustry(width - 2, height - 2, 2, 2, IndustryType.IRON_MINE);
    }

    private void connectWithRoads(int[][] ringCities, int[] hubCity, int[][] industries) {
        for (int i = 0; i < ringCities.length - 1; i++) {
            int[] from = ringCities[i];
            int[] to = ringCities[i + 1];
            drawRoad(from[0], from[1], to[0], to[1]);
        }

        for (int[] city : ringCities) {
            drawRoad(hubCity[0], hubCity[1], city[0], city[1]);
        }

        int[][] allCities = new int[ringCities.length + 1][];
        System.arraycopy(ringCities, 0, allCities, 0, ringCities.length);
        allCities[ringCities.length] = hubCity;

        for (int[] industry : industries) {
            int[] targetCity = nearestCenter(industry, allCities);
            drawRoad(industry[0], industry[1], targetCity[0], targetCity[1]);
        }
    }

    private int[] nearestCenter(int[] origin, int[][] centers) {
        int[] best = centers[0];
        int bestDistance = manhattanDistance(origin, best);
        for (int i = 1; i < centers.length; i++) {
            int distance = manhattanDistance(origin, centers[i]);
            if (distance < bestDistance) {
                best = centers[i];
                bestDistance = distance;
            }
        }
        return best;
    }

    private int manhattanDistance(int[] a, int[] b) {
        return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]);
    }

    private int[] centerOf(int startX, int startY, int sizeX, int sizeY) {
        return new int[] { startX + sizeX / 2, startY + sizeY / 2 };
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

    /** Demolishes a player-built or generated road tile back to empty grass. */
    public boolean removeRoad(int x, int y) {
        if (!isInBounds(x, y) || grid[x][y].getType() != TileType.ROAD) {
            return false;
        }
        grid[x][y].setType(TileType.EMPTY);
        return true;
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


