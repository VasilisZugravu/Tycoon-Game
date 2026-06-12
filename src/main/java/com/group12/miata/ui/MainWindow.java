package com.group12.miata.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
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
import com.group12.miata.util.GameCalendar;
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
    private static final int DEMOLISH_COST = 25;
    private static final int EVENT_LOG_LIMIT = 100;
    private static final String SAVE_EXTENSION = "json";
    private static final String SAVE_FILTER_DESCRIPTION = "Miata save files (*.json)";

    private JLabel statusLabel, fundsLabel, tickLabel, fleetInfoLabel, tileInfoLabel;
    private JLabel cashLabel, loanLabel, fleetValueLabel, netWorthLabel;
    private JLabel incomeLabel, expensesLabel, lastYearLabel;
    private boolean bankruptcyNotified = false;
    private JButton[] speedButtons;
    private JComboBox<VehicleModels> buyCombo;
    private JComboBox<String> vehicleCombo;
    private final DefaultListModel<String> eventLogModel = new DefaultListModel<>();
    private JList<String> eventLogList;
    private final List<Integer> vehicleComboIds = new ArrayList<>();
    private final List<Stop> pendingRoute = new ArrayList<>();
    private Path lastSaveDir = Path.of("saves");

    private JButton roadBtn, busStopBtn, freightBtn, routeBtn, inspectBtn, tlBtn, garageBtn, demolishBtn;
    private JButton citySpriteBtn;
    private JButton eraseCitySpriteBtn;
    private JToggleButton forcePlaceBtn;
    private MapPanel.ClickMode currentMode = MapPanel.ClickMode.BUILD_ROAD;
    // Modeless chooser dialog and current preview choice
    private JDialog citySpriteDialog = null;
    private String currentPreviewSprite = null;
    private int currentPreviewRotation = 0;

    private static final Color BG        = new Color(16, 18, 23);
    private static final Color PANEL     = new Color(25, 29, 36);
    private static final Color CARD      = new Color(34, 39, 48);
    private static final Color CARD_HI   = new Color(44, 50, 61);
    private static final Color BORDER    = new Color(55, 62, 75);
    private static final Color TEXT      = new Color(237, 240, 245);
    private static final Color MUTED     = new Color(150, 160, 173);
    private static final Color ACCENT    = new Color(232, 181, 92);
    private static final Color ACCENT_FG = new Color(40, 31, 14);
    private static final Color GREEN     = new Color(96, 209, 132);
    private static final Color RED       = new Color(232, 95, 92);
    private static final Color BTN_BASE  = new Color(58, 65, 78);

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
        mapPanel.setExternalDragBuildHandler(this::onMapDragBuildRoad);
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
        h.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                new EmptyBorder(10, 18, 10, 18)));

        JLabel title = new JLabel("MIATA TRANSPORT TYCOON", new GlyphIcon(Glyph.CAR, 22), SwingConstants.LEFT);
        title.setIconTextGap(10);
        title.setForeground(ACCENT);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        fundsLabel = new JLabel("$10,000");
        fundsLabel.setForeground(GREEN);
        fundsLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        JPanel fundsGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        fundsGroup.setOpaque(false);
        fundsGroup.add(iconLabel(Glyph.CASH, 16, ACCENT));
        fundsGroup.add(fundsLabel);

        tickLabel = new JLabel(GameCalendar.format(0));
        tickLabel.setForeground(MUTED);
        tickLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        JPanel calGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        calGroup.setOpaque(false);
        calGroup.add(iconLabel(Glyph.CALENDAR, 14, ACCENT));
        calGroup.add(tickLabel);

        JButton pauseBtn = sBtn(Glyph.PAUSE, "");
        JButton x1 = sBtn("1x");
        JButton x2 = sBtn("2x");
        JButton x3 = sBtn("3x");
        speedButtons = new JButton[] { pauseBtn, x1, x2, x3 };
        pauseBtn.addActionListener(e -> { engine.setSpeed(GameSpeed.PAUSE); highlightSpeedButton(pauseBtn); });
        x1.addActionListener(e -> { engine.setSpeed(GameSpeed.NORMAL); highlightSpeedButton(x1); });
        x2.addActionListener(e -> { engine.setSpeed(GameSpeed.FAST); highlightSpeedButton(x2); });
        x3.addActionListener(e -> { engine.setSpeed(GameSpeed.VERY_FAST); highlightSpeedButton(x3); });
        highlightSpeedButton(x1);

        JPanel speedGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 0));
        speedGroup.setOpaque(false);
        for (JButton b : speedButtons) speedGroup.add(b);

        JButton saveBtn = sBtn(Glyph.SAVE, "Save");
        JButton loadBtn = sBtn(Glyph.LOAD, "Load");
        saveBtn.addActionListener(e -> doSave());
        loadBtn.addActionListener(e -> doLoad());
        JPanel ioGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        ioGroup.setOpaque(false);
        ioGroup.add(saveBtn);
        ioGroup.add(loadBtn);

        right.add(fundsGroup);
        right.add(headerSeparator());
        right.add(calGroup);
        right.add(headerSeparator());
        right.add(speedGroup);
        right.add(headerSeparator());
        right.add(ioGroup);

        h.add(title, BorderLayout.WEST);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    /** A thin vertical divider used to group related controls in the header. */
    private JComponent headerSeparator() {
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setForeground(BORDER);
        sep.setBackground(BORDER);
        sep.setPreferredSize(new Dimension(1, 24));
        return sep;
    }

    private JLabel iconLabel(Glyph glyph, int size, Color color) {
        JLabel l = new JLabel(new GlyphIcon(glyph, size));
        l.setForeground(color);
        return l;
    }

    /** Highlights the active speed button (accent fill) and resets the rest. */
    private void highlightSpeedButton(JButton active) {
        for (JButton b : speedButtons) {
            boolean isActive = b == active;
            b.setBackground(isActive ? ACCENT : BTN_BASE);
            b.setForeground(isActive ? ACCENT_FG : TEXT);
        }
    }

    // ── Toolbar ───────────────────────────────────────────────────────────────

    private JPanel buildToolbar() {
        JPanel tb = new JPanel();
        tb.setLayout(new BoxLayout(tb, BoxLayout.Y_AXIS));
        tb.setBackground(PANEL);
        tb.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER),
                new EmptyBorder(14, 10, 14, 10)));
        tb.setPreferredSize(new Dimension(190, 0));

        // ── BUILD section ──────────────────────────────────────────
        tb.add(toolHeader(Glyph.BUILD, "BUILD"));
        tb.add(Box.createVerticalStrut(6));

        roadBtn    = wideTBtn(Glyph.ROAD, "Road",     "$" + ROAD_COST, "Click a tile to build a road.");
        garageBtn  = wideTBtn(Glyph.GARAGE, "Garage", "$" + GARAGE_COST, "Click a non-road tile next to a road.");
        tlBtn      = wideTBtn(Glyph.TRAFFIC_LIGHT, "Signal", "$" + TRAFFIC_LIGHT_COST, "Click a crossroad tile.");
        demolishBtn = wideTBtn(Glyph.WARNING, "Demolish", "$" + DEMOLISH_COST, "Click a road, stop, signal or garage to remove it.");
        citySpriteBtn      = wideTBtn(Glyph.CITY, "Place Sprite", null, "Open the city sprite chooser and click a city tile.");
        eraseCitySpriteBtn = wideTBtn(Glyph.ERASE, "Erase Sprite",  null, "Click a placed city sprite to remove it.");

        roadBtn.addActionListener(e -> setMode(MapPanel.ClickMode.BUILD_ROAD));
        garageBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_GARAGE));
        tlBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_TRAFFIC_LIGHT));
        demolishBtn.addActionListener(e -> setMode(MapPanel.ClickMode.DEMOLISH));
        citySpriteBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_CITY_SPRITE));
        eraseCitySpriteBtn.addActionListener(e -> setMode(MapPanel.ClickMode.ERASE_CITY_SPRITE));

        tb.add(roadBtn);            tb.add(Box.createVerticalStrut(4));
        tb.add(garageBtn);          tb.add(Box.createVerticalStrut(4));
        tb.add(tlBtn);              tb.add(Box.createVerticalStrut(4));
        tb.add(demolishBtn);        tb.add(Box.createVerticalStrut(4));
        tb.add(citySpriteBtn);      tb.add(Box.createVerticalStrut(4));
        tb.add(eraseCitySpriteBtn); tb.add(Box.createVerticalStrut(6));

        forcePlaceBtn = new RoundedToggleButton("Force Place", 8);
        forcePlaceBtn.setIcon(new GlyphIcon(Glyph.WARNING, 15));
        forcePlaceBtn.setIconTextGap(8);
        forcePlaceBtn.setBackground(BTN_BASE);
        forcePlaceBtn.setForeground(TEXT);
        forcePlaceBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
        forcePlaceBtn.setBorder(new EmptyBorder(7, 12, 7, 12));
        forcePlaceBtn.setMaximumSize(new Dimension(220, 28));
        forcePlaceBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        forcePlaceBtn.setToolTipText("Skip placement validation when placing city sprites.");
        forcePlaceBtn.addActionListener(e -> {
            boolean on = forcePlaceBtn.isSelected();
            if (mapPanel != null) mapPanel.setForcePlaceMode(on);
            forcePlaceBtn.setBackground(on ? ACCENT : BTN_BASE);
            forcePlaceBtn.setForeground(on ? ACCENT_FG : TEXT);
            statusLabel.setText(on ? "Force place ON — validation bypassed." : "Force place OFF — normal validation.");
        });
        tb.add(forcePlaceBtn);
        tb.add(Box.createVerticalStrut(14));

        // ── STOPS section ──────────────────────────────────────────
        tb.add(toolHeader(Glyph.BUS_STOP, "STOPS & ROUTES"));
        tb.add(Box.createVerticalStrut(6));

        busStopBtn = wideTBtn(Glyph.BUS, "Bus Stop",         null, "Click a road tile adjacent to a city.");
        freightBtn = wideTBtn(Glyph.BOX, "Freight Stop", null, "Click a road tile adjacent to an industry.");
        routeBtn   = wideTBtn(Glyph.COMPASS, "Route Tool",     null, "Click stops in order, then Assign Route in the sidebar.");
        busStopBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_BUS_STOP));
        freightBtn.addActionListener(e -> setMode(MapPanel.ClickMode.PLACE_FREIGHT_STOP));
        routeBtn.addActionListener(e -> setMode(MapPanel.ClickMode.ADD_ROUTE_POINT));

        tb.add(busStopBtn); tb.add(Box.createVerticalStrut(4));
        tb.add(freightBtn); tb.add(Box.createVerticalStrut(4));
        tb.add(routeBtn);
        tb.add(Box.createVerticalStrut(14));

        // ── VIEW section ──────────────────────────────────────────
        tb.add(toolHeader(Glyph.EYE, "VIEW"));
        tb.add(Box.createVerticalStrut(6));
        inspectBtn = wideTBtn(Glyph.SEARCH, "Inspect", null, "Click any tile to view its details in the sidebar.");
        inspectBtn.addActionListener(e -> setMode(MapPanel.ClickMode.INSPECT));
        tb.add(inspectBtn);

        tb.add(Box.createVerticalGlue());
        return tb;
    }

    private JPanel toolHeader(Glyph icon, String text) {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Short.MAX_VALUE, 18));
        JLabel l = new JLabel(text, new GlyphIcon(icon, 13), SwingConstants.LEFT);
        l.setIconTextGap(6);
        l.setForeground(ACCENT);
        l.setFont(new Font("SansSerif", Font.BOLD, 10));
        row.add(l);
        row.add(Box.createHorizontalStrut(6));
        JSeparator sep = new JSeparator(SwingConstants.HORIZONTAL);
        sep.setForeground(BORDER);
        sep.setBackground(BORDER);
        row.add(sep);
        return row;
    }

    /** Full-width toolbar button with an icon, primary label and an optional cost subtitle. */
    private JButton wideTBtn(Glyph icon, String label, String cost, String tooltip) {
        String html = cost == null
                ? "<html>" + nbsp(label) + "</html>"
                : "<html>" + nbsp(label) + "&nbsp;&nbsp;<span style='color:#d8b066;'>" + nbsp(cost) + "</span></html>";
        RoundedButton b = new RoundedButton(html, 8);
        b.setIcon(new GlyphIcon(icon, 16));
        b.setIconTextGap(10);
        b.setBackground(BTN_BASE);
        b.setForeground(TEXT);
        b.setFont(new Font("SansSerif", Font.PLAIN, 11));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(new EmptyBorder(8, 12, 8, 12));
        b.setMaximumSize(new Dimension(220, 32));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (tooltip != null) b.setToolTipText(tooltip);
        return b;
    }

    // ── Sidebar ───────────────────────────────────────────────────────────────

    private JPanel buildSidebar() {
        JPanel sb = new JPanel(new BorderLayout(0, 10));
        sb.setBackground(BG);
        sb.setBorder(new EmptyBorder(10, 8, 10, 10));
        sb.setPreferredSize(new Dimension(300, 0));

        String[] tabNames = { "Status", "Fleet", "Map", "Activity" };
        Glyph[] tabGlyphs = { Glyph.CHART, Glyph.TRUCK, Glyph.MAP, Glyph.LIST };

        JPanel cards = new JPanel(new CardLayout());
        cards.setOpaque(false);
        cards.add(scrollWrap(buildStatusTab()), tabNames[0]);
        cards.add(scrollWrap(buildFleetTab()), tabNames[1]);
        cards.add(scrollWrap(buildMapTab()), tabNames[2]);
        cards.add(scrollWrap(buildActivityTab()), tabNames[3]);
        CardLayout cardLayout = (CardLayout) cards.getLayout();

        JPanel tabStrip = new JPanel(new GridLayout(1, tabNames.length, 4, 0));
        tabStrip.setOpaque(false);
        tabStrip.setBorder(new EmptyBorder(0, 0, 8, 0));
        ButtonGroup tabGroup = new ButtonGroup();
        for (int i = 0; i < tabNames.length; i++) {
            JToggleButton tabBtn = tabButton(tabGlyphs[i], tabNames[i]);
            String cardName = tabNames[i];
            tabBtn.addActionListener(e -> cardLayout.show(cards, cardName));
            tabGroup.add(tabBtn);
            tabStrip.add(tabBtn);
            if (i == 0) tabBtn.setSelected(true);
        }

        sb.add(tabStrip, BorderLayout.NORTH);
        sb.add(cards, BorderLayout.CENTER);
        return sb;
    }

    // ── Sidebar: Status tab ──────────────────────────────────────────────────
    private JPanel buildStatusTab() {
        JPanel p = tabPanel();

        JPanel stats = card();
        stats.add(cardTitle(Glyph.CHART, "Overview"));
        stats.add(Box.createVerticalStrut(6));
        fleetInfoLabel = new JLabel();
        fleetInfoLabel.setForeground(TEXT);
        fleetInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        fleetInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.add(fleetInfoLabel);
        p.add(stats);
        p.add(Box.createVerticalStrut(8));

        JPanel finc = card();
        finc.add(cardTitle(Glyph.BANK, "Finances"));
        finc.add(Box.createVerticalStrut(6));

        cashLabel = new JLabel("Cash: $0");
        cashLabel.setForeground(TEXT);
        cashLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        cashLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        finc.add(cashLabel);

        loanLabel = new JLabel("Loan: $0 / $0");
        loanLabel.setForeground(TEXT);
        loanLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        loanLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        finc.add(loanLabel);

        fleetValueLabel = new JLabel("Fleet value: $0");
        fleetValueLabel.setForeground(TEXT);
        fleetValueLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        fleetValueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        finc.add(fleetValueLabel);

        netWorthLabel = new JLabel("Net worth: $0");
        netWorthLabel.setForeground(ACCENT);
        netWorthLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        netWorthLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        finc.add(netWorthLabel);
        finc.add(Box.createVerticalStrut(6));

        incomeLabel = new JLabel("Income (year): $0");
        incomeLabel.setForeground(GREEN);
        incomeLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        incomeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        finc.add(incomeLabel);

        expensesLabel = new JLabel("Expenses (year): $0");
        expensesLabel.setForeground(RED);
        expensesLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        expensesLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        finc.add(expensesLabel);

        lastYearLabel = new JLabel("Last year: —");
        lastYearLabel.setForeground(MUTED);
        lastYearLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lastYearLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        finc.add(lastYearLabel);
        finc.add(Box.createVerticalStrut(8));

        JButton borrowBtn = btn("Borrow $10k");
        borrowBtn.addActionListener(e -> doBorrow());
        JButton repayBtn = btn("Repay $10k");
        repayBtn.addActionListener(e -> doRepay());
        finc.add(twoButtonRow(borrowBtn, repayBtn));
        p.add(finc);

        return p;
    }


    // ── Sidebar: Fleet tab ───────────────────────────────────────────────────
    private JPanel buildFleetTab() {
        JPanel p = tabPanel();

        JPanel buyCard = card();
        buyCard.add(cardTitle(Glyph.CART, "Buy Vehicle"));
        buyCard.add(Box.createVerticalStrut(6));
        buyCombo = new JComboBox<>();
        if (fleetManager != null) for (VehicleModels m : fleetManager.listVehicleModels()) buyCombo.addItem(m);
        buyCombo.setMaximumSize(new Dimension(260, 26));
        buyCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        styleCombo(buyCombo);
        // Render each model with its purpose and price so it's obvious which vehicle to
        // buy for a given route (e.g. "Miata · Car/Pax · $8,900 (+$2/10t)").
        buyCombo.setRenderer(new ThemedComboRenderer<VehicleModels>() {
            @Override
            protected String label(VehicleModels vm) {
                var s = vm.getSpecs();
                return s.model() + " · " + s.type() + "/"
                        + (s.cargoType() == CargoType.PASSNGR ? "Pax" : "Frt")
                        + " · $" + String.format("%,d", s.price()) + " (+$" + s.runningCost() + "/10t)";
            }
        });
        buyCard.add(buyCombo);
        buyCard.add(Box.createVerticalStrut(6));
        JButton buyBtn = accentBtn("+ Buy Vehicle");
        buyBtn.addActionListener(e -> doBuy());
        buyCard.add(buyBtn);
        p.add(buyCard);
        p.add(Box.createVerticalStrut(8));

        JPanel fleetCard = card();
        fleetCard.add(cardTitle(Glyph.TRUCK, "Your Fleet"));
        fleetCard.add(Box.createVerticalStrut(6));
        vehicleCombo = new JComboBox<>();
        vehicleCombo.setMaximumSize(new Dimension(260, 26));
        vehicleCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        styleCombo(vehicleCombo);
        vehicleCombo.setRenderer(new ThemedComboRenderer<String>() {
            @Override
            protected String label(String s) { return s; }
        });
        fleetCard.add(vehicleCombo);
        fleetCard.add(Box.createVerticalStrut(6));
        JButton sellBtn = btn("Sell"); sellBtn.setBackground(RED); sellBtn.setForeground(TEXT);
        sellBtn.addActionListener(e -> doSell());
        JButton idleBtn = btn("Idle");
        idleBtn.addActionListener(e -> doSetIdle());
        fleetCard.add(twoButtonRow(sellBtn, idleBtn));
        p.add(fleetCard);
        p.add(Box.createVerticalStrut(8));

        JPanel routeCard = card();
        routeCard.add(cardTitle(Glyph.COMPASS, "Route"));
        routeCard.add(Box.createVerticalStrut(4));
        routeCard.add(smallText("Route tool → click stops → Assign"));
        routeCard.add(Box.createVerticalStrut(6));
        JButton assignBtn = btn("Assign");
        assignBtn.addActionListener(e -> doAssignRoute());
        JButton clearBtn = btn("Clear Pts");
        clearBtn.addActionListener(e -> { pendingRoute.clear(); status("Route cleared."); });
        routeCard.add(twoButtonRow(assignBtn, clearBtn));
        p.add(routeCard);

        return p;
    }

    // ── Sidebar: Map tab ─────────────────────────────────────────────────────
    private JPanel buildMapTab() {
        JPanel p = tabPanel();

        JPanel mm = card();
        mm.add(cardTitle(Glyph.MAP, "Minimap"));
        mm.add(smallText("Click to jump."));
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
                            case ROAD -> new Color(62, 66, 72);
                            case CITY -> new Color(196, 86, 72);
                            case INDUSTRY -> new Color(176, 90, 78);
                            case FOREST -> new Color(86, 144, 70);
                            default -> new Color(118, 173, 86);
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
        minimap.setPreferredSize(new Dimension(228, 228));
        minimap.setMaximumSize(new Dimension(228, 228));
        minimap.setBackground(new Color(34, 39, 48));
        minimap.setBorder(BorderFactory.createLineBorder(BORDER));
        minimap.setAlignmentX(Component.LEFT_ALIGNMENT);
        minimap.setCursor(new Cursor(Cursor.HAND_CURSOR));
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
        p.add(mm);
        p.add(Box.createVerticalStrut(8));

        JPanel lg = card();
        lg.add(cardTitle(Glyph.TAG, "Legend"));
        lg.add(Box.createVerticalStrut(6));
        lg.add(legendRow(new Color(62, 66, 72), "Road"));
        lg.add(legendRow(new Color(196, 86, 72), "City"));
        lg.add(legendRow(new Color(176, 90, 78), "Industry"));
        lg.add(legendRow(new Color(86, 144, 70), "Forest"));
        lg.add(legendRow(new Color(244, 205, 73), "Vehicle"));
        lg.add(legendRow(new Color(40, 130, 220), "Bus stop"));
        lg.add(legendRow(new Color(220, 150, 30), "Freight stop"));
        lg.add(legendRow(new Color(190, 110, 220), "Garage"));
        p.add(lg);

        return p;
    }

    // ── Sidebar: Activity tab ────────────────────────────────────────────────
    private JPanel buildActivityTab() {
        JPanel p = tabPanel();

        JPanel tc = card();
        tc.add(cardTitle(Glyph.PIN, "Tile Inspector"));
        tc.add(Box.createVerticalStrut(4));
        tileInfoLabel = new JLabel("<html><i>Switch to Inspect mode and click any tile.</i></html>");
        tileInfoLabel.setForeground(TEXT);
        tileInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        tileInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        tc.add(tileInfoLabel);
        p.add(tc);
        p.add(Box.createVerticalStrut(8));

        JPanel lc = card();
        lc.add(cardTitle(Glyph.LIST, "Activity Log"));
        lc.add(Box.createVerticalStrut(4));
        eventLogList = new JList<>(eventLogModel);
        eventLogList.setVisibleRowCount(8);
        eventLogList.setFont(new Font("SansSerif", Font.PLAIN, 10));
        eventLogList.setForeground(TEXT);
        eventLogList.setBackground(new Color(34, 39, 48));
        eventLogList.setFocusable(false);
        JScrollPane logScroll = new JScrollPane(eventLogList);
        logScroll.setBorder(BorderFactory.createLineBorder(BORDER));
        logScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        logScroll.setPreferredSize(new Dimension(220, 280));
        logScroll.setMaximumSize(new Dimension(Short.MAX_VALUE, 400));
        lc.add(logScroll);
        p.add(lc);

        return p;
    }

    /** A row of two evenly-split (50/50) buttons, e.g. Sell/Idle or Borrow/Repay. */
    private JPanel twoButtonRow(JButton a, JButton b) {
        JPanel row = new JPanel(new GridLayout(1, 2, 8, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Short.MAX_VALUE, 30));
        row.add(a);
        row.add(b);
        return row;
    }

    /** A card section title: a small icon badge followed by bold text. */
    private JPanel cardTitle(Glyph icon, String t) {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Short.MAX_VALUE, 26));

        RoundedPanel badge = new RoundedPanel(7);
        badge.setBackground(CARD_HI);
        badge.setLayout(new GridBagLayout());
        badge.setPreferredSize(new Dimension(24, 24));
        badge.setMaximumSize(new Dimension(24, 24));
        JLabel badgeIcon = new JLabel(new GlyphIcon(icon, 14));
        badgeIcon.setForeground(ACCENT);
        badge.add(badgeIcon);
        row.add(badge);

        row.add(Box.createHorizontalStrut(8));
        JLabel l = new JLabel(t);
        l.setForeground(TEXT);
        l.setFont(new Font("SansSerif", Font.BOLD, 13));
        row.add(l);
        return row;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(PANEL);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                new EmptyBorder(6, 18, 6, 18)));
        statusLabel = new JLabel("Road mode — click a tile, or drag to plan a path and confirm. Right-click drag to pan.");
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
                    City c = map.getTile(x, y).getCity();
                    if (c == null) c = map.getCityAt(x, y);
                    if (c != null) {
                        info.append("<b>City: ").append(c.getName()).append("</b><br>");
                        info.append("Population: ").append(String.format("%,d", c.getPopulation())).append("<br>");
                        info.append("Generates passenger demand<br>");
                        info.append("Accepts freight deliveries<br>");
                    }
                } else if (t == TileType.ROAD) {
                    Stop s = findStop(x, y);
                    if (s instanceof BusStop bs) {
                        info.append("Stop: Bus<br>");
                        info.append("Waiting passengers: ").append(bs.getWaitingPassengers()).append("<br>");
                        if (bs.getCity() != null) {
                            info.append("Serves: ").append(bs.getCity().getName())
                                    .append(" (pop. ").append(String.format("%,d", bs.getCity().getPopulation())).append(")<br>");
                        } else {
                            info.append("<i>No city nearby — few passengers</i><br>");
                        }
                    } else if (s instanceof FreightStop fsStop) {
                        info.append("Stop: Freight<br>");
                        if (fsStop.getAttachedIndustry() != null) {
                            info.append("Serves: ").append(fsStop.getAttachedIndustry().getType()).append("<br>");
                        } else if (fsStop.getAttachedCity() != null) {
                            info.append("Serves: ").append(fsStop.getAttachedCity().getName()).append(" (sells goods)<br>");
                        }
                    }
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
            case DEMOLISH -> doDemolish(x, y);
        }
        refresh();
    }

    /**
     * Bulldozer: removes whatever the player built on the clicked tile, in
     * order of priority — stop, traffic light, garage, then the road itself.
     * Roads cost a small clearing fee and can't be removed under a vehicle.
     */
    private void doDemolish(int x, int y) {
        if (!map.isInBounds(x, y)) { status("Out of bounds."); return; }

        if (findStop(x, y) != null) {
            stopManager.removeStop(x, y);
            status("Stop removed at (" + x + "," + y + ").");
            return;
        }

        if (trafficLightManager != null && trafficLightManager.hasTrafficLight(x, y)) {
            trafficLightManager.removeTrafficLight(x, y);
            status("Traffic light removed at (" + x + "," + y + ").");
            return;
        }

        if (fleetManager != null) {
            for (com.group12.miata.logic.garage.Garage g : fleetManager.getAllGarages()) {
                if (g.getX() == x && g.getY() == y) {
                    if (g.getCurrentVehicle() != null || !g.getWaitingVehicles().isEmpty()) {
                        status("Cannot demolish garage — vehicles are inside.");
                        return;
                    }
                    fleetManager.unregisterGarage(g.getEntrance());
                    status("Garage demolished at (" + x + "," + y + ").");
                    return;
                }
            }
        }

        if (map.isRoad(x, y)) {
            if (isVehicleOnTile(x, y)) {
                status("Cannot demolish — a vehicle is on that road tile.");
                return;
            }
            if (!economy.spendBalance(DEMOLISH_COST)) {
                status("Not enough funds to demolish ($" + DEMOLISH_COST + ").");
                return;
            }
            map.removeRoad(x, y);
            mapPanel.invalidateMapCache();
            status("Road removed at (" + x + "," + y + "). -$" + DEMOLISH_COST);
            return;
        }

        status("Nothing to demolish at (" + x + "," + y + ").");
    }

    private boolean isVehicleOnTile(int x, int y) {
        if (fleetManager == null) return false;
        for (Vehicle v : fleetManager.getAllVehicles()) {
            var pos = v.getCurrentPosition();
            if (pos != null && pos.x() == x && pos.y() == y) {
                return true;
            }
        }
        return false;
    }

    /**
     * Called when the user drag-built a road from (sx,sy) to (ex,ey) in
     * BUILD_ROAD mode. Walks the L-shape path, charges the right cost (with a
     * separate prompt for any forest tiles), and builds in one batch.
     */
    private void onMapDragBuildRoad(int sx, int sy, int ex, int ey) {
        if (sx == ex && sy == ey) {
            // Treated as a single-tile click — go through the normal handler.
            onMapClick(ex, ey);
            return;
        }
        var path = mapPanel.computeRoadPath(sx, sy, ex, ey);
        if (path.isEmpty()) return;

        int emptyCount = 0, forestCount = 0, alreadyRoad = 0, blocked = 0;
        for (int[] xy : path) {
            int x = xy[0], y = xy[1];
            if (!map.isInBounds(x, y)) continue;
            TileType t = map.getTile(x, y).getType();
            switch (t) {
                case EMPTY    -> emptyCount++;
                case FOREST   -> forestCount++;
                case ROAD     -> alreadyRoad++;
                default       -> blocked++;
            }
        }
        int extraPerForest = engine.getForestRoadExtraCost();
        int costEmpty = emptyCount * ROAD_COST;
        int costForest = forestCount * (ROAD_COST + extraPerForest);
        int totalCost = costEmpty + costForest;

        StringBuilder msg = new StringBuilder("<html>");
        msg.append("<b>Build ").append(emptyCount + forestCount).append(" road tiles?</b><br><br>");
        msg.append("Empty tiles: ").append(emptyCount).append(" × $").append(ROAD_COST)
                .append(" = $").append(String.format("%,d", costEmpty)).append("<br>");
        if (forestCount > 0) {
            msg.append("Forest tiles: ").append(forestCount).append(" × $")
                    .append(ROAD_COST + extraPerForest).append(" = $")
                    .append(String.format("%,d", costForest)).append("<br>");
        }
        if (alreadyRoad > 0) msg.append("<i>Skipped (already road): ").append(alreadyRoad).append("</i><br>");
        if (blocked > 0)     msg.append("<i>Skipped (city/industry): ").append(blocked).append("</i><br>");
        msg.append("<br><b>Total cost: $").append(String.format("%,d", totalCost)).append("</b>");
        msg.append("<br><i>Balance after: $")
                .append(String.format("%,d", economy.getBalance() - totalCost))
                .append("</i></html>");

        if (emptyCount + forestCount == 0) {
            status("Nothing to build on that path (all tiles already occupied).");
            return;
        }
        if (economy.getBalance() < totalCost) {
            status("Not enough funds for this road segment ($" + String.format("%,d", totalCost) + ").");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this, msg.toString(),
                "Confirm Road Construction", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            status("Road construction cancelled.");
            return;
        }

        int built = 0, builtForest = 0;
        for (int[] xy : path) {
            int x = xy[0], y = xy[1];
            if (!map.isInBounds(x, y)) continue;
            TileType t = map.getTile(x, y).getType();
            if (t == TileType.EMPTY) {
                if (!economy.spendBalance(ROAD_COST)) break;
                BuildResult r = engine.tryBuildRoad(x, y);
                if (r != BuildResult.SUCCESS) economy.addBalance(ROAD_COST); else built++;
            } else if (t == TileType.FOREST) {
                int cost = ROAD_COST + extraPerForest;
                if (!economy.spendBalance(cost)) break;
                BuildResult r = engine.tryBuildRoad(x, y);
                if (r == BuildResult.ERROR_FOREST_REQUIRES_EXTRA_PAYMENT) {
                    r = engine.respondToForestRoadPayment(true);
                }
                if (r != BuildResult.SUCCESS) {
                    economy.addBalance(cost);
                    engine.respondToForestRoadPayment(false);
                } else {
                    builtForest++;
                }
            }
        }
        mapPanel.invalidateMapCache();
        status("Road segment built: " + built + " road + " + builtForest + " forest tiles. -$"
                + String.format("%,d", totalCost));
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

    private static final int LOAN_STEP = 10_000;

    private void doBorrow() {
        boolean ok = economy.takeLoan(LOAN_STEP);
        status(ok ? "Borrowed $" + String.format("%,d", LOAN_STEP) + "."
                : "Cannot borrow — would exceed max loan of $" + String.format("%,d", economy.getMaxLoan()) + ".");
        refresh();
    }

    private void doRepay() {
        boolean ok = economy.repayLoan(LOAN_STEP);
        status(ok ? "Repaid $" + String.format("%,d", LOAN_STEP) + "."
                : "Cannot repay — no outstanding loan or insufficient cash.");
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
        boolean wrongVehicleType = false;
        String wantedVehicle = null;
        if (first instanceof BusStop) {
            // Passenger stops require CAR or BUS, not TRUCK.
            if (v.getType() == com.group12.miata.logic.vehicles.VehicleType.TRUCK) {
                wrongVehicleType = true; wantedVehicle = "Car or Bus";
            }
            List<BusStop> bs = new ArrayList<>();
            for (Stop s : pendingRoute) { if (!(s instanceof BusStop)) { status("Mixed stop types."); return; } bs.add((BusStop) s); }
            ok = !wrongVehicleType && fleetManager.assignPassngrRoute(v.getId(), bs, true);
        } else if (first instanceof FreightStop) {
            // Freight stops require TRUCK.
            if (v.getType() != com.group12.miata.logic.vehicles.VehicleType.TRUCK) {
                wrongVehicleType = true; wantedVehicle = "Truck";
            }
            List<FreightStop> fs = new ArrayList<>();
            for (Stop s : pendingRoute) { if (!(s instanceof FreightStop)) { status("Mixed stop types."); return; } fs.add((FreightStop) s); }
            ok = !wrongVehicleType && fleetManager.assignFreightRoute(v.getId(), fs, true);
        } else { status("Unknown stop type."); return; }
        if (ok) {
            status("Route assigned to #" + v.getId() + "!");
            pendingRoute.clear();
        } else if (wrongVehicleType) {
            status("Wrong vehicle type — this route needs a " + wantedVehicle
                    + " (you selected a " + v.getType() + ").");
        } else {
            status("Route failed — are the stops connected by road?");
        }
        refresh();
    }

    private Vehicle getSelectedVehicle() {
        if (fleetManager == null) return null;
        int id = getSelectedVehicleId();
        return id >= 0 ? fleetManager.getVehicle(id) : null;
    }

    private void setMode(MapPanel.ClickMode mode) {
        currentMode = mode; mapPanel.setClickMode(mode);
        JButton[] all = {roadBtn, citySpriteBtn, eraseCitySpriteBtn, busStopBtn, freightBtn, routeBtn, inspectBtn, tlBtn, garageBtn, demolishBtn};
        for (JButton b : all) {
            b.setBackground(BTN_BASE);
            b.setForeground(TEXT);
            b.setBorder(new EmptyBorder(8, 12, 8, 12));
        }
        JButton active = switch (mode) {
            case BUILD_ROAD -> roadBtn; case PLACE_BUS_STOP -> busStopBtn; case PLACE_FREIGHT_STOP -> freightBtn;
            case ADD_ROUTE_POINT -> routeBtn; case INSPECT -> inspectBtn;
            case PLACE_TRAFFIC_LIGHT -> tlBtn; case PLACE_GARAGE -> garageBtn; case PLACE_CITY_SPRITE -> citySpriteBtn; case ERASE_CITY_SPRITE -> eraseCitySpriteBtn;
            case DEMOLISH -> demolishBtn;
        };
        active.setBackground(ACCENT);
        active.setForeground(ACCENT_FG);
        active.setBorder(new EmptyBorder(8, 12, 8, 12));
        status(switch (mode) {
            case BUILD_ROAD -> "Road mode — click a tile, or drag to plan a path and confirm. Right-click drag to pan.";
            case PLACE_BUS_STOP -> "Bus Stop — click non-crossroad road tile.";
            case PLACE_FREIGHT_STOP -> "Freight Stop — click road adjacent to industry.";
            case ADD_ROUTE_POINT -> "Route — click stops, then Assign Route.";
            case INSPECT -> "Inspect — click any tile for details.";
            case PLACE_TRAFFIC_LIGHT -> "Traffic Light — click a crossroad ($" + TRAFFIC_LIGHT_COST + ").";
            case PLACE_GARAGE -> "Garage — click a tile adjacent to road ($" + GARAGE_COST + ").";
            case PLACE_CITY_SPRITE -> "City Sprite — click a city tile to place a sprite.";
            case ERASE_CITY_SPRITE -> "Erase City Sprite — click a city tile to remove placed sprite.";
            case DEMOLISH -> "Demolish — click a stop, signal, garage or road to remove it ($" + DEMOLISH_COST + " per road tile).";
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
        fundsLabel.setForeground(econManager.isBankrupt() || economy.getBalance() <= 0 ? RED : GREEN);
        tickLabel.setText(GameCalendar.format(engine.getTickCount()));
        int vc = fleetManager != null ? fleetManager.getAllVehicles().size() : 0;
        int gc = fleetManager != null ? fleetManager.getAllGarages().size() : 0;
        int bs = stopManager != null ? stopManager.getBusStops().size() : 0;
        int fs = stopManager != null ? stopManager.getFreightStops().size() : 0;
        int rp = pendingRoute.size();
        // 2-column grid of stats with bold values
        String html = "<html><table cellspacing='2' cellpadding='1' style='font-size:11px;'>"
                + statsRow("Vehicles", vc, "Garages", gc)
                + statsRow("Bus stops", bs, "Freight stops", fs)
                + statsRow("Route pts", rp, "Balance", "$" + String.format("%,d", economy.getBalance()))
                + "</table></html>";
        fleetInfoLabel.setText(html);

        int fleetValue = fleetManager != null ? fleetManager.getFleetValue() : 0;
        int loan = economy.getLoanBalance();
        int netWorth = economy.getBalance() + fleetValue - loan;
        cashLabel.setText("Cash: $" + String.format("%,d", economy.getBalance()));
        loanLabel.setText("Loan: $" + String.format("%,d", loan) + " / $" + String.format("%,d", economy.getMaxLoan()));
        fleetValueLabel.setText("Fleet value: $" + String.format("%,d", fleetValue));
        netWorthLabel.setText("Net worth: $" + String.format("%,d", netWorth));

        if (econManager != null) {
            incomeLabel.setText("Income (year): $" + String.format("%,d", econManager.getIncomeThisYear()));
            expensesLabel.setText("Expenses (year): $" + String.format("%,d", econManager.getExpensesThisYear()));
            long lastProfit = econManager.getIncomeLastYear() - econManager.getExpensesLastYear();
            lastYearLabel.setText("Last year: $" + String.format("%,d", econManager.getIncomeLastYear())
                    + " in / $" + String.format("%,d", econManager.getExpensesLastYear())
                    + " out (" + (lastProfit >= 0 ? "+" : "−") + "$" + String.format("%,d", Math.abs(lastProfit)) + ")");
        }

        checkBankruptcy();
        refreshVehicleCombo();
    }

    /**
     * When the company can't cover a mandatory charge the player gets one
     * warning dialog: take an emergency loan if there's headroom, otherwise
     * it's game over (Transport Tycoon would repossess the company here).
     */
    private void checkBankruptcy() {
        if (econManager == null) return;
        if (!econManager.isBankrupt()) {
            bankruptcyNotified = false;
            return;
        }
        if (bankruptcyNotified) return;
        bankruptcyNotified = true;

        int headroom = economy.getMaxLoan() - economy.getLoanBalance();
        if (headroom >= LOAN_STEP) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Your company is out of cash and can't pay its bills!\n"
                            + "Take an emergency loan of $" + String.format("%,d", LOAN_STEP) + " to stay afloat?",
                    "Bankruptcy Warning", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION && economy.takeLoan(LOAN_STEP)) {
                status("Emergency loan taken. Watch your running costs!");
            } else {
                status("Bankruptcy looming — sell vehicles or take a loan.");
            }
        } else {
            JOptionPane.showMessageDialog(this,
                    "Your company is bankrupt and the bank refuses further credit.\n"
                            + "Sell vehicles to raise cash, or start a new game.",
                    "Bankrupt!", JOptionPane.ERROR_MESSAGE);
            status("BANKRUPT — sell assets or start a new game.");
        }
    }

    private String statsRow(String l1, Object v1, String l2, Object v2) {
        return "<tr>"
                + "<td style='color:#a0a8b2;'>" + l1 + "</td><td><b>" + v1 + "</b></td>"
                + "<td style='color:#a0a8b2; padding-left:8px;'>" + l2 + "</td><td><b>" + v2 + "</b></td>"
                + "</tr>";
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
            applyLoadedCityPlacements(placements);
            status("Game loaded from " + path.toAbsolutePath());
        } catch (Exception e) {
            status("Load failed: " + e.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Could not load \"" + path.getFileName() + "\":\n" + e.getMessage(),
                    "Load failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Brings the UI in line with a freshly loaded game: replaces manual sprite
     * placements (clearing stale ones), redraws the cached map layer, drops any
     * half-built route selection and reflects the restored game speed.
     */
    public void applyLoadedCityPlacements(java.util.List<com.group12.miata.persistence.CityPlacement> placements) {
        java.util.List<java.util.Map<String, Object>> list = new java.util.ArrayList<>();
        if (placements != null) {
            for (com.group12.miata.persistence.CityPlacement cp : placements) {
                java.util.Map<String, Object> m = new java.util.HashMap<>();
                m.put("x", cp.x()); m.put("y", cp.y()); m.put("sprite", cp.sprite());
                m.put("rotation", cp.rotation()); m.put("footprint", cp.footprint());
                list.add(m);
            }
        }
        mapPanel.loadManualCityPlacements(list);
        mapPanel.invalidateMapCache();
        pendingRoute.clear();
        bankruptcyNotified = false;
        syncSpeedButtons();
        refresh();
    }

    /** Highlights the speed button matching the engine's current speed (e.g. after a load). */
    private void syncSpeedButtons() {
        int index = switch (engine.getSpeed()) {
            case PAUSE -> 0;
            case NORMAL -> 1;
            case FAST -> 2;
            case VERY_FAST -> 3;
        };
        highlightSpeedButton(speedButtons[index]);
    }

    // ── UI Helpers ────────────────────────────────────────────────────────────

    /** Replaces spaces with non-breaking spaces so HTML button labels never wrap. */
    private static String nbsp(String s) {
        return s.replace(" ", "&nbsp;");
    }

    /** Applies the dark theme's colors to a combo box. */
    private void styleCombo(JComboBox<?> combo) {
        combo.setBackground(CARD_HI);
        combo.setForeground(TEXT);
        combo.setFont(new Font("SansSerif", Font.PLAIN, 11));
    }

    /** A combo box cell renderer that themes list cells and lets subclasses format the label text. */
    private abstract static class ThemedComboRenderer<T> extends DefaultListCellRenderer {
        protected abstract String label(T value);

        @Override
        @SuppressWarnings("unchecked")
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                        boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value != null) {
                setText(label((T) value));
            }
            setBackground(isSelected ? CARD_HI : CARD);
            setForeground(TEXT);
            setBorder(new EmptyBorder(4, 6, 4, 6));
            return this;
        }
    }

    /** The set of vector icons drawn by {@link GlyphIcon}, used throughout the UI in place of emoji. */
    private enum Glyph {
        CAR, CASH, CALENDAR, SAVE, LOAD, PAUSE, BUILD, ROAD, GARAGE, TRAFFIC_LIGHT,
        CITY, ERASE, BUS_STOP, BUS, BOX, COMPASS, EYE, SEARCH, CHART, TRUCK,
        MAP, LIST, BANK, CART, TAG, PIN, WARNING
    }

    /**
     * A small vector icon drawn with simple Graphics2D shapes on a 16x16 grid, scaled to the
     * requested size. Icons are monochrome and always painted in the host component's foreground
     * color, so they stay legible and theme-consistent regardless of font/emoji support.
     */
    private static class GlyphIcon implements Icon {
        private final Glyph glyph;
        private final int size;

        GlyphIcon(Glyph glyph, int size) {
            this.glyph = glyph;
            this.size = size;
        }

        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.scale(size / 16.0, size / 16.0);
            g2.setColor(c.getForeground());
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (glyph) {
                case CAR -> {
                    g2.fill(new RoundRectangle2D.Double(1, 8, 14, 4, 2, 2));
                    Path2D roof = new Path2D.Double();
                    roof.moveTo(4, 8); roof.lineTo(5.5, 4.5); roof.lineTo(10.5, 4.5); roof.lineTo(12, 8);
                    roof.closePath();
                    g2.fill(roof);
                    g2.fill(new Ellipse2D.Double(2.5, 11, 3, 3));
                    g2.fill(new Ellipse2D.Double(10.5, 11, 3, 3));
                }
                case CASH -> {
                    g2.draw(new RoundRectangle2D.Double(1, 3, 14, 10, 2, 2));
                    g2.draw(new Ellipse2D.Double(5.5, 5.5, 5, 5));
                }
                case CALENDAR -> {
                    g2.draw(new RoundRectangle2D.Double(2, 3, 12, 11, 2, 2));
                    g2.draw(new Line2D.Double(2, 6.5, 14, 6.5));
                    g2.draw(new Line2D.Double(5, 1.5, 5, 4));
                    g2.draw(new Line2D.Double(11, 1.5, 11, 4));
                }
                case SAVE -> {
                    Path2D body = new Path2D.Double();
                    body.moveTo(2, 2); body.lineTo(11, 2); body.lineTo(14, 5); body.lineTo(14, 14);
                    body.lineTo(2, 14); body.closePath();
                    g2.draw(body);
                    g2.draw(new Rectangle2D.Double(4.5, 8.5, 7, 5));
                    g2.fill(new Rectangle2D.Double(5.5, 3.5, 4, 2.5));
                }
                case LOAD -> {
                    Path2D folder = new Path2D.Double();
                    folder.moveTo(2, 4); folder.lineTo(6.5, 4); folder.lineTo(8, 6); folder.lineTo(14, 6);
                    folder.lineTo(14, 13); folder.lineTo(2, 13); folder.closePath();
                    g2.draw(folder);
                }
                case PAUSE -> {
                    g2.fill(new RoundRectangle2D.Double(4, 3, 3, 10, 1, 1));
                    g2.fill(new RoundRectangle2D.Double(9, 3, 3, 10, 1, 1));
                }
                case BUILD -> {
                    g2.draw(new Line2D.Double(4, 14, 4, 2));
                    g2.draw(new Line2D.Double(4, 3, 13, 3));
                    g2.draw(new Line2D.Double(12, 3, 12, 8));
                    g2.fill(new Rectangle2D.Double(10.5, 8, 3, 2.2));
                    g2.draw(new Line2D.Double(1, 14, 8, 14));
                }
                case ROAD -> {
                    g2.draw(new RoundRectangle2D.Double(2, 1.5, 12, 13, 2, 2));
                    g2.draw(new Line2D.Double(8, 3.5, 8, 5.5));
                    g2.draw(new Line2D.Double(8, 7.5, 8, 9.5));
                    g2.draw(new Line2D.Double(8, 11.5, 8, 13.5));
                }
                case GARAGE -> {
                    Path2D house = new Path2D.Double();
                    house.moveTo(2, 14); house.lineTo(2, 7); house.lineTo(8, 2); house.lineTo(14, 7);
                    house.lineTo(14, 14); house.closePath();
                    g2.draw(house);
                    g2.draw(new Rectangle2D.Double(6, 9, 4, 5));
                }
                case TRAFFIC_LIGHT -> {
                    g2.draw(new RoundRectangle2D.Double(5, 1, 6, 14, 2.5, 2.5));
                    g2.fill(new Ellipse2D.Double(6.4, 2.8, 3.2, 3.2));
                    g2.fill(new Ellipse2D.Double(6.4, 6.4, 3.2, 3.2));
                    g2.fill(new Ellipse2D.Double(6.4, 10, 3.2, 3.2));
                }
                case CITY -> {
                    g2.fill(new Rectangle2D.Double(2, 8, 3, 6));
                    g2.fill(new Rectangle2D.Double(6.5, 3.5, 3, 10.5));
                    g2.fill(new Rectangle2D.Double(11, 6, 3, 8));
                }
                case ERASE -> {
                    g2.draw(new RoundRectangle2D.Double(2.5, 5, 11, 7, 1.5, 1.5));
                    g2.draw(new Line2D.Double(2.5, 8.5, 13.5, 8.5));
                }
                case BUS_STOP -> {
                    g2.draw(new Line2D.Double(8, 5, 8, 14));
                    g2.draw(new Ellipse2D.Double(4.5, 1, 7, 7));
                }
                case BUS -> {
                    g2.draw(new RoundRectangle2D.Double(2, 3, 12, 8, 2, 2));
                    g2.draw(new Line2D.Double(2, 6.5, 14, 6.5));
                    g2.fill(new Ellipse2D.Double(3.5, 11, 3, 3));
                    g2.fill(new Ellipse2D.Double(9.5, 11, 3, 3));
                }
                case BOX -> {
                    g2.draw(new Rectangle2D.Double(2, 4, 12, 10));
                    g2.draw(new Line2D.Double(2, 7.5, 14, 7.5));
                    g2.draw(new Line2D.Double(8, 4, 8, 14));
                }
                case COMPASS -> {
                    g2.draw(new Ellipse2D.Double(2, 2, 12, 12));
                    Path2D needle = new Path2D.Double();
                    needle.moveTo(8, 3.5); needle.lineTo(10, 8); needle.lineTo(8, 12.5); needle.lineTo(6, 8);
                    needle.closePath();
                    g2.fill(needle);
                }
                case EYE -> {
                    g2.draw(new Ellipse2D.Double(1.5, 4.5, 13, 7));
                    g2.fill(new Ellipse2D.Double(6.5, 6.5, 3, 3));
                }
                case SEARCH -> {
                    g2.draw(new Ellipse2D.Double(2, 2, 8, 8));
                    g2.draw(new Line2D.Double(9, 9, 14, 14));
                }
                case CHART -> {
                    g2.fill(new Rectangle2D.Double(2.5, 9, 3, 5));
                    g2.fill(new Rectangle2D.Double(6.5, 6, 3, 8));
                    g2.fill(new Rectangle2D.Double(10.5, 2.5, 3, 11.5));
                }
                case TRUCK -> {
                    g2.draw(new Rectangle2D.Double(1.5, 4, 9, 8));
                    Path2D cab = new Path2D.Double();
                    cab.moveTo(10.5, 7); cab.lineTo(13.5, 7); cab.lineTo(13.5, 12); cab.lineTo(10.5, 12);
                    cab.closePath();
                    g2.draw(cab);
                    g2.fill(new Ellipse2D.Double(3, 11.5, 3, 3));
                    g2.fill(new Ellipse2D.Double(10.5, 11.5, 3, 3));
                }
                case MAP -> {
                    Path2D fold = new Path2D.Double();
                    fold.moveTo(2, 3.5); fold.lineTo(6, 5.5); fold.lineTo(10, 3.5); fold.lineTo(14, 5.5);
                    fold.lineTo(14, 12.5); fold.lineTo(10, 10.5); fold.lineTo(6, 12.5); fold.lineTo(2, 10.5);
                    fold.closePath();
                    g2.draw(fold);
                    g2.draw(new Line2D.Double(6, 5.5, 6, 12.5));
                    g2.draw(new Line2D.Double(10, 3.5, 10, 10.5));
                }
                case LIST -> {
                    g2.draw(new Line2D.Double(2, 4, 14, 4));
                    g2.draw(new Line2D.Double(2, 8, 14, 8));
                    g2.draw(new Line2D.Double(2, 12, 14, 12));
                }
                case BANK -> {
                    Path2D roof = new Path2D.Double();
                    roof.moveTo(2, 5); roof.lineTo(8, 1.5); roof.lineTo(14, 5); roof.closePath();
                    g2.draw(roof);
                    g2.draw(new Rectangle2D.Double(2, 5, 12, 8.5));
                    g2.draw(new Line2D.Double(5, 5, 5, 13.5));
                    g2.draw(new Line2D.Double(8, 5, 8, 13.5));
                    g2.draw(new Line2D.Double(11, 5, 11, 13.5));
                }
                case CART -> {
                    Path2D basket = new Path2D.Double();
                    basket.moveTo(2, 4); basket.lineTo(14, 4); basket.lineTo(12, 11); basket.lineTo(4.5, 11);
                    basket.closePath();
                    g2.draw(basket);
                    g2.fill(new Ellipse2D.Double(4.5, 12.5, 2.5, 2.5));
                    g2.fill(new Ellipse2D.Double(10, 12.5, 2.5, 2.5));
                }
                case TAG -> {
                    Path2D tag = new Path2D.Double();
                    tag.moveTo(2, 4); tag.lineTo(9, 4); tag.lineTo(14, 8); tag.lineTo(9, 12); tag.lineTo(2, 12);
                    tag.closePath();
                    g2.draw(tag);
                    g2.fill(new Ellipse2D.Double(4, 7, 2, 2));
                }
                case PIN -> {
                    g2.draw(new Ellipse2D.Double(4, 1.5, 8, 8));
                    Path2D point = new Path2D.Double();
                    point.moveTo(5, 7.5); point.lineTo(11, 7.5); point.lineTo(8, 14.5); point.closePath();
                    g2.fill(point);
                    g2.fill(new Ellipse2D.Double(6.8, 4.3, 2.4, 2.4));
                }
                case WARNING -> {
                    Path2D tri = new Path2D.Double();
                    tri.moveTo(8, 2); tri.lineTo(14.5, 13.5); tri.lineTo(1.5, 13.5); tri.closePath();
                    g2.draw(tri);
                    g2.draw(new Line2D.Double(8, 6, 8, 9.5));
                    g2.fill(new Ellipse2D.Double(7.3, 10.5, 1.4, 1.4));
                }
            }
            g2.dispose();
        }
    }

    /** A JPanel painted with rounded corners and an optional 1px border. */
    private static class RoundedPanel extends JPanel {
        private final int radius;
        private Color borderColor;

        RoundedPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        void setBorderColor(Color c) { this.borderColor = c; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** A JButton painted with rounded corners and a hover/press highlight. */
    private static class RoundedButton extends JButton {
        private final int radius;

        RoundedButton(String text, int radius) {
            super(text);
            this.radius = radius;
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = getBackground();
            if (getModel().isPressed()) {
                fill = fill.darker();
            } else if (getModel().isRollover()) {
                fill = brighten(fill, 18);
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }

        static Color brighten(Color c, int amt) {
            return new Color(Math.min(255, c.getRed() + amt), Math.min(255, c.getGreen() + amt), Math.min(255, c.getBlue() + amt));
        }
    }

    /** A JToggleButton painted with rounded corners and a hover/press highlight. */
    private static class RoundedToggleButton extends JToggleButton {
        private final int radius;

        RoundedToggleButton(String text, int radius) {
            super(text);
            this.radius = radius;
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = getBackground();
            if (getModel().isPressed()) {
                fill = fill.darker();
            } else if (getModel().isRollover()) {
                fill = RoundedButton.brighten(fill, 18);
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private JPanel card() {
        RoundedPanel c = new RoundedPanel(14);
        c.setBackground(CARD);
        c.setBorderColor(BORDER);
        c.setBorder(new EmptyBorder(12, 14, 12, 14));
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }
    private JLabel smallText(String t) {
        JLabel l = new JLabel(t); l.setForeground(MUTED);
        l.setFont(new Font("SansSerif", Font.PLAIN, 10)); l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
    private JPanel legendRow(Color c, String t) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2)); r.setOpaque(false); r.setAlignmentX(Component.LEFT_ALIGNMENT);
        RoundedPanel sw = new RoundedPanel(3);
        sw.setBackground(c);
        sw.setPreferredSize(new Dimension(12, 12));
        JLabel lb = new JLabel(t); lb.setForeground(TEXT); lb.setFont(new Font("SansSerif", Font.PLAIN, 11));
        r.add(sw); r.add(lb); return r;
    }
    private JButton btn(String t) {
        RoundedButton b = new RoundedButton(t, 8);
        b.setBackground(BTN_BASE); b.setForeground(TEXT); b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(new EmptyBorder(7, 12, 7, 12)); b.setMaximumSize(new Dimension(220, 28));
        b.setAlignmentX(Component.LEFT_ALIGNMENT); return b;
    }
    private JButton accentBtn(String t) { JButton b = btn(t); b.setBackground(ACCENT); b.setForeground(ACCENT_FG); return b; }
    private JButton sBtn(String t) {
        RoundedButton b = new RoundedButton(t, 8);
        b.setBackground(BTN_BASE); b.setForeground(TEXT); b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setBorder(new EmptyBorder(6, 12, 6, 12)); return b;
    }
    private JButton sBtn(Glyph icon, String t) {
        JButton b = sBtn(t);
        b.setIcon(new GlyphIcon(icon, 15));
        b.setIconTextGap(t.isEmpty() ? 0 : 6);
        return b;
    }

    /** A vertical container for one sidebar tab's content. */
    private JPanel tabPanel() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(8, 2, 8, 2));
        return p;
    }

    /** Wraps a panel in a borderless, dark-themed vertical scroll pane. */
    private JScrollPane scrollWrap(JComponent content) {
        JScrollPane sp = new JScrollPane(content);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(BG);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    /** A toggle button styled as a tab in the sidebar's tab strip. */
    /** A toggle button styled as a tab in the sidebar's tab strip, with a stacked icon and label. */
    private JToggleButton tabButton(Glyph icon, String text) {
        RoundedToggleButton b = new RoundedToggleButton(text, 10);
        b.setIcon(new GlyphIcon(icon, 17));
        b.setVerticalTextPosition(SwingConstants.BOTTOM);
        b.setHorizontalTextPosition(SwingConstants.CENTER);
        b.setIconTextGap(4);
        b.setFont(new Font("SansSerif", Font.BOLD, 10));
        b.setBorder(new EmptyBorder(8, 4, 7, 4));
        b.setHorizontalAlignment(SwingConstants.CENTER);
        Runnable restyle = () -> {
            b.setBackground(b.isSelected() ? ACCENT : PANEL);
            b.setForeground(b.isSelected() ? ACCENT_FG : MUTED);
        };
        restyle.run();
        b.addChangeListener(e -> restyle.run());
        return b;
    }

    public void showWindow() { setVisible(true); }
}
