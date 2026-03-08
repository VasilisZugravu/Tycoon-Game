package map;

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

        tile.setType(TileType.ROAD);
        return BuildResult.SUCCESS;
    }

    public void placeCity(int startX, int startY, int cityWidth, int cityHeight) {
        for (int i = startX; i < startX + cityWidth; i++) {
            for (int j = startY; j < startY + cityHeight; j++) {
                grid[i][j].setType(TileType.CITY);
            }
        }
    }

    public Tile getTile(int x, int y) { return grid[x][y]; }
}
