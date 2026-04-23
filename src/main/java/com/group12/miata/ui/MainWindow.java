package com.group12.miata.ui;

import javax.swing.*;
import java.awt.*;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.map.GameMap;

public class MainWindow extends JFrame {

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

        setTitle("Mini Transport Tycoon");
        setSize(900, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel(new GridLayout(3, 1));

        JLabel title = new JLabel("Mini Transport Tycoon", SwingConstants.CENTER);
        statusLabel = new JLabel("Speed: NORMAL", SwingConstants.CENTER);
        fundsLabel = new JLabel("Funds: $" + economy.getBalance(), SwingConstants.CENTER);

        topPanel.add(title);
        topPanel.add(fundsLabel);
        topPanel.add(statusLabel);
        
        // Start a timer to update funds display
        Timer fundsTimer = new Timer(500, e -> fundsLabel.setText("Funds: $" + economy.getBalance()));
        fundsTimer.start();

        add(topPanel, BorderLayout.NORTH);

        MapPanel mapPanel = new MapPanel(this.map, this.engine);
        add(mapPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel();

        JButton pauseBtn = new JButton("Pause");
        JButton normalBtn = new JButton("Normal");
        JButton fastBtn = new JButton("Fast");
        JButton veryFastBtn = new JButton("Very Fast");

        pauseBtn.addActionListener(e -> {
            engine.setSpeed(GameSpeed.PAUSE);
            statusLabel.setText("Speed: PAUSE");
        });

        normalBtn.addActionListener(e -> {
            engine.setSpeed(GameSpeed.NORMAL);
            statusLabel.setText("Speed: NORMAL");
        });

        fastBtn.addActionListener(e -> {
            engine.setSpeed(GameSpeed.FAST);
            statusLabel.setText("Speed: FAST");
        });

        veryFastBtn.addActionListener(e -> {
            engine.setSpeed(GameSpeed.VERY_FAST);
            statusLabel.setText("Speed: VERY FAST");
        });

        buttonPanel.add(pauseBtn);
        buttonPanel.add(normalBtn);
        buttonPanel.add(fastBtn);
        buttonPanel.add(veryFastBtn);
        
        // Add dealership button
        JButton dealershipBtn = new JButton("Buy Vehicle");
        dealershipBtn.addActionListener(e -> showDealershipDialog());
        buttonPanel.add(dealershipBtn);
        
        // Add fleet status button
        JButton fleetBtn = new JButton("Fleet Status");
        fleetBtn.addActionListener(e -> showFleetStatus());
        buttonPanel.add(fleetBtn);

        add(buttonPanel, BorderLayout.SOUTH);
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
                            "The vehicle is now IDLE. Assign a route to make it active.",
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
            sb.append(String.format("ID: %d | %s | State: %s | Pos: %s\n",
                v.getId(),
                v.getModel(),
                v.getState(),
                v.getCurrentPosition() != null ? 
                    "(" + v.getCurrentPosition().x() + "," + v.getCurrentPosition().y() + ")" : 
                    "IDLE"));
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