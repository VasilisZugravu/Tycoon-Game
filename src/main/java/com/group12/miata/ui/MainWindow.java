package com.group12.miata.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.group12.miata.engine.Direction;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.engine.TrafficLightBuildResult;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.garage.GarageClass;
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
import com.group12.miata.map.BuildResult;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;
import com.group12.miata.persistence.SaveService;
import com.google.gson.Gson;
import com.group12.miata.util.GameLog;
import java.nio.file.Path;

public class MainWindow extends JFrame {

    private final GameEngine engine;
    private final GameMap map;
    private final Econ economy;
    private final EconManager econManager;
    private final FleetManager fleetManager;
    private final StopManager stopManager;
    private final TrafficLightManager trafficLightManager;
    private MapPanel mapPanel;

    private static final int ROAD_COST = 100;
    private static final int TRAFFIC_LIGHT_COST = 500;
    private static final int GARAGE_COST = 2000;
    private static final int EVENT_LOG_LIMIT = 100;
    private static final String SAVE_EXTENSION = "json";
    private static final String SAVE_FILTER_DESCRIPTION = "Miata save files (*.json)";

    private JLabel statusLabel, fundsLabel, speedLabel, tickLabel, fleetInfoLabel, tileInfoLabel;
    private JComboBox<VehicleModels> buyCombo;
    private JComboBox<String> vehicleCombo;
    private final DefaultListModel<String> eventLogModel = new DefaultListModel<>();
    private JList<String> eventLogList;
    private final List<Integer> vehicleComboIds = new ArrayList<>();
    private final List<Stop> pendingRoute = new ArrayList<>();
    private Path lastSaveDir = Path.of("saves");

    private JButton roadBtn, busStopBtn, freightBtn, routeBtn, inspectBtn, tlBtn, garageBtn;
    private JButton citySpriteBtn;
    private JButton eraseCitySpriteBtn;
    private JToggleButton forcePlaceBtn;
    private MapPanel.ClickMode currentMode = MapPanel.ClickMode.BUILD_ROAD;
    // Modeless chooser dialog and current preview choice
    private JDialog citySpriteDialog = null;
    private String currentPreviewSprite = null;
    private int currentPreviewRotation = 0;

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
        this.econManager = (economy instanceof EconManager) ? (EconManager) economy : null;
        this.trafficLightManager = engine.getTrafficLightManager();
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
        mapPanel.setTrafficLightManager(trafficLightManager);
        mapPanel.setExternalClickHandler(this::onMapClick);
        JScrollPane scroll = new JScrollPane(mapPanel);
        mapPanel.setViewport(scroll.getViewport());
        scroll.setBorder(new EmptyBorder(8, 0, 8, 0));
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        scroll.setWheelScrollingEnabled(false);
        scroll.getViewport().setScrollMode(JViewport.BLIT_SCROLL_MODE);
        scroll.getViewport().setBackground(BG);
        add(scroll, BorderLayout.CENTER);

        add(buildSidebar(), BorderLayout.EAST);
        add(buildStatusBar(), BorderLayout.SOUTH);

