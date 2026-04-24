package com.group12.miata.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.map.GameMap;

public class MainWindow extends JFrame {

    private final GameEngine engine;
    private final GameMap map;
    private final FleetManager fleetManager;

    private JLabel statusLabel;
    private JLabel fleetLabel;
    private JLabel messageLabel;
    private MapPanel mapPanel;

    private static final Color BG = new Color(24, 27, 32);
    private static final Color PANEL = new Color(34, 39, 46);
    private static final Color CARD = new Color(43, 49, 58);
    private static final Color TEXT = new Color(235, 238, 243);
    private static final Color MUTED = new Color(160, 168, 178);
    private static final Color ACCENT = new Color(230, 178, 89);

    public MainWindow(GameEngine engine, GameMap map) {
        this.engine = engine;
        this.map = map;
        this.fleetManager = engine.getFleetManager();

        setTitle("Mini Transport Tycoon");
        setSize(1120, 820);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        add(createHeader(), BorderLayout.NORTH);

        mapPanel = new MapPanel(this.map, this.engine, this.fleetManager);
        JScrollPane scrollPane = new JScrollPane(mapPanel);
        scrollPane.setBorder(new EmptyBorder(16, 16, 16, 8));
        scrollPane.getViewport().setBackground(BG);
        scrollPane.setBackground(BG);

        add(scrollPane, BorderLayout.CENTER);
        add(createSidebar(), BorderLayout.EAST);
        add(createBottomBar(), BorderLayout.SOUTH);

        new Timer(250, e -> updateFleetLabel()).start();
        updateFleetLabel();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL);
        header.setBorder(new EmptyBorder(16, 22, 14, 22));

        JLabel title = new JLabel("Mini Transport Tycoon");
        title.setForeground(TEXT);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));

        JLabel subtitle = new JLabel("City roads, fleet management and transport simulation");
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBox.setOpaque(false);
        titleBox.add(title);
        titleBox.add(subtitle);

        statusLabel = new JLabel("Speed: NORMAL");
        statusLabel.setForeground(ACCENT);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        statusLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        header.add(titleBox, BorderLayout.WEST);
        header.add(statusLabel, BorderLayout.EAST);

        return header;
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(260, 0));
        sidebar.setBackground(BG);
        sidebar.setBorder(new EmptyBorder(16, 8, 16, 16));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));

        JPanel fleetCard = createCard();
        JLabel fleetTitle = createCardTitle("Fleet Overview");

        fleetLabel = new JLabel("");
        fleetLabel.setForeground(TEXT);
        fleetLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        fleetLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        messageLabel = new JLabel("Ready");
        messageLabel.setForeground(MUTED);
        messageLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        fleetCard.add(fleetTitle);
        fleetCard.add(Box.createVerticalStrut(12));
        fleetCard.add(fleetLabel);
        fleetCard.add(Box.createVerticalStrut(8));
        fleetCard.add(messageLabel);

        JPanel legendCard = createCard();
        legendCard.add(createCardTitle("Map Legend"));
        legendCard.add(Box.createVerticalStrut(12));
        legendCard.add(legendItem(new Color(88, 92, 98), "Road"));
        legendCard.add(legendItem(new Color(74, 120, 210), "City"));
        legendCard.add(legendItem(new Color(209, 80, 70), "Industry"));
        legendCard.add(legendItem(new Color(75, 165, 95), "Forest"));
        legendCard.add(legendItem(new Color(244, 205, 73), "Active vehicle"));
        legendCard.add(legendItem(new Color(190, 110, 220), "Garage"));

        JPanel helpCard = createCard();
        helpCard.add(createCardTitle("Controls"));
        helpCard.add(Box.createVerticalStrut(10));
        helpCard.add(createSmallText("Click map tiles to build roads."));
        helpCard.add(Box.createVerticalStrut(6));
        helpCard.add(createSmallText("Buying a vehicle adds it to the fleet."));
        helpCard.add(Box.createVerticalStrut(6));
        helpCard.add(createSmallText("Vehicles appear on roads after route assignment."));

        sidebar.add(fleetCard);
        sidebar.add(Box.createVerticalStrut(12));
        sidebar.add(legendCard);
        sidebar.add(Box.createVerticalStrut(12));
        sidebar.add(helpCard);

        return sidebar;
    }

    private JPanel createBottomBar() {
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 12));
        bottom.setBackground(PANEL);
        bottom.setBorder(new EmptyBorder(4, 12, 4, 12));

        JButton pauseBtn = createButton("Pause");
        JButton normalBtn = createButton("Normal");
        JButton fastBtn = createButton("Fast");
        JButton veryFastBtn = createButton("Very Fast");
        JButton buyMiataBtn = createAccentButton("Buy Miata");

        pauseBtn.addActionListener(e -> setSpeed(GameSpeed.PAUSE, "PAUSE"));
        normalBtn.addActionListener(e -> setSpeed(GameSpeed.NORMAL, "NORMAL"));
        fastBtn.addActionListener(e -> setSpeed(GameSpeed.FAST, "FAST"));
        veryFastBtn.addActionListener(e -> setSpeed(GameSpeed.VERY_FAST, "VERY FAST"));

        buyMiataBtn.addActionListener(e -> {
            boolean bought = fleetManager != null && fleetManager.buyVehicle(VehicleModels.MIATA);

            if (bought) {
                messageLabel.setText("Bought vehicle: Miata");
            } else {
                messageLabel.setText("Could not buy vehicle. Not enough balance?");
            }

            updateFleetLabel();
            mapPanel.repaint();
        });

        bottom.add(pauseBtn);
        bottom.add(normalBtn);
        bottom.add(fastBtn);
        bottom.add(veryFastBtn);
        bottom.add(buyMiataBtn);

        return bottom;
    }

    private void setSpeed(GameSpeed speed, String label) {
        engine.setSpeed(speed);
        statusLabel.setText("Speed: " + label);
        messageLabel.setText("Simulation speed changed to " + label);
    }

    private JPanel createCard() {
        JPanel card = new JPanel();
        card.setBackground(CARD);
        card.setBorder(new EmptyBorder(16, 16, 16, 16));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        return card;
    }

    private JLabel createCardTitle(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(ACCENT);
        label.setFont(new Font("SansSerif", Font.BOLD, 15));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JLabel createSmallText(String text) {
        JLabel label = new JLabel("<html><body style='width:190px'>" + text + "</body></html>");
        label.setForeground(MUTED);
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JPanel legendItem(Color color, String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel swatch = new JLabel();
        swatch.setOpaque(true);
        swatch.setBackground(color);
        swatch.setPreferredSize(new Dimension(14, 14));

        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));

        row.add(swatch);
        row.add(label);

        return row;
    }

    private JButton createButton(String text) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setBackground(new Color(67, 76, 89));
        button.setForeground(TEXT);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setBorder(new EmptyBorder(9, 18, 9, 18));
        return button;
    }

    private JButton createAccentButton(String text) {
        JButton button = createButton(text);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setBackground(ACCENT);
        button.setForeground(new Color(35, 28, 18));
        return button;
    }

    private void updateFleetLabel() {
        if (fleetManager == null) {
            fleetLabel.setText("Fleet manager unavailable");
            return;
        }

        int vehicleCount = fleetManager.getAllVehicles().size();
        int garageCount = fleetManager.getAllGarages().size();

        fleetLabel.setText("<html>Vehicles owned: <b>" + vehicleCount + "</b><br>Garages: <b>" + garageCount + "</b></html>");
    }

    public void showWindow() {
        setVisible(true);
    }
}
