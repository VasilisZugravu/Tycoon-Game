package com.group12.miata.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiConsumer;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;

public class GameMapPanel extends JPanel {
    private static final int TILE_SIZE = 18;
    private static final Font LABEL_FONT = new Font("Roboto", Font.BOLD, 12);
    private static final Font COORD_FONT = new Font("Roboto", Font.BOLD, 9);
    private static final Font POPUP_FONT = new Font("Roboto", Font.BOLD, 12);
    private static final int[][] DIRECTIONS = {{0,-1},{1,0},{0,1},{-1,0}};

    private final GameUiController controller;
    private final SelectedTilePanel selectedTilePanel;
    private final JLabel statusLabel;
    private final Runnable hudRefresh;
    private final BiConsumer<Integer, Integer> roadBuildListener;
    // callback into MainWindow for forest popup and traffic light edit dialog
    private MainWindow mainWindow;

    private final Random random = new Random(12);
    private final List<TrafficDot> trafficDots = new ArrayList<>();

    private UiMode currentMode = UiMode.INSPECT;
    private int hoveredX = -1, hoveredY = -1;
    private int selectedX = -1, selectedY = -1;
    private float pulsePhase = 0.0f;
    private String popupText;
    private Color popupColor = new Color(255, 220, 120);
    private int popupTileX = -1, popupTileY = -1;
    private int popupLifetime = 0;

    public GameMapPanel(GameUiController controller, SelectedTilePanel selectedTilePanel, JLabel statusLabel,
                        Runnable hudRefresh, BiConsumer<Integer, Integer> roadBuildListener) {
        this.controller = controller;
        this.selectedTilePanel = selectedTilePanel;
        this.statusLabel = statusLabel;
        this.hudRefresh = hudRefresh;
        this.roadBuildListener = roadBuildListener;

        setPreferredSize(new Dimension(controller.getMapWidth() * TILE_SIZE, controller.getMapHeight() * TILE_SIZE));
        setBackground(new Color(38, 43, 38));
        startAnimationTimer();

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)  { updateHoveredTile(e.getX(), e.getY()); }
            @Override public void mouseExited(MouseEvent e) { hoveredX = -1; hoveredY = -1; statusLabel.setText("Ready."); hudRefresh.run(); repaint(); }
            @Override public void mouseClicked(MouseEvent e) { handleClick(e.getX(), e.getY()); }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
        
