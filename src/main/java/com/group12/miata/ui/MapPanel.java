package com.group12.miata.ui;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.Collection;
import java.util.function.BiConsumer;

import com.group12.miata.engine.Direction;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.TrafficLight;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.garage.Garage;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.logic.vehicles.BaseVehicle;
import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleType;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;

public class MapPanel extends JPanel {

    public enum ClickMode { BUILD_ROAD, PLACE_BUS_STOP, PLACE_FREIGHT_STOP, ADD_ROUTE_POINT, INSPECT, PLACE_TRAFFIC_LIGHT, PLACE_GARAGE }

    private final GameMap map;
    private final GameEngine engine;
    private final FleetManager fleetManager;
    private TrafficLightManager trafficLightManager;
    private final int T = 20; // tile size — larger for less pixelation

    private ClickMode clickMode = ClickMode.BUILD_ROAD;
    private BiConsumer<Integer, Integer> externalClickHandler;
    private int selX = -1, selY = -1;

    // Palette
    private static final Color EMPTY1   = new Color(210, 190, 145);
    private static final Color EMPTY2   = new Color(218, 198, 155);
    private static final Color ROAD_C   = new Color(78, 82, 88);
    private static final Color ROAD_L   = new Color(120, 125, 132);
    private static final Color CITY_C   = new Color(64, 110, 200);
    private static final Color IND_C    = new Color(190, 65, 55);
    private static final Color FOREST_C = new Color(55, 145, 75);
    private static final Color GRID_C   = new Color(55, 48, 39, 40);
    private static final Color BUS_STOP = new Color(40, 130, 220);
    private static final Color FRT_STOP = new Color(220, 150, 30);
    private static final Color GARAGE_C = new Color(180, 100, 210);
    private static final Color TL_RED   = new Color(220, 50, 50);
    private static final Color TL_GREEN = new Color(50, 200, 80);

    // Vehicle colors by type
    private static final Color CAR_COLOR   = new Color(244, 205, 73);
    private static final Color BUS_COLOR   = new Color(50, 170, 220);
    private static final Color TRUCK_COLOR = new Color(200, 80, 60);

