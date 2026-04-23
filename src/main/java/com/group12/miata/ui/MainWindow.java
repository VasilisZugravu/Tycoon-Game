package com.group12.miata.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.BevelBorder;
import javax.swing.border.EmptyBorder;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.logic.vehicles.VehicleSpecs;
import com.group12.miata.map.GameMap;

public class MainWindow extends JFrame {
    // Warm earthy tycoon palette — inspired by Transport Tycoon / OpenTTD
    private static final Color APP_BG         = new Color(24, 20, 16);
    private static final Color PANEL_BG        = new Color(54, 46, 38);
    private static final Color PANEL_BG_DARK   = new Color(32, 27, 22);
    private static final Color PANEL_BLOCK     = new Color(68, 58, 48);
    private static final Color BEVEL_HI        = new Color(118, 104, 88);   // raised highlight
    private static final Color BEVEL_LO        = new Color(14, 11, 8);      // raised shadow
    private static final Color BORDER          = new Color(90, 78, 66);
    private static final Color DEEP_BORDER     = new Color(14, 11, 8);
    private static final Color TEXT            = new Color(245, 238, 220);  // warm cream
    private static final Color MUTED           = new Color(195, 182, 162);
    private static final Color SOFT            = new Color(148, 136, 118);
    private static final Color ACTIVE          = new Color(248, 204, 52);   // bright gold
    private static final Color ACTIVE_BORDER   = new Color(255, 224, 110);
    private static final Color ACTIVE_BG       = new Color(130, 100, 18);   // pressed gold bg
    private static final Color INCOME          = new Color(88, 218, 84);
    private static final Color HEADER_STRIPE   = new Color(180, 140, 32);   // title accent bar

    private final GameUiController controller;

    private final JLabel moneyLabel;
    private final JLabel populationLabel;
    private final JLabel dateLabel;
    private final JLabel incomeLabel;
    private final JLabel vehicleLabel;
    private final JLabel garageLabel;
    private final JLabel tickLabel;
    private final JLabel speedLabel;
    private final JLabel buildCostLabel;
    private final JLabel statusLabel;
    private final JLabel goalTitleLabel;
    private final JLabel goalDetailLabel;

    private Timer statusClearTimer;

    private final JButton inspectButton;
    private final JButton buildRoadButton;
    private final JButton trafficLightButton;
    private final JButton busStopButton;
    private final JButton freightStopButton;
    private final JButton garageButton;
    private final JButton bulldozeButton;
    private final JButton trafficButton;
    private final JButton economyButton;
    private final JButton normalButton;
    private final JButton fastButton;
    private final JButton veryFastButton;
    private final JButton pauseButton;

    private final SelectedTilePanel selectedTilePanel;
    private final GameMapPanel mapPanel;
    private final MinimapPanel minimapPanel;
    private final JScrollPane mapScrollPane;
    private final ConnectionGoal objectiveGoal;
    private final List<Endpoint> endpoints;
    private final Set<String> discoveredRouteKeys;

    private UiMode currentMode = UiMode.INSPECT;