        GameLog.subscribe(this::appendEvent);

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

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);

        fundsLabel = new JLabel("$10,000");
        fundsLabel.setForeground(GREEN);
        fundsLabel.setFont(new Font("SansSerif", Font.BOLD, 15));

        tickLabel = new JLabel("Tick: 0");
        tickLabel.setForeground(MUTED);
        tickLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JButton p=sBtn("⏸"); JButton x1=sBtn("1x"); JButton x2=sBtn("2x"); JButton x3=sBtn("3x");
        p.addActionListener(e->{engine.setSpeed(GameSpeed.PAUSE); speedLabel.setText("Paused");});
        x1.addActionListener(e->{engine.setSpeed(GameSpeed.NORMAL); speedLabel.setText("1x");});
        x2.addActionListener(e->{engine.setSpeed(GameSpeed.FAST); speedLabel.setText("2x");});
        x3.addActionListener(e->{engine.setSpeed(GameSpeed.VERY_FAST); speedLabel.setText("3x");});

        speedLabel = new JLabel("1x");
        speedLabel.setForeground(TEXT);
        speedLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        right.add(fundsLabel); right.add(tickLabel);
        right.add(p); right.add(x1); right.add(x2); right.add(x3); right.add(speedLabel);

        JButton saveBtn = sBtn("Save"); JButton loadBtn = sBtn("Load");
        saveBtn.addActionListener(e -> doSave());
        loadBtn.addActionListener(e -> doLoad());
        right.add(saveBtn); right.add(loadBtn);
        h.add(title, BorderLayout.WEST);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    // ── Toolbar ───────────────────────────────────────────────────────────────

    private JPanel buildToolbar() {
        JPanel tb = new JPanel();
        tb.setLayout(new BoxLayout(tb, BoxLayout.Y_AXIS));
        tb.setBackground(PANEL);
        tb.setBorder(new EmptyBorder(12, 6, 12, 6));
        tb.setPreferredSize(new Dimension(82, 0));

        tb.add(toolLabel("BUILD")); tb.add(Box.createVerticalStrut(6));
        roadBtn    = tBtn("Road $" + ROAD_COST);
        citySpriteBtn = tBtn("City Sprt");
        eraseCitySpriteBtn = tBtn("Erase Sprt");
        tlBtn      = tBtn("T-Light");
        garageBtn  = tBtn("Garage");
        roadBtn.addActionListener(e -> setMode(MapPanel.ClickMode.BUILD_ROAD));
        citySpriteBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_CITY_SPRITE));
        eraseCitySpriteBtn.addActionListener(e -> setMode(MapPanel.ClickMode.ERASE_CITY_SPRITE));
        tlBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_TRAFFIC_LIGHT));
        garageBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_GARAGE));
        tb.add(roadBtn); tb.add(Box.createVerticalStrut(4));
        tb.add(citySpriteBtn); tb.add(Box.createVerticalStrut(4));
        tb.add(eraseCitySpriteBtn); tb.add(Box.createVerticalStrut(4));
        forcePlaceBtn = new JToggleButton("Force Place");
        forcePlaceBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        forcePlaceBtn.addActionListener(e -> {
            boolean on = forcePlaceBtn.isSelected();
            if (mapPanel != null) mapPanel.setForcePlaceMode(on);
            statusLabel.setText(on ? "Force place ON — validation bypassed." : "Force place OFF — normal validation.");
        });
        tb.add(forcePlaceBtn); tb.add(Box.createVerticalStrut(8));
        tb.add(tlBtn); tb.add(Box.createVerticalStrut(4));
        tb.add(garageBtn); tb.add(Box.createVerticalStrut(12));

        tb.add(toolLabel("STOPS")); tb.add(Box.createVerticalStrut(6));
        busStopBtn = tBtn("Bus Stp");
        freightBtn = tBtn("Freight");
        routeBtn   = tBtn("Route");
        busStopBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_BUS_STOP));
        freightBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_FREIGHT_STOP));
        routeBtn.addActionListener(e -> setMode(MapPanel.ClickMode.ADD_ROUTE_POINT));
        tb.add(busStopBtn); tb.add(Box.createVerticalStrut(4));
        tb.add(freightBtn); tb.add(Box.createVerticalStrut(4));
        tb.add(routeBtn); tb.add(Box.createVerticalStrut(12));

        tb.add(toolLabel("VIEW")); tb.add(Box.createVerticalStrut(6));
        inspectBtn = tBtn("Inspect");
        inspectBtn.addActionListener(e -> setMode(MapPanel.ClickMode.INSPECT));
        tb.add(inspectBtn);

        return tb;
    }

    private JLabel toolLabel(String t) {
        JLabel l = new JLabel(t); l.setForeground(MUTED);
        l.setFont(new Font("SansSerif", Font.BOLD, 9));
        l.setAlignmentX(Component.CENTER_ALIGNMENT); return l;
    }

    // ── Sidebar ───────────────────────────────────────────────────────────────

    private JScrollPane buildSidebar() {
        JPanel sb = new JPanel();
        sb.setBackground(BG);
        sb.setLayout(new BoxLayout(sb, BoxLayout.Y_AXIS));
        sb.setBorder(new EmptyBorder(10, 6, 10, 10));

        // Fleet card
        JPanel fc = card();
        fc.add(title("Fleet Manager"));
        fc.add(Box.createVerticalStrut(6));
        fleetInfoLabel = new JLabel(); fleetInfoLabel.setForeground(TEXT);
        fleetInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        fleetInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        fc.add(fleetInfoLabel); fc.add(Box.createVerticalStrut(6));

        fc.add(label("BUY VEHICLE"));
        buyCombo = new JComboBox<>();
        if (fleetManager != null) for (VehicleModels m : fleetManager.listVehicleModels()) buyCombo.addItem(m);
        buyCombo.setMaximumSize(new Dimension(220, 24)); buyCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        fc.add(buyCombo); fc.add(Box.createVerticalStrut(3));
        JButton buyBtn = accentBtn("Buy Vehicle"); buyBtn.addActionListener(e -> doBuy());
        fc.add(buyBtn); fc.add(Box.createVerticalStrut(8));

        fc.add(label("YOUR VEHICLES"));
        vehicleCombo = new JComboBox<>();
        vehicleCombo.setMaximumSize(new Dimension(220, 24)); vehicleCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        fc.add(vehicleCombo); fc.add(Box.createVerticalStrut(3));
        JButton sellBtn = btn("Sell Vehicle"); sellBtn.setBackground(RED); sellBtn.setForeground(TEXT);
        sellBtn.addActionListener(e -> doSell()); fc.add(sellBtn); fc.add(Box.createVerticalStrut(2));
        JButton idleBtn = btn("Set Idle"); idleBtn.addActionListener(e -> doSetIdle());
        fc.add(idleBtn); fc.add(Box.createVerticalStrut(6));

        fc.add(label("ASSIGN ROUTE"));
        fc.add(smallText("Use Route tool → click stops → Assign"));
        fc.add(Box.createVerticalStrut(3));
        JButton assignBtn = btn("Assign Route"); assignBtn.addActionListener(e -> doAssignRoute());
        fc.add(assignBtn); fc.add(Box.createVerticalStrut(2));
        JButton clearBtn = btn("Clear Route Pts");
        clearBtn.addActionListener(e -> { pendingRoute.clear(); status("Route cleared."); });
        fc.add(clearBtn);

        // Tile info
        JPanel tc = card();
        tc.add(title("Tile Inspector"));
        tc.add(Box.createVerticalStrut(4));
        tileInfoLabel = new JLabel("<html><i>Click tile in Inspect mode</i></html>");
        tileInfoLabel.setForeground(TEXT);
        tileInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        tileInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        tc.add(tileInfoLabel);

        // Legend
        JPanel lg = card(); lg.add(title("Legend")); lg.add(Box.createVerticalStrut(4));
        lg.add(legendRow(new Color(88,92,98),"Road")); lg.add(legendRow(new Color(74,120,210),"City"));
        lg.add(legendRow(new Color(209,80,70),"Industry")); lg.add(legendRow(new Color(75,165,95),"Forest"));
        lg.add(legendRow(new Color(244,205,73),"Vehicle")); lg.add(legendRow(new Color(40,130,220),"Bus stop"));
        lg.add(legendRow(new Color(220,150,30),"Freight stop")); lg.add(legendRow(new Color(190,110,220),"Garage"));

        sb.add(fc); sb.add(Box.createVerticalStrut(8));
        sb.add(tc); sb.add(Box.createVerticalStrut(8));
        sb.add(lg); sb.add(Box.createVerticalStrut(8));

        JPanel lc = card();
        lc.add(title("Activity"));
        lc.add(Box.createVerticalStrut(4));
        eventLogList = new JList<>(eventLogModel);
        eventLogList.setVisibleRowCount(6);
        eventLogList.setFont(new Font("SansSerif", Font.PLAIN, 10));
        eventLogList.setForeground(TEXT);
        eventLogList.setBackground(CARD);
        eventLogList.setFocusable(false);
        JScrollPane logScroll = new JScrollPane(eventLogList);
        logScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        logScroll.setPreferredSize(new Dimension(210, 120));
        logScroll.setMaximumSize(new Dimension(Short.MAX_VALUE, 140));
        lc.add(logScroll);
        sb.add(lc); sb.add(Box.createVerticalStrut(8));

        // Minimap
        JPanel mm = card();
        mm.add(title("Minimap"));
        mm.add(Box.createVerticalStrut(4));
        JPanel minimap = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int w = map.getWidth(), h = map.getHeight();
                if (w <= 0 || h <= 0) return;

                double maxHalfWByWidth = getWidth() / (double) (w + h);
                double maxHalfWByHeight = getHeight() / (double) (w + h) * 2.0;
                double halfW = Math.max(1.0, Math.min(maxHalfWByWidth, maxHalfWByHeight));
                double halfH = halfW / 2.0;
                int originX = (int) Math.round((h - 1) * halfW + halfW + 2);
                int originY = 4;

                int maxSum = w + h - 2;
                for (int sum = 0; sum <= maxSum; sum++) {
                    for (int x = 0; x < w; x++) {
                        int y = sum - x;
                        if (y < 0 || y >= h) continue;
                        TileType t = map.getTile(x, y).getType();
                        g.setColor(switch (t) {
                            case ROAD -> new Color(88, 92, 98);
                            case CITY -> new Color(74, 120, 210);
                            case INDUSTRY -> new Color(209, 80, 70);
                            case FOREST -> new Color(75, 165, 95);
                            default -> new Color(198, 171, 127);
                        });

                        int cx = (int) Math.round(originX + (x - y) * halfW);
                        int cy = (int) Math.round(originY + (x + y) * halfH);
                        int hw = Math.max(1, (int) Math.round(halfW));
                        int hh = Math.max(1, (int) Math.round(halfH));
                        int[] xs = new int[] { cx, cx + hw, cx, cx - hw };
                        int[] ys = new int[] { cy - hh, cy, cy + hh, cy };
                        g.fillPolygon(xs, ys, xs.length);
                    }
                }

                if (fleetManager != null) {
                    g.setColor(new Color(244, 205, 73));
                    for (Vehicle v : fleetManager.getAllVehicles()) {
                        var pos = v.getCurrentPosition();
                        if (pos == null) continue;
                        int cx = (int) Math.round(originX + (pos.x() - pos.y()) * halfW);
                        int cy = (int) Math.round(originY + (pos.x() + pos.y()) * halfH);
                        g.fillOval(cx - 2, cy - 2, 4, 4);
                    }
                }
            }
        };
        minimap.setPreferredSize(new Dimension(210, 210));
        minimap.setMaximumSize(new Dimension(210, 210));
        minimap.setBackground(BG);
        minimap.setAlignmentX(Component.LEFT_ALIGNMENT);
        minimap.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int w = map.getWidth();
                int h = map.getHeight();
                if (w <= 0 || h <= 0) return;

                double maxHalfWByWidth = minimap.getWidth() / (double) (w + h);
                double maxHalfWByHeight = minimap.getHeight() / (double) (w + h) * 2.0;
                double halfW = Math.max(1.0, Math.min(maxHalfWByWidth, maxHalfWByHeight));
                double halfH = halfW / 2.0;
                double originX = (h - 1) * halfW + halfW + 2;
                double originY = 4;

                double relX = e.getX() - originX;
                double relY = e.getY() - originY;
                double gx = (relX / halfW + relY / halfH) / 2.0;
                double gy = (relY / halfH - relX / halfW) / 2.0;
                int tileX = (int) Math.floor(gx);
                int tileY = (int) Math.floor(gy);
                if (tileX < 0 || tileX >= w || tileY < 0 || tileY >= h) return;
                mapPanel.centerViewOnTile(tileX, tileY);
            }
        });
        new Timer(500, e -> minimap.repaint()).start();
        mm.add(minimap);
        sb.add(mm);

        JScrollPane sp = new JScrollPane(sb);
        sp.setPreferredSize(new Dimension(250, 0));
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(BG);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(PANEL); bar.setBorder(new EmptyBorder(6, 16, 6, 16));
        statusLabel = new JLabel("Road mode — click to build ($" + ROAD_COST + " each).");
        statusLabel.setForeground(MUTED); statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        bar.add(statusLabel, BorderLayout.WEST);
        return bar;
    }

    // ── Map Click Handler ─────────────────────────────────────────────────────

    private void onMapClick(int x, int y) {
        switch (currentMode) {
            case BUILD_ROAD -> {
                if (!economy.spendBalance(ROAD_COST)) { status("Not enough funds for road ($" + ROAD_COST + ")."); return; }
                BuildResult r = engine.tryBuildRoad(x, y);
                if (r == BuildResult.SUCCESS) {
                    status("Road built at (" + x + "," + y + "). -$" + ROAD_COST);
                    mapPanel.invalidateMapCache();
                } else if (r == BuildResult.ERROR_FOREST_REQUIRES_EXTRA_PAYMENT) {
                    int extra = engine.getForestRoadExtraCost();
                    int choice = JOptionPane.showConfirmDialog(this,
                            "Forest clearing costs an extra $" + extra + ".\nTotal: $" + (ROAD_COST + extra) + ". Proceed?",
                            "Forest Road", JOptionPane.YES_NO_OPTION);
                    if (choice == JOptionPane.YES_OPTION) {
                        BuildResult r2 = engine.respondToForestRoadPayment(true);
                        if (r2 == BuildResult.SUCCESS) {
                            status("Forest road built! -$" + (ROAD_COST + extra));
                            mapPanel.invalidateMapCache();
                        } else {
                            status("Failed: " + r2);
                        }
                    } else {
                        engine.respondToForestRoadPayment(false);
                        economy.addBalance(ROAD_COST); // refund
                        status("Forest road cancelled.");
                    }
                } else {
                    economy.addBalance(ROAD_COST); // refund on failure
                    status("Cannot build road: " + r);
                }
            }
            case PLACE_BUS_STOP -> {
                boolean ok = stopManager != null && stopManager.addStop(x, y, CargoType.PASSNGR);
                status(ok ? "Bus stop placed at (" + x + "," + y + ")." : "Cannot place bus stop there.");
            }
            case PLACE_FREIGHT_STOP -> {
                boolean ok = stopManager != null && stopManager.addStop(x, y, CargoType.FREIGHT);
                status(ok ? "Freight stop placed at (" + x + "," + y + ")." : "Cannot place freight stop there.");
            }
            case ADD_ROUTE_POINT -> {
                Stop s = findStop(x, y);
                if (s == null) { status("No stop at (" + x + "," + y + ")."); return; }
                pendingRoute.add(s);
                status("Route point " + pendingRoute.size() + " at (" + x + "," + y + ").");
            }
            case PLACE_TRAFFIC_LIGHT -> {
                String input = JOptionPane.showInputDialog(this,
                        "Set traffic light phase duration (ticks):\n(Lower = faster switching, e.g. 5-20)",
                        "Traffic Light Timer", JOptionPane.PLAIN_MESSAGE);
                if (input == null) { status("Traffic light cancelled."); return; }
                int phase;
                try { phase = Integer.parseInt(input.trim()); }
                catch (NumberFormatException ex) { status("Invalid number."); return; }
                if (phase < 1) { status("Phase must be at least 1."); return; }
                TrafficLightBuildResult r = trafficLightManager.purchaseAndPlaceTrafficLight(x, y, phase);
                status(switch (r) {
                    case SUCCESS -> "Traffic light placed at (" + x + "," + y + ") with phase " + phase + " ticks.";
                    case ERROR_NOT_ON_CROSSROAD -> "Traffic lights go on crossroads only.";
                    case ERROR_ALREADY_HAS_TRAFFIC_LIGHT -> "Already has a traffic light.";
                    case ERROR_NOT_ENOUGH_MONEY -> "Not enough funds ($" + TRAFFIC_LIGHT_COST + ").";
                    default -> "Cannot place: " + r;
                });
            }
            case PLACE_GARAGE -> {
                Direction entranceDir = findGarageEntranceDirection(x, y);
                if (entranceDir == null) { status("Garage must be placed next to a road (not on it)."); return; }
                if (!economy.spendBalance(GARAGE_COST)) { status("Not enough funds for garage ($" + GARAGE_COST + ")."); return; }
                try {
                    GarageClass garage = new GarageClass(x, y, entranceDir, map, economy);
                    if (fleetManager != null && fleetManager.registerGarage(garage)) {
                        status("Garage built at (" + x + "," + y + "). -$" + GARAGE_COST);
                    } else {
                        economy.addBalance(GARAGE_COST);
                        status("Cannot place garage there.");
                    }
                } catch (Exception e) {
                    economy.addBalance(GARAGE_COST);
                    status("Cannot place garage: " + e.getMessage());
                }
            }
            case INSPECT -> {
                TileType t = map.getTile(x, y).getType();
                StringBuilder info = new StringBuilder("<html><b>(" + x + ", " + y + ")</b> " + t + "<br>");
                if (t == TileType.INDUSTRY) {
                    Industry ind = map.getIndustryAt(x, y);
                    if (ind != null) {
                        info.append("<b>").append(ind.getType()).append("</b> (").append(ind.getKind()).append(")<br>");
                        for (FreightType ft : ind.getInputs())
                            info.append("In: ").append(ft).append(" ").append(ind.getStoredAmount(ft)).append("/").append(ind.getStoredAmount(ft)+ind.getEmptySpace(ft)).append("<br>");
                        for (FreightType ft : ind.getOutputs())
                            info.append("Out: ").append(ft).append(" ").append(ind.getStoredAmount(ft)).append("/").append(ind.getStoredAmount(ft)+ind.getEmptySpace(ft)).append("<br>");
                    }
                } else if (t == TileType.CITY) {
                    City c = map.getCityAt(x, y);
                    if (c != null) {
                        info.append("<b>City: ").append(c.getName()).append("</b><br>");
                        info.append("Generates passenger demand<br>");
                        info.append("Accepts freight deliveries<br>");
                    }
                } else if (t == TileType.ROAD) {
                    Stop s = findStop(x, y);
                    if (s != null) info.append("Stop: ").append(s instanceof BusStop ? "Bus" : "Freight").append("<br>");
                    if (trafficLightManager.hasTrafficLight(x, y)) info.append("Has traffic light<br>");
                }
                info.append("</html>");
                tileInfoLabel.setText(info.toString());
                status("Inspecting (" + x + "," + y + ")");
            }
            case PLACE_CITY_SPRITE -> {
                // If a preview selection exists, place it immediately; otherwise open chooser
                if (currentPreviewSprite == null) {
                    openCitySpriteChooser();
                    status("Select a sprite from the picker to place.");
                    break;
                }
                boolean ok = mapPanel.placeManualCitySprite(x, y, currentPreviewSprite, currentPreviewRotation);
                if (ok) {
                    status("Placed city sprite '" + currentPreviewSprite + "' rotated " + currentPreviewRotation + "° at (" + x + "," + y + ").");
                } else {
                    String reason = mapPanel.getLastPlaceFailureReason();
                    if (reason == null) reason = "Unknown reason";
                    status("Failed to place '" + currentPreviewSprite + "' at (" + x + "," + y + "): " + reason);
                }
            }
            case ERASE_CITY_SPRITE -> {
                mapPanel.removeManualCitySprite(x, y);
                status("Erased city sprite at (" + x + "," + y + ").");
            }
        }
        refresh();
    }

    private Stop findStop(int x, int y) {
        if (stopManager == null) return null;
        StopManager.Coord c = new StopManager.Coord(x, y);
        Stop s = stopManager.getBusStops().get(c);
        return s != null ? s : stopManager.getFreightStops().get(c);
    }

    private Direction findGarageEntranceDirection(int x, int y) {
        if (!map.isInBounds(x, y) || map.isRoad(x, y)) {
            return null;
        }
        if (map.isRoad(x, y - 1) && !map.isCrossroad(x, y - 1)) return Direction.NORTH;
        if (map.isRoad(x + 1, y) && !map.isCrossroad(x + 1, y)) return Direction.EAST;
        if (map.isRoad(x, y + 1) && !map.isCrossroad(x, y + 1)) return Direction.SOUTH;
        if (map.isRoad(x - 1, y) && !map.isCrossroad(x - 1, y)) return Direction.WEST;
        return null;
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private void doBuy() {
        VehicleModels m = (VehicleModels) buyCombo.getSelectedItem();
        if (m == null || fleetManager == null) return;
        boolean ok = fleetManager.buyVehicle(m);
        status(ok ? "Bought " + m.getSpecs().model() + " -$" + m.getSpecs().price() : "Cannot buy — not enough funds.");
        refresh();
    }

    private void doSell() {
        Vehicle v = getSelectedVehicle();
        if (v == null) { status("Select a vehicle."); return; }
        int price = fleetManager.sellVehicle(v.getId());
        status(price > 0 ? "Sold #" + v.getId() + " +$" + price : "Cannot sell.");
        refresh();
    }

    private void doSetIdle() {
        Vehicle v = getSelectedVehicle();
        if (v == null) { status("Select a vehicle."); return; }
        boolean ok = fleetManager.setVehicleIdle(v.getId(), false);
        status(ok ? "Vehicle #" + v.getId() + " will idle after current route." : "Cannot set idle.");
    }

    private void doAssignRoute() {
        Vehicle v = getSelectedVehicle();
        if (v == null) { status("Select a vehicle."); return; }
        if (pendingRoute.size() < 2) { status("Need 2+ route stops (use Route tool)."); return; }
        Stop first = pendingRoute.get(0);
        boolean ok;
        if (first instanceof BusStop) {
            List<BusStop> bs = new ArrayList<>();
            for (Stop s : pendingRoute) { if (!(s instanceof BusStop)) { status("Mixed stop types."); return; } bs.add((BusStop) s); }
            ok = fleetManager.assignPassngrRoute(v.getId(), bs, true);
        } else if (first instanceof FreightStop) {
            List<FreightStop> fs = new ArrayList<>();
            for (Stop s : pendingRoute) { if (!(s instanceof FreightStop)) { status("Mixed stop types."); return; } fs.add((FreightStop) s); }
            ok = fleetManager.assignFreightRoute(v.getId(), fs, true);
        } else { status("Unknown stop type."); return; }
        if (ok) { status("Route assigned to #" + v.getId() + "!"); pendingRoute.clear(); }
        else    { status("Route failed — stops connected by road?"); }
        refresh();
    }

    private Vehicle getSelectedVehicle() {
        if (fleetManager == null) return null;
        int id = getSelectedVehicleId();
        return id >= 0 ? fleetManager.getVehicle(id) : null;
    }

    private void setMode(MapPanel.ClickMode mode) {
        currentMode = mode; mapPanel.setClickMode(mode);
        JButton[] all = {roadBtn, citySpriteBtn, eraseCitySpriteBtn, busStopBtn, freightBtn, routeBtn, inspectBtn, tlBtn, garageBtn};
        for (JButton b : all) { b.setBackground(new Color(67,76,89)); b.setForeground(TEXT); }
        JButton active = switch (mode) {
            case BUILD_ROAD -> roadBtn; case PLACE_BUS_STOP -> busStopBtn; case PLACE_FREIGHT_STOP -> freightBtn;
            case ADD_ROUTE_POINT -> routeBtn; case INSPECT -> inspectBtn;
            case PLACE_TRAFFIC_LIGHT -> tlBtn; case PLACE_GARAGE -> garageBtn; case PLACE_CITY_SPRITE -> citySpriteBtn; case ERASE_CITY_SPRITE -> eraseCitySpriteBtn;
        };
        active.setBackground(GREEN); active.setForeground(new Color(20,20,20));
        status(switch (mode) {
            case BUILD_ROAD -> "Road mode — click to build ($" + ROAD_COST + " each).";
            case PLACE_BUS_STOP -> "Bus Stop — click non-crossroad road tile.";
            case PLACE_FREIGHT_STOP -> "Freight Stop — click road adjacent to industry.";
            case ADD_ROUTE_POINT -> "Route — click stops, then Assign Route.";
            case INSPECT -> "Inspect — click any tile for details.";
            case PLACE_TRAFFIC_LIGHT -> "Traffic Light — click a crossroad ($" + TRAFFIC_LIGHT_COST + ").";
            case PLACE_GARAGE -> "Garage — click a tile adjacent to road ($" + GARAGE_COST + ").";
            case PLACE_CITY_SPRITE -> "City Sprite — click a city tile to place a sprite.";
            case ERASE_CITY_SPRITE -> "Erase City Sprite — click a city tile to remove placed sprite.";
        });
        // open or close sprite chooser when entering/exiting city sprite mode
        if (mode == MapPanel.ClickMode.PLACE_CITY_SPRITE) {
            openCitySpriteChooser();
        } else {
            if (citySpriteDialog != null) { citySpriteDialog.dispose(); citySpriteDialog = null; }
            currentPreviewSprite = null; currentPreviewRotation = 0; mapPanel.clearPreviewSprite();
        }
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    private void refresh() {
        fundsLabel.setText("$" + String.format("%,d", economy.getBalance()));
        tickLabel.setText("Tick: " + engine.getTickCount());
        int vc = fleetManager != null ? fleetManager.getAllVehicles().size() : 0;
        int gc = fleetManager != null ? fleetManager.getAllGarages().size() : 0;
        int bs = stopManager != null ? stopManager.getBusStops().size() : 0;
        int fs = stopManager != null ? stopManager.getFreightStops().size() : 0;
        fleetInfoLabel.setText("<html>Vehicles: <b>" + vc + "</b> Garages: <b>" + gc
                + "</b><br>Bus: <b>" + bs + "</b> Freight: <b>" + fs + "</b> Route pts: <b>" + pendingRoute.size() + "</b></html>");

        refreshVehicleCombo();
    }

    private void openCitySpriteChooser() {
        if (citySpriteDialog != null && citySpriteDialog.isShowing()) return;
        java.util.List<String> names = mapPanel.getCitySpriteNames();
        if (names.isEmpty()) { status("No city sprites loaded."); return; }
        citySpriteDialog = new JDialog(this, "City Sprite Picker", false);
        JPanel p = new JPanel(new BorderLayout(8,8));
        JPanel controls = new JPanel(new GridLayout(0, 2, 8, 8));
        JComboBox<String> combo = new JComboBox<>(names.toArray(new String[0]));
        combo.setSelectedIndex(0);
        JComboBox<Integer> rotation = new JComboBox<>(new Integer[] { 0, 90, 180, 270 });
        rotation.setSelectedItem(0);
        JLabel preview = new JLabel(); preview.setPreferredSize(new Dimension(220,220));
        JLabel footprintInfo = new JLabel();
        controls.add(new JLabel("Sprite"));
        controls.add(combo);
        controls.add(new JLabel("Rotation"));
        controls.add(rotation);
        controls.add(new JLabel("Footprint"));
        controls.add(footprintInfo);
        p.add(controls, BorderLayout.NORTH);
        p.add(preview, BorderLayout.CENTER);

        Runnable refreshPreview = () -> {
            String sel = (String) combo.getSelectedItem();
            int rot = (Integer) rotation.getSelectedItem();
            java.awt.image.BufferedImage bi = mapPanel.getCitySpriteImageByName(sel, rot);
            preview.setIcon(bi == null ? null : new ImageIcon(bi));
            if (sel != null) {
                footprintInfo.setText(mapPanel.getCitySpriteFootprint(sel) + " x " + mapPanel.getCitySpriteFootprint(sel));
            } else {
                footprintInfo.setText("-");
            }
            // set preview on MapPanel and remember selection
            currentPreviewSprite = sel;
            currentPreviewRotation = rot;
            mapPanel.setPreviewSprite(sel, rot);
        };
        combo.addActionListener(ev -> refreshPreview.run());
        rotation.addActionListener(ev -> refreshPreview.run());
        refreshPreview.run();

        JButton close = new JButton("Close");
        close.addActionListener(e -> { citySpriteDialog.dispose(); citySpriteDialog = null; currentPreviewSprite = null; currentPreviewRotation = 0; mapPanel.clearPreviewSprite(); setMode(MapPanel.ClickMode.BUILD_ROAD); });
        JButton clear = new JButton("Clear Preview");
        clear.addActionListener(e -> { currentPreviewSprite = null; currentPreviewRotation = 0; mapPanel.clearPreviewSprite(); });
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT)); bottom.add(clear); bottom.add(close);
        p.add(bottom, BorderLayout.SOUTH);

        citySpriteDialog.setContentPane(p);
        citySpriteDialog.pack();
        citySpriteDialog.setLocationRelativeTo(this);
        citySpriteDialog.setVisible(true);
    }

    private void refreshVehicleCombo() {
        if (fleetManager == null) {
            vehicleCombo.removeAllItems();
            vehicleComboIds.clear();
            return;
        }

        if (vehicleCombo.isPopupVisible()) {
            return;
        }

        int selectedId = getSelectedVehicleId();
        List<Vehicle> vehicles = new ArrayList<>(fleetManager.getAllVehicles());
        vehicles.sort(Comparator.comparingInt(Vehicle::getId));

        List<Integer> newIds = new ArrayList<>(vehicles.size());
        List<String> newLabels = new ArrayList<>(vehicles.size());
        for (Vehicle v : vehicles) {
            newIds.add(v.getId());
            newLabels.add(formatVehicleLabel(v));
        }

        if (isSameVehicleCombo(newIds, newLabels)) {
            if (selectedId >= 0) {
                int index = newIds.indexOf(selectedId);
                if (index >= 0 && vehicleCombo.getSelectedIndex() != index) {
                    vehicleCombo.setSelectedIndex(index);
                }
            }
            return;
        }

        vehicleCombo.removeAllItems();
        vehicleComboIds.clear();
        for (int i = 0; i < newIds.size(); i++) {
            vehicleComboIds.add(newIds.get(i));
            vehicleCombo.addItem(newLabels.get(i));
        }

        if (selectedId >= 0) {
            int index = vehicleComboIds.indexOf(selectedId);
            if (index >= 0) {
                vehicleCombo.setSelectedIndex(index);
            }
        }
    }

    private boolean isSameVehicleCombo(List<Integer> newIds, List<String> newLabels) {
        if (vehicleComboIds.size() != newIds.size()) {
            return false;
        }
        if (vehicleCombo.getItemCount() != newLabels.size()) {
            return false;
        }
        for (int i = 0; i < newIds.size(); i++) {
            Integer currentId = vehicleComboIds.get(i);
            if (currentId == null || !currentId.equals(newIds.get(i))) {
                return false;
            }
            String currentLabel = vehicleCombo.getItemAt(i);
            if (currentLabel == null || !currentLabel.equals(newLabels.get(i))) {
                return false;
            }
        }
        return true;
    }

    private int getSelectedVehicleId() {
        int index = vehicleCombo.getSelectedIndex();
        if (index < 0 || index >= vehicleComboIds.size()) {
            return -1;
        }
        return vehicleComboIds.get(index);
    }

    private String formatVehicleLabel(Vehicle v) {
        if (v == null) {
            return "";
        }
        int amt = v.getCarryingAmount();
        String cargo = amt > 0 ? " carrying " + v.getCarryingType() + ":" + amt : "";
        return "#" + v.getId() + " " + v.getModel() + " [" + v.getType() + "] (" + v.getState() + ")" + cargo;
    }

    private void status(String msg) { statusLabel.setText(msg); }

    private void appendEvent(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        Runnable task = () -> {
            eventLogModel.addElement(message);
            if (eventLogModel.size() > EVENT_LOG_LIMIT) {
                eventLogModel.remove(0);
            }
            if (eventLogList != null && !eventLogModel.isEmpty()) {
                int lastIndex = eventLogModel.size() - 1;
                eventLogList.ensureIndexIsVisible(lastIndex);
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    private JFileChooser buildSaveChooser(String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setFileFilter(new FileNameExtensionFilter(SAVE_FILTER_DESCRIPTION, SAVE_EXTENSION));
        chooser.setAcceptAllFileFilterUsed(false);
        Path dir = getSaveChooserDirectory();
        if (dir != null) {
            chooser.setCurrentDirectory(dir.toFile());
        }
        return chooser;
    }

    private Path getSaveChooserDirectory() {
        Path dir = lastSaveDir != null ? lastSaveDir : Path.of("saves");
        try {
            Files.createDirectories(dir);
        } catch (Exception ignored) { }
        return dir;
    }

    private Path ensureSaveExtension(Path path) {
        if (path == null || path.getFileName() == null) {
            return path;
        }
        String name = path.getFileName().toString();
        String suffix = "." + SAVE_EXTENSION;
        if (!name.toLowerCase().endsWith(suffix)) {
            return path.resolveSibling(name + suffix);
        }
        return path;
    }

    private Path promptSavePath() {
        JFileChooser chooser = buildSaveChooser("Save Game");
        chooser.setSelectedFile(new File("savegame." + SAVE_EXTENSION));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        Path path = chooser.getSelectedFile().toPath();
        lastSaveDir = path.getParent();
        return ensureSaveExtension(path);
    }

    private Path promptLoadPath() {
        JFileChooser chooser = buildSaveChooser("Load Game");
        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        Path path = chooser.getSelectedFile().toPath();
        lastSaveDir = path.getParent();
        return path;
    }

    private void doSave() {
        if (econManager == null) { status("Cannot save - economy not available."); return; }
        Path path = promptSavePath();
        if (path == null) { status("Save cancelled."); return; }
        try {
            // save main state and include manual city placements
            java.util.List<com.group12.miata.persistence.CityPlacement> placements = mapPanel.getManualCityPlacementsTyped();
            SaveService.save(path, engine, map, econManager, trafficLightManager, placements);
            status("Game saved to " + path.toAbsolutePath());
        } catch (Exception e) { status("Save failed: " + e.getMessage()); }
    }

    private void doLoad() {
        if (econManager == null) { status("Cannot load - economy not available."); return; }
        Path path = promptLoadPath();
        if (path == null) { status("Load cancelled."); return; }
        try {
            java.util.List<com.group12.miata.persistence.CityPlacement> placements = SaveService.load(path, engine, map, econManager, trafficLightManager);
            if (placements != null && !placements.isEmpty()) {
                java.util.List<java.util.Map<String, Object>> list = new java.util.ArrayList<>();
                for (com.group12.miata.persistence.CityPlacement cp : placements) {
                    java.util.Map<String, Object> m = new java.util.HashMap<>();
                    m.put("x", cp.x()); m.put("y", cp.y()); m.put("sprite", cp.sprite());
                    m.put("rotation", cp.rotation()); m.put("footprint", cp.footprint());
                    list.add(m);
                }
                mapPanel.loadManualCityPlacements(list);
            }
            status("Game loaded from " + path.toAbsolutePath());
            refresh();
        } catch (Exception e) { status("Load failed: " + e.getMessage()); }
    }

    // ── UI Helpers ────────────────────────────────────────────────────────────

    private JPanel card() {
        JPanel c = new JPanel(); c.setBackground(CARD);
        c.setBorder(new EmptyBorder(10, 12, 10, 12));
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setAlignmentX(Component.LEFT_ALIGNMENT); return c;
    }
    private JLabel title(String t) {
        JLabel l = new JLabel(t); l.setForeground(ACCENT);
        l.setFont(new Font("SansSerif", Font.BOLD, 13)); l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
    private JLabel label(String t) {
        JLabel l = new JLabel(t); l.setForeground(MUTED);
        l.setFont(new Font("SansSerif", Font.BOLD, 10)); l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
    private JLabel smallText(String t) {
        JLabel l = new JLabel(t); l.setForeground(MUTED);
        l.setFont(new Font("SansSerif", Font.PLAIN, 10)); l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
    private JPanel legendRow(Color c, String t) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 1)); r.setOpaque(false); r.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sw = new JLabel(); sw.setOpaque(true); sw.setBackground(c); sw.setPreferredSize(new Dimension(10,10));
        JLabel lb = new JLabel(t); lb.setForeground(TEXT); lb.setFont(new Font("SansSerif", Font.PLAIN, 10));
        r.add(sw); r.add(lb); return r;
    }
    private JButton btn(String t) {
        JButton b = new JButton(t); b.setFocusPainted(false); b.setOpaque(true); b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBackground(new Color(67,76,89)); b.setForeground(TEXT); b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(new EmptyBorder(6, 12, 6, 12)); b.setMaximumSize(new Dimension(220, 26));
        b.setAlignmentX(Component.LEFT_ALIGNMENT); b.setCursor(new Cursor(Cursor.HAND_CURSOR)); return b;
    }
    private JButton accentBtn(String t) { JButton b = btn(t); b.setBackground(ACCENT); b.setForeground(new Color(35,28,18)); return b; }
    private JButton sBtn(String t) {
        JButton b = new JButton(t); b.setFocusPainted(false); b.setOpaque(true); b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBackground(new Color(67,76,89)); b.setForeground(TEXT); b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setBorder(new EmptyBorder(4, 8, 4, 8)); b.setCursor(new Cursor(Cursor.HAND_CURSOR)); return b;
    }
    private JButton tBtn(String t) {
        JButton b = new JButton(t); b.setFocusPainted(false); b.setOpaque(true); b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBackground(new Color(67,76,89)); b.setForeground(TEXT); b.setFont(new Font("SansSerif", Font.BOLD, 10));
        b.setBorder(new EmptyBorder(8, 4, 8, 4)); b.setMaximumSize(new Dimension(72, 32));
        b.setAlignmentX(Component.CENTER_ALIGNMENT); b.setCursor(new Cursor(Cursor.HAND_CURSOR)); return b;
    }
    public void showWindow() { setVisible(true); }
}