    public MapPanel(GameMap map, GameEngine engine, FleetManager fleetManager) {
        this.map = map;
        this.engine = engine;
        this.fleetManager = fleetManager;
        setBackground(new Color(24, 27, 32));
        setPreferredSize(new Dimension(map.getWidth() * T, map.getHeight() * T));
        new Timer(80, e -> repaint()).start();

        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int x = e.getX() / T, y = e.getY() / T;
                if (x < 0 || x >= map.getWidth() || y < 0 || y >= map.getHeight()) return;
                selX = x; selY = y;
                if (externalClickHandler != null) externalClickHandler.accept(x, y);
                repaint();
            }
        });
    }

    public void setClickMode(ClickMode m)                              { this.clickMode = m; }
    public void setExternalClickHandler(BiConsumer<Integer, Integer> h)  { this.externalClickHandler = h; }
    public void setTrafficLightManager(TrafficLightManager tlm)         { this.trafficLightManager = tlm; }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        drawTiles(g2);
        drawStops(g2);
        drawTrafficLights(g2);
        drawGarages(g2);
        drawVehicles(g2);
        if (selX >= 0 && selY >= 0) {
            g2.setColor(new Color(255, 255, 255, 120));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRect(selX*T, selY*T, T, T);
        }
        g2.dispose();
    }

    private void drawTiles(Graphics2D g) {
        for (int y = 0; y < map.getHeight(); y++)
            for (int x = 0; x < map.getWidth(); x++) {
                TileType t = map.getTile(x, y).getType();
                int px = x*T, py = y*T;

                // Base fill
                g.setColor(((x+y)%2==0) ? EMPTY1 : EMPTY2);
                g.fillRect(px, py, T, T);

                switch (t) {
                    case ROAD -> {
                        g.setColor(ROAD_C);
                        g.fillRect(px, py, T, T);
                        g.setColor(ROAD_L);
                        g.fillRect(px+T/2-1, py+2, 2, T-4);
                        g.fillRect(px+2, py+T/2-1, T-4, 2);
                    }
                    case CITY -> {
                        g.setColor(CITY_C);
                        g.fillRect(px, py, T, T);
                        // Building shapes
                        g.setColor(new Color(90, 140, 230));
                        g.fillRect(px+2, py+4, 6, T-5);
                        g.fillRect(px+10, py+7, 7, T-8);
                        // Windows
                        g.setColor(new Color(255, 240, 180, 200));
                        g.fillRect(px+3, py+6, 2, 2);
                        g.fillRect(px+3, py+10, 2, 2);
                        g.fillRect(px+12, py+9, 2, 2);
                        g.fillRect(px+12, py+13, 2, 2);
                    }
                    case INDUSTRY -> {
                        g.setColor(IND_C);
                        g.fillRect(px, py, T, T);
                        // Factory shape
                        g.setColor(new Color(160, 50, 40));
                        g.fillRect(px+2, py+6, 12, T-7);
                        // Chimney
                        g.setColor(new Color(100, 40, 30));
                        g.fillRect(px+4, py+2, 3, 5);
                        g.fillRect(px+12, py+3, 3, 4);
                        // Smoke
                        g.setColor(new Color(200, 200, 200, 100));
                        g.fillOval(px+3, py-1, 5, 4);
                        g.fillOval(px+11, py, 4, 3);
                    }
                    case FOREST -> {
                        g.setColor(new Color(65, 135, 65));
                        g.fillRect(px, py, T, T);
                        // Tree trunk
                        g.setColor(new Color(120, 80, 40));
                        g.fillRect(px+T/2-1, py+T-5, 3, 5);
                        // Tree crown
                        g.setColor(new Color(30, 110, 45));
                        int[] tx = {px+T/2, px+2, px+T-2};
                        int[] ty = {py+2, py+T-5, py+T-5};
                        g.fillPolygon(tx, ty, 3);
                        // Second smaller tree
                        g.setColor(new Color(100, 70, 35));
                        g.fillRect(px+4, py+T-4, 2, 4);
                        g.setColor(new Color(40, 120, 55));
                        int[] tx2 = {px+5, px+1, px+9};
                        int[] ty2 = {py+5, py+T-4, py+T-4};
                        g.fillPolygon(tx2, ty2, 3);
                    }
                    default -> {} // EMPTY already drawn
                }
                g.setColor(GRID_C);
                g.drawRect(px, py, T, T);
            }
    }

    private void drawStops(Graphics2D g) {
        StopManager sm = engine.getStopManager();
        if (sm == null) return;
        g.setFont(new Font("SansSerif", Font.BOLD, 10));
        for (var e : sm.getBusStops().entrySet()) {
            int px = e.getKey().x()*T, py = e.getKey().y()*T;
            g.setColor(BUS_STOP); g.fillRoundRect(px+2, py+2, T-4, T-4, 6, 6);
            g.setColor(Color.WHITE); g.drawString("B", px+6, py+14);
        }
        for (var e : sm.getFreightStops().entrySet()) {
            int px = e.getKey().x()*T, py = e.getKey().y()*T;
            g.setColor(FRT_STOP); g.fillRoundRect(px+2, py+2, T-4, T-4, 6, 6);
            g.setColor(Color.WHITE); g.drawString("F", px+6, py+14);
        }
    }

    private void drawTrafficLights(Graphics2D g) {
        if (trafficLightManager == null) return;
        Collection<TrafficLight> lights = trafficLightManager.getAllTrafficLights();
        if (lights == null) return;
        for (TrafficLight tl : lights) {
            int tx = tl.getX(), ty = tl.getY();
            int px = tx*T, py = ty*T;
            boolean nsGreen = tl.getCurrentPhase().name().contains("NS");
            boolean hasN = ty > 0 && map.isRoad(tx, ty-1);
            boolean hasS = ty < map.getHeight()-1 && map.isRoad(tx, ty+1);
            boolean hasW = tx > 0 && map.isRoad(tx-1, ty);
            boolean hasE = tx < map.getWidth()-1 && map.isRoad(tx+1, ty);
            if (hasN) { g.setColor(nsGreen?TL_GREEN:TL_RED); g.fillOval(px+T/2-3, py+1, 6, 6); }
            if (hasS) { g.setColor(nsGreen?TL_GREEN:TL_RED); g.fillOval(px+T/2-3, py+T-7, 6, 6); }
            if (hasW) { g.setColor(!nsGreen?TL_GREEN:TL_RED); g.fillOval(px+1, py+T/2-3, 6, 6); }
            if (hasE) { g.setColor(!nsGreen?TL_GREEN:TL_RED); g.fillOval(px+T-7, py+T/2-3, 6, 6); }
        }
    }

    private void drawVehicles(Graphics2D g) {
        if (fleetManager == null) return;
        g.setFont(new Font("SansSerif", Font.BOLD, 9));
        for (Vehicle v : fleetManager.getAllVehicles()) {
            Lane pos = v.getCurrentPosition();
            if (pos == null) continue;
            int px = pos.x()*T, py = pos.y()*T;
            boolean h = (pos.direction()==Direction.EAST || pos.direction()==Direction.WEST);
            VehicleType vt = v.getType();

            Color bodyColor = switch (vt) { case BUS -> BUS_COLOR; case TRUCK -> TRUCK_COLOR; default -> CAR_COLOR; };

            // Shadow
            g.setColor(new Color(0,0,0,70));
            if (vt == VehicleType.BUS) {
                if (h) g.fillRoundRect(px+1, py+5, T-2, T-9, 4, 4);
                else   g.fillRoundRect(px+5, py+1, T-9, T-2, 4, 4);
            } else if (vt == VehicleType.TRUCK) {
                if (h) g.fillRoundRect(px+1, py+4, T-2, T-7, 4, 4);
                else   g.fillRoundRect(px+4, py+1, T-7, T-2, 4, 4);
            } else {
                if (h) g.fillRoundRect(px+3, py+5, T-6, T-9, 3, 3);
                else   g.fillRoundRect(px+5, py+3, T-9, T-6, 3, 3);
            }

            // Body
            g.setColor(bodyColor);
            if (vt == VehicleType.BUS) {
                if (h) g.fillRoundRect(px+1, py+4, T-2, T-8, 4, 4);
                else   g.fillRoundRect(px+4, py+1, T-8, T-2, 4, 4);
                // Windows
                g.setColor(new Color(200,230,255,180));
                if (h) { g.fillRect(px+3,py+5,2,T-10); g.fillRect(px+7,py+5,2,T-10); g.fillRect(px+11,py+5,2,T-10); }
                else   { g.fillRect(px+5,py+3,T-10,2); g.fillRect(px+5,py+7,T-10,2); g.fillRect(px+5,py+11,T-10,2); }
            } else if (vt == VehicleType.TRUCK) {
                if (h) {
                    g.fillRoundRect(px+1, py+3, T-2, T-6, 4, 4);
                    // Cargo area
                    g.setColor(new Color(160,55,40));
                    int cx = (pos.direction()==Direction.EAST) ? px+1 : px+8;
                    g.fillRect(cx, py+4, T/2, T-9);
                } else {
                    g.fillRoundRect(px+3, py+1, T-6, T-2, 4, 4);
                    g.setColor(new Color(160,55,40));
                    int cy = (pos.direction()==Direction.SOUTH) ? py+1 : py+8;
                    g.fillRect(px+4, cy, T-9, T/2);
                }
                // Windshield
                g.setColor(new Color(200,230,255,180));
                if (h) { int wx=(pos.direction()==Direction.EAST)?px+T-5:px+2; g.fillRect(wx,py+5,3,T-10); }
                else   { int wy=(pos.direction()==Direction.SOUTH)?py+T-5:py+2; g.fillRect(px+5,wy,T-10,3); }
            } else {
                // Car
                if (h) g.fillRoundRect(px+3, py+4, T-6, T-8, 4, 4);
                else   g.fillRoundRect(px+4, py+3, T-8, T-6, 4, 4);
                // Windshield
                g.setColor(new Color(200,230,255,200));
                if (h) { int wx=(pos.direction()==Direction.EAST)?px+T-6:px+3; g.fillRect(wx,py+6,3,T-12); }
                else   { int wy=(pos.direction()==Direction.SOUTH)?py+T-6:py+3; g.fillRect(px+6,wy,T-12,3); }
            }

            // Wheels
            g.setColor(new Color(30,30,30));
            if (h) { g.fillOval(px+3,py+2,3,3); g.fillOval(px+3,py+T-5,3,3); g.fillOval(px+T-6,py+2,3,3); g.fillOval(px+T-6,py+T-5,3,3); }
            else   { g.fillOval(px+2,py+3,3,3); g.fillOval(px+T-5,py+3,3,3); g.fillOval(px+2,py+T-6,3,3); g.fillOval(px+T-5,py+T-6,3,3); }

            // Cargo label
            int amt = ((BaseVehicle) v).getCarryingAmount();
            if (amt > 0) {
                String lbl = ((BaseVehicle) v).getCarryingType() + ":" + amt;
                g.setColor(new Color(0,0,0,180));
                int lw = g.getFontMetrics().stringWidth(lbl) + 6;
                g.fillRoundRect(px, py-12, lw, 12, 4, 4);
                g.setColor(Color.WHITE);
                g.drawString(lbl, px+3, py-2);
            }
        }
    }

    private void drawGarages(Graphics2D g) {
        if (fleetManager == null) return;
        for (Garage ga : fleetManager.getAllGarages()) {
            int px = ga.getX()*T, py = ga.getY()*T;
            g.setColor(new Color(0,0,0,100));
            g.fillRoundRect(px+3, py+4, T-5, T-5, 5, 5);
            g.setColor(GARAGE_C);
            g.fillRoundRect(px+2, py+2, T-4, T-4, 5, 5);
            // Wrench icon
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(1.5f));
            g.drawLine(px+5, py+6, px+T-5, py+T-6);
            g.drawLine(px+T-5, py+6, px+5, py+T-6);
            g.setStroke(new BasicStroke(1f));
        }
    }
}
