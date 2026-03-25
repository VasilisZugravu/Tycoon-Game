package com.group12.miata.ui;

import javax.swing.*;
import java.awt.*;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.map.GameMap;

public class MainWindow extends JFrame {

    private final GameEngine engine;
    private final GameMap map;
    private JLabel statusLabel;

    public MainWindow(GameEngine engine, GameMap map) {
        this.engine = engine;
        this.map = map;

        setTitle("Mini Transport Tycoon");
        setSize(900, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel(new GridLayout(2, 1));

        JLabel title = new JLabel("Mini Transport Tycoon", SwingConstants.CENTER);
        statusLabel = new JLabel("Speed: NORMAL", SwingConstants.CENTER);

        topPanel.add(title);
        topPanel.add(statusLabel);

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

        add(buttonPanel, BorderLayout.SOUTH);
    }

    public void showWindow() {
        setVisible(true);
    }
}