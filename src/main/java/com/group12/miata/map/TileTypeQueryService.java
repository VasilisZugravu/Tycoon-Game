package com.group12.miata.map;

<<<<<<< HEAD
/**
 * Service interface for querying tile types and validating Stop placement.
=======
import com.group12.miata.logic.city.City;
import com.group12.miata.logic.industries.Industry;

/**
 * Service interface for querying tile types, validating Stop placement, and retrieving
 * entity instances (cities and industries) by position.
>>>>>>> develop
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
<<<<<<< HEAD
=======

    /**
     * Gets the City instance adjacent to the specified road tile position.
     *
     * @param x the road tile x coordinate
     * @param y the road tile y coordinate
     * @return the adjacent City instance, or null if no city is adjacent
     */
    City getCityAt(int x, int y);

    /**
     * Gets the Industry instance adjacent to the specified road tile position.
     *
     * @param x the road tile x coordinate
     * @param y the road tile y coordinate
     * @return the adjacent Industry instance, or null if no industry is adjacent
     */
    Industry getIndustryAt(int x, int y);
>>>>>>> develop
}
