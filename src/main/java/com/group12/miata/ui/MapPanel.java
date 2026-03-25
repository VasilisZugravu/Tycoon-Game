package com.group12.miata.ui;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import com.group12.miata.map.BuildResult;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;
import com.group12.miata.engine.GameEngine;

public class MapPanel extends JPanel {

    private final GameMap map;
    private final GameEngine engine;
    private final int tileSize = 12;

    public MapPanel(GameMap map, GameEngine engine) {
        this.map = map;
        this.engine = engine;

        setPreferredSize(new Dimension(
                map.getWidth() * tileSize,
                map.getHeight() * tileSize
        ));

        new Timer(100, e -> repaint()).start();

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int x = e.getX() / tileSize;
                int y = e.getY() / tileSize;

                BuildResult result = engine.tryBuildRoad(x, y);
                System.out.println("Road build at (" + x + "," + y + "): " + result);

                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                TileType tileType = map.getTile(x, y).getType();

                switch (tileType) {
                    case ROAD:
                        g.setColor(Color.GRAY);
                        break;
                    case CITY:
                        g.setColor(Color.BLUE);
                        break;
                    case INDUSTRY:
                        g.setColor(Color.RED);
                        break;
                    case FOREST:
                        g.setColor(Color.GREEN);
                        break;
                    case EMPTY:
                    default:
                        g.setColor(new Color(210, 180, 140));
                        break;
                }

                g.fillRect(x * tileSize, y * tileSize, tileSize, tileSize);
                g.setColor(Color.BLACK);
                g.drawRect(x * tileSize, y * tileSize, tileSize, tileSize);
            }
        }
    }
}