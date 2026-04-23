package com.group12.miata.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.map.BuildResult;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;

public class MapPanel extends JPanel {

    public enum BuildMode {
        INSPECT,
        ROAD
    }

    private final GameMap map;
    private final MainWindow mainWindow;
    private final GameEngine engine;

    private final int tileSize = 14;

    private BuildMode buildMode = BuildMode.INSPECT;

    private int hoveredX = -1;
    private int hoveredY = -1;

    private int selectedX = -1;
    private int selectedY = -1;

    public MapPanel(GameMap map, MainWindow mainWindow, GameEngine engine) {
        this.map = map;
        this.mainWindow = mainWindow;
        this.engine = engine;

        setPreferredSize(new Dimension(
                map.getWidth() * tileSize,
                map.getHeight() * tileSize
        ));

        new Timer(100, e -> repaint()).start();

        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                hoveredX = e.getX() / tileSize;
                hoveredY = e.getY() / tileSize;
                repaint();
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int x = e.getX() / tileSize;
                int y = e.getY() / tileSize;

                if (!isInsideMap(x, y)) {
                    mainWindow.showStatusMessage("Clicked outside the map.");
                    return;
                }

                selectedX = x;
                selectedY = y;
                mainWindow.setSelectedTileText(x, y);

                if (buildMode == BuildMode.INSPECT) {
                    TileType tileType = map.getTile(x, y).getType();
                    mainWindow.showStatusMessage("Tile (" + x + ", " + y + ") is " + tileType + ".");
                    repaint();
                    return;
                }

                if (engine.getSpeed() == GameSpeed.PAUSE) {
                    mainWindow.showStatusMessage("Cannot build while paused.");
                    return;
                }

                if (buildMode == BuildMode.ROAD) {
                    BuildResult result = map.tryBuildRoad(x, y);
                    mainWindow.showStatusMessage(buildRoadMessage(x, y, result));
                }

                repaint();
            }
        });
    }

    public void setBuildMode(BuildMode buildMode) {
        this.buildMode = buildMode;
    }

    private boolean isInsideMap(int x, int y) {
        return x >= 0 && y >= 0 && x < map.getWidth() && y < map.getHeight();
    }

    private String buildRoadMessage(int x, int y, BuildResult result) {
        if (result == null) return "Unknown result.";

        switch (result.name()) {
            case "SUCCESS":
                return "Road built successfully at (" + x + ", " + y + ")";
            case "ALREADY_ROAD":
                return "There is already a road here.";
            default:
                return "Cannot build road here.";
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {

                TileType tileType = map.getTile(x, y).getType();

                switch (tileType) {
                    case ROAD:
                        g.setColor(new Color(125, 125, 125));
                        break;
                    case CITY:
                        g.setColor(new Color(70, 120, 255));
                        break;
                    case INDUSTRY:
                        g.setColor(new Color(210, 70, 70));
                        break;
                    case FOREST:
                        g.setColor(new Color(60, 180, 75));
                        break;
                    case EMPTY:
                    default:
                        g.setColor(new Color(222, 204, 170));
                        break;
                }

                g.fillRect(x * tileSize, y * tileSize, tileSize, tileSize);

                g.setColor(new Color(90, 90, 90));
                g.drawRect(x * tileSize, y * tileSize, tileSize, tileSize);
            }
        }

        if (isInsideMap(hoveredX, hoveredY)) {
            g.setColor(new Color(255, 255, 0, 120));
            g.fillRect(hoveredX * tileSize, hoveredY * tileSize, tileSize, tileSize);
        }

        if (isInsideMap(selectedX, selectedY)) {
            g.setColor(new Color(255, 255, 255, 120));
            g.fillRect(selectedX * tileSize, selectedY * tileSize, tileSize, tileSize);

            g.setColor(Color.WHITE);
            g.drawRect(selectedX * tileSize, selectedY * tileSize, tileSize, tileSize);
        }
    }
}
