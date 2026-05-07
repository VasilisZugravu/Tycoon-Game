package com.group12.miata.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.industries.Industry;
import com.group12.miata.logic.city.City;
import com.group12.miata.logic.transport.BusStop;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.transport.FreightStop;
import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;
import com.group12.miata.map.IndustryType;

public class MainWindow extends JFrame {

    private final GameEngine engine;
    private final GameMap map;
    private final Econ economy;
    private final FleetManager fleetManager;
    private final StopManager stopManager;
    private MapPanel mapPanel;

    private JLabel statusLabel, fundsLabel, speedLabel, fleetInfoLabel, tileInfoLabel;
    private JComboBox<VehicleModels> buyCombo;
    private JComboBox<String> vehicleCombo;
    private final List<Stop> pendingRoute = new ArrayList<>();

    private JButton roadBtn, busStopBtn, freightBtn, routeBtn, inspectBtn;
    private MapPanel.ClickMode currentMode = MapPanel.ClickMode.BUILD_ROAD;

    private static final Color BG     = new Color(24, 27, 32);
    private static final Color PANEL  = new Color(34, 39, 46);
    private static final Color CARD   = new Color(43, 49, 58);
    private static final Color TEXT   = new Color(235, 238, 243);
    private static final Color MUTED  = new Color(160, 168, 178);
    private static final Color ACCENT = new Color(230, 178, 89);
    private static final Color GREEN  = new Color(80, 200, 120);
    private static final Color RED    = new Color(220, 80, 70);

    public MainWindow(GameEngine engine, GameMap map, Econ economy) {
        this.engine = engine;
        this.map = map;
        this.economy = economy;
        this.fleetManager = engine.getFleetManager();
        this.stopManager = engine.getStopManager();

        setTitle("Miata Transport Tycoon");
        setSize(1200, 850);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildToolbar(), BorderLayout.WEST);

        mapPanel = new MapPanel(map, engine, fleetManager);
        mapPanel.setExternalClickHandler(this::onMapClick);
        JScrollPane scroll = new JScrollPane(mapPanel);
        scroll.setBorder(new EmptyBorder(8, 0, 8, 0));
        scroll.getViewport().setBackground(BG);
        add(scroll, BorderLayout.CENTER);

        add(buildSidebar(), BorderLayout.EAST);
        add(buildStatusBar(), BorderLayout.SOUTH);

