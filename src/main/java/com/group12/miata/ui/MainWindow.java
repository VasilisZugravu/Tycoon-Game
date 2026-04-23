package com.group12.miata.ui;

import javax.swing.*;
import java.awt.*;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.map.GameMap;

public class MainWindow extends JFrame {
    // Professional Transport Tycoon color scheme
    private static final Color BG_DARK = new Color(24, 20, 16);
    private static final Color PANEL_BG = new Color(54, 46, 38);
    private static final Color TEXT = new Color(245, 238, 220);
    private static final Color GOLD = new Color(248, 204, 52);
    private static final Color BTN_BG = new Color(68, 58, 48);
    private static final Color BTN_HOVER = new Color(88, 76, 64);

    private final GameEngine engine;
    private final GameMap map;
    private final EconManager economy;
    private final FleetManager fleetManager;
    private JLabel statusLabel;
    private JLabel fundsLabel;

    public MainWindow(GameEngine engine, GameMap map, EconManager economy, FleetManager fleetManager) {
        this.engine = engine;
        this.map = map;
        this.economy = economy;
        this.fleetManager = fleetManager;

        setTitle("🚗 Mini Transport Tycoon");
        setSize(950, 850);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(BG_DARK);

        // Top panel with styling
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setBackground(PANEL_BG);
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        // Title
        JLabel title = new JLabel("MINI TRANSPORT TYCOON", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 24));
        title.setForeground(GOLD);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Funds label
        fundsLabel = new JLabel("💰 Funds: $" + String.format("%,d", economy.getBalance()), SwingConstants.CENTER);
        fundsLabel.setFont(new Font("Arial", Font.BOLD, 18));
        fundsLabel.setForeground(new Color(88, 218, 84)); // Green for money
        fundsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Status label
        statusLabel = new JLabel("⏱️ Speed: NORMAL", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        statusLabel.setForeground(TEXT);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        topPanel.add(title);
        topPanel.add(Box.createVerticalStrut(8));
        topPanel.add(fundsLabel);
        topPanel.add(Box.createVerticalStrut(5));
        topPanel.add(statusLabel);
        
        // Auto-update funds display with formatting
        Timer fundsTimer = new Timer(500, e -> 
            fundsLabel.setText("💰 Funds: $" + String.format("%,d", economy.getBalance())));
        fundsTimer.start();

        add(topPanel, BorderLayout.NORTH);

        MapPanel mapPanel = new MapPanel(this.map, this.engine);
        add(mapPanel, BorderLayout.CENTER);

        // Bottom button panel with styling
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBackground(PANEL_BG);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        // Speed control buttons
        JButton pauseBtn = createStyledButton("⏸️ Pause");
        JButton normalBtn = createStyledButton("▶️ Normal");
        JButton fastBtn = createStyledButton("⏩ Fast");
        JButton veryFastBtn = createStyledButton("⏭️ Very Fast");

        pauseBtn.addActionListener(e -> {
            engine.setSpeed(GameSpeed.PAUSE);
            statusLabel.setText("⏱️ Speed: PAUSE");
        });

        normalBtn.addActionListener(e -> {
            engine.setSpeed(GameSpeed.NORMAL);
            statusLabel.setText("⏱️ Speed: NORMAL");
        });

        fastBtn.addActionListener(e -> {
            engine.setSpeed(GameSpeed.FAST);
            statusLabel.setText("⏱️ Speed: FAST");
        });

        veryFastBtn.addActionListener(e -> {
            engine.setSpeed(GameSpeed.VERY_FAST);
            statusLabel.setText("⏱️ Speed: VERY FAST");
        });

        buttonPanel.add(pauseBtn);
        buttonPanel.add(normalBtn);
        buttonPanel.add(fastBtn);
        buttonPanel.add(veryFastBtn);
        
        // Separator
        buttonPanel.add(Box.createHorizontalStrut(20));
        
        // Dealership button with icon
        JButton dealershipBtn = createStyledButton("🚗 Buy Vehicle");
        dealershipBtn.setBackground(new Color(100, 80, 30)); // Special color
        dealershipBtn.addActionListener(e -> showDealershipDialog());
        buttonPanel.add(dealershipBtn);
        
        // Fleet status button with icon
        JButton fleetBtn = createStyledButton("📊 Fleet Status");
        fleetBtn.addActionListener(e -> showFleetStatus());
        buttonPanel.add(fleetBtn);

        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    // Helper method to create styled buttons
    private JButton createStyledButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Arial", Font.BOLD, 13));
        btn.setForeground(TEXT);
        btn.setBackground(BTN_BG);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(90, 78, 66), 2),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Hover effect
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn.setBackground(BTN_HOVER);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn.setBackground(BTN_BG);
            }
        });
        
        return btn;
    }
    
    private void showDealershipDialog() {
        VehicleModels[] models = VehicleModels.values();
        String[] modelNames = new String[models.length];
        for (int i = 0; i < models.length; i++) {
            modelNames[i] = models[i].getSpecs().model() + " - $" + models[i].getSpecs().price();
        }
        
        String selection = (String) JOptionPane.showInputDialog(
            this,
            "Select a vehicle to purchase:",
            "Dealership",
            JOptionPane.PLAIN_MESSAGE,
            null,
            modelNames,
            modelNames[0]
        );
        
        if (selection != null) {
            for (VehicleModels model : models) {
                if (selection.startsWith(model.getSpecs().model())) {
                    Vehicle vehicle = fleetManager.buyVehicle(model);
                    if (vehicle != null) {
                        JOptionPane.showMessageDialog(this, 
                            "Purchased " + model.getSpecs().model() + "!\n" +
                            "Vehicle ID: " + vehicle.getId() + "\n" +
                            "The vehicle is IDLE. Assign a route to make it active.",
                            "Purchase Success",
                            JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(this, 
                            "Purchase failed! Insufficient funds.",
                            "Purchase Failed",
                            JOptionPane.ERROR_MESSAGE);
                    }
                    break;
                }
            }
        }
    }
    
    private void showFleetStatus() {
        java.util.List<Vehicle> vehicles = fleetManager.getAllVehicles();
        if (vehicles.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "No vehicles in fleet. Visit the dealership to buy one!",
                "Fleet Status",
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        StringBuilder sb = new StringBuilder("Fleet Status:\n\n");
        for (Vehicle v : vehicles) {
            sb.append(String.format("ID: %d | %s | State: %s\n",
                v.getId(),
                v.getModel(),
                v.getState()));
        }
        
        JTextArea textArea = new JTextArea(sb.toString());
        textArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(400, 300));
        
        JOptionPane.showMessageDialog(this, scrollPane, "Fleet Status", JOptionPane.INFORMATION_MESSAGE);
    }

    public void showWindow() {
        setVisible(true);
    }
}