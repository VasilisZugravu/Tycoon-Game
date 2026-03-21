package com.group12.miata.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;

import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;

public class MapPanel extends JPanel {

    private final GameMap map;
    private final int tileSize = 12;

    public MapPanel(GameMap map) {
        this.map = map;
        setPreferredSize(new Dimension(
                map.getWidth() * tileSize,
                map.getHeight() * tileSize
        ));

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