    public MainWindow(GameEngine engine, GameMap map, EconManager economy,
                      TrafficLightManager trafficLightManager, StopManager stopManager,
                      FleetManager fleetManager, com.group12.miata.logic.vehicles.TrafficController trafficController) {
        this.controller = new SwingGameUiController(engine, map, economy, trafficLightManager, stopManager, fleetManager, trafficController);
        this.objectiveGoal = new ConnectionGoal(
                "Northport",
                new Zone(20, 22, 10, 12),
                "Southgate",
                new Zone(35, 37, 30, 32),
                10_000,
                RouteType.CITY_CITY
        );
        this.endpoints = new ArrayList<>();
        this.discoveredRouteKeys = new HashSet<>();
        endpoints.add(new Endpoint("Westhaven", EndpointType.CITY, new Zone(4, 6, 4, 6)));
        endpoints.add(new Endpoint("Northport", EndpointType.CITY, new Zone(20, 22, 10, 12)));
        endpoints.add(new Endpoint("Southgate", EndpointType.CITY, new Zone(35, 37, 30, 32)));
        endpoints.add(new Endpoint("Iron Mine", EndpointType.INDUSTRY, new Zone(28, 29, 8, 9)));
        endpoints.add(new Endpoint("Steel Works", EndpointType.INDUSTRY, new Zone(40, 41, 18, 19)));
        endpoints.add(new Endpoint("Logistics Yard", EndpointType.INDUSTRY, new Zone(15, 16, 38, 39)));

        setTitle("Miata Transport Tycoon - Prototype Build");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(APP_BG);

        // ── TOP BAR ─────────────────────────────────────────────────────────
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(PANEL_BG_DARK);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, HEADER_STRIPE),
                new EmptyBorder(10, 16, 10, 16)
        ));

        // Title block — dark backing with gold text, like TTD company banner
        JPanel titleBlock = new JPanel(new BorderLayout(0, 0));
        titleBlock.setOpaque(true);
        titleBlock.setBackground(new Color(20, 16, 10));
        titleBlock.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.RAISED,
                        BEVEL_HI, BEVEL_LO),
                new EmptyBorder(6, 14, 6, 14)
        ));
        JLabel titleLabel = new JLabel("MIATA TRANSPORT TYCOON");
        titleLabel.setForeground(ACTIVE);
        titleLabel.setFont(new Font("Roboto", Font.BOLD, 22));
        titleBlock.add(titleLabel, BorderLayout.CENTER);
        topBar.add(titleBlock, BorderLayout.WEST);

        JPanel hudPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        hudPanel.setOpaque(false);
        moneyLabel      = createHudCard("Funds");
        populationLabel = createHudCard("Population");
        dateLabel       = createHudCard("Date");
        incomeLabel     = createHudCard("Income/mo");
        vehicleLabel    = createHudCard("Vehicles");
        garageLabel     = createHudCard("Garages");
        tickLabel       = createHudCard("Tick");
        speedLabel      = createHudCard("Speed");
        buildCostLabel  = createHudMetaChip("");

        hudPanel.add(wrapHudCard("FUNDS",      moneyLabel));
        hudPanel.add(wrapHudCard("POPULATION", populationLabel));
        hudPanel.add(wrapHudCard("DATE",       dateLabel));
        hudPanel.add(wrapHudCard("INCOME/MO",  incomeLabel));
        hudPanel.add(wrapHudCard("🚗",         vehicleLabel));
        hudPanel.add(wrapHudCard("🏠",         garageLabel));
        hudPanel.add(wrapHudCard("TICK",       tickLabel));
        hudPanel.add(wrapHudCard("SPEED",      speedLabel));
        hudPanel.add(buildCostLabel);
        topBar.add(hudPanel, BorderLayout.CENTER);

        // Speed buttons — small raised squares like classic TTD time controls
        JPanel speedPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        speedPanel.setOpaque(false);
        JLabel speedLabel = new JLabel("SPEED:");
        speedLabel.setForeground(SOFT);
        speedLabel.setFont(new Font("Roboto", Font.BOLD, 11));
        speedPanel.add(speedLabel);
        pauseButton = createSpeedButton("II");
        normalButton = createSpeedButton("1x");
        fastButton = createSpeedButton("2x");
        veryFastButton = createSpeedButton("3x");
        speedPanel.add(pauseButton);
        speedPanel.add(normalButton);
        speedPanel.add(fastButton);
        speedPanel.add(veryFastButton);
        topBar.add(speedPanel, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        inspectButton      = createToolButton("🔍 Inspect");
        buildRoadButton    = createToolButton("🛤 Road");
        trafficLightButton = createToolButton("🚦 T-Light");
        busStopButton      = createToolButton("🚌 Bus Stop");
        freightStopButton  = createToolButton("📦 Freight");
        garageButton       = createToolButton("🏠 Garage");
        bulldozeButton     = createToolButton("💣 Bulldoze");
        trafficButton      = createToolButton("🚗 Traffic");
        economyButton      = createToolButton("💰 Economy");
        inspectButton.setToolTipText("Inspect tiles and review local information.");
        buildRoadButton.setToolTipText("Build roads to connect cities and industry.");
        trafficLightButton.setToolTipText("Place a traffic light on a crossroads ($500).");
        busStopButton.setToolTipText("Place a bus stop on a road tile ($300).");
        freightStopButton.setToolTipText("Place a freight stop on a road tile ($500).");
        garageButton.setToolTipText("Build a garage on a road tile ($2000). Then buy vehicles from the dealership.");
        bulldozeButton.setToolTipText("Planned: remove placed infrastructure.");
        trafficButton.setToolTipText("Planned: monitor traffic flow.");
        economyButton.setToolTipText("Planned: review finances and demand.");
        bulldozeButton.setEnabled(false);
        trafficButton.setEnabled(false);
        economyButton.setEnabled(false);

        JPanel toolbar = new JPanel();
        toolbar.setLayout(new BoxLayout(toolbar, BoxLayout.Y_AXIS));
        toolbar.setBackground(PANEL_BG);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO),
                new EmptyBorder(10, 8, 10, 8)
        ));
        toolbar.setPreferredSize(new Dimension(100, 0));

        JLabel toolsHeader = new JLabel("TOOLS");
        toolsHeader.setForeground(SOFT);
        toolsHeader.setFont(new Font("Roboto", Font.BOLD, 10));
        toolsHeader.setAlignmentX(Component.CENTER_ALIGNMENT);
        toolbar.add(toolsHeader);
        toolbar.add(Box.createVerticalStrut(8));
        toolbar.add(inspectButton);
        toolbar.add(Box.createVerticalStrut(6));
        toolbar.add(buildRoadButton);
        toolbar.add(Box.createVerticalStrut(6));
        toolbar.add(trafficLightButton);
        toolbar.add(Box.createVerticalStrut(6));
        toolbar.add(busStopButton);
        toolbar.add(Box.createVerticalStrut(6));
        toolbar.add(freightStopButton);
        toolbar.add(Box.createVerticalStrut(6));
        toolbar.add(garageButton);
        toolbar.add(Box.createVerticalStrut(6));
        toolbar.add(bulldozeButton);
        toolbar.add(Box.createVerticalStrut(14));

        JSeparator toolSep = new JSeparator(SwingConstants.HORIZONTAL);
        toolSep.setForeground(BORDER);
        toolSep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        toolbar.add(toolSep);
        toolbar.add(Box.createVerticalStrut(14));

        JLabel viewHeader = new JLabel("VIEW");
        viewHeader.setForeground(SOFT);
        viewHeader.setFont(new Font("Roboto", Font.BOLD, 10));
        viewHeader.setAlignmentX(Component.CENTER_ALIGNMENT);
        toolbar.add(viewHeader);
        toolbar.add(Box.createVerticalStrut(8));
        toolbar.add(trafficButton);
        toolbar.add(Box.createVerticalStrut(6));
        toolbar.add(economyButton);

        selectedTilePanel = new SelectedTilePanel();
        selectedTilePanel.setController(controller);
        statusLabel = new JLabel(" ⚙  Ready to build — select a tool from the toolbar.");
        statusLabel.setBorder(new EmptyBorder(7, 14, 7, 14));
        statusLabel.setForeground(MUTED);
        statusLabel.setFont(new Font("Roboto", Font.PLAIN, 12));

        mapPanel = new GameMapPanel(controller, selectedTilePanel, statusLabel, this::refreshHud, this::handleRoadBuildSuccess);
        mapPanel.setMainWindow(this);
        selectedTilePanel.setMapPanel(mapPanel); // Wire up for route assignment mode switching
        mapScrollPane = new JScrollPane(mapPanel);
        mapScrollPane.setBorder(BorderFactory.createEmptyBorder());
        mapScrollPane.getViewport().setBackground(APP_BG);

        JPanel mapFrame = new JPanel(new BorderLayout());
        mapFrame.setBackground(PANEL_BG);
        mapFrame.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.LOWERED, BEVEL_HI, BEVEL_LO),
                new EmptyBorder(4, 4, 4, 4)
        ));
        mapFrame.add(mapScrollPane, BorderLayout.CENTER);

        minimapPanel = new MinimapPanel(controller, mapScrollPane);

        // ── OBJECTIVE PANEL ──────────────────────────────────────────────────
        JPanel objectivePanel = new JPanel();
        objectivePanel.setLayout(new BoxLayout(objectivePanel, BoxLayout.Y_AXIS));
        objectivePanel.setBackground(PANEL_BG);
        objectivePanel.setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED,
                BEVEL_HI, BEVEL_LO));

        JPanel objHeader = new JPanel(new BorderLayout());
        objHeader.setBackground(new Color(100, 76, 14));
        objHeader.setBorder(new EmptyBorder(6, 12, 6, 12));
        goalTitleLabel = new JLabel("📋  OBJECTIVE");
        goalTitleLabel.setForeground(ACTIVE);
        goalTitleLabel.setFont(new Font("Roboto", Font.BOLD, 13));
        objHeader.add(goalTitleLabel, BorderLayout.WEST);

        JPanel objBody = new JPanel();
        objBody.setLayout(new BoxLayout(objBody, BoxLayout.Y_AXIS));
        objBody.setOpaque(false);
        objBody.setBorder(new EmptyBorder(10, 12, 10, 12));
        goalDetailLabel = new JLabel();
        goalDetailLabel.setForeground(MUTED);
        goalDetailLabel.setFont(new Font("Roboto", Font.PLAIN, 12));
        objBody.add(goalDetailLabel);

        objectivePanel.add(objHeader);
        objectivePanel.add(objBody);

        JPanel sideStack = new JPanel();
        sideStack.setLayout(new BoxLayout(sideStack, BoxLayout.Y_AXIS));
        sideStack.setOpaque(false);
        sideStack.add(objectivePanel);
        sideStack.add(Box.createVerticalStrut(10));
        sideStack.add(selectedTilePanel);
        sideStack.add(Box.createVerticalStrut(10));
        sideStack.add(new LegendPanel());
        sideStack.add(Box.createVerticalStrut(10));
        sideStack.add(minimapPanel);

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(APP_BG);
        rightPanel.setBorder(new EmptyBorder(10, 0, 10, 10));
        rightPanel.setPreferredSize(new Dimension(300, 0));
        rightPanel.add(sideStack, BorderLayout.NORTH);

        JPanel centerShell = new JPanel(new BorderLayout(10, 0));
        centerShell.setBackground(APP_BG);
        centerShell.setBorder(new EmptyBorder(10, 10, 10, 10));
        centerShell.add(toolbar, BorderLayout.WEST);
        centerShell.add(mapFrame, BorderLayout.CENTER);
        centerShell.add(rightPanel, BorderLayout.EAST);
        add(centerShell, BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setBackground(PANEL_BG_DARK);
        bottomBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 0, 0, 0, HEADER_STRIPE),
                new EmptyBorder(0, 0, 0, 0)
        ));
        bottomBar.add(statusLabel, BorderLayout.CENTER);
        add(bottomBar, BorderLayout.SOUTH);

        wireActions();
        setInitialButtonStates();
        refreshHud();
        startHudTimer();

        pack();
        setLocationRelativeTo(null);
    }

    /** Called by Main after the engine thread is started. */
    public void showWindow() {
        setVisible(true);
    }

    private void wireActions() {
        inspectButton.addActionListener(e -> setMode(UiMode.INSPECT));
        buildRoadButton.addActionListener(e -> setMode(UiMode.BUILD_ROAD));
        trafficLightButton.addActionListener(e -> setMode(UiMode.PLACE_TRAFFIC_LIGHT));
        busStopButton.addActionListener(e -> setMode(UiMode.PLACE_BUS_STOP));
        freightStopButton.addActionListener(e -> setMode(UiMode.PLACE_FREIGHT_STOP));
        garageButton.addActionListener(e -> setMode(UiMode.PLACE_GARAGE));

        pauseButton.addActionListener(e -> { controller.setSpeed(UiSpeed.PAUSED);    refreshSpeedState(); showStatusMessage("⏸  Simulation paused."); });
        normalButton.addActionListener(e -> { controller.setSpeed(UiSpeed.NORMAL);   refreshSpeedState(); showStatusMessage("▶  Speed: Normal."); });
        fastButton.addActionListener(e ->   { controller.setSpeed(UiSpeed.FAST);     refreshSpeedState(); showStatusMessage("▶▶  Speed: Fast."); });
        veryFastButton.addActionListener(e ->{ controller.setSpeed(UiSpeed.VERY_FAST); refreshSpeedState(); showStatusMessage("▶▶▶  Speed: Very Fast."); });
    }

    private void setMode(UiMode mode) {
        currentMode = mode;
        mapPanel.setMode(mode);
        switch (mode) {
            case INSPECT             -> { setActiveToolButton(inspectButton);      showStatusMessage("🔍  Inspect mode — click any tile."); }
            case BUILD_ROAD          -> { setActiveToolButton(buildRoadButton);    showStatusMessage("🛤  Road mode — click empty tiles to build. Cost: " + formatCurrency(controller.getRoadBuildCost()) + " each."); }
            case PLACE_TRAFFIC_LIGHT -> { setActiveToolButton(trafficLightButton); showStatusMessage("🚦  Traffic Light mode — click a crossroads to place. Cost: " + formatCurrency(controller.getTrafficLightCost())); }
            case PLACE_BUS_STOP      -> { setActiveToolButton(busStopButton);      showStatusMessage("🚌  Bus Stop mode — click a road tile to place. Cost: " + formatCurrency(controller.getBusStopCost())); }
            case PLACE_FREIGHT_STOP  -> { setActiveToolButton(freightStopButton);  showStatusMessage("📦  Freight Stop mode — click a road tile to place. Cost: " + formatCurrency(controller.getFreightStopCost())); }
            case PLACE_GARAGE        -> { setActiveToolButton(garageButton);       showStatusMessage("🏠  Garage mode — click a road tile to build. Cost: " + formatCurrency(controller.getGarageCost())); }
            case ASSIGN_ROUTE        -> { showStatusMessage("🗺️  Route assignment — click stops to add to route. Press ENTER to confirm or ESC to cancel."); }
        }
        refreshHud();
    }

    private void setInitialButtonStates() {
        setActiveToolButton(inspectButton);
        refreshSpeedState();
    }

    private void refreshSpeedState() {
        UiSpeed speed = controller.getCurrentSpeed();
        resetSpeedButtons();
        switch (speed) {
            case PAUSED -> setActiveButtonStyle(pauseButton);
            case NORMAL -> setActiveButtonStyle(normalButton);
            case FAST -> setActiveButtonStyle(fastButton);
            case VERY_FAST -> setActiveButtonStyle(veryFastButton);
        }
    }

    private void refreshHud() {
        moneyLabel.setText(formatCurrency(controller.getFunds()));
        populationLabel.setText(formatNumber(controller.getPopulation()));
        dateLabel.setText(controller.getDisplayDate());
        incomeLabel.setText("+" + formatCurrency(controller.getMonthlyIncome()));
        incomeLabel.setForeground(INCOME);
        vehicleLabel.setText(String.valueOf(controller.getVehicleCount()));
        garageLabel.setText(String.valueOf(controller.getGarageCount()));
        tickLabel.setText(String.valueOf(controller.getTickCount()));
        tickLabel.setForeground(controller.getCurrentSpeed() == UiSpeed.PAUSED ? SOFT : ACTIVE);
        speedLabel.setText(controller.getSpeedLabel());
        speedLabel.setForeground(controller.getCurrentSpeed() == UiSpeed.PAUSED ? SOFT : ACTIVE);

        if (currentMode == UiMode.BUILD_ROAD) {
            String suffix = controller.getFunds() >= controller.getRoadBuildCost() ? "✓ Ready" : "⚠ Low Funds";
            buildCostLabel.setText("  Road: " + formatCurrency(controller.getRoadBuildCost()) + "  " + suffix + "  ");
        } else if (currentMode == UiMode.PLACE_TRAFFIC_LIGHT) {
            String suffix = controller.getFunds() >= controller.getTrafficLightCost() ? "✓ Ready" : "⚠ Low Funds";
            buildCostLabel.setText("  T-Light: " + formatCurrency(controller.getTrafficLightCost()) + "  " + suffix + "  ");
        } else if (currentMode == UiMode.PLACE_BUS_STOP) {
            String suffix = controller.getFunds() >= controller.getBusStopCost() ? "✓ Ready" : "⚠ Low Funds";
            buildCostLabel.setText("  Bus Stop: " + formatCurrency(controller.getBusStopCost()) + "  " + suffix + "  ");
        } else if (currentMode == UiMode.PLACE_FREIGHT_STOP) {
            String suffix = controller.getFunds() >= controller.getFreightStopCost() ? "✓ Ready" : "⚠ Low Funds";
            buildCostLabel.setText("  Freight: " + formatCurrency(controller.getFreightStopCost()) + "  " + suffix + "  ");
        } else if (currentMode == UiMode.PLACE_GARAGE) {
            String suffix = controller.getFunds() >= controller.getGarageCost() ? "✓ Ready" : "⚠ Low Funds";
            buildCostLabel.setText("  Garage: " + formatCurrency(controller.getGarageCost()) + "  " + suffix + "  ");
        } else {
            buildCostLabel.setText("  Mode: Inspect  ");
        }

        refreshObjective();
        minimapPanel.repaint();
    }

    private void startHudTimer() {
        // Fast read-only HUD refresh (tick, speed, funds) — does NOT advance simulation
        Timer fastTimer = new Timer(150, e -> {
            tickLabel.setText(String.valueOf(controller.getTickCount()));
            tickLabel.setForeground(controller.getCurrentSpeed() == UiSpeed.PAUSED ? SOFT : ACTIVE);
            speedLabel.setText(controller.getSpeedLabel());
            moneyLabel.setText(formatCurrency(controller.getFunds()));
        });
        fastTimer.start();

        // Slow simulation-advance timer — monthly income, date, population
        Timer simTimer = new Timer(2500, e -> {
            controller.advanceSimulation();
            refreshHud();
            minimapPanel.repaint();
        });
        simTimer.start();
    }

    private JButton createToolButton(String text) {
        JButton button = new JButton("<html><center>" + text + "</center></html>");
        button.setMaximumSize(new Dimension(84, 72));
        button.setPreferredSize(new Dimension(84, 72));
        button.setMinimumSize(new Dimension(84, 72));
        styleSquareButton(button);
        return button;
    }

    private JButton createSpeedButton(String text) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(42, 32));
        styleRectButton(button);
        return button;
    }

    private JLabel createHudCard(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(ACTIVE);
        label.setFont(new Font("Roboto", Font.BOLD, 16));
        return label;
    }

    private JLabel createHudMetaChip(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        label.setFont(new Font("Roboto", Font.BOLD, 12));
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO),
                new EmptyBorder(6, 10, 6, 10)
        ));
        label.setOpaque(true);
        label.setBackground(PANEL_BLOCK);
        return label;
    }

    private JPanel wrapHudCard(String labelText, JLabel valueLabel) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(true);
        card.setBackground(PANEL_BLOCK);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO),
                new EmptyBorder(7, 12, 7, 12)
        ));

        JLabel label = new JLabel(labelText);
        label.setForeground(SOFT);
        label.setFont(new Font("Roboto", Font.BOLD, 10));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(label);
        card.add(Box.createVerticalStrut(3));
        card.add(valueLabel);
        return card;
    }

    private void styleSquareButton(JButton button) {
        button.setFocusPainted(false);
        button.setBackground(PANEL_BLOCK);
        button.setForeground(TEXT);
        button.setFont(new Font("Roboto", Font.BOLD, 12));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO),
                new EmptyBorder(8, 6, 8, 6)
        ));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void styleRectButton(JButton button) {
        button.setFocusPainted(false);
        button.setBackground(PANEL_BLOCK);
        button.setForeground(TEXT);
        button.setFont(new Font("Roboto", Font.BOLD, 13));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO),
                new EmptyBorder(6, 8, 6, 8)
        ));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void resetSpeedButtons() {
        resetRectButton(pauseButton);
        resetRectButton(normalButton);
        resetRectButton(fastButton);
        resetRectButton(veryFastButton);
    }

    private void resetToolButtons() {
        resetSquareButton(inspectButton);
        resetSquareButton(buildRoadButton);
        resetSquareButton(trafficLightButton);
        resetSquareButton(busStopButton);
        resetSquareButton(freightStopButton);
        resetSquareButton(garageButton);
        resetSquareButton(bulldozeButton);
        resetSquareButton(trafficButton);
        resetSquareButton(economyButton);
    }

    private void resetRectButton(JButton button) {
        button.setBackground(PANEL_BLOCK);
        button.setForeground(TEXT);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO),
                new EmptyBorder(6, 8, 6, 8)
        ));
    }

    private void resetSquareButton(JButton button) {
        button.setBackground(PANEL_BLOCK);
        button.setForeground(button.isEnabled() ? TEXT : SOFT);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO),
                new EmptyBorder(8, 6, 8, 6)
        ));
    }

    private void setActiveButtonStyle(JButton button) {
        button.setBackground(ACTIVE_BG);
        button.setForeground(ACTIVE);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.LOWERED, BEVEL_LO, BEVEL_HI),
                new EmptyBorder(6, 8, 6, 8)
        ));
    }

    private void setActiveToolButton(JButton active) {
        resetToolButtons();
        active.setBackground(ACTIVE_BG);
        active.setForeground(ACTIVE);
        active.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.LOWERED, BEVEL_LO, BEVEL_HI),
                new EmptyBorder(8, 6, 8, 6)
        ));
    }

    public void showStatusMessage(String message) {
        statusLabel.setText(" " + message);
        refreshHud();

        // Auto-clear after 5 seconds back to idle text
        if (statusClearTimer != null && statusClearTimer.isRunning()) {
            statusClearTimer.stop();
        }
        statusClearTimer = new Timer(5000, e -> {
            statusLabel.setText(" ⚙  Ready — select a tool from the toolbar.");
        });
        statusClearTimer.setRepeats(false);
        statusClearTimer.start();
    }

    /** Called from GameMapPanel when a forest tile is clicked in BUILD_ROAD mode. */
    public void showForestPaymentDialog(int x, int y) {
        int extra = controller.getForestExtraCost();
        int total = controller.getRoadBuildCost() + extra;
        String msg = "<html><b>Forest Clearing Required</b><br><br>"
                + "Building a road through this forest tile requires<br>"
                + "clearing the trees: <b>+" + formatCurrency(extra) + "</b><br><br>"
                + "Total cost: <b>" + formatCurrency(total) + "</b><br><br>"
                + "Do you want to pay and build?</html>";

        int choice = JOptionPane.showOptionDialog(
                this, msg, "Forest Road",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE,
                null, new Object[]{"Pay & Build", "Cancel"}, "Pay & Build");

        UiBuildResult result = controller.respondToForestRoadPayment(choice == JOptionPane.YES_OPTION);
        if (result == UiBuildResult.SUCCESS) {
            mapPanel.onForestPaymentComplete(x, y);
            showStatusMessage("🌲  Forest cleared and road built at (" + x + "," + y + ") — " + formatCurrency(total));
            refreshHud();
        } else if (result == UiBuildResult.ERROR_INSUFFICIENT_FUNDS) {
            showStatusMessage("⚠  Not enough funds to clear forest. Need " + formatCurrency(total) + ".");
        } else {
            showStatusMessage("Cancelled.");
        }
    }

    /** Called from GameMapPanel when user clicks an existing traffic light in INSPECT mode. */
    public void showTrafficLightEditDialog(int x, int y) {
        int current = controller.getTrafficLightPhaseDuration(x, y);
        JTextField input = new JTextField(String.valueOf(current), 8);
        input.setToolTipText("Enter phase duration in ticks (≥ 1)");

        JPanel panel = new JPanel(new java.awt.GridLayout(0, 1, 4, 4));
        panel.add(new JLabel("<html><b>Traffic Light at (" + x + ", " + y + ")</b></html>"));
        panel.add(new JLabel("Current phase duration: <b>" + current + "</b> ticks"));
        panel.add(new JLabel("New phase duration (ticks):"));
        panel.add(input);

        int result = JOptionPane.showConfirmDialog(this, panel,
                "Edit Traffic Light", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) return;

        try {
            int duration = Integer.parseInt(input.getText().trim());
            if (duration < 1) { showStatusMessage("⚠  Phase duration must be ≥ 1."); return; }
            boolean ok = controller.setTrafficLightPhaseDuration(x, y, duration);
            if (ok) {
                showStatusMessage("🚦  Traffic light at (" + x + "," + y + ") updated — phase: " + duration + " ticks.");
            } else {
                showStatusMessage("⚠  Could not update traffic light.");
            }
        } catch (NumberFormatException ex) {
            showStatusMessage("⚠  Invalid input — enter a whole number.");
        }
    }

    public void setSelectedTileText(int x, int y) {
        selectedTilePanel.setTile(controller.getTileAt(x, y));
    }

    /** Opens the dealership dialog anchored to a specific garage tile. */
    public void showDealershipDialog(int garageX, int garageY) {
        java.util.List<VehicleSpecs> models = controller.getAvailableModels();
        if (models.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No vehicles available.", "Dealership", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int funds = controller.getFunds();
        String[] options = models.stream()
                .map(s -> {
                    boolean canAfford = funds >= s.price();
                    String label = s.model() + "  [" + s.type() + "]  $" + s.price() + "  cap:" + s.capacity();
                    return canAfford ? label : label + "  ❌ can't afford";
                })
                .toArray(String[]::new);
        int choice = JOptionPane.showOptionDialog(this,
                "<html><b>🚗 Buy a vehicle for Garage at (" + garageX + "," + garageY + ")</b><br>" +
                "Funds: <b>" + formatCurrency(funds) + "</b></html>",
                "Dealership",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, options, options[0]);
        if (choice < 0) return;
        VehicleSpecs chosen = models.get(choice);
        if (funds < chosen.price()) {
            JOptionPane.showMessageDialog(this,
                "<html>⚠ Not enough funds!<br>Need <b>" + formatCurrency(chosen.price()) +
                "</b>, have <b>" + formatCurrency(funds) + "</b>.</html>",
                "Insufficient Funds", JOptionPane.WARNING_MESSAGE);
            return;
        }
        UiBuildResult result = controller.buyAndSpawnVehicle(chosen.model(), garageX, garageY);
        if (result == UiBuildResult.SUCCESS) {
            showStatusMessage("🚗  " + chosen.model() + " purchased and spawned at (" + garageX + "," + garageY + ")!");
        } else if (result == UiBuildResult.ERROR_INSUFFICIENT_FUNDS) {
            showStatusMessage("⚠  Not enough funds to buy " + chosen.model() + ".");
        } else {
            showStatusMessage("⚠  Could not spawn vehicle — place the garage on a connected road tile.");
        }
        refreshHud();
    }

    private void handleRoadBuildSuccess(Integer startX, Integer startY) {
        Set<Point> roadNetwork = collectConnectedRoads(startX, startY);
        Set<Endpoint> touchedEndpoints = collectTouchedEndpoints(roadNetwork);
        List<String> messages = new ArrayList<>();

        for (Endpoint first : touchedEndpoints) {
            for (Endpoint second : touchedEndpoints) {
                if (first == second) {
                    continue;
                }

                String routeKey = createRouteKey(first, second);
                if (discoveredRouteKeys.contains(routeKey)) {
                    continue;
                }

                RouteType routeType = classifyRoute(first, second);
                if (routeType == RouteType.NONE) {
                    continue;
                }

                discoveredRouteKeys.add(routeKey);
                int reward = getRouteReward(first, second, routeType);
                controller.addFunds(reward);
                messages.add(buildRouteMessage(first, second, routeType, reward));
            }
        }

        if (!objectiveGoal.completed && isObjectiveSatisfied()) {
            objectiveGoal.completed = true;
            controller.addFunds(objectiveGoal.reward);
            messages.add("Goal completed: " + objectiveGoal.fromName + " linked to "
                    + objectiveGoal.toName + " | Reward +" + formatCurrency(objectiveGoal.reward));
        }

        if (!messages.isEmpty()) {
            showStatusMessage(messages.get(messages.size() - 1));
        } else {
            refreshHud();
        }
    }

    private void refreshObjective() {
        if (objectiveGoal.completed) {
            goalTitleLabel.setText("✅  OBJECTIVE COMPLETE");
            goalDetailLabel.setText("<html><font color='#58DA54'>Northport and Southgate are connected.<br>Reward claimed: <b>+$10,000</b></font></html>");
            goalTitleLabel.setForeground(INCOME);
        } else {
            goalTitleLabel.setText("📋  OBJECTIVE");
            goalDetailLabel.setText("<html><font color='#C3B6A2'>Connect <b><font color='#F8CC34'>Northport</font></b> to <b><font color='#F8CC34'>Southgate</font></b> via road.<br>Reward: <b>+$10,000</b></font></html>");
            goalTitleLabel.setForeground(ACTIVE);
        }
    }

    private boolean isObjectiveSatisfied() {
        return discoveredRouteKeys.contains(createRouteKey(
                new Endpoint(objectiveGoal.fromName, EndpointType.CITY, objectiveGoal.fromZone),
                new Endpoint(objectiveGoal.toName, EndpointType.CITY, objectiveGoal.toZone)
        ));
    }

    private Set<Point> collectConnectedRoads(int startX, int startY) {
        Set<Point> visited = new HashSet<>();
        if (controller.getTileAt(startX, startY).getType() != UiTileType.ROAD) {
            return visited;
        }

        ArrayDeque<Point> queue = new ArrayDeque<>();
        Point start = new Point(startX, startY);
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            Point current = queue.removeFirst();
            for (Point next : getRoadNeighbors(current.x, current.y)) {
                if (visited.add(next)) {
                    queue.addLast(next);
                }
            }
        }

        return visited;
    }

    private Set<Endpoint> collectTouchedEndpoints(Set<Point> roadNetwork) {
        Set<Endpoint> touched = new HashSet<>();
        for (Point road : roadNetwork) {
            for (Endpoint endpoint : endpoints) {
                if (touchesEndpoint(road, endpoint.zone)) {
                    touched.add(endpoint);
                }
            }
        }
        return touched;
    }

    private boolean touchesEndpoint(Point road, Zone zone) {
        return isWithinZone(road.x + 1, road.y, zone)
                || isWithinZone(road.x - 1, road.y, zone)
                || isWithinZone(road.x, road.y + 1, zone)
                || isWithinZone(road.x, road.y - 1, zone);
    }

    private boolean isWithinZone(int x, int y, Zone zone) {
        return x >= zone.minX && x <= zone.maxX && y >= zone.minY && y <= zone.maxY;
    }

    private RouteType classifyRoute(Endpoint first, Endpoint second) {
        if (first.type == EndpointType.CITY && second.type == EndpointType.CITY) {
            return RouteType.CITY_CITY;
        }
        if ((first.type == EndpointType.CITY && second.type == EndpointType.INDUSTRY)
                || (first.type == EndpointType.INDUSTRY && second.type == EndpointType.CITY)) {
            return RouteType.CITY_INDUSTRY;
        }
        return RouteType.NONE;
    }

    private int getRouteReward(Endpoint first, Endpoint second, RouteType routeType) {
        if (matchesObjective(first, second)) {
            return 0;
        }
        return switch (routeType) {
            case CITY_CITY -> 2_000;
            case CITY_INDUSTRY -> 1_500;
            case NONE -> 0;
        };
    }

    private String buildRouteMessage(Endpoint first, Endpoint second, RouteType routeType, int reward) {
        if (reward == 0) {
            return "Connection established: " + first.name + " -> " + second.name;
        }
        return switch (routeType) {
            case CITY_CITY -> "Passenger route established: " + first.name + " -> " + second.name
                    + " | Bonus +" + formatCurrency(reward);
            case CITY_INDUSTRY -> "Goods route established: " + first.name + " -> " + second.name
                    + " | Bonus +" + formatCurrency(reward);
            case NONE -> "Connection established";
        };
    }

    private boolean matchesObjective(Endpoint first, Endpoint second) {
        return first.name.equals(objectiveGoal.fromName) && second.name.equals(objectiveGoal.toName)
                || first.name.equals(objectiveGoal.toName) && second.name.equals(objectiveGoal.fromName);
    }

    private String createRouteKey(Endpoint first, Endpoint second) {
        if (first.name.compareTo(second.name) < 0) {
            return first.name + "::" + second.name;
        }
        return second.name + "::" + first.name;
    }

    private Set<Point> getRoadNeighbors(int x, int y) {
        Set<Point> neighbors = new HashSet<>();
        addRoadIfPresent(neighbors, x + 1, y);
        addRoadIfPresent(neighbors, x - 1, y);
        addRoadIfPresent(neighbors, x, y + 1);
        addRoadIfPresent(neighbors, x, y - 1);
        return neighbors;
    }

    private Set<Point> getAdjacentRoads(Zone zone) {
        Set<Point> roads = new HashSet<>();
        for (int x = zone.minX; x <= zone.maxX; x++) {
            for (int y = zone.minY; y <= zone.maxY; y++) {
                addRoadIfPresent(roads, x + 1, y);
                addRoadIfPresent(roads, x - 1, y);
                addRoadIfPresent(roads, x, y + 1);
                addRoadIfPresent(roads, x, y - 1);
            }
        }
        return roads;
    }

    private boolean isConnected(Zone fromZone, Zone toZone) {
        Set<Point> fromRoads = getAdjacentRoads(fromZone);
        Set<Point> toRoads = getAdjacentRoads(toZone);
        if (fromRoads.isEmpty() || toRoads.isEmpty()) {
            return false;
        }

        ArrayDeque<Point> queue = new ArrayDeque<>(fromRoads);
        Set<Point> visited = new HashSet<>(fromRoads);

        while (!queue.isEmpty()) {
            Point current = queue.removeFirst();
            if (toRoads.contains(current)) {
                return true;
            }

            for (Point next : getRoadNeighbors(current.x, current.y)) {
                if (visited.add(next)) {
                    queue.addLast(next);
                }
            }
        }

        return false;
    }

    private void addRoadIfPresent(Set<Point> roads, int x, int y) {
        if (x < 0 || y < 0 || x >= controller.getMapWidth() || y >= controller.getMapHeight()) {
            return;
        }
        if (controller.getTileAt(x, y).getType() == UiTileType.ROAD) {
            roads.add(new Point(x, y));
        }
    }

    private String formatCurrency(int value) {
        return String.format("$%,d", value);
    }

    private String formatNumber(int value) {
        return String.format("%,d", value);
    }

    private static class Zone {
        private final int minX;
        private final int maxX;
        private final int minY;
        private final int maxY;

        private Zone(int minX, int maxX, int minY, int maxY) {
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
        }
    }

    private static class ConnectionGoal {
        private final String fromName;
        private final Zone fromZone;
        private final String toName;
        private final Zone toZone;
        private final int reward;
        private final RouteType type;
        private boolean completed;

        private ConnectionGoal(String fromName, Zone fromZone, String toName, Zone toZone, int reward, RouteType type) {
            this.fromName = fromName;
            this.fromZone = fromZone;
            this.toName = toName;
            this.toZone = toZone;
            this.reward = reward;
            this.type = type;
        }
    }

    private static class Endpoint {
        private final String name;
        private final EndpointType type;
        private final Zone zone;

        private Endpoint(String name, EndpointType type, Zone zone) {
            this.name = name;
            this.type = type;
            this.zone = zone;
        }
    }

    private enum EndpointType {
        CITY,
        INDUSTRY
    }

    private enum RouteType {
        NONE,
        CITY_CITY,
        CITY_INDUSTRY
    }

    private boolean isObjectiveConnected() {
        return isConnected(objectiveGoal.fromZone, objectiveGoal.toZone);
    }

    private void syncObjectiveFromGraph() {
        if (!objectiveGoal.completed && isObjectiveConnected()) {
            objectiveGoal.completed = true;
        }
    }
}
