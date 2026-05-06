package com.group12.miata.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.BusStop;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.transport.FreightStop;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;

public class MainWindow extends JFrame {

    private final GameEngine engine;
    private final GameMap map;
    private final FleetManager fleetManager;
    private final StopManager stopManager;
    private MapPanel mapPanel;

    // Status
    private JLabel statusLabel;
    private JLabel fundsLabel;
    private JLabel speedLabel;

    // Fleet panel
    private JComboBox<VehicleModels> buyCombo;
    private JComboBox<String> vehicleCombo;
    private JLabel fleetInfoLabel;
    private final List<Stop> pendingRoute = new ArrayList<>();

    // Tool buttons
    private JButton roadBtn, busStopBtn, freightBtn, routeBtn, inspectBtn;
    private MapPanel.ClickMode currentMode = MapPanel.ClickMode.BUILD_ROAD;

    // Theme
    private static final Color BG     = new Color(24, 27, 32);
    private static final Color PANEL  = new Color(34, 39, 46);
    private static final Color CARD   = new Color(43, 49, 58);
    private static final Color TEXT   = new Color(235, 238, 243);
    private static final Color MUTED  = new Color(160, 168, 178);
    private static final Color ACCENT = new Color(230, 178, 89);
    private static final Color ACTIVE = new Color(80, 200, 120);

    public MainWindow(GameEngine engine, GameMap map) {
        this.engine = engine;
        this.map = map;
        this.fleetManager = engine.getFleetManager();
        this.stopManager = engine.getStopManager();

        setTitle("Miata Transport Tycoon");
        setSize(1200, 850);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        add(createHeader(), BorderLayout.NORTH);
        add(createToolbar(), BorderLayout.WEST);

        mapPanel = new MapPanel(this.map, this.engine, this.fleetManager);
        mapPanel.setExternalClickHandler(this::handleMapClick);
        JScrollPane scroll = new JScrollPane(mapPanel);
        scroll.setBorder(new EmptyBorder(8, 0, 8, 0));
        scroll.getViewport().setBackground(BG);
        scroll.setBackground(BG);
        add(scroll, BorderLayout.CENTER);

        add(createSidebar(), BorderLayout.EAST);
        add(createStatusBar(), BorderLayout.SOUTH);

        new Timer(300, e -> refreshAll()).start();
        setMode(MapPanel.ClickMode.BUILD_ROAD);
    }