        // Keyboard handler for route assignment
        setFocusable(true);
        addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent e) {
                if (currentMode == UiMode.ASSIGN_ROUTE) {
                    if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER) {
                        controller.confirmRoute();
                        setMode(UiMode.INSPECT);
                        statusLabel.setText("✅  Route assigned!");
                        javax.swing.JOptionPane.showMessageDialog(GameMapPanel.this, 
                            "Route assigned successfully!", 
                            "Route Assignment", 
                            javax.swing.JOptionPane.INFORMATION_MESSAGE);
                    } else if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ESCAPE) {
                        controller.cancelRouteAssignment();
                        setMode(UiMode.INSPECT);
                        statusLabel.setText("❌  Route assignment cancelled.");
                    }
                }
            }
        });
    }

    public void setMainWindow(MainWindow mw) { this.mainWindow = mw; }

    public void setMode(UiMode mode) {
        this.currentMode = mode;
        if (mode == UiMode.ASSIGN_ROUTE) {
            requestFocusInWindow();
            statusLabel.setText("🗺️  Route assignment — click stops to add to route. Press ENTER to confirm or ESC to cancel.");
        }
        hudRefresh.run();
        repaint();
    }

    /** Called after forest payment accepted — updates tile display and fires road build listener. */
    public void onForestPaymentComplete(int x, int y) {
        selectedTilePanel.setTile(controller.getTileAt(x, y));
        roadBuildListener.accept(x, y);
        repaint();
    }

    // ── Click handling ────────────────────────────────────────────────────────

    private void handleClick(int mouseX, int mouseY) {
        int x = mouseX / TILE_SIZE;
        int y = mouseY / TILE_SIZE;
        if (!isInsideMap(x, y)) return;

        selectedX = x;
        selectedY = y;

        switch (currentMode) {
            case INSPECT -> handleInspectClick(x, y);
            case BUILD_ROAD -> handleBuildRoadClick(x, y);
            case PLACE_TRAFFIC_LIGHT -> handlePlaceTrafficLightClick(x, y);
            case PLACE_BUS_STOP -> handlePlaceStopClick(x, y, false);
            case PLACE_FREIGHT_STOP -> handlePlaceStopClick(x, y, true);
            case PLACE_GARAGE -> handlePlaceGarageClick(x, y);
            case ASSIGN_ROUTE -> handleAssignRouteClick(x, y);
        }

        hudRefresh.run();
        repaint();
    }

    private void handleInspectClick(int x, int y) {
        UiTile tile = controller.getTileAt(x, y);
        
        // Check if clicking a vehicle first
        com.group12.miata.logic.vehicles.Vehicle vehicle = controller.getVehicleAt(x, y);
        if (vehicle != null) {
            selectedTilePanel.showVehicleInfo(vehicle);
            statusLabel.setText("Selected vehicle #" + vehicle.getId() + " at (" + x + "," + y + ")");
            return;
        }

        // Then check tile-specific handlers
        selectedTilePanel.setTile(tile);

        if (controller.isTrafficLightAt(x, y) && mainWindow != null) {
            mainWindow.showTrafficLightEditDialog(x, y);
        } else if (tile.getType() == UiTileType.GARAGE && mainWindow != null) {
            java.util.List<com.group12.miata.logic.vehicles.Vehicle> vehicles = controller.getGarageVehicles(x, y);
            selectedTilePanel.showGarageInfo(x, y, vehicles);
            statusLabel.setText("Garage at (" + x + "," + y + ") — opening dealership.");
            mainWindow.showDealershipDialog(x, y);
        } else {
            statusLabel.setText("Inspecting (" + x + ", " + y + ") — " + tile.getTitle());
        }
    }

    private void handleBuildRoadClick(int x, int y) {
        UiBuildResult result = controller.tryBuildRoad(x, y);

        if (result == UiBuildResult.REQUIRES_FOREST_PAYMENT) {
            // Delegate to MainWindow modal — do not show popup here
            if (mainWindow != null) {
                mainWindow.showForestPaymentDialog(x, y);
            }
            return;
        }

        statusLabel.setText(toFriendlyMessage(result, x, y));
        showBuildPopup(result, x, y);
        if (result == UiBuildResult.SUCCESS) {
            roadBuildListener.accept(x, y);
        }
        selectedTilePanel.setTile(controller.getTileAt(x, y));
    }

    private void handlePlaceTrafficLightClick(int x, int y) {
        UiTile tile = controller.getTileAt(x, y);
        if (tile.getType() != UiTileType.ROAD) {
            statusLabel.setText("🚦  Traffic lights can only be placed on roads.");
            showBuildPopup(UiBuildResult.ERROR_NOT_A_ROAD, x, y);
            return;
        }

        // Ask phase duration before placing
        JTextField input = new JTextField("10", 6);
        JPanel panel = new JPanel(new java.awt.GridLayout(0, 1, 4, 4));
        panel.add(new JLabel("<html><b>Place Traffic Light at (" + x + ", " + y + ")</b></html>"));
        panel.add(new JLabel("Phase duration (ticks):"));
        panel.add(input);

        int choice = JOptionPane.showConfirmDialog(SwingUtilities.getWindowAncestor(this),
                panel, "Traffic Light", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) { statusLabel.setText("Cancelled."); return; }

        int duration;
        try {
            duration = Integer.parseInt(input.getText().trim());
            if (duration < 1) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            statusLabel.setText("⚠  Phase duration must be a positive integer.");
            return;
        }

        UiBuildResult result = controller.placeTrafficLight(x, y, duration);
        statusLabel.setText(toFriendlyMessage(result, x, y));
        showBuildPopup(result, x, y);
        selectedTilePanel.setTile(controller.getTileAt(x, y));
    }

    private void handlePlaceStopClick(int x, int y, boolean isFreight) {
        UiBuildResult result = isFreight ? controller.placeFreightStop(x, y) : controller.placeBusStop(x, y);
        String icon = isFreight ? "📦" : "🚌";
        String name = isFreight ? "Freight Stop" : "Bus Stop";
        if (result == UiBuildResult.SUCCESS) {
            statusLabel.setText(icon + "  " + name + " placed at (" + x + "," + y + ").");
        } else {
            statusLabel.setText(toFriendlyMessage(result, x, y));
        }
        showBuildPopup(result, x, y);
        selectedTilePanel.setTile(controller.getTileAt(x, y));
    }

    private void handlePlaceGarageClick(int x, int y) {
        UiBuildResult result = controller.placeGarage(x, y);
        if (result == UiBuildResult.SUCCESS) {
            statusLabel.setText("🏠  Garage built at (" + x + "," + y + "). Open Dealership to buy vehicles.");
            showBuildPopup(result, x, y);
            selectedTilePanel.setTile(controller.getTileAt(x, y));
            // Immediately open dealership dialog so player can buy a vehicle
            if (mainWindow != null) mainWindow.showDealershipDialog(x, y);
        } else {
            statusLabel.setText(toFriendlyMessage(result, x, y));
            showBuildPopup(result, x, y);
        }
    }
    
    private void handleAssignRouteClick(int x, int y) {
        UiTile tile = controller.getTileAt(x, y);
        boolean isStop = tile.getType() == UiTileType.BUS_STOP || tile.getType() == UiTileType.FREIGHT_STOP;
        
        if (isStop) {
            controller.addStopToRoute(x, y);
            statusLabel.setText("✅  Added stop at (" + x + "," + y + "). Press ENTER to confirm or ESC to cancel.");
        } else {
            statusLabel.setText("⚠️  Click on a bus stop or freight stop to add to route.");
        }
        repaint();
    }

    // ── Hover preview ─────────────────────────────────────────────────────────

    private void updateHoveredTile(int mouseX, int mouseY) {
        int x = mouseX / TILE_SIZE;
        int y = mouseY / TILE_SIZE;

        if (!isInsideMap(x, y)) {
            hoveredX = -1; hoveredY = -1;
            statusLabel.setText("Ready.");
        } else {
            hoveredX = x; hoveredY = y;
            UiTile tile = controller.getTileAt(x, y);

            switch (currentMode) {
                case BUILD_ROAD -> {
                    UiBuildResult preview = previewBuildResult(x, y);
                    if (tile.getType() == UiTileType.FOREST) {
                        statusLabel.setText("🌲  Forest at (" + x + "," + y + ") — road costs extra $" + controller.getForestExtraCost());
                    } else if (preview == UiBuildResult.SUCCESS) {
                        statusLabel.setText("Build Road: $" + controller.getRoadBuildCost() + " at (" + x + "," + y + ")");
                    } else if (preview == UiBuildResult.ERROR_ALREADY_ROAD) {
                        statusLabel.setText("Already a road at (" + x + "," + y + ")");
                    } else if (preview == UiBuildResult.ERROR_OCCUPIED_BY_CITY_OR_INDUSTRY) {
                        statusLabel.setText("Occupied tile at (" + x + "," + y + ")");
                    } else {
                        statusLabel.setText("Cannot build at (" + x + "," + y + ")");
                    }
                }
                case PLACE_TRAFFIC_LIGHT -> {
                    if (tile.getType() == UiTileType.ROAD && controller.isTrafficLightAt(x, y)) {
                        statusLabel.setText("🚦  Traffic light already here — inspect to edit.");
                    } else if (tile.getType() == UiTileType.ROAD) {
                        statusLabel.setText("🚦  Place traffic light at (" + x + "," + y + ") — $" + controller.getTrafficLightCost());
                    } else {
                        statusLabel.setText("🚦  Must click a road tile.");
                    }
                }
                default -> statusLabel.setText("Hovering: (" + x + "," + y + ") — " + tile.getTitle());
            }
        }

        hudRefresh.run();
        repaint();
    }

    private UiBuildResult previewBuildResult(int x, int y) {
        if (!isInsideMap(x, y)) return UiBuildResult.ERROR_OUT_OF_BOUNDS;
        UiTile tile = controller.getTileAt(x, y);
        if (tile.getType() == UiTileType.CITY || tile.getType() == UiTileType.INDUSTRY)
            return UiBuildResult.ERROR_OCCUPIED_BY_CITY_OR_INDUSTRY;
        if (tile.getType() == UiTileType.ROAD) return UiBuildResult.ERROR_ALREADY_ROAD;
        return UiBuildResult.SUCCESS;
    }

    private boolean isInsideMap(int x, int y) {
        return x >= 0 && x < controller.getMapWidth() && y >= 0 && y < controller.getMapHeight();
    }

    private String toFriendlyMessage(UiBuildResult result, int x, int y) {
        return switch (result) {
            case SUCCESS                          -> "✅  Road built at (" + x + "," + y + ") — $" + controller.getRoadBuildCost();
            case ERROR_ALREADY_ROAD               -> "⚠  Already a road here.";
            case ERROR_OCCUPIED_BY_CITY_OR_INDUSTRY -> "⚠  Cannot build — tile is occupied.";
            case ERROR_INSUFFICIENT_FUNDS         -> "⚠  Not enough funds.";
            case ERROR_OUT_OF_BOUNDS              -> "⚠  Outside map.";
            case ERROR_NOT_A_ROAD                 -> "⚠  Traffic lights require a road tile.";
            case ERROR_NOT_A_CROSSROADS           -> "⚠  Traffic lights require a crossroads (3+ connections).";
            case ERROR_ALREADY_HAS_TRAFFIC_LIGHT  -> "⚠  Traffic light already placed here.";
            default                               -> "⚠  Action failed.";
        };
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        for (int y = 0; y < controller.getMapHeight(); y++) {
            for (int x = 0; x < controller.getMapWidth(); x++) {
                UiTile tile = controller.getTileAt(x, y);
                int px = x * TILE_SIZE;
                int py = y * TILE_SIZE;

                paintBaseTile(g2, tile, x, y, px, py);
                paintTileContent(g2, tile, x, y, px, py);
            }
        }

        paintLocationLabels(g2);

        if (hoveredX >= 0 && hoveredY >= 0) {
            paintHover(g2);
        }

        if (selectedX >= 0 && selectedY >= 0) {
            paintSelection(g2);
        }

        paintTrafficLights(g2);
        paintTraffic(g2);
        paintPopup(g2);

        g2.dispose();
    }

    private void paintBaseTile(Graphics2D g2, UiTile tile, int x, int y, int px, int py) {
        Color base = switch (tile.getType()) {
            case EMPTY        -> terrainTone(x, y);
            case ROAD         -> shiftColor(terrainTone(x, y), 8, 8, 8);
            case CITY         -> shiftColor(terrainTone(x, y), -4, 10, 18);
            case INDUSTRY     -> shiftColor(terrainTone(x, y), 34, 18, -18);
            case FOREST       -> shiftColor(terrainTone(x, y), -18, 14, -22);
            case BUS_STOP     -> shiftColor(terrainTone(x, y), 8, 8, 8);   // road-like base
            case FREIGHT_STOP -> shiftColor(terrainTone(x, y), 8, 8, 8);
            case GARAGE       -> shiftColor(terrainTone(x, y), 8, 8, 8);
        };

        g2.setColor(base);
        g2.fillRect(px, py, TILE_SIZE, TILE_SIZE);

        if (tile.getType() == UiTileType.EMPTY) {
            g2.setColor(new Color(88, 98, 82, 28));
            if (((x * 19) + (y * 11)) % 5 == 0) {
                g2.fillOval(px + 2, py + 3, 4, 3);
            }
            if (((x * 13) + (y * 23)) % 7 == 0) {
                g2.fillOval(px + 11, py + 10, 3, 3);
            }
        }

        g2.setColor(new Color(0, 0, 0, 35));
        g2.drawLine(px, py + TILE_SIZE - 1, px + TILE_SIZE - 1, py + TILE_SIZE - 1);
        g2.drawLine(px + TILE_SIZE - 1, py, px + TILE_SIZE - 1, py + TILE_SIZE - 1);

        g2.setColor(new Color(95, 95, 95, 90));
        g2.drawRect(px, py, TILE_SIZE, TILE_SIZE);
    }

    private void paintTileContent(Graphics2D g2, UiTile tile, int x, int y, int px, int py) {
        switch (tile.getType()) {
            case ROAD     -> paintRoad(g2, x, y, px, py);
            case CITY     -> {
                Color lowRise = cityTone(x, y, 0);
                Color midRise = cityTone(x, y, 1);
                Color tower = cityTone(x, y, 2);

                g2.setColor(new Color(175, 215, 255, 70));
                g2.drawRoundRect(px + 1, py + 1, TILE_SIZE - 3, TILE_SIZE - 3, 5, 5);

                g2.setColor(lowRise);
                g2.fillRect(px + 2, py + 8, 5, TILE_SIZE - 10);
                g2.setColor(midRise);
                g2.fillRect(px + 7, py + 5, 5, TILE_SIZE - 7);
                g2.setColor(tower);
                g2.fillRect(px + 12, py + 3, 4, TILE_SIZE - 5);

                g2.setColor(new Color(25, 45, 70, 150));
                g2.fillRect(px + 7, py + 12, 9, 3);

                paintCityWindows(g2, px + 3, py + 10, 3);
                paintCityWindows(g2, px + 8, py + 7, 3);
                paintCityWindows(g2, px + 13, py + 5, 2);
            }
            case INDUSTRY -> {
                g2.setColor(new Color(224, 184, 76));
                g2.fillRect(px + 3, py + 7, TILE_SIZE - 6, 6);
                g2.fillRect(px + 5, py + 4, 3, 5);
                g2.fillRect(px + 11, py + 2, 3, 7);
                g2.setColor(new Color(240, 202, 104));
                g2.drawRect(px + 3, py + 7, TILE_SIZE - 6, 6);
                g2.drawRect(px + 5, py + 4, 3, 5);
                g2.drawRect(px + 11, py + 2, 3, 7);
            }
            case EMPTY -> {
                g2.setColor(new Color(78, 84, 78, 70));
                g2.fillRect(px + 6, py + 6, 2, 2);
                g2.fillRect(px + 11, py + 9, 2, 2);
                g2.fillRect(px + 8, py + 12, 1, 1);
            }
            case FOREST -> paintForest(g2, x, y, px, py);
            case BUS_STOP -> {
                // Road-like base + blue shelter icon
                paintRoad(g2, x, y, px, py);
                g2.setColor(new Color(40, 120, 220, 200));
                g2.fillRoundRect(px + 3, py + 3, TILE_SIZE - 6, 8, 4, 4);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Dialog", Font.BOLD, 7));
                g2.drawString("BUS", px + 5, py + 10);
            }
            case FREIGHT_STOP -> {
                // Road-like base + orange freight icon
                paintRoad(g2, x, y, px, py);
                g2.setColor(new Color(210, 120, 20, 200));
                g2.fillRoundRect(px + 3, py + 3, TILE_SIZE - 6, 8, 4, 4);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Dialog", Font.BOLD, 7));
                g2.drawString("FRT", px + 5, py + 10);
            }
            case GARAGE -> {
                // Road-like base + brown garage building icon
                paintRoad(g2, x, y, px, py);
                g2.setColor(new Color(140, 90, 40, 220));
                g2.fillRect(px + 3, py + 5, TILE_SIZE - 6, TILE_SIZE - 8);
                g2.setColor(new Color(100, 65, 25));
                g2.fillRect(px + 6, py + 5, TILE_SIZE - 12, 3); // roof ridge
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Dialog", Font.BOLD, 7));
                g2.drawString("GRG", px + 5, py + 14);
            }
        }
    }

    private void paintForest(Graphics2D g2, int x, int y, int px, int py) {
        // Tree trunk
        g2.setColor(new Color(101, 68, 32));
        g2.fillRect(px + 8, py + 12, 3, 4);
        // Canopy layers (darker green, 3 triangular blobs)
        int variation = Math.floorMod(x * 13 + y * 7, 20);
        g2.setColor(new Color(38 + variation, 106 + variation / 2, 36));
        g2.fillOval(px + 3,  py + 5,  12, 9);
        g2.setColor(new Color(52 + variation, 128 + variation / 2, 48));
        g2.fillOval(px + 5,  py + 2,  8,  8);
        g2.setColor(new Color(44 + variation, 118 + variation / 2, 40));
        g2.fillOval(px + 1,  py + 8,  7,  6);
    }

    private void paintRoad(Graphics2D g2, int x, int y, int px, int py) {
        boolean north = isRoadAt(x, y - 1);
        boolean south = isRoadAt(x, y + 1);
        boolean west = isRoadAt(x - 1, y);
        boolean east = isRoadAt(x + 1, y);
        int center = TILE_SIZE / 2;
        int roadWidth = 8;
        int halfRoad = roadWidth / 2;
        int left = px + center - halfRoad;
        int top = py + center - halfRoad;

        g2.setColor(new Color(235, 220, 160, 20));
        g2.fillRoundRect(left - 1, top - 1, roadWidth + 2, roadWidth + 2, 6, 6);

        g2.setColor(new Color(168, 168, 168));
        g2.fillRoundRect(left, top, roadWidth, roadWidth, 4, 4);

        if (north) {
            g2.fillRect(left, py, roadWidth, center);
        }
        if (south) {
            g2.fillRect(left, py + center, roadWidth, TILE_SIZE - center);
        }
        if (west) {
            g2.fillRect(px, top, center, roadWidth);
        }
        if (east) {
            g2.fillRect(px + center, top, TILE_SIZE - center, roadWidth);
        }

        if (!north && !south && !west && !east) {
            g2.fillRect(px + 3, top, TILE_SIZE - 6, roadWidth);
        }

        g2.setColor(new Color(52, 52, 52, 140));
        if (north) {
            g2.drawLine(left, py, left, py + center);
            g2.drawLine(left + roadWidth - 1, py, left + roadWidth - 1, py + center);
        }
        if (south) {
            g2.drawLine(left, py + center, left, py + TILE_SIZE - 1);
            g2.drawLine(left + roadWidth - 1, py + center, left + roadWidth - 1, py + TILE_SIZE - 1);
        }
        if (west) {
            g2.drawLine(px, top, px + center, top);
            g2.drawLine(px, top + roadWidth - 1, px + center, top + roadWidth - 1);
        }
        if (east) {
            g2.drawLine(px + center, top, px + TILE_SIZE - 1, top);
            g2.drawLine(px + center, top + roadWidth - 1, px + TILE_SIZE - 1, top + roadWidth - 1);
        }

        g2.setColor(new Color(240, 240, 240, 170));
        if (north) {
            g2.drawLine(px + center, py + 1, px + center, py + center - 1);
        }
        if (south) {
            g2.drawLine(px + center, py + center, px + center, py + TILE_SIZE - 2);
        }
        if (west) {
            g2.drawLine(px + 1, py + center, px + center, py + center);
        }
        if (east) {
            g2.drawLine(px + center, py + center, px + TILE_SIZE - 2, py + center);
        }
        if (!north && !south && !west && !east) {
            g2.drawLine(px + 4, py + center, px + TILE_SIZE - 5, py + center);
        }
    }

    private void paintHover(Graphics2D g2) {
        int px = hoveredX * TILE_SIZE;
        int py = hoveredY * TILE_SIZE;

        if (currentMode == UiMode.BUILD_ROAD) {
            UiBuildResult preview = previewBuildResult(hoveredX, hoveredY);

            if (preview == UiBuildResult.SUCCESS) {
                g2.setColor(new Color(100, 201, 107, 92));
                g2.fillRect(px, py, TILE_SIZE, TILE_SIZE);
                g2.setColor(new Color(100, 201, 107, 220));
                paintRoadGhost(g2, px, py, new Color(188, 236, 176, 185));
            } else {
                g2.setColor(new Color(211, 91, 91, 92));
                g2.fillRect(px, py, TILE_SIZE, TILE_SIZE);
                g2.setColor(new Color(211, 91, 91, 220));
                paintRoadGhost(g2, px, py, new Color(233, 171, 171, 165));
            }
        } else {
            g2.setColor(new Color(214, 168, 79, 52));
            g2.fillRect(px, py, TILE_SIZE, TILE_SIZE);
            g2.setColor(new Color(231, 194, 109, 210));
        }

        g2.drawRect(px, py, TILE_SIZE, TILE_SIZE);
        g2.drawRect(px + 1, py + 1, TILE_SIZE - 2, TILE_SIZE - 2);
    }

    private void paintSelection(Graphics2D g2) {
        int px = selectedX * TILE_SIZE;
        int py = selectedY * TILE_SIZE;
        int pulseAlpha = 80 + (int) (Math.sin(pulsePhase) * 40);
        Color selectionFill = currentMode == UiMode.BUILD_ROAD
                ? new Color(214, 168, 79, pulseAlpha)
                : new Color(140, 188, 255, pulseAlpha);
        Color selectionBorder = currentMode == UiMode.BUILD_ROAD
                ? new Color(231, 194, 109)
                : new Color(160, 210, 255);

        // Outer glow effect
        g2.setColor(new Color(selectionBorder.getRed(), selectionBorder.getGreen(), selectionBorder.getBlue(), 30));
        g2.drawRect(px - 2, py - 2, TILE_SIZE + 4, TILE_SIZE + 4);

        g2.setColor(selectionFill);
        g2.fillRect(px, py, TILE_SIZE, TILE_SIZE);

        g2.setColor(selectionBorder);
        g2.drawRect(px, py, TILE_SIZE, TILE_SIZE);
        g2.drawRect(px + 1, py + 1, TILE_SIZE - 2, TILE_SIZE - 2);

        g2.setFont(COORD_FONT);
        g2.setColor(new Color(255, 245, 200));
        g2.drawString(selectedX + "," + selectedY, px + 2, py + 12);
    }

    private void paintLocationLabels(Graphics2D g2) {
        g2.setFont(LABEL_FONT);
        drawLabel(g2, "Westhaven", 3, 3);
        drawLabel(g2, "Northport", 19, 9);
        drawLabel(g2, "Southgate", 34, 29);
        drawLabel(g2, "Iron Mine", 27, 7);
        drawLabel(g2, "Steel Works", 39, 17);
        drawLabel(g2, "Logistics Yard", 14, 37);
    }

    private void drawLabel(Graphics2D g2, String text, int x, int y) {
        int px = x * TILE_SIZE;
        int py = y * TILE_SIZE - 4;
        g2.setColor(new Color(0, 0, 0, 170));
        g2.drawString(text, px + 1, py + 1);
        g2.setColor(new Color(230, 230, 230));
        g2.drawString(text, px, py);
    }

    private void paintRoadGhost(Graphics2D g2, int px, int py, Color color) {
        g2.setColor(color);
        g2.fillRect(px + 4, py + 7, TILE_SIZE - 8, 4);
        g2.drawLine(px + 4, py + TILE_SIZE / 2, px + TILE_SIZE - 5, py + TILE_SIZE / 2);
    }

    private void paintPopup(Graphics2D g2) {
        if (popupLifetime <= 0 || popupText == null) {
            return;
        }

        int px = popupTileX * TILE_SIZE + 2;
        int py = popupTileY * TILE_SIZE - (26 - popupLifetime / 2);

        g2.setFont(POPUP_FONT);
        g2.setColor(new Color(0, 0, 0, 140));
        g2.drawString(popupText, px + 1, py + 1);
        g2.setColor(popupColor);
        g2.drawString(popupText, px, py);
    }

    private void paintTrafficLights(Graphics2D g2) {
        for (int y = 0; y < controller.getMapHeight(); y++) {
            for (int x = 0; x < controller.getMapWidth(); x++) {
                if (!controller.isTrafficLightAt(x, y)) continue;
                int px = x * TILE_SIZE;
                int py = y * TILE_SIZE;
                // Pole
                g2.setColor(new Color(40, 40, 40));
                g2.fillRect(px + TILE_SIZE - 5, py + 3, 2, 10);
                // Housing box
                g2.setColor(new Color(30, 30, 30));
                g2.fillRoundRect(px + TILE_SIZE - 7, py + 2, 6, 9, 2, 2);
                // Phase-based colour — alternate green/red using tick parity
                boolean green = (controller.getTickCount() / Math.max(1, controller.getTrafficLightPhaseDuration(x, y))) % 2 == 0;
                g2.setColor(green ? new Color(60, 220, 60) : new Color(220, 50, 50));
                g2.fillOval(px + TILE_SIZE - 6, py + 3, 4, 4);
            }
        }
    }

    private void paintTraffic(Graphics2D g2) {
        Map<Lane, Vehicle> vehicles = controller.getActiveVehicles();
        if (vehicles == null || vehicles.isEmpty()) return;

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (Map.Entry<Lane, Vehicle> entry : vehicles.entrySet()) {
            Lane lane = entry.getKey();
            Vehicle v  = entry.getValue();

            int px = lane.x() * TILE_SIZE + TILE_SIZE / 2;
            int py = lane.y() * TILE_SIZE + TILE_SIZE / 2;

            // Pick colour + size by vehicle type
            Color body;
            int w, h;
            switch (v.getType()) {
                case BUS   -> { body = new Color(30, 100, 220);  w = 14; h = 10; }
                case TRUCK -> { body = new Color(180, 100, 30);  w = 13; h = 9; }
                default    -> { body = new Color(240, 200, 40);  w = 12; h = 8; }  // CAR
            }

            // Rotate bounding box to match direction of travel
            boolean horizontal = switch (lane.direction()) {
                case EAST, WEST -> true;
                default         -> false;
            };
            int rw = horizontal ? w : h;
            int rh = horizontal ? h : w;

            // Shadow
            g2.setColor(new Color(0, 0, 0, 90));
            g2.fillRoundRect(px - rw / 2 + 1, py - rh / 2 + 1, rw, rh, 2, 2);

            // Body
            g2.setColor(body);
            g2.fillRoundRect(px - rw / 2, py - rh / 2, rw, rh, 2, 2);

            // Highlight
            g2.setColor(new Color(255, 255, 255, 90));
            g2.fillOval(px - rw / 2 + 1, py - rh / 2 + 1, rw / 2, rh / 2);
        }
    }

    private void showBuildPopup(UiBuildResult result, int x, int y) {
        popupTileX = x;
        popupTileY = y;
        popupLifetime = 26;

        if (result == UiBuildResult.SUCCESS) {
            popupText = "-$" + controller.getRoadBuildCost();
            popupColor = new Color(240, 193, 90);
        } else if (result == UiBuildResult.ERROR_INSUFFICIENT_FUNDS) {
            popupText = "NO FUNDS";
            popupColor = new Color(255, 120, 120);
        } else if (result == UiBuildResult.ERROR_OCCUPIED_BY_CITY_OR_INDUSTRY) {
            popupText = "OCCUPIED";
            popupColor = new Color(255, 140, 140);
        } else if (result == UiBuildResult.ERROR_ALREADY_ROAD) {
            popupText = "IN USE";
            popupColor = new Color(255, 170, 120);
        } else {
            popupText = "BLOCKED";
            popupColor = new Color(255, 150, 150);
        }
    }

    private void startAnimationTimer() {
        Timer timer = new Timer(40, e -> {
            pulsePhase += 0.18f;
            if (pulsePhase > Math.PI * 2) {
                pulsePhase -= (float) (Math.PI * 2);
            }

            if (popupLifetime > 0) {
                popupLifetime--;
            }

            updateTraffic();
            repaint();
        });
        timer.start();
    }

    private Color cityTone(int x, int y, int layer) {
        int variation = Math.floorMod((x * 31) + (y * 17) + (layer * 23), 26);
        return switch (layer) {
            case 0 -> new Color(97 + variation / 2, 176 + variation / 3, 255 - variation / 4);
            case 1 -> new Color(112 + variation / 2, 191 + variation / 3, 255 - variation / 5);
            default -> new Color(140 + variation / 3, 207 + variation / 4, 255);
        };
    }

    private Color terrainTone(int x, int y) {
        int wave = Math.floorMod((x * 17) + (y * 29), 18) - 9;
        int patch = Math.floorMod((x * 7) + (y * 13), 14) - 7;
        int red = clamp(76 + wave / 3 + patch / 4);
        int green = clamp(82 + wave + patch / 2);
        int blue = clamp(75 + wave / 4 - patch / 5);
        return new Color(red, green, blue);
    }

    private Color shiftColor(Color color, int dr, int dg, int db) {
        return new Color(
                clamp(color.getRed() + dr),
                clamp(color.getGreen() + dg),
                clamp(color.getBlue() + db)
        );
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private void paintCityWindows(Graphics2D g2, int startX, int startY, int rows) {
        g2.setColor(new Color(245, 230, 145, 170));
        for (int row = 0; row < rows; row++) {
            g2.fillRect(startX, startY + row * 3, 1, 1);
            g2.fillRect(startX + 2, startY + row * 3, 1, 1);
        }
    }

    private boolean isRoadAt(int x, int y) {
        if (!isInsideMap(x, y)) {
            return false;
        }
        return controller.getTileAt(x, y).getType() == UiTileType.ROAD;
    }

    private void updateTraffic() {
        ensureTrafficDots();

        float step = switch (controller.getCurrentSpeed()) {
            case PAUSED -> 0.0f;
            case NORMAL -> 0.045f;
            case FAST -> 0.075f;
            case VERY_FAST -> 0.11f;
        };

        if (step == 0.0f) {
            return;
        }

        for (TrafficDot dot : trafficDots) {
            dot.progress += step;
            if (dot.progress >= 1.0f) {
                dot.x += dot.dx;
                dot.y += dot.dy;
                dot.progress = 0.0f;
                if (!chooseNextDirection(dot)) {
                    respawnTrafficDot(dot);
                }
            }
        }
    }

    private void ensureTrafficDots() {
        int targetCount = 14;
        while (trafficDots.size() < targetCount) {
            TrafficDot dot = new TrafficDot();
            respawnTrafficDot(dot);
            trafficDots.add(dot);
        }
    }

    private boolean chooseNextDirection(TrafficDot dot) {
        List<int[]> options = new ArrayList<>();
        for (int[] direction : DIRECTIONS) {
            int nextX = dot.x + direction[0];
            int nextY = dot.y + direction[1];
            if (!isRoadAt(nextX, nextY)) {
                continue;
            }
            if (direction[0] == -dot.dx && direction[1] == -dot.dy) {
                continue;
            }
            options.add(direction);
        }

        if (options.isEmpty()) {
            for (int[] direction : DIRECTIONS) {
                int nextX = dot.x + direction[0];
                int nextY = dot.y + direction[1];
                if (isRoadAt(nextX, nextY)) {
                    options.add(direction);
                }
            }
        }

        if (options.isEmpty()) {
            return false;
        }

        int[] selected = options.get(random.nextInt(options.size()));
        dot.dx = selected[0];
        dot.dy = selected[1];
        return true;
    }

    private void respawnTrafficDot(TrafficDot dot) {
        for (int attempt = 0; attempt < 120; attempt++) {
            int x = random.nextInt(controller.getMapWidth());
            int y = random.nextInt(controller.getMapHeight());
            if (!isRoadAt(x, y)) {
                continue;
            }

            List<int[]> options = new ArrayList<>();
            for (int[] direction : DIRECTIONS) {
                if (isRoadAt(x + direction[0], y + direction[1])) {
                    options.add(direction);
                }
            }
            if (options.isEmpty()) {
                continue;
            }

            int[] selected = options.get(random.nextInt(options.size()));
            dot.x = x;
            dot.y = y;
            dot.dx = selected[0];
            dot.dy = selected[1];
            dot.progress = random.nextFloat();
            dot.color = random.nextBoolean()
                    ? new Color(255, 246, 176)
                    : new Color(252, 252, 252);
            return;
        }
    }

    private static class TrafficDot {
        int x;
        int y;
        int dx;
        int dy;
        float progress;
        Color color;
    }
}
