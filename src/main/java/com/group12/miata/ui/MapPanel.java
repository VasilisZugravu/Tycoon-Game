package com.group12.miata.ui;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collection;
import java.util.function.BiConsumer;

import com.group12.miata.engine.Direction;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.TrafficLight;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.garage.Garage;
import com.group12.miata.logic.industries.Industry;
import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;

public class MapPanel extends JPanel {

    public enum ClickMode { BUILD_ROAD, PLACE_BUS_STOP, PLACE_FREIGHT_STOP, ADD_ROUTE_POINT, INSPECT, PLACE_TRAFFIC_LIGHT, PLACE_GARAGE }

    private final GameMap map;
    private final GameEngine engine;
    private final FleetManager fleetManager;
    private TrafficLightManager trafficLightManager;
    private final int tileSize = 16;

    private ClickMode clickMode = ClickMode.BUILD_ROAD;
    private BiConsumer<Integer, Integer> externalClickHandler;
    private int selX = -1, selY = -1;
    private int hoverX = -1, hoverY = -1;

    private static final Color EMPTY     = new Color(198, 171, 127);
    private static final Color EMPTY_ALT = new Color(207, 181, 137);
    private static final Color ROAD      = new Color(88, 92, 98);
    private static final Color ROAD_LINE = new Color(130, 135, 142);
    private static final Color CITY      = new Color(74, 120, 210);
    private static final Color INDUSTRY  = new Color(209, 80, 70);
    private static final Color FOREST    = new Color(75, 165, 95);
    private static final Color GRID      = new Color(55, 48, 39, 60);
    private static final Color VEHICLE   = new Color(244, 205, 73);
    private static final Color GARAGE_C  = new Color(190, 110, 220);
    private static final Color BUS_STOP  = new Color(40, 130, 220);
    private static final Color FRT_STOP  = new Color(220, 150, 30);
    private static final Color TL_RED    = new Color(220, 50, 50);
    private static final Color TL_GREEN  = new Color(50, 200, 80);