        new Timer(300, e -> refresh()).start();
        setMode(MapPanel.ClickMode.BUILD_ROAD);
    }

    // ── Header ────────────────────────────────────────────────────────────────

    private JPanel buildHeader() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(PANEL);
        h.setBorder(new EmptyBorder(10, 18, 10, 18));

        JLabel title = new JLabel("MIATA TRANSPORT TYCOON");
        title.setForeground(ACCENT);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        fundsLabel = new JLabel("$10,000");
        fundsLabel.setForeground(GREEN);
        fundsLabel.setFont(new Font("SansSerif", Font.BOLD, 16));

        JButton p = smallBtn("⏸"); JButton x1 = smallBtn("1x"); JButton x2 = smallBtn("2x"); JButton x3 = smallBtn("3x");
        p.addActionListener(e -> { engine.setSpeed(GameSpeed.PAUSE); speedLabel.setText("Paused"); });
        x1.addActionListener(e -> { engine.setSpeed(GameSpeed.NORMAL); speedLabel.setText("1x"); });
        x2.addActionListener(e -> { engine.setSpeed(GameSpeed.FAST); speedLabel.setText("2x"); });
        x3.addActionListener(e -> { engine.setSpeed(GameSpeed.VERY_FAST); speedLabel.setText("3x"); });

        speedLabel = new JLabel("1x");
        speedLabel.setForeground(MUTED);
        speedLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        right.add(fundsLabel); right.add(p); right.add(x1); right.add(x2); right.add(x3); right.add(speedLabel);
        h.add(title, BorderLayout.WEST);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    // ── Toolbar ───────────────────────────────────────────────────────────────

    private JPanel buildToolbar() {
        JPanel tb = new JPanel();
        tb.setLayout(new BoxLayout(tb, BoxLayout.Y_AXIS));
        tb.setBackground(PANEL);
        tb.setBorder(new EmptyBorder(12, 8, 12, 8));
        tb.setPreferredSize(new Dimension(90, 0));

        JLabel lbl = new JLabel("TOOLS");
        lbl.setForeground(MUTED); lbl.setFont(new Font("SansSerif", Font.BOLD, 10));
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        tb.add(lbl); tb.add(Box.createVerticalStrut(10));

        roadBtn    = toolBtn("Road");
        busStopBtn = toolBtn("Bus Stp");
        freightBtn = toolBtn("Freight");
        routeBtn   = toolBtn("Route");
        inspectBtn = toolBtn("Inspect");

        roadBtn.addActionListener(e -> setMode(MapPanel.ClickMode.BUILD_ROAD));
        busStopBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_BUS_STOP));
        freightBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_FREIGHT_STOP));
        routeBtn.addActionListener(e -> setMode(MapPanel.ClickMode.ADD_ROUTE_POINT));
        inspectBtn.addActionListener(e -> setMode(MapPanel.ClickMode.INSPECT));

        for (JButton b : new JButton[]{roadBtn, busStopBtn, freightBtn, routeBtn, inspectBtn}) {
            tb.add(b); tb.add(Box.createVerticalStrut(6));
        }
        return tb;
    }

    // ── Sidebar ───────────────────────────────────────────────────────────────

    private JScrollPane buildSidebar() {
        JPanel sb = new JPanel();
        sb.setBackground(BG);
        sb.setLayout(new BoxLayout(sb, BoxLayout.Y_AXIS));
        sb.setBorder(new EmptyBorder(12, 6, 12, 12));

        // Fleet card
        JPanel fc = card();
        fc.add(title("Fleet Manager"));
        fc.add(Box.createVerticalStrut(6));
        fleetInfoLabel = new JLabel();
        fleetInfoLabel.setForeground(TEXT);
        fleetInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        fleetInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        fc.add(fleetInfoLabel);
        fc.add(Box.createVerticalStrut(8));

        // Buy
        fc.add(label("BUY VEHICLE"));
        buyCombo = new JComboBox<>();
        if (fleetManager != null) for (VehicleModels m : fleetManager.listVehicleModels()) buyCombo.addItem(m);
        buyCombo.setMaximumSize(new Dimension(230, 26));
        buyCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        fc.add(buyCombo); fc.add(Box.createVerticalStrut(4));
        JButton buyBtn = accentBtn("Buy Vehicle");
        buyBtn.addActionListener(e -> doBuy());
        fc.add(buyBtn); fc.add(Box.createVerticalStrut(10));

        // Vehicle actions
        fc.add(label("YOUR VEHICLES"));
        vehicleCombo = new JComboBox<>();
        vehicleCombo.setMaximumSize(new Dimension(230, 26));
        vehicleCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        fc.add(vehicleCombo); fc.add(Box.createVerticalStrut(4));

        JButton sellBtn = btn("Sell Vehicle");
        sellBtn.setBackground(RED); sellBtn.setForeground(TEXT);
        sellBtn.addActionListener(e -> doSell());
        fc.add(sellBtn); fc.add(Box.createVerticalStrut(3));

        JButton idleBtn = btn("Set Idle");
        idleBtn.addActionListener(e -> doSetIdle());
        fc.add(idleBtn); fc.add(Box.createVerticalStrut(10));

        // Route
        fc.add(label("ASSIGN ROUTE"));
        fc.add(Box.createVerticalStrut(2));
        fc.add(smallText("1. Place stops with Bus Stp/Freight tools"));
        fc.add(smallText("2. Select Route tool, click stops on map"));
        fc.add(smallText("3. Select vehicle above, click Assign"));
        fc.add(Box.createVerticalStrut(4));

        JButton assignBtn = btn("Assign Route");
        assignBtn.addActionListener(e -> doAssignRoute());
        fc.add(assignBtn); fc.add(Box.createVerticalStrut(3));
        JButton clearBtn = btn("Clear Route Pts");
        clearBtn.addActionListener(e -> { pendingRoute.clear(); status("Route points cleared."); });
        fc.add(clearBtn);

        // Tile info card
        JPanel tileCard = card();
        tileCard.add(title("Tile Inspector"));
        tileCard.add(Box.createVerticalStrut(6));
        tileInfoLabel = new JLabel("<html><i>Click a tile in Inspect mode</i></html>");
        tileInfoLabel.setForeground(TEXT);
        tileInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        tileInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        tileCard.add(tileInfoLabel);

        // Legend
        JPanel lg = card();
        lg.add(title("Map Legend"));
        lg.add(Box.createVerticalStrut(6));
        lg.add(legendRow(new Color(88,92,98), "Road"));
        lg.add(legendRow(new Color(74,120,210), "City"));
        lg.add(legendRow(new Color(209,80,70), "Industry"));
        lg.add(legendRow(new Color(75,165,95), "Forest"));
        lg.add(legendRow(new Color(244,205,73), "Vehicle"));
        lg.add(legendRow(new Color(40,130,220), "Bus stop"));
        lg.add(legendRow(new Color(220,150,30), "Freight stop"));
        lg.add(legendRow(new Color(190,110,220), "Garage"));

        sb.add(fc); sb.add(Box.createVerticalStrut(10));
        sb.add(tileCard); sb.add(Box.createVerticalStrut(10));
        sb.add(lg);

        JScrollPane sp = new JScrollPane(sb);
        sp.setPreferredSize(new Dimension(260, 0));
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(BG);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(PANEL);
        bar.setBorder(new EmptyBorder(6, 16, 6, 16));
        statusLabel = new JLabel("Click map to build roads.");
        statusLabel.setForeground(MUTED);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        bar.add(statusLabel, BorderLayout.WEST);
        return bar;
    }

    // ── Map Click ─────────────────────────────────────────────────────────────

    private void onMapClick(int x, int y) {
        switch (currentMode) {
            case PLACE_BUS_STOP -> {
                boolean ok = stopManager != null && stopManager.addStop(x, y, CargoType.PASSNGR);
                status(ok ? "Bus stop placed at (" + x + "," + y + ")." : "Cannot place bus stop there. Needs a non-crossroad road tile.");
            }
            case PLACE_FREIGHT_STOP -> {
                boolean ok = stopManager != null && stopManager.addStop(x, y, CargoType.FREIGHT);
                status(ok ? "Freight stop placed at (" + x + "," + y + ")." : "Cannot place freight stop there. Needs road adjacent to industry.");
            }
            case ADD_ROUTE_POINT -> {
                Stop s = findStop(x, y);
                if (s == null) { status("No stop at (" + x + "," + y + "). Place a stop first."); return; }
                pendingRoute.add(s);
                status("Route point " + pendingRoute.size() + " at (" + x + "," + y + ").");
            }
            case INSPECT -> {
                TileType t = map.getTile(x, y).getType();
                StringBuilder info = new StringBuilder("<html>");
                info.append("<b>Tile (").append(x).append(", ").append(y).append(")</b><br>");
                info.append("Type: ").append(t).append("<br>");

                if (t == TileType.INDUSTRY) {
                    Industry ind = map.getIndustryAt(x, y);
                    if (ind != null) {
                        info.append("<br><b>").append(ind.getType()).append("</b><br>");
                        info.append("Kind: ").append(ind.getKind()).append("<br>");
                        if (!ind.getInputs().isEmpty()) {
                            info.append("<br>Inputs:<br>");
                            for (FreightType ft : ind.getInputs())
                                info.append("  ").append(ft).append(": ").append(ind.getStoredAmount(ft))
                                    .append(" (space: ").append(ind.getEmptySpace(ft)).append(")<br>");
                        }
                        if (!ind.getOutputs().isEmpty()) {
                            info.append("<br>Outputs:<br>");
                            for (FreightType ft : ind.getOutputs())
                                info.append("  ").append(ft).append(": ").append(ind.getStoredAmount(ft))
                                    .append(" (space: ").append(ind.getEmptySpace(ft)).append(")<br>");
                        }
                    }
                } else if (t == TileType.CITY) {
                    City city = map.getCityAt(x, y);
                    if (city != null) {
                        info.append("<br><b>City Zone</b><br>");
                        info.append("Generates passenger demand<br>");
                    }
                } else if (t == TileType.ROAD) {
                    info.append("Part of road network<br>");
                    Stop s = findStop(x, y);
                    if (s != null) info.append("Has stop: ").append(s instanceof BusStop ? "Bus" : "Freight").append("<br>");
                } else if (t == TileType.FOREST) {
                    info.append("Build cost: extra clearing fee<br>");
                }

                info.append("</html>");
                tileInfoLabel.setText(info.toString());
                status("Inspecting tile (" + x + "," + y + "): " + t);
            }
            default -> {}
        }
        refresh();
    }

    private Stop findStop(int x, int y) {
        if (stopManager == null) return null;
        StopManager.Coord c = new StopManager.Coord(x, y);
        Stop s = stopManager.getBusStops().get(c);
        return s != null ? s : stopManager.getFreightStops().get(c);
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private void doBuy() {
        VehicleModels m = (VehicleModels) buyCombo.getSelectedItem();
        if (m == null || fleetManager == null) return;
        boolean ok = fleetManager.buyVehicle(m);
        status(ok ? "Bought " + m.getSpecs().model() + " for $" + m.getSpecs().price()
                  : "Cannot buy — not enough funds.");
        refresh();
    }

    private void doSell() {
        Vehicle v = getSelectedVehicle();
        if (v == null || fleetManager == null) { status("Select a vehicle first."); return; }
        int price = fleetManager.sellVehicle(v.getId());
        status(price > 0 ? "Sold vehicle #" + v.getId() + " for $" + price : "Cannot sell this vehicle.");
        refresh();
    }

    private void doSetIdle() {
        Vehicle v = getSelectedVehicle();
        if (v == null || fleetManager == null) { status("Select a vehicle first."); return; }
        boolean ok = fleetManager.setVehicleIdle(v.getId(), false);
        status(ok ? "Vehicle #" + v.getId() + " set to idle (will finish current route first)." : "Cannot set idle.");
        refresh();
    }

    private void doAssignRoute() {
        if (fleetManager == null) { status("Fleet manager unavailable."); return; }
        Vehicle v = getSelectedVehicle();
        if (v == null) { status("Select a vehicle first."); return; }
        if (pendingRoute.size() < 2) { status("Add at least 2 route stops first (use Route tool)."); return; }

        Stop first = pendingRoute.get(0);
        boolean ok;
        if (first instanceof BusStop) {
            List<BusStop> bs = new ArrayList<>();
            for (Stop s : pendingRoute) {
                if (!(s instanceof BusStop)) { status("Cannot mix bus and freight stops."); return; }
                bs.add((BusStop) s);
            }
            ok = fleetManager.assignPassngrRoute(v.getId(), bs, true);
        } else if (first instanceof FreightStop) {
            List<FreightStop> fs = new ArrayList<>();
            for (Stop s : pendingRoute) {
                if (!(s instanceof FreightStop)) { status("Cannot mix bus and freight stops."); return; }
                fs.add((FreightStop) s);
            }
            ok = fleetManager.assignFreightRoute(v.getId(), fs, true);
        } else { status("Unknown stop type."); return; }

        if (ok) { status("Route assigned to vehicle #" + v.getId() + "!"); pendingRoute.clear(); }
        else    { status("Could not assign route. Are stops connected by roads?"); }
        refresh();
    }

    private Vehicle getSelectedVehicle() {
        if (fleetManager == null) return null;
        int i = vehicleCombo.getSelectedIndex();
        List<Vehicle> vs = fleetManager.getAllVehicles();
        return (i >= 0 && i < vs.size()) ? vs.get(i) : null;
    }

    private void setMode(MapPanel.ClickMode mode) {
        currentMode = mode;
        mapPanel.setClickMode(mode);
        for (JButton b : new JButton[]{roadBtn, busStopBtn, freightBtn, routeBtn, inspectBtn}) {
            b.setBackground(new Color(67, 76, 89)); b.setForeground(TEXT);
        }
        JButton active = switch (mode) {
            case BUILD_ROAD -> roadBtn; case PLACE_BUS_STOP -> busStopBtn;
            case PLACE_FREIGHT_STOP -> freightBtn; case ADD_ROUTE_POINT -> routeBtn; case INSPECT -> inspectBtn;
        };
        active.setBackground(GREEN); active.setForeground(new Color(20, 20, 20));
        status(switch (mode) {
            case BUILD_ROAD -> "Road mode — click empty tiles to build roads.";
            case PLACE_BUS_STOP -> "Bus Stop mode — click a non-crossroad road tile.";
            case PLACE_FREIGHT_STOP -> "Freight mode — click road adjacent to industry.";
            case ADD_ROUTE_POINT -> "Route mode — click placed stops to build a route.";
            case INSPECT -> "Inspect mode — click any tile.";
        });
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    private void refresh() {
        if (economy != null) fundsLabel.setText("$" + String.format("%,d", economy.getBalance()));
        int vc = fleetManager != null ? fleetManager.getAllVehicles().size() : 0;
        int gc = fleetManager != null ? fleetManager.getAllGarages().size() : 0;
        int bs = stopManager != null ? stopManager.getBusStops().size() : 0;
        int fs = stopManager != null ? stopManager.getFreightStops().size() : 0;
        fleetInfoLabel.setText("<html>Vehicles: <b>" + vc + "</b> | Garages: <b>" + gc
                + "</b><br>Bus stops: <b>" + bs + "</b> | Freight: <b>" + fs
                + "</b> | Route pts: <b>" + pendingRoute.size() + "</b></html>");

        int sel = vehicleCombo.getSelectedIndex();
        vehicleCombo.removeAllItems();
        if (fleetManager != null) for (Vehicle v : fleetManager.getAllVehicles())
            vehicleCombo.addItem("#" + v.getId() + " " + v.getModel() + " [" + v.getType() + "] cap:" + v.getCapacity() + " (" + v.getState() + ")");
        if (sel >= 0 && sel < vehicleCombo.getItemCount()) vehicleCombo.setSelectedIndex(sel);
    }

    private void status(String msg) { statusLabel.setText(msg); }

    // ── UI Helpers ────────────────────────────────────────────────────────────

    private JPanel card() {
        JPanel c = new JPanel(); c.setBackground(CARD);
        c.setBorder(new EmptyBorder(12, 14, 12, 14));
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }
    private JLabel title(String t) {
        JLabel l = new JLabel(t); l.setForeground(ACCENT);
        l.setFont(new Font("SansSerif", Font.BOLD, 14));
        l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
    private JLabel label(String t) {
        JLabel l = new JLabel(t); l.setForeground(MUTED);
        l.setFont(new Font("SansSerif", Font.BOLD, 10));
        l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
    private JLabel smallText(String t) {
        JLabel l = new JLabel(t); l.setForeground(MUTED);
        l.setFont(new Font("SansSerif", Font.PLAIN, 10));
        l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
    private JPanel legendRow(Color c, String t) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        r.setOpaque(false); r.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sw = new JLabel(); sw.setOpaque(true); sw.setBackground(c);
        sw.setPreferredSize(new Dimension(12, 12));
        JLabel lb = new JLabel(t); lb.setForeground(TEXT);
        lb.setFont(new Font("SansSerif", Font.PLAIN, 11));
        r.add(sw); r.add(lb); return r;
    }
    private JButton btn(String t) {
        JButton b = new JButton(t); b.setFocusPainted(false); b.setOpaque(true);
        b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBackground(new Color(67, 76, 89)); b.setForeground(TEXT);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(new EmptyBorder(7, 14, 7, 14));
        b.setMaximumSize(new Dimension(230, 28));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR)); return b;
    }
    private JButton accentBtn(String t) {
        JButton b = btn(t); b.setBackground(ACCENT);
        b.setForeground(new Color(35, 28, 18)); return b;
    }
    private JButton smallBtn(String t) {
        JButton b = new JButton(t); b.setFocusPainted(false); b.setOpaque(true);
        b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBackground(new Color(67, 76, 89)); b.setForeground(TEXT);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setBorder(new EmptyBorder(5, 10, 5, 10));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR)); return b;
    }
    private JButton toolBtn(String t) {
        JButton b = new JButton(t); b.setFocusPainted(false); b.setOpaque(true);
        b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBackground(new Color(67, 76, 89)); b.setForeground(TEXT);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(new EmptyBorder(10, 6, 10, 6));
        b.setMaximumSize(new Dimension(80, 36));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR)); return b;
    }

    public void showWindow() { setVisible(true); }
}