    // ── Header ────────────────────────────────────────────────────────────────

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL);
        header.setBorder(new EmptyBorder(10, 18, 10, 18));

        JLabel title = new JLabel("MIATA TRANSPORT TYCOON");
        title.setForeground(ACCENT);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        right.setOpaque(false);

        fundsLabel = new JLabel("$10,000");
        fundsLabel.setForeground(ACTIVE);
        fundsLabel.setFont(new Font("SansSerif", Font.BOLD, 16));

        speedLabel = new JLabel("Speed: 1x");
        speedLabel.setForeground(MUTED);
        speedLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JButton pauseBtn = makeSmallBtn("⏸");
        JButton x1Btn    = makeSmallBtn("1x");
        JButton x2Btn    = makeSmallBtn("2x");
        JButton x3Btn    = makeSmallBtn("3x");
        pauseBtn.addActionListener(e -> { engine.setSpeed(GameSpeed.PAUSE); speedLabel.setText("Speed: Paused"); });
        x1Btn.addActionListener(e -> { engine.setSpeed(GameSpeed.NORMAL); speedLabel.setText("Speed: 1x"); });
        x2Btn.addActionListener(e -> { engine.setSpeed(GameSpeed.FAST); speedLabel.setText("Speed: 2x"); });
        x3Btn.addActionListener(e -> { engine.setSpeed(GameSpeed.VERY_FAST); speedLabel.setText("Speed: 3x"); });

        right.add(fundsLabel);
        right.add(pauseBtn);
        right.add(x1Btn);
        right.add(x2Btn);
        right.add(x3Btn);
        right.add(speedLabel);

        header.add(title, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    // ── Toolbar ───────────────────────────────────────────────────────────────

    private JPanel createToolbar() {
        JPanel tb = new JPanel();
        tb.setLayout(new BoxLayout(tb, BoxLayout.Y_AXIS));
        tb.setBackground(PANEL);
        tb.setBorder(new EmptyBorder(12, 8, 12, 8));
        tb.setPreferredSize(new Dimension(90, 0));

        JLabel tools = new JLabel("TOOLS");
        tools.setForeground(MUTED);
        tools.setFont(new Font("SansSerif", Font.BOLD, 10));
        tools.setAlignmentX(Component.CENTER_ALIGNMENT);
        tb.add(tools);
        tb.add(Box.createVerticalStrut(10));

        roadBtn    = makeToolBtn("Road");
        busStopBtn = makeToolBtn("Bus Stp");
        freightBtn = makeToolBtn("Freight");
        routeBtn   = makeToolBtn("Route");
        inspectBtn = makeToolBtn("Inspect");

        roadBtn.addActionListener(e -> setMode(MapPanel.ClickMode.BUILD_ROAD));
        busStopBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_BUS_STOP));
        freightBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_FREIGHT_STOP));
        routeBtn.addActionListener(e -> setMode(MapPanel.ClickMode.ADD_ROUTE_POINT));
        inspectBtn.addActionListener(e -> setMode(MapPanel.ClickMode.INSPECT));

        tb.add(roadBtn); tb.add(Box.createVerticalStrut(6));
        tb.add(busStopBtn); tb.add(Box.createVerticalStrut(6));
        tb.add(freightBtn); tb.add(Box.createVerticalStrut(6));
        tb.add(routeBtn); tb.add(Box.createVerticalStrut(6));
        tb.add(inspectBtn);

        return tb;
    }

    // ── Sidebar ───────────────────────────────────────────────────────────────

    private JPanel createSidebar() {
        JPanel sb = new JPanel();
        sb.setPreferredSize(new Dimension(260, 0));
        sb.setBackground(BG);
        sb.setBorder(new EmptyBorder(12, 6, 12, 12));
        sb.setLayout(new BoxLayout(sb, BoxLayout.Y_AXIS));

        // Fleet card
        JPanel fleetCard = makeCard();
        fleetCard.add(makeTitle("Fleet Manager"));
        fleetCard.add(Box.createVerticalStrut(8));

        fleetInfoLabel = new JLabel("Vehicles: 0 | Stops: 0");
        fleetInfoLabel.setForeground(TEXT);
        fleetInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        fleetInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        fleetCard.add(fleetInfoLabel);
        fleetCard.add(Box.createVerticalStrut(10));

        // Buy vehicle
        fleetCard.add(makeLabel("BUY VEHICLE"));
        buyCombo = new JComboBox<>();
        if (fleetManager != null) {
            for (VehicleModels m : fleetManager.listVehicleModels()) {
                buyCombo.addItem(m);
            }
        }
        buyCombo.setMaximumSize(new Dimension(230, 26));
        buyCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        fleetCard.add(buyCombo);
        fleetCard.add(Box.createVerticalStrut(4));

        JButton buyBtn = makeAccentBtn("Buy Vehicle");
        buyBtn.addActionListener(e -> buyVehicle());
        fleetCard.add(buyBtn);
        fleetCard.add(Box.createVerticalStrut(10));

        // Route assignment
        fleetCard.add(makeLabel("ASSIGN ROUTE"));
        vehicleCombo = new JComboBox<>();
        vehicleCombo.setMaximumSize(new Dimension(230, 26));
        vehicleCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        fleetCard.add(vehicleCombo);
        fleetCard.add(Box.createVerticalStrut(4));

        JButton assignBtn = makeBtn("Assign Route");
        assignBtn.addActionListener(e -> assignRoute());
        fleetCard.add(assignBtn);
        fleetCard.add(Box.createVerticalStrut(3));

        JButton clearBtn = makeBtn("Clear Route Pts");
        clearBtn.addActionListener(e -> { pendingRoute.clear(); showStatus("Route points cleared."); });
        fleetCard.add(clearBtn);

        // Legend card
        JPanel legend = makeCard();
        legend.add(makeTitle("Map Legend"));
        legend.add(Box.createVerticalStrut(8));
        legend.add(legendRow(new Color(88, 92, 98), "Road"));
        legend.add(legendRow(new Color(74, 120, 210), "City"));
        legend.add(legendRow(new Color(209, 80, 70), "Industry"));
        legend.add(legendRow(new Color(75, 165, 95), "Forest"));
        legend.add(legendRow(new Color(244, 205, 73), "Vehicle"));
        legend.add(legendRow(new Color(40, 130, 220), "Bus stop"));
        legend.add(legendRow(new Color(220, 150, 30), "Freight stop"));
        legend.add(legendRow(new Color(190, 110, 220), "Garage"));

        sb.add(fleetCard);
        sb.add(Box.createVerticalStrut(10));
        sb.add(legend);
        return sb;
    }

    // ── Status Bar ────────────────────────────────────────────────────────────

    private JPanel createStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(PANEL);
        bar.setBorder(new EmptyBorder(6, 16, 6, 16));

        statusLabel = new JLabel("Click map to build roads. Use tools on the left for stops and routes.");
        statusLabel.setForeground(MUTED);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        bar.add(statusLabel, BorderLayout.WEST);
        return bar;
    }

    // ── Map Click Handler ─────────────────────────────────────────────────────

    private void handleMapClick(int x, int y) {
        switch (currentMode) {
            case PLACE_BUS_STOP -> {
                if (stopManager != null && stopManager.addStop(x, y, CargoType.PASSNGR)) {
                    showStatus("Bus stop placed at (" + x + "," + y + ").");
                } else {
                    showStatus("Cannot place bus stop there. Needs a road tile (not a crossroad).");
                }
            }
            case PLACE_FREIGHT_STOP -> {
                if (stopManager != null && stopManager.addStop(x, y, CargoType.FREIGHT)) {
                    showStatus("Freight stop placed at (" + x + "," + y + ").");
                } else {
                    showStatus("Cannot place freight stop there. Needs a road adjacent to industry.");
                }
            }
            case ADD_ROUTE_POINT -> {
                if (stopManager == null) { showStatus("Stop manager not available."); return; }
                Stop stop = findStopAt(x, y);
                if (stop == null) { showStatus("No stop at (" + x + "," + y + "). Place a stop first."); return; }
                pendingRoute.add(stop);
                showStatus("Route point " + pendingRoute.size() + " added at (" + x + "," + y + ").");
            }
            case INSPECT -> {
                TileType t = map.getTile(x, y).getType();
                showStatus("Tile (" + x + "," + y + "): " + t);
            }
            default -> {}
        }
        refreshAll();
    }

    private Stop findStopAt(int x, int y) {
        if (stopManager == null) return null;
        StopManager.Coord c = new StopManager.Coord(x, y);
        Stop s = stopManager.getBusStops().get(c);
        if (s != null) return s;
        return stopManager.getFreightStops().get(c);
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private void buyVehicle() {
        VehicleModels model = (VehicleModels) buyCombo.getSelectedItem();
        if (model == null || fleetManager == null) return;
        boolean ok = fleetManager.buyVehicle(model);
        showStatus(ok ? "Bought: " + model.getSpecs().model() + " ($" + model.getSpecs().price() + ")"
                      : "Cannot buy — not enough funds.");
        refreshAll();
    }

    private void assignRoute() {
        if (fleetManager == null) { showStatus("Fleet manager unavailable."); return; }
        int vi = vehicleCombo.getSelectedIndex();
        if (vi < 0) { showStatus("Select a vehicle first."); return; }
        if (pendingRoute.size() < 2) { showStatus("Add at least 2 route stops first."); return; }

        List<Vehicle> vehicles = fleetManager.getAllVehicles();
        if (vi >= vehicles.size()) return;
        Vehicle v = vehicles.get(vi);

        Stop first = pendingRoute.get(0);
        boolean ok;
        if (first instanceof BusStop) {
            List<BusStop> bs = new ArrayList<>();
            for (Stop s : pendingRoute) { if (s instanceof BusStop b) bs.add(b); else { showStatus("Mixed stop types."); return; } }
            ok = fleetManager.assignPassngrRoute(v.getId(), bs, true);
        } else if (first instanceof FreightStop) {
            List<FreightStop> fs = new ArrayList<>();
            for (Stop s : pendingRoute) { if (s instanceof FreightStop f) fs.add(f); else { showStatus("Mixed stop types."); return; } }
            ok = fleetManager.assignFreightRoute(v.getId(), fs, true);
        } else { showStatus("Unknown stop type."); return; }

        if (ok) { showStatus("Route assigned to vehicle #" + v.getId() + "!"); pendingRoute.clear(); }
        else    { showStatus("Could not assign route. Check stop connections."); }
        refreshAll();
    }

    private void setMode(MapPanel.ClickMode mode) {
        currentMode = mode;
        mapPanel.setClickMode(mode);
        resetToolColors();
        JButton active = switch (mode) {
            case BUILD_ROAD -> roadBtn; case PLACE_BUS_STOP -> busStopBtn;
            case PLACE_FREIGHT_STOP -> freightBtn; case ADD_ROUTE_POINT -> routeBtn;
            case INSPECT -> inspectBtn;
        };
        active.setBackground(ACTIVE);
        active.setForeground(new Color(20, 20, 20));

        String msg = switch (mode) {
            case BUILD_ROAD -> "Road mode — click empty tiles to build roads.";
            case PLACE_BUS_STOP -> "Bus Stop mode — click a road tile (not crossroad) to place.";
            case PLACE_FREIGHT_STOP -> "Freight mode — click a road tile adjacent to industry.";
            case ADD_ROUTE_POINT -> "Route mode — click placed stops to add to pending route.";
            case INSPECT -> "Inspect mode — click any tile to see info.";
        };
        showStatus(msg);
    }

    private void resetToolColors() {
        for (JButton b : new JButton[]{roadBtn, busStopBtn, freightBtn, routeBtn, inspectBtn}) {
            b.setBackground(new Color(67, 76, 89));
            b.setForeground(TEXT);
        }
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    private void refreshAll() {
        // Funds
        if (engine != null) {
            try {
                int bal = ((com.group12.miata.logic.economy.EconManager) engine.getClass().getMethod("getEconomy").invoke(engine)).getBalance();
                fundsLabel.setText("$" + String.format("%,d", bal));
            } catch (Exception e) {
                // Economy not exposed — use fallback
                fundsLabel.setText("$---");
            }
        }

        // Fleet info
        int vc = fleetManager != null ? fleetManager.getAllVehicles().size() : 0;
        int gc = fleetManager != null ? fleetManager.getAllGarages().size() : 0;
        int bs = stopManager != null ? stopManager.getBusStops().size() : 0;
        int fs = stopManager != null ? stopManager.getFreightStops().size() : 0;
        fleetInfoLabel.setText("<html>Vehicles: <b>" + vc + "</b> | Garages: <b>" + gc +
                "</b><br>Bus stops: <b>" + bs + "</b> | Freight: <b>" + fs +
                "</b> | Route pts: <b>" + pendingRoute.size() + "</b></html>");

        // Vehicle combo
        if (fleetManager != null) {
            int sel = vehicleCombo.getSelectedIndex();
            vehicleCombo.removeAllItems();
            for (Vehicle v : fleetManager.getAllVehicles()) {
                vehicleCombo.addItem("#" + v.getId() + " " + v.getModel() + " (" + v.getState() + ")");
            }
            if (sel >= 0 && sel < vehicleCombo.getItemCount()) vehicleCombo.setSelectedIndex(sel);
        }
    }

    private void showStatus(String msg) { statusLabel.setText(msg); }

    // ── UI Helpers ────────────────────────────────────────────────────────────

    private JPanel makeCard() {
        JPanel c = new JPanel();
        c.setBackground(CARD);
        c.setBorder(new EmptyBorder(12, 14, 12, 14));
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private JLabel makeTitle(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(ACCENT);
        l.setFont(new Font("SansSerif", Font.BOLD, 14));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JLabel makeLabel(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(MUTED);
        l.setFont(new Font("SansSerif", Font.BOLD, 10));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JPanel legendRow(Color c, String t) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        r.setOpaque(false);
        r.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sw = new JLabel(); sw.setOpaque(true); sw.setBackground(c);
        sw.setPreferredSize(new Dimension(12, 12));
        JLabel lb = new JLabel(t); lb.setForeground(TEXT);
        lb.setFont(new Font("SansSerif", Font.PLAIN, 11));
        r.add(sw); r.add(lb);
        return r;
    }

    private JButton makeBtn(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false); b.setOpaque(true); b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBackground(new Color(67, 76, 89)); b.setForeground(TEXT);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(new EmptyBorder(7, 14, 7, 14));
        b.setMaximumSize(new Dimension(230, 28));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JButton makeAccentBtn(String text) {
        JButton b = makeBtn(text);
        b.setBackground(ACCENT);
        b.setForeground(new Color(35, 28, 18));
        return b;
    }

    private JButton makeSmallBtn(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false); b.setOpaque(true); b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBackground(new Color(67, 76, 89)); b.setForeground(TEXT);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setBorder(new EmptyBorder(5, 10, 5, 10));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JButton makeToolBtn(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false); b.setOpaque(true); b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBackground(new Color(67, 76, 89)); b.setForeground(TEXT);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(new EmptyBorder(10, 6, 10, 6));
        b.setMaximumSize(new Dimension(80, 36));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    public void showWindow() { setVisible(true); }
}
