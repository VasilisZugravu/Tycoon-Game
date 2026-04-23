package com.group12.miata.map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameMapForestGenerationTest {

    @Test
    void mapInitializationHasExpectedDimensionsAndCoreTileCounts() {
        GameMap map = new GameMap();

        assertEquals(50, map.getWidth());
        assertEquals(50, map.getHeight());

        int cityTiles = 0;
        int industryTiles = 0;
        int roadTiles = 0;

        for (int x = 0; x < map.getWidth(); x++) {
            for (int y = 0; y < map.getHeight(); y++) {
                TileType type = map.getTile(x, y).getType();
                if (type == TileType.CITY) {
                    cityTiles++;
                } else if (type == TileType.INDUSTRY) {
                    industryTiles++;
                } else if (type == TileType.ROAD) {
                    roadTiles++;
                }
            }
        }

        // 3 cities, each 3x3 = 27 tiles.
        assertEquals(27, cityTiles);
        // 8 industries, each 2x2 = 32 tiles.
        assertEquals(32, industryTiles);
        assertTrue(roadTiles > 0, "Expected roads to be generated during map initialization.");
    }

    @Test
    void forestGenerationCreatesAtLeastOneForestTileWithinBounds() {
        GameMap map = new GameMap();

        int forestCount = 0;
        for (int x = 0; x < map.getWidth(); x++) {
            for (int y = 0; y < map.getHeight(); y++) {
                if (map.getTile(x, y).getType() == TileType.FOREST) {
                    forestCount++;
                    assertTrue(map.isInBounds(x, y));
                }
            }
        }

        assertTrue(forestCount > 0, "Expected at least one forest tile after randomized generation.");
    }

    @Test
    void forestGenerationDoesNotOverwriteFixedCityAndIndustryTiles() {
        GameMap map = new GameMap();

        // City anchor from initial layout.
        assertTrue(map.getTile(10, 10).getType() == TileType.CITY);

        // Industry anchors from initial layout.
        assertTrue(map.getTile(4, 18).getType() == TileType.INDUSTRY);
        assertTrue(map.getTile(45, 32).getType() == TileType.INDUSTRY);
    }
}
