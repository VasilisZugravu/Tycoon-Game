package map;

import java.util.Random;

public class GameMap {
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

        // Place 4 specific industries (2x2 each) at less "aligned" positions
        placeIndustry(4, 18, 2, 2, IndustryType.IRON_MINE);
        placeIndustry(45, 32, 2, 2, IndustryType.STEEL_MILL);
        placeIndustry(8, 42, 2, 2, IndustryType.LUMBER_CAMP);
        placeIndustry(40, 7, 2, 2, IndustryType.PAPER_MILL);

        // Add extra industries in each corner (not connected to roads)
        addCornerIndustries();

        // Connect only the primary cities and initial industries with roads
        connectWithRoads();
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

        // 1. Connect cities in a main loop (The backbone)
        drawRoad(c1[0], c1[1], c2[0], c2[1]); // North road
        drawRoad(c2[0], c2[1], c3[0], c3[1]); // East road
        drawRoad(c3[0], c3[1], c1[0], c1[1]); // West road

        // 2. Connect industries to the nearest city or road segment
        drawRoad(iIron[0], iIron[1], c1[0], c1[1]);   // Iron Mine to City 1
        drawRoad(iSteel[0], iSteel[1], c2[0], c2[1]); // Steel Mill to City 2
        drawRoad(iLumber[0], iLumber[1], c3[0], c3[1]); // Lumber Camp to City 3
        drawRoad(iPaper[0], iPaper[1], c2[0], c2[1]);   // Paper Mill to City 2
    }

    private void drawRoad(int x1, int y1, int x2, int y2) {
        int currX = x1;
        int currY = y1;

        // Standard L-shaped road: Move horizontally then vertically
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
        if (x < 0 || x >= width || y < 0 || y >= height) return BuildResult.ERROR_ALREADY_ROAD;

        Tile tile = grid[x][y];

        if (tile.getType() == TileType.CITY || tile.getType() == TileType.INDUSTRY) {
            return BuildResult.ERROR_OCCUPIED_BY_CITY_OR_INDUSTRY;
        }

        if (tile.getType() == TileType.ROAD) {
            return BuildResult.ERROR_ALREADY_ROAD;
        }

        // Road construction on forest is allowed but would cost more (logic handled outside for now)
        tile.setType(TileType.ROAD);
        return BuildResult.SUCCESS;
    }

    public void placeCity(int startX, int startY, int cityWidth, int cityHeight) {
        for (int i = startX; i < Math.min(startX + cityWidth, width); i++) {
            for (int j = startY; j < Math.min(startY + cityHeight, height); j++) {
                grid[i][j].setType(TileType.CITY);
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

    public Tile getTile(int x, int y) { return grid[x][y]; }
}
