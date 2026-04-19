package com.group12.miata.map;

/**
 * Service interface for querying tile types and validating Stop placement.
 */
public interface TileTypeQueryService {
    /**
     * Gets the classification types of all adjacent tiles (up, down, left, right).
     */
    AdjacentTileType[] getAdjacentTileTypes(int x, int y);

    /**
     * Checks if a Stop can be placed at this position (must be adjacent to city or facility).
     */
    boolean isValidStopPlacement(int x, int y);
}