    public MapPanel(GameMap map, GameEngine engine, FleetManager fleetManager) {
        this.map = map;
        this.engine = engine;
        this.fleetManager = fleetManager;
        setBackground(new Color(24, 27, 32));
        setPreferredSize(new Dimension(map.getWidth() * tileSize, map.getHeight() * tileSize));
        new Timer(80, e -> repaint()).start();

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int x = e.getX() / tileSize, y = e.getY() / tileSize;
                if (x < 0 || x >= map.getWidth() || y < 0 || y >= map.getHeight()) return;
                selX = x; selY = y;
                if (externalClickHandler != null) externalClickHandler.accept(x, y);
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverX = -1;
                hoverY = -1;
            }
        });

        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int x = e.getX() / tileSize, y = e.getY() / tileSize;
                if (x < 0 || x >= map.getWidth() || y < 0 || y >= map.getHeight()) {
                    hoverX = -1;
                    hoverY = -1;
                    return;
                }
                hoverX = x;
                hoverY = y;
            }
        });
    }

    public void setClickMode(ClickMode m)                              { this.clickMode = m; }
    public ClickMode getClickMode()                                     { return clickMode; }
    public void setExternalClickHandler(BiConsumer<Integer, Integer> h)  { this.externalClickHandler = h; }
    public void setTrafficLightManager(TrafficLightManager tlm)         { this.trafficLightManager = tlm; }
    public int getSelectedX() { return selX; }
    public int getSelectedY() { return selY; }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawTiles(g2);
        drawStops(g2);
        drawTrafficLights(g2);
        drawGarages(g2);
        drawVehicles(g2);
        if (selX >= 0 && selY >= 0) {
            g2.setColor(new Color(255, 255, 255, 100));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRect(selX * tileSize, selY * tileSize, tileSize, tileSize);
        }
        drawHoverIndustryInfo(g2);
        g2.dispose();
    }

    private void drawTiles(Graphics2D g) {
        for (int y = 0; y < map.getHeight(); y++)
            for (int x = 0; x < map.getWidth(); x++) {
                TileType t = map.getTile(x, y).getType();
                int px = x * tileSize, py = y * tileSize;
                g.setColor(switch (t) {
                    case ROAD -> ROAD; case CITY -> CITY; case INDUSTRY -> INDUSTRY;
                    case FOREST -> FOREST; default -> ((x+y)%2==0) ? EMPTY : EMPTY_ALT;
                });
                g.fillRect(px, py, tileSize, tileSize);
                if (t == TileType.ROAD) {
                    g.setColor(ROAD_LINE);
                    g.fillRect(px+tileSize/2-1, py+2, 2, tileSize-4);
                    g.fillRect(px+2, py+tileSize/2-1, tileSize-4, 2);
                }
                if (t == TileType.CITY || t == TileType.INDUSTRY) {
                    g.setColor(new Color(255,255,255,50));
                    g.fillRect(px+3, py+3, tileSize-6, tileSize-6);
                }
                if (t == TileType.FOREST) {
                    g.setColor(new Color(35,100,55));
                    g.fillOval(px+3, py+2, tileSize-6, tileSize-5);
                }
                g.setColor(GRID); g.drawRect(px, py, tileSize, tileSize);
            }
    }

    private void drawStops(Graphics2D g) {
        StopManager sm = engine.getStopManager();
        if (sm == null) return;
        g.setFont(new Font("SansSerif", Font.BOLD, 9));
        for (var e : sm.getBusStops().entrySet()) {
            int px = e.getKey().x()*tileSize, py = e.getKey().y()*tileSize;
            g.setColor(BUS_STOP); g.fillRoundRect(px+1,py+1,tileSize-2,tileSize-2,4,4);
            g.setColor(Color.WHITE); g.drawString("B", px+4, py+12);
        }
        for (var e : sm.getFreightStops().entrySet()) {
            int px = e.getKey().x()*tileSize, py = e.getKey().y()*tileSize;
            g.setColor(FRT_STOP); g.fillRoundRect(px+1,py+1,tileSize-2,tileSize-2,4,4);
            g.setColor(Color.WHITE); g.drawString("F", px+4, py+12);
        }
    }

    private void drawTrafficLights(Graphics2D g) {
        if (trafficLightManager == null) return;
        Collection<TrafficLight> lights = trafficLightManager.getAllTrafficLights();
        if (lights == null) return;
        for (TrafficLight tl : lights) {
            int tx = tl.getX(), ty = tl.getY();
            int px = tx * tileSize, py = ty * tileSize;
            boolean nsGreen = tl.getCurrentPhase().name().contains("NS");

            // Only draw indicator for directions that have adjacent roads
            boolean hasNorth = ty > 0 && map.isRoad(tx, ty - 1);
            boolean hasSouth = ty < map.getHeight()-1 && map.isRoad(tx, ty + 1);
            boolean hasWest  = tx > 0 && map.isRoad(tx - 1, ty);
            boolean hasEast  = tx < map.getWidth()-1 && map.isRoad(tx + 1, ty);

            // North indicator (top)
            if (hasNorth) {
                g.setColor(nsGreen ? TL_GREEN : TL_RED);
                g.fillOval(px + tileSize/2 - 2, py, 5, 5);
            }
            // South indicator (bottom)
            if (hasSouth) {
                g.setColor(nsGreen ? TL_GREEN : TL_RED);
                g.fillOval(px + tileSize/2 - 2, py + tileSize - 5, 5, 5);
            }
            // West indicator (left)
            if (hasWest) {
                g.setColor(!nsGreen ? TL_GREEN : TL_RED);
                g.fillOval(px, py + tileSize/2 - 2, 5, 5);
            }
            // East indicator (right)
            if (hasEast) {
                g.setColor(!nsGreen ? TL_GREEN : TL_RED);
                g.fillOval(px + tileSize - 5, py + tileSize/2 - 2, 5, 5);
            }
        }
    }

    private void drawVehicles(Graphics2D g) {
        if (fleetManager == null) return;
        g.setFont(new Font("SansSerif", Font.BOLD, 8));
        for (Vehicle v : fleetManager.getAllVehicles()) {
            Lane pos = v.getCurrentPosition();
            if (pos == null) continue;
            int px = pos.x()*tileSize, py = pos.y()*tileSize;
            boolean h = (pos.direction()==Direction.EAST || pos.direction()==Direction.WEST);
            g.setColor(new Color(0,0,0,80));
            if (h) g.fillRoundRect(px+1,py+3,tileSize-2,tileSize-5,3,3);
            else   g.fillRoundRect(px+3,py+1,tileSize-5,tileSize-2,3,3);
            g.setColor(VEHICLE);
            if (h) g.fillRoundRect(px+1,py+2,tileSize-2,tileSize-4,3,3);
            else   g.fillRoundRect(px+2,py+1,tileSize-4,tileSize-2,3,3);
            g.setColor(new Color(180,220,255,180));
            if (h) { int wx=(pos.direction()==Direction.EAST)?px+tileSize-5:px+2; g.fillRect(wx,py+4,3,tileSize-8); }
            else   { int wy=(pos.direction()==Direction.SOUTH)?py+tileSize-5:py+2; g.fillRect(px+4,wy,tileSize-8,3); }
            g.setColor(new Color(40,40,40));
            if (h) { g.fillRect(px+2,py+1,2,2); g.fillRect(px+2,py+tileSize-3,2,2); g.fillRect(px+tileSize-4,py+1,2,2); g.fillRect(px+tileSize-4,py+tileSize-3,2,2); }
            else   { g.fillRect(px+1,py+2,2,2); g.fillRect(px+tileSize-3,py+2,2,2); g.fillRect(px+1,py+tileSize-4,2,2); g.fillRect(px+tileSize-3,py+tileSize-4,2,2); }

            // Cargo label
        }
    }

    private void drawHoverIndustryInfo(Graphics2D g) {
        if (hoverX < 0 || hoverY < 0) {
            return;
        }

        if (hoverX >= map.getWidth() || hoverY >= map.getHeight()) {
            return;
        }

        if (map.getTile(hoverX, hoverY).getType() != TileType.INDUSTRY) {
            return;
        }

        Industry industry = map.getTile(hoverX, hoverY).getIndustry();
        if (industry == null) {
            return;
        }

        java.util.List<String> lines = new java.util.ArrayList<>();
        lines.add(industry.getType().toString());

        for (FreightType type : industry.getOutputs()) {
            int stored = industry.getStoredAmount(type);
            lines.add(type + ": " + Math.max(0, stored));
        }

        if (lines.size() == 1) {
            lines.add("No outputs");
        }

        Font font = new Font("SansSerif", Font.PLAIN, 9);
        g.setFont(font);
        int padding = 4;
        int lineHeight = g.getFontMetrics().getHeight();
        int maxWidth = 0;
        for (String line : lines) {
            maxWidth = Math.max(maxWidth, g.getFontMetrics().stringWidth(line));
        }

        int boxWidth = maxWidth + padding * 2;
        int boxHeight = lineHeight * lines.size() + padding * 2;

        int px = hoverX * tileSize;
        int py = hoverY * tileSize;

        int boxX = px;
        int boxY = py - boxHeight - 4;
        if (boxY < 0) {
            boxY = py + tileSize + 4;
        }
        if (boxX + boxWidth > getWidth()) {
            boxX = Math.max(2, getWidth() - boxWidth - 2);
        }

        g.setColor(new Color(15, 15, 18, 210));
        g.fillRoundRect(boxX, boxY, boxWidth, boxHeight, 6, 6);
        g.setColor(new Color(255, 255, 255, 200));
        g.drawRoundRect(boxX, boxY, boxWidth, boxHeight, 6, 6);

        g.setColor(Color.WHITE);
        int textY = boxY + padding + g.getFontMetrics().getAscent();
        for (String line : lines) {
            g.drawString(line, boxX + padding, textY);
            textY += lineHeight;
        }
    }

    private void drawGarages(Graphics2D g) {
        if (fleetManager == null) return;
        for (Garage ga : fleetManager.getAllGarages()) {
            int px = ga.getX()*tileSize, py = ga.getY()*tileSize;
            g.setColor(new Color(0,0,0,100));
            g.fillRoundRect(px+2,py+3,tileSize-3,tileSize-3,4,4);
            g.setColor(GARAGE_C);
            g.fillRoundRect(px+2,py+2,tileSize-4,tileSize-4,4,4);
            g.setColor(Color.WHITE); g.drawLine(px+4,py+5,px+tileSize-4,py+5);
            g.setColor(Color.BLACK); g.setStroke(new BasicStroke(1.4f));
            g.drawRoundRect(px+2,py+2,tileSize-4,tileSize-4,4,4);
            g.setStroke(new BasicStroke(1f));
        }
    }
}
