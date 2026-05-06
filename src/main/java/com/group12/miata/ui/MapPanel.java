package com.group12.miata.ui;

<<<<<<< HEAD
import javax.swing.*;
import java.awt.*;
=======
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
>>>>>>> develop
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import com.group12.miata.engine.GameEngine;
<<<<<<< HEAD
import com.group12.miata.engine.GameSpeed;
=======
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.garage.Garage;
import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;
>>>>>>> develop
import com.group12.miata.map.BuildResult;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;

public class MapPanel extends JPanel {

<<<<<<< HEAD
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
=======
    private final GameMap map;
    private final GameEngine engine;
    private final FleetManager fleetManager;
    private final int tileSize = 14;

    private static final Color EMPTY = new Color(198, 171, 127);
    private static final Color EMPTY_ALT = new Color(207, 181, 137);
    private static final Color ROAD = new Color(88, 92, 98);
    private static final Color ROAD_LINE = new Color(130, 135, 142);
    private static final Color CITY = new Color(74, 120, 210);
    private static final Color INDUSTRY = new Color(209, 80, 70);
    private static final Color FOREST = new Color(75, 165, 95);
    private static final Color GRID = new Color(55, 48, 39, 90);
    private static final Color VEHICLE = new Color(244, 205, 73);
    private static final Color GARAGE = new Color(190, 110, 220);

    public MapPanel(GameMap map, GameEngine engine, FleetManager fleetManager) {
>>>>>>> develop
        this.map = map;
        this.mainWindow = mainWindow;
        this.engine = engine;
        this.fleetManager = fleetManager;

        setBackground(new Color(24, 27, 32));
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

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawMapTiles(g2);
        drawGarages(g2);
        drawVehicles(g2);

        g2.dispose();
    }

    private void drawMapTiles(Graphics2D g) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {

                TileType tileType = map.getTile(x, y).getType();

                Color fill;
                switch (tileType) {
                    case ROAD:
<<<<<<< HEAD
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
=======
                        fill = ROAD;
                        break;
                    case CITY:
                        fill = CITY;
                        break;
                    case INDUSTRY:
                        fill = INDUSTRY;
                        break;
                    case FOREST:
                        fill = FOREST;
                        break;
                    case EMPTY:
                    default:
                        fill = ((x + y) % 2 == 0) ? EMPTY : EMPTY_ALT;
                        break;
                }

                int px = x * tileSize;
                int py = y * tileSize;

                g.setColor(fill);
                g.fillRoundRect(px, py, tileSize, tileSize, 3, 3);

                if (tileType == TileType.ROAD) {
                    g.setColor(ROAD_LINE);
                    g.fillRect(px + tileSize / 2 - 1, py + 2, 2, tileSize - 4);
                    g.fillRect(px + 2, py + tileSize / 2 - 1, tileSize - 4, 2);
                }

                if (tileType == TileType.CITY || tileType == TileType.INDUSTRY) {
                    g.setColor(new Color(255, 255, 255, 70));
                    g.fillRoundRect(px + 3, py + 3, tileSize - 6, tileSize - 6, 3, 3);
                }

                if (tileType == TileType.FOREST) {
                    g.setColor(new Color(35, 100, 55));
                    g.fillOval(px + 3, py + 2, tileSize - 6, tileSize - 5);
                }

                g.setColor(GRID);
                g.drawRect(px, py, tileSize, tileSize);
>>>>>>> develop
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
<<<<<<< HEAD
=======

    private void drawVehicles(Graphics2D g) {
        if (fleetManager == null) {
            return;
        }

        for (Vehicle vehicle : fleetManager.getAllVehicles()) {
            Lane position = vehicle.getCurrentPosition();

            if (position == null) {
                continue;
            }

            int px = position.x() * tileSize;
            int py = position.y() * tileSize;

            g.setColor(new Color(0, 0, 0, 90));
            g.fillOval(px + 3, py + 4, tileSize - 4, tileSize - 4);

            g.setColor(VEHICLE);
            g.fillOval(px + 2, py + 2, tileSize - 4, tileSize - 4);

            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(1.5f));
            g.drawOval(px + 2, py + 2, tileSize - 4, tileSize - 4);
        }
    }

    private void drawGarages(Graphics2D g) {
        if (fleetManager == null) {
            return;
        }

        for (Garage garage : fleetManager.getAllGarages()) {
            int px = garage.getX() * tileSize;
            int py = garage.getY() * tileSize;

            g.setColor(new Color(0, 0, 0, 100));
            g.fillRoundRect(px + 2, py + 3, tileSize - 3, tileSize - 3, 4, 4);

            g.setColor(GARAGE);
            g.fillRoundRect(px + 2, py + 2, tileSize - 4, tileSize - 4, 4, 4);

            g.setColor(Color.WHITE);
            g.drawLine(px + 4, py + 5, px + tileSize - 4, py + 5);

            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(1.4f));
            g.drawRoundRect(px + 2, py + 2, tileSize - 4, tileSize - 4, 4, 4);
        }
    }
>>>>>>> develop
}
