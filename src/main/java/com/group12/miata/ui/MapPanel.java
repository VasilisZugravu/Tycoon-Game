package com.group12.miata.ui;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.awt.geom.AffineTransform;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import com.group12.miata.map.Tile;
import com.group12.miata.map.TileType;
import com.group12.miata.util.GameLog;

public class MapPanel extends JPanel {

    public enum ClickMode { BUILD_ROAD, PLACE_BUS_STOP, PLACE_FREIGHT_STOP, ADD_ROUTE_POINT, INSPECT, PLACE_TRAFFIC_LIGHT, PLACE_GARAGE }

    private final GameMap map;
    private final GameEngine engine;
    private final FleetManager fleetManager;
    private TrafficLightManager trafficLightManager;
    private final int tileSize = 16;
    private final int isoTileWidth = tileSize * 2;
    private final int isoTileHeight = tileSize;
    private final int isoHalfW = isoTileWidth / 2;
    private final int isoHalfH = isoTileHeight / 2;
    private final int tileLift = 6;
    private int originX;
    private int originY;
    private int baseWidth;
    private int baseHeight;
    private double zoom = 1.0;
    private static final double MIN_ZOOM = 0.6;
    private static final double MAX_ZOOM = 2.5;
    private static final int DRAG_THRESHOLD = 2;
    private static final int FRAME_MS = 16;
    private static final double DRAG_SPEED = 0.28;
    private static final double INERTIA_SCALE = 0.15;
    private static final double INERTIA_DECAY = 0.75;
    private static final double INERTIA_STOP = 0.08;
    private static final double MAX_INERTIA_SPEED = 0.6;
    private static final int CULL_PADDING = 2;
    private JViewport viewport;
    private Point dragStart;
    private Point dragLast;
    private boolean dragging;
    private double dragCarryX;
    private double dragCarryY;
    private final Timer repaintTimer;
    private final Timer inertiaTimer;
    private long lastDragTimeNanos;
    private long lastInertiaTimeNanos;
    private double inertiaVX;
    private double inertiaVY;

    private ClickMode clickMode = ClickMode.BUILD_ROAD;
    private BiConsumer<Integer, Integer> externalClickHandler;
    private int selX = -1, selY = -1;
    private int hoverX = -1, hoverY = -1;

    private static final Color EMPTY     = new Color(198, 171, 127);
    private static final Color EMPTY_ALT = new Color(207, 181, 137);
    private static final Color ROAD_BASE = new Color(72, 76, 82);
    private static final Color ROAD      = new Color(88, 92, 98);
    private static final Color ROAD_LINE = new Color(130, 135, 142);
    private static final Color CITY_BASE = new Color(92, 102, 116);
    private static final Color CITY_ROOF_A = new Color(170, 182, 196);
    private static final Color CITY_ROOF_B = new Color(130, 142, 160);
    private static final Color CITY_GLASS  = new Color(230, 238, 248, 160);
    private static final Color CITY_ROAD = new Color(96, 100, 106);
    private static final Color CITY_LINE = new Color(160, 165, 172);
    private static final Color INDUSTRY  = new Color(209, 80, 70);
    private static final Color FOREST    = new Color(75, 165, 95);
    private static final Color GRID      = new Color(55, 48, 39, 60);
    private static final Color VEHICLE   = new Color(244, 205, 73);
    private static final Color GARAGE_C  = new Color(190, 110, 220);
    private static final Color BUS_STOP  = new Color(40, 130, 220);
    private static final Color FRT_STOP  = new Color(220, 150, 30);
    private static final Color TL_RED    = new Color(220, 50, 50);
    private static final Color TL_GREEN  = new Color(50, 200, 80);
    private static final Color BG_TOP    = new Color(22, 28, 36);
    private static final Color BG_BOTTOM = new Color(32, 40, 50);

    private static final String RESOURCE_ROOT = "/com/group12/miata/Sprites";
    private static final String CARS_ATLAS_PATH = RESOURCE_ROOT + "/cars/cars.atlas";
    private static final String CARS_IMAGE_PATH = RESOURCE_ROOT + "/cars/cars.png";
    private static final String OPENGFX_ROOT = RESOURCE_ROOT + "/opengfx";
    private static final String OPENGFX_HOUSES_ROOT = OPENGFX_ROOT + "/houses";
    private static final String OPENGFX_TREES_ROOT = OPENGFX_ROOT + "/trees";
    private static final int MAGIC_BLUE = 0x0000FF;

    private BufferedImage carsAtlasImage;
    private BufferedImage miataSprite;
    private BufferedImage sedanSprite;
    private final List<BufferedImage> truckSprites = new ArrayList<>();
    private final List<BufferedImage> busSprites = new ArrayList<>();
    private final List<BufferedImage> anyVehicleSprites = new ArrayList<>();
    private final List<SpriteFrame> citySprites = new ArrayList<>();
    private final List<SpriteFrame> forestSprites = new ArrayList<>();

    public MapPanel(GameMap map, GameEngine engine, FleetManager fleetManager) {
        this.map = map;
        this.engine = engine;
        this.fleetManager = fleetManager;
        setBackground(BG_TOP);
        updateProjection();
        loadCarSprites();
        loadOpenGfxSprites();
        repaintTimer = new Timer(FRAME_MS, e -> repaint());
        repaintTimer.setCoalesce(true);
        repaintTimer.start();

        inertiaTimer = new Timer(FRAME_MS, e -> tickInertia());
        inertiaTimer.setCoalesce(true);
        inertiaTimer.stop();

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                stopInertia();
                dragStart = e.getPoint();
                dragLast = dragStart;
                dragging = false;
                dragCarryX = 0.0;
                dragCarryY = 0.0;
                inertiaVX = 0.0;
                inertiaVY = 0.0;
                lastDragTimeNanos = System.nanoTime();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (viewport == null || dragStart == null) return;
                int startDx = e.getX() - dragStart.x;
                int startDy = e.getY() - dragStart.y;
                if (!dragging) {
                    if (Math.abs(startDx) + Math.abs(startDy) < DRAG_THRESHOLD) {
                        return;
                    }
                    dragging = true;
                    setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                    dragLast = dragStart;
                    lastDragTimeNanos = System.nanoTime();
                }

                if (dragLast == null) dragLast = e.getPoint();
                int dx = e.getX() - dragLast.x;
                int dy = e.getY() - dragLast.y;
                if (dx != 0 || dy != 0) {
                    double scaledX = dx * DRAG_SPEED + dragCarryX;
                    double scaledY = dy * DRAG_SPEED + dragCarryY;
                    int moveX = (int) scaledX;
                    int moveY = (int) scaledY;
                    dragCarryX = scaledX - moveX;
                    dragCarryY = scaledY - moveY;
                    if (moveX == 0 && moveY == 0) {
                        dragLast = e.getPoint();
                        return;
                    }
                    Point viewPos = viewport.getViewPosition();
                    setViewPositionClamped(viewPos.x - moveX, viewPos.y - moveY);
                    long now = System.nanoTime();
                    double dtMs = (now - lastDragTimeNanos) / 1_000_000.0;
                    if (dtMs > 0.0) {
                        double rawVX = -moveX / dtMs;
                        double rawVY = -moveY / dtMs;
                        rawVX *= INERTIA_SCALE;
                        rawVY *= INERTIA_SCALE;
                        inertiaVX = inertiaVX * 0.6 + rawVX * 0.4;
                        inertiaVY = inertiaVY * 0.6 + rawVY * 0.4;
                        clampInertia();
                        lastDragTimeNanos = now;
                    }
                    dragLast = e.getPoint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                if (dragging) {
                    dragging = false;
                    setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
                    dragStart = null;
                    dragLast = null;
                    dragCarryX = 0.0;
                    dragCarryY = 0.0;
                    inertiaVX *= 0.6;
                    inertiaVY *= 0.6;
                    clampInertia();
                    startInertia();
                    return;
                }
                Point tile = screenToIso(e.getX(), e.getY());
                int x = tile.x;
                int y = tile.y;
                if (x < 0 || x >= map.getWidth() || y < 0 || y >= map.getHeight()) return;
                selX = x;
                selY = y;
                if (externalClickHandler != null) externalClickHandler.accept(x, y);
                repaint();
                dragStart = null;
                dragLast = null;
                dragCarryX = 0.0;
                dragCarryY = 0.0;
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                Point tile = screenToIso(e.getX(), e.getY());
                int x = tile.x;
                int y = tile.y;
                if (x < 0 || x >= map.getWidth() || y < 0 || y >= map.getHeight()) {
                    hoverX = -1;
                    hoverY = -1;
                    selX = -1;
                    selY = -1;
                    return;
                }
                hoverX = x;
                hoverY = y;
                selX = x;
                selY = y;
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverX = -1;
                hoverY = -1;
                selX = -1;
                selY = -1;
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                int rotation = e.getWheelRotation();
                if (rotation == 0) return;
                e.consume();
                double factor = rotation < 0 ? 1.1 : 0.9;
                double newZoom = zoom * Math.pow(factor, Math.abs(rotation));
                applyZoom(newZoom, e.getPoint());
            }
        };

        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    public void setClickMode(ClickMode m)                              { this.clickMode = m; }
    public ClickMode getClickMode()                                     { return clickMode; }
    public void setExternalClickHandler(BiConsumer<Integer, Integer> h)  { this.externalClickHandler = h; }
    public void setTrafficLightManager(TrafficLightManager tlm)         { this.trafficLightManager = tlm; }
    public int getSelectedX() { return selX; }
    public int getSelectedY() { return selY; }
    public void setViewport(JViewport viewport) { this.viewport = viewport; }
    public double getZoom() { return zoom; }

    public void centerViewOnTile(int x, int y) {
        if (viewport == null) return;
        if (!map.isInBounds(x, y)) return;
        Point center = isoToScreen(x, y);
        int lift = getTileLift(map.getTile(x, y));
        int targetX = (int) Math.round(center.x * zoom - viewport.getWidth() / 2.0);
        int targetY = (int) Math.round((center.y - lift) * zoom - viewport.getHeight() / 2.0);
        setViewPositionClamped(targetX, targetY);
    }

    private void updateProjection() {
        int paddingX = isoHalfW * 2;
        int paddingY = tileLift + 12;
        originX = (map.getHeight() - 1) * isoHalfW + isoHalfW + paddingX / 2;
        originY = paddingY;

        baseWidth = (map.getWidth() + map.getHeight()) * isoHalfW + paddingX;
        baseHeight = (map.getWidth() + map.getHeight()) * isoHalfH + isoTileHeight + tileLift + paddingY;
        updatePreferredSize();
    }

    private void updatePreferredSize() {
        int width = (int) Math.round(baseWidth * zoom);
        int height = (int) Math.round(baseHeight * zoom);
        setPreferredSize(new Dimension(width, height));
        revalidate();
    }

    private void applyZoom(double newZoom, Point anchor) {
        stopInertia();
        double clamped = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, newZoom));
        if (Math.abs(clamped - zoom) < 0.0001) return;

        Point viewPos = viewport != null ? viewport.getViewPosition() : new Point(0, 0);
        double worldX = anchor != null ? anchor.x / zoom : viewPos.x / zoom;
        double worldY = anchor != null ? anchor.y / zoom : viewPos.y / zoom;
        int cursorX = anchor != null ? anchor.x - viewPos.x : 0;
        int cursorY = anchor != null ? anchor.y - viewPos.y : 0;

        zoom = clamped;
        updatePreferredSize();

        if (viewport != null) {
            int newViewX = (int) Math.round(worldX * zoom - cursorX);
            int newViewY = (int) Math.round(worldY * zoom - cursorY);
            setViewPositionClamped(newViewX, newViewY);
        }

        repaint();
    }

    private void startInertia() {
        if (viewport == null) return;
        if (Math.hypot(inertiaVX, inertiaVY) < INERTIA_STOP) return;
        lastInertiaTimeNanos = System.nanoTime();
        if (!inertiaTimer.isRunning()) {
            inertiaTimer.start();
        }
    }

    private void stopInertia() {
        inertiaVX = 0.0;
        inertiaVY = 0.0;
        if (inertiaTimer.isRunning()) {
            inertiaTimer.stop();
        }
    }

    private void clampInertia() {
        double speed = Math.hypot(inertiaVX, inertiaVY);
        if (speed <= MAX_INERTIA_SPEED) return;
        double scale = MAX_INERTIA_SPEED / speed;
        inertiaVX *= scale;
        inertiaVY *= scale;
    }

    private void tickInertia() {
        if (viewport == null) {
            stopInertia();
            return;
        }
        long now = System.nanoTime();
        double dtMs = (now - lastInertiaTimeNanos) / 1_000_000.0;
        if (dtMs <= 0.0) return;
        lastInertiaTimeNanos = now;

        Point viewPos = viewport.getViewPosition();
        int targetX = (int) Math.round(viewPos.x + inertiaVX * dtMs);
        int targetY = (int) Math.round(viewPos.y + inertiaVY * dtMs);
        Point clamped = clampViewPosition(targetX, targetY);
        viewport.setViewPosition(clamped);

        if (clamped.x == viewPos.x && clamped.y == viewPos.y) {
            stopInertia();
            return;
        }

        double decay = Math.pow(INERTIA_DECAY, dtMs / FRAME_MS);
        inertiaVX *= decay;
        inertiaVY *= decay;
        if (Math.hypot(inertiaVX, inertiaVY) < INERTIA_STOP) {
            stopInertia();
        }
    }

    private void setViewPositionClamped(int x, int y) {
        if (viewport == null) return;
        viewport.setViewPosition(clampViewPosition(x, y));
    }

    private Point clampViewPosition(int x, int y) {
        if (viewport == null) return new Point(x, y);
        Dimension extent = viewport.getExtentSize();
        Dimension viewSize = getPreferredSize();
        int maxX = Math.max(0, viewSize.width - extent.width);
        int maxY = Math.max(0, viewSize.height - extent.height);
        int clampedX = Math.min(Math.max(0, x), maxX);
        int clampedY = Math.min(Math.max(0, y), maxY);
        return new Point(clampedX, clampedY);
    }

    private Point isoToScreen(int x, int y) {
        int sx = originX + (x - y) * isoHalfW;
        int sy = originY + (x + y) * isoHalfH;
        return new Point(sx, sy);
    }

    private Point screenToIso(int sx, int sy) {
        double relX = sx / zoom - originX;
        double relY = sy / zoom - originY;
        double gx = (relX / isoHalfW + relY / isoHalfH) / 2.0;
        double gy = (relY / isoHalfH - relX / isoHalfW) / 2.0;
        int x = (int) Math.floor(gx);
        int y = (int) Math.floor(gy);
        return new Point(x, y);
    }

    private TileBounds computeVisibleBounds() {
        int minX = 0;
        int minY = 0;
        int maxX = map.getWidth() - 1;
        int maxY = map.getHeight() - 1;

        int viewX = 0;
        int viewY = 0;
        int viewW = getWidth();
        int viewH = getHeight();
        if (viewport != null) {
            Point vp = viewport.getViewPosition();
            Dimension extent = viewport.getExtentSize();
            viewX = vp.x;
            viewY = vp.y;
            viewW = extent.width;
            viewH = extent.height;
        }

        int padX = (int) Math.round(isoTileWidth * 2 * zoom);
        int padY = (int) Math.round((isoTileHeight * 2 + tileLift) * zoom);
        Point p1 = screenToIso(viewX - padX, viewY - padY);
        Point p2 = screenToIso(viewX + viewW + padX, viewY - padY);
        Point p3 = screenToIso(viewX - padX, viewY + viewH + padY);
        Point p4 = screenToIso(viewX + viewW + padX, viewY + viewH + padY);

        minX = Math.min(Math.min(p1.x, p2.x), Math.min(p3.x, p4.x)) - CULL_PADDING;
        maxX = Math.max(Math.max(p1.x, p2.x), Math.max(p3.x, p4.x)) + CULL_PADDING;
        minY = Math.min(Math.min(p1.y, p2.y), Math.min(p3.y, p4.y)) - CULL_PADDING;
        maxY = Math.max(Math.max(p1.y, p2.y), Math.max(p3.y, p4.y)) + CULL_PADDING;

        minX = Math.max(0, minX);
        minY = Math.max(0, minY);
        maxX = Math.min(map.getWidth() - 1, maxX);
        maxY = Math.min(map.getHeight() - 1, maxY);
        return new TileBounds(minX, maxX, minY, maxY);
    }

    private Polygon diamondAt(int cx, int cy, int halfW, int halfH) {
        int[] xs = new int[] { cx, cx + halfW, cx, cx - halfW };
        int[] ys = new int[] { cy - halfH, cy, cy + halfH, cy };
        return new Polygon(xs, ys, xs.length);
    }

    private Color shade(Color base, double factor) {
        int r = Math.min(255, Math.max(0, (int) Math.round(base.getRed() * factor)));
        int g = Math.min(255, Math.max(0, (int) Math.round(base.getGreen() * factor)));
        int b = Math.min(255, Math.max(0, (int) Math.round(base.getBlue() * factor)));
        return new Color(r, g, b, base.getAlpha());
    }

    private int getTileLift(Tile tile) {
        if (tile.getType() == TileType.CITY && tile.isCityDriveable()) {
            return 0;
        }
        return switch (tile.getType()) {
            case CITY, FOREST, INDUSTRY -> tileLift;
            default -> 0;
        };
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawBackground(g2);
        g2.scale(zoom, zoom);
        drawTiles(g2);
        drawStops(g2);
        drawTrafficLights(g2);
        drawGarages(g2);
        drawVehicles(g2);
        drawSelection(g2);
        drawHoverIndustryInfo(g2);
        g2.dispose();
    }

    private void drawBackground(Graphics2D g) {
        int w = getWidth();
        int h = getHeight();
        GradientPaint paint = new GradientPaint(0, 0, BG_TOP, w, h, BG_BOTTOM);
        g.setPaint(paint);
        g.fillRect(0, 0, w, h);
    }

    private void drawSelection(Graphics2D g) {
        if (selX < 0 || selY < 0) return;
        if (selX >= map.getWidth() || selY >= map.getHeight()) return;
        Tile tile = map.getTile(selX, selY);
        int lift = getTileLift(tile);
        Point center = isoToScreen(selX, selY);
        Polygon top = diamondAt(center.x, center.y - lift, isoHalfW, isoHalfH);
        g.setColor(new Color(255, 255, 255, 120));
        g.setStroke(new BasicStroke(2f));
        g.drawPolygon(top);
        g.setStroke(new BasicStroke(1f));
    }

    private void drawTiles(Graphics2D g) {
        TileBounds bounds = computeVisibleBounds();
        if (bounds.minX > bounds.maxX || bounds.minY > bounds.maxY) return;

        int minSum = bounds.minX + bounds.minY;
        int maxSum = bounds.maxX + bounds.maxY;
        for (int sum = minSum; sum <= maxSum; sum++) {
            int startX = Math.max(bounds.minX, sum - bounds.maxY);
            int endX = Math.min(bounds.maxX, sum - bounds.minY);
            for (int x = startX; x <= endX; x++) {
                int y = sum - x;
                if (y < bounds.minY || y > bounds.maxY) continue;
                drawTile(g, x, y);
            }
        }
    }

    private void drawTile(Graphics2D g, int x, int y) {
        Tile tile = map.getTile(x, y);
        TileType t = tile.getType();
        int lift = getTileLift(tile);
        Point center = isoToScreen(x, y);
        int topY = center.y - lift;

        Color baseColor = switch (t) {
            case ROAD -> ROAD_BASE;
            case CITY -> CITY_BASE;
            case INDUSTRY -> INDUSTRY;
            case FOREST -> FOREST;
            default -> ((x + y) % 2 == 0) ? EMPTY : EMPTY_ALT;
        };

        drawIsoTileBase(g, center.x, center.y, lift, baseColor);

        if (t == TileType.ROAD) {
            drawRoadTile(g, x, y, center.x, topY, ROAD, ROAD_LINE);
        } else if (t == TileType.CITY) {
            if (tile.isCityDriveable()) {
                drawCityRoadTile(g, x, y, center.x, topY);
            } else {
                SpriteFrame sprite = pickTileSprite(citySprites, x, y);
                if (sprite != null) {
                    drawTileSprite(g, sprite, center.x, topY, 0);
                } else {
                    drawCityBlock(g, x, y, center.x, topY);
                }
            }
        } else if (t == TileType.INDUSTRY) {
            drawIndustryMarker(g, center.x, topY);
        } else if (t == TileType.FOREST) {
            SpriteFrame sprite = pickTileSprite(forestSprites, x, y);
            if (sprite != null) {
                drawTileSprite(g, sprite, center.x, topY, 0);
            } else {
                drawForestDecor(g, center.x, topY);
            }
        }

        g.setColor(GRID);
        g.drawPolygon(diamondAt(center.x, topY, isoHalfW, isoHalfH));
    }

    private void drawIsoTileBase(Graphics2D g, int cx, int cy, int lift, Color topColor) {
        int topY = cy - lift;
        if (lift > 0) {
            Polygon left = new Polygon(
                    new int[] { cx - isoHalfW, cx, cx, cx - isoHalfW },
                    new int[] { topY, topY + isoHalfH, cy + isoHalfH, cy },
                    4);
            Polygon right = new Polygon(
                    new int[] { cx, cx + isoHalfW, cx + isoHalfW, cx },
                    new int[] { topY + isoHalfH, topY, cy, cy + isoHalfH },
                    4);
            g.setColor(shade(topColor, 0.75));
            g.fillPolygon(left);
            g.setColor(shade(topColor, 0.6));
            g.fillPolygon(right);
        }

        Polygon top = diamondAt(cx, topY, isoHalfW, isoHalfH);
        g.setColor(topColor);
        g.fillPolygon(top);
    }

    private void drawRoadTile(Graphics2D g, int x, int y, int cx, int cy, Color roadColor, Color lineColor) {
        int inset = Math.max(2, isoHalfW / 4);
        int roadHalfW = Math.max(4, isoHalfW - inset);
        int roadHalfH = Math.max(2, isoHalfH - inset / 2);

        Polygon road = diamondAt(cx, cy, roadHalfW, roadHalfH);
        g.setColor(roadColor);
        g.fillPolygon(road);
        g.setColor(lineColor);
        g.drawPolygon(road);

        boolean north = isRoadConnection(x, y - 1);
        boolean south = isRoadConnection(x, y + 1);
        boolean west = isRoadConnection(x - 1, y);
        boolean east = isRoadConnection(x + 1, y);

        if (!(north || south || west || east)) {
            return;
        }

        int lineW = Math.max(2, roadHalfH / 2);
        java.awt.Stroke oldStroke = g.getStroke();
        g.setStroke(new BasicStroke(lineW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        if (north) drawRoadLink(g, cx, cy, x, y - 1, lineColor);
        if (south) drawRoadLink(g, cx, cy, x, y + 1, lineColor);
        if (west) drawRoadLink(g, cx, cy, x - 1, y, lineColor);
        if (east) drawRoadLink(g, cx, cy, x + 1, y, lineColor);

        g.setStroke(oldStroke);
    }

    private void drawRoadLink(Graphics2D g, int cx, int cy, int nx, int ny, Color lineColor) {
        if (!map.isInBounds(nx, ny)) return;
        Tile nextTile = map.getTile(nx, ny);
        int lift = getTileLift(nextTile);
        Point next = isoToScreen(nx, ny);
        int ncy = next.y - lift;
        int mx = (cx + next.x) / 2;
        int my = (cy + ncy) / 2;
        g.setColor(lineColor);
        g.drawLine(cx, cy, mx, my);
    }

    private void drawCityRoadTile(Graphics2D g, int x, int y, int cx, int cy) {
        drawRoadTile(g, x, y, cx, cy, CITY_ROAD, CITY_LINE);
    }

    private void drawCityBlock(Graphics2D g, int x, int y, int cx, int cy) {
        int seed = x * 31 + y * 17;
        int variant = Math.floorMod(seed, 3);
        Color roof = ((seed & 1) == 0) ? CITY_ROOF_A : CITY_ROOF_B;
        int roofHalfW = Math.max(4, isoHalfW / 2);
        int roofHalfH = Math.max(2, isoHalfH / 2);
        int offsetX = isoHalfW / 4;
        int offsetY = isoHalfH / 4;

        drawCityBuilding(g, cx - offsetX, cy - offsetY, roofHalfW, roofHalfH, seed, roof);
        if (variant > 0) {
            drawCityBuilding(g, cx + offsetX / 2, cy - offsetY / 2, roofHalfW - 2, roofHalfH - 1, seed + 1, shade(roof, 0.9));
        }
        if (variant > 1) {
            drawCityBuilding(g, cx, cy, roofHalfW - 3, roofHalfH - 2, seed + 2, shade(roof, 0.85));
        }

        g.setColor(CITY_GLASS);
        g.fillRect(cx - 1, cy - 1, 2, 2);
    }

    private void drawCityBuilding(Graphics2D g, int cx, int cy, int halfW, int halfH, int seed, Color roof) {
        Polygon roofPoly = diamondAt(cx, cy, halfW, halfH);
        g.setColor(roof);
        g.fillPolygon(roofPoly);
        g.setColor(new Color(0, 0, 0, 80));
        g.drawPolygon(roofPoly);

        g.setColor(CITY_GLASS);
        if ((seed & 1) == 0) {
            g.fillRect(cx, cy - 1, 1, 1);
        }
    }

    private void drawIndustryMarker(Graphics2D g, int cx, int cy) {
        int stackW = Math.max(3, isoHalfW / 6);
        int stackH = Math.max(6, isoHalfH + 2);
        g.setColor(shade(INDUSTRY, 0.7));
        g.fillRect(cx - stackW - 2, cy - stackH, stackW, stackH);
        g.setColor(new Color(255, 255, 255, 120));
        g.drawLine(cx - stackW, cy - stackH, cx - stackW, cy - stackH + 4);
    }

    private void drawForestDecor(Graphics2D g, int cx, int cy) {
        int r1 = Math.max(3, isoHalfH / 2);
        int r2 = Math.max(2, isoHalfH / 3);
        g.setColor(shade(FOREST, 0.85));
        g.fillOval(cx - r1 - 3, cy - r1, r1 * 2, r1 * 2);
        g.setColor(shade(FOREST, 0.7));
        g.fillOval(cx + 1, cy - r2 - 2, r2 * 2, r2 * 2);
    }

    private boolean isRoadConnection(int x, int y) {
        if (!map.isInBounds(x, y)) return false;
        TileType type = map.getTile(x, y).getType();
        if (type == TileType.ROAD) return true;
        if (type == TileType.CITY) return map.getTile(x, y).isCityDriveable();
        return type == TileType.INDUSTRY;
    }

    private void loadCarSprites() {
        carsAtlasImage = loadSprite(CARS_IMAGE_PATH);
        if (carsAtlasImage == null) return;
        Map<String, SpriteRect> atlas = loadAtlas(CARS_ATLAS_PATH);
        if (atlas.isEmpty()) return;

        miataSprite = getAtlasSprite(atlas, "porsche");
        sedanSprite = getAtlasSprite(atlas, "bmw");

        truckSprites.clear();
        addAtlasSprite(atlas, "truck2", truckSprites);
        addAtlasSprite(atlas, "dumptruck", truckSprites);

        busSprites.clear();
        addAtlasSprite(atlas, "van2", busSprites);
        addAtlasSprite(atlas, "van3", busSprites);

        anyVehicleSprites.clear();
        if (miataSprite != null) anyVehicleSprites.add(miataSprite);
        if (sedanSprite != null) anyVehicleSprites.add(sedanSprite);
        anyVehicleSprites.addAll(truckSprites);
        anyVehicleSprites.addAll(busSprites);
    }

    private void loadOpenGfxSprites() {
        citySprites.clear();
        addCitySprite(OPENGFX_HOUSES_ROOT + "/base-1497.png");
        addCitySprite(OPENGFX_HOUSES_ROOT + "/base-1498.png");
        addCitySprite(OPENGFX_HOUSES_ROOT + "/base-1500.png");

        forestSprites.clear();
        addForestSpritesFromSheet(OPENGFX_TREES_ROOT + "/tree_wide_01_leaf.png");
        addForestSpritesFromSheet(OPENGFX_TREES_ROOT + "/tree_wide_03_conifer.png");
        addForestSpritesFromSheet(OPENGFX_TREES_ROOT + "/tree_wide_07_leaf.png");
    }

    private void addCitySprite(String resourcePath) {
        BufferedImage sprite = loadAndCropSprite(resourcePath);
        sprite = normalizeSprite(sprite, isoTileWidth * 2, isoTileHeight * 5);
        SpriteFrame frame = buildSpriteFrame(sprite);
        if (frame != null) {
            citySprites.add(frame);
        }
    }

    private void addForestSpritesFromSheet(String resourcePath) {
        BufferedImage sheet = loadSprite(resourcePath);
        if (sheet == null) {
            return;
        }
        List<BufferedImage> sprites = splitSpriteSheet(sheet);
        for (BufferedImage sprite : sprites) {
            BufferedImage normalized = normalizeSprite(sprite, isoTileWidth * 2, isoTileHeight * 4);
            SpriteFrame frame = buildSpriteFrame(normalized);
            if (frame != null) {
                forestSprites.add(frame);
            }
        }
    }

    private SpriteFrame buildSpriteFrame(BufferedImage sprite) {
        if (sprite == null) {
            return null;
        }
        int[] anchor = findAnchor(sprite);
        int anchorX = anchor == null ? sprite.getWidth() / 2 : anchor[0];
        int anchorY = anchor == null ? sprite.getHeight() - 1 : anchor[1];
        return new SpriteFrame(sprite, anchorX, anchorY);
    }

    private int[] findAnchor(BufferedImage sprite) {
        int w = sprite.getWidth();
        int h = sprite.getHeight();

        for (int y = h - 1; y >= 0; y--) {
            int minX = w;
            int maxX = -1;
            for (int x = 0; x < w; x++) {
                int alpha = (sprite.getRGB(x, y) >>> 24) & 0xFF;
                if (alpha == 0) {
                    continue;
                }
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
            }
            if (maxX >= minX) {
                int anchorX = (minX + maxX) / 2;
                return new int[] { anchorX, y };
            }
        }

        return null;
    }

    private BufferedImage loadAndCropSprite(String resourcePath) {
        BufferedImage raw = loadSprite(resourcePath);
        if (raw == null) {
            return null;
        }
        int[] bounds = findOpaqueBounds(raw);
        if (bounds == null) {
            return null;
        }
        return extractSprite(raw, bounds[0], bounds[1], bounds[2], bounds[3]);
    }

    private List<BufferedImage> splitSpriteSheet(BufferedImage sheet) {
        int w = sheet.getWidth();
        int h = sheet.getHeight();
        boolean[] visited = new boolean[w * h];
        List<BufferedImage> sprites = new ArrayList<>();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                if (visited[idx] || isBackgroundPixel(sheet.getRGB(x, y))) {
                    continue;
                }

                int minX = x;
                int maxX = x;
                int minY = y;
                int maxY = y;
                ArrayDeque<int[]> queue = new ArrayDeque<>();
                queue.add(new int[] { x, y });
                visited[idx] = true;

                while (!queue.isEmpty()) {
                    int[] pos = queue.removeFirst();
                    int px = pos[0];
                    int py = pos[1];
                    minX = Math.min(minX, px);
                    maxX = Math.max(maxX, px);
                    minY = Math.min(minY, py);
                    maxY = Math.max(maxY, py);

                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if (dx == 0 && dy == 0) {
                                continue;
                            }
                            int nx = px + dx;
                            int ny = py + dy;
                            if (nx < 0 || ny < 0 || nx >= w || ny >= h) {
                                continue;
                            }
                            int nidx = ny * w + nx;
                            if (visited[nidx] || isBackgroundPixel(sheet.getRGB(nx, ny))) {
                                continue;
                            }
                            visited[nidx] = true;
                            queue.add(new int[] { nx, ny });
                        }
                    }
                }

                int spriteW = maxX - minX + 1;
                int spriteH = maxY - minY + 1;
                if (spriteW < 3 || spriteH < 3) {
                    continue;
                }
                sprites.add(extractSprite(sheet, minX, minY, maxX, maxY));
            }
        }

        return sprites;
    }

    private int[] findOpaqueBounds(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        int minX = w;
        int minY = h;
        int maxX = -1;
        int maxY = -1;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (isBackgroundPixel(image.getRGB(x, y))) {
                    continue;
                }
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
            }
        }

        if (maxX < minX || maxY < minY) {
            return null;
        }
        return new int[] { minX, minY, maxX, maxY };
    }

    private BufferedImage extractSprite(BufferedImage sheet, int minX, int minY, int maxX, int maxY) {
        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        BufferedImage sprite = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = sheet.getRGB(minX + x, minY + y);
                if (isBackgroundPixel(rgb)) {
                    sprite.setRGB(x, y, 0x00000000);
                } else {
                    sprite.setRGB(x, y, 0xFF000000 | (rgb & 0x00FFFFFF));
                }
            }
        }

        return sprite;
    }

    private boolean isBackgroundPixel(int argb) {
        int rgb = argb & 0x00FFFFFF;
        if (rgb == MAGIC_BLUE) {
            return true;
        }

        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;

        // OpenGFX sheets sometimes use bright separator colors near the sprites.
        if (b > 235 && r < 25 && g < 25) {
            return true;
        }
        return r > 245 && g > 245 && b > 245;
    }

    private BufferedImage normalizeSprite(BufferedImage sprite, int maxW, int maxH) {
        if (sprite == null) {
            return null;
        }

        int w = sprite.getWidth();
        int h = sprite.getHeight();
        if (w <= maxW && h <= maxH) {
            return sprite;
        }

        double scale = Math.min((double) maxW / w, (double) maxH / h);
        int newW = Math.max(1, (int) Math.round(w * scale));
        int newH = Math.max(1, (int) Math.round(h * scale));
        BufferedImage scaled = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(sprite, 0, 0, newW, newH, null);
        g.dispose();
        return scaled;
    }

    private SpriteFrame pickTileSprite(List<SpriteFrame> sprites, int x, int y) {
        if (sprites == null || sprites.isEmpty()) return null;
        int index = Math.floorMod(x * 31 + y * 17, sprites.size());
        return sprites.get(index);
    }

    private void drawTileSprite(Graphics2D g, SpriteFrame sprite, int cx, int topY, int yOffset) {
        if (sprite == null) return;
        BufferedImage image = sprite.image();
        int drawX = cx - sprite.anchorX();
        int drawY = topY + isoHalfH - sprite.anchorY() + yOffset;
        g.drawImage(image, drawX, drawY, null);
    }


    private BufferedImage loadSprite(String resourcePath) {
        try (InputStream stream = MapPanel.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                GameLog.log("Missing sprite resource: " + resourcePath);
                return null;
            }
            return ImageIO.read(stream);
        } catch (IOException e) {
            GameLog.log("Failed to load sprite: " + resourcePath + " (" + e.getMessage() + ")");
            return null;
        }
    }

    private Map<String, SpriteRect> loadAtlas(String resourcePath) {
        Map<String, SpriteRect> entries = new HashMap<>();
        try (InputStream stream = MapPanel.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                GameLog.log("Missing atlas resource: " + resourcePath);
                return entries;
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String currentName = null;
                int x = 0, y = 0, w = 0, h = 0;
                String raw;
                while ((raw = reader.readLine()) != null) {
                    String line = raw.trim();
                    if (line.isEmpty()) {
                        continue;
                    }
                    if (!raw.startsWith(" ") && !line.contains(":")) {
                        if (currentName != null && w > 0 && h > 0) {
                            entries.put(currentName, new SpriteRect(x, y, w, h));
                        }
                        currentName = line;
                        x = 0;
                        y = 0;
                        w = 0;
                        h = 0;
                        continue;
                    }
                    if (line.startsWith("xy:")) {
                        int[] pair = parsePair(line.substring(3));
                        x = pair[0];
                        y = pair[1];
                    } else if (line.startsWith("size:")) {
                        int[] pair = parsePair(line.substring(5));
                        w = pair[0];
                        h = pair[1];
                    }
                }

                if (currentName != null && w > 0 && h > 0) {
                    entries.put(currentName, new SpriteRect(x, y, w, h));
                }
            }
        } catch (IOException e) {
            GameLog.log("Failed to load atlas: " + resourcePath + " (" + e.getMessage() + ")");
        }

        return entries;
    }

    private int[] parsePair(String value) {
        String[] parts = value.split(",");
        if (parts.length != 2) return new int[] { 0, 0 };
        return new int[] { Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()) };
    }

    private void addAtlasSprite(Map<String, SpriteRect> atlas, String name, List<BufferedImage> list) {
        BufferedImage sprite = getAtlasSprite(atlas, name);
        if (sprite == null) return;
        list.add(sprite);
    }

    private BufferedImage getAtlasSprite(Map<String, SpriteRect> atlas, String name) {
        SpriteRect rect = atlas.get(name);
        if (rect == null || carsAtlasImage == null) return null;
        if (rect.x < 0 || rect.y < 0 || rect.x + rect.w > carsAtlasImage.getWidth()
                || rect.y + rect.h > carsAtlasImage.getHeight()) {
            return null;
        }
        return carsAtlasImage.getSubimage(rect.x, rect.y, rect.w, rect.h);
    }

    private void drawStops(Graphics2D g) {
        StopManager sm = engine.getStopManager();
        if (sm == null) return;
        g.setFont(new Font("SansSerif", Font.BOLD, 9));
        for (var e : sm.getBusStops().entrySet()) {
            int x = e.getKey().x();
            int y = e.getKey().y();
            drawStopMarker(g, x, y, BUS_STOP, "B");
        }
        for (var e : sm.getFreightStops().entrySet()) {
            int x = e.getKey().x();
            int y = e.getKey().y();
            drawStopMarker(g, x, y, FRT_STOP, "F");
        }
    }

    private void drawStopMarker(Graphics2D g, int x, int y, Color color, String label) {
        if (!map.isInBounds(x, y)) return;
        Point center = isoToScreen(x, y);
        int lift = getTileLift(map.getTile(x, y));
        int cy = center.y - lift;
        int w = Math.max(6, isoHalfW / 2);
        int h = Math.max(4, isoHalfH / 2);

        g.setColor(color);
        g.fillOval(center.x - w / 2, cy - h / 2, w, h);
        g.setColor(new Color(0, 0, 0, 90));
        g.drawOval(center.x - w / 2, cy - h / 2, w, h);
        g.setColor(Color.WHITE);
        g.drawString(label, center.x - 3, cy + 3);
    }

    private void drawTrafficLights(Graphics2D g) {
        if (trafficLightManager == null) return;
        Collection<TrafficLight> lights = trafficLightManager.getAllTrafficLights();
        if (lights == null) return;
        for (TrafficLight tl : lights) {
            int tx = tl.getX(), ty = tl.getY();
            if (!map.isInBounds(tx, ty)) continue;
            Point center = isoToScreen(tx, ty);
            int lift = getTileLift(map.getTile(tx, ty));
            int cx = center.x;
            int cy = center.y - lift;
            boolean nsGreen = tl.getCurrentPhase().name().contains("NS");

            // Only draw indicator for directions that have adjacent roads
            boolean hasNorth = ty > 0 && map.isRoad(tx, ty - 1);
            boolean hasSouth = ty < map.getHeight()-1 && map.isRoad(tx, ty + 1);
            boolean hasWest  = tx > 0 && map.isRoad(tx - 1, ty);
            boolean hasEast  = tx < map.getWidth()-1 && map.isRoad(tx + 1, ty);

            // North indicator (top)
            if (hasNorth) drawTrafficLightDot(g, cx, cy, tx, ty - 1, nsGreen ? TL_GREEN : TL_RED);
            // South indicator (bottom)
            if (hasSouth) drawTrafficLightDot(g, cx, cy, tx, ty + 1, nsGreen ? TL_GREEN : TL_RED);
            // West indicator (left)
            if (hasWest) drawTrafficLightDot(g, cx, cy, tx - 1, ty, !nsGreen ? TL_GREEN : TL_RED);
            // East indicator (right)
            if (hasEast) drawTrafficLightDot(g, cx, cy, tx + 1, ty, !nsGreen ? TL_GREEN : TL_RED);
        }
    }

    private void drawTrafficLightDot(Graphics2D g, int cx, int cy, int nx, int ny, Color color) {
        if (!map.isInBounds(nx, ny)) return;
        Point next = isoToScreen(nx, ny);
        int lift = getTileLift(map.getTile(nx, ny));
        int ncy = next.y - lift;
        int mx = (cx + next.x) / 2;
        int my = (cy + ncy) / 2;
        int r = Math.max(2, isoHalfH / 3);
        g.setColor(color);
        g.fillOval(mx - r, my - r, r * 2, r * 2);
    }

    private void drawVehicles(Graphics2D g) {
        if (fleetManager == null) return;
        List<Vehicle> vehicles = new ArrayList<>(fleetManager.getAllVehicles());
        vehicles.sort(Comparator.comparingInt(v -> {
            Lane pos = v.getCurrentPosition();
            if (pos == null) return 0;
            return (pos.x() + pos.y()) * 1000 + pos.y();
        }));

        for (Vehicle v : vehicles) {
            Lane pos = v.getCurrentPosition();
            if (pos == null) continue;
            if (!map.isInBounds(pos.x(), pos.y())) continue;
            Point center = isoToScreen(pos.x(), pos.y());
            int lift = getTileLift(map.getTile(pos.x(), pos.y()));
            int cy = center.y - lift;
            BufferedImage sprite = pickVehicleSprite(v);
            if (sprite != null) {
                drawVehicleShadow(g, center.x, cy, pos.direction());
                drawVehicleSprite(g, sprite, center.x, cy, pos.direction());
            } else {
                drawVehicleFallback(g, center.x, cy, pos.direction());
            }
        }
    }

    private BufferedImage pickVehicleSprite(Vehicle v) {
        switch (v.getType()) {
            case CAR -> {
                String model = v.getModel();
                if (model != null) {
                    if (model.equalsIgnoreCase("Miata") && miataSprite != null) return miataSprite;
                    if (model.equalsIgnoreCase("Ordinary Sedan") && sedanSprite != null) return sedanSprite;
                }
                if (miataSprite != null) return miataSprite;
                if (sedanSprite != null) return sedanSprite;
            }
            case TRUCK -> {
                BufferedImage truckSprite = pickFromList(truckSprites, v.getId());
                if (truckSprite != null) return truckSprite;
            }
            case BUS -> {
                BufferedImage busSprite = pickFromList(busSprites, v.getId());
                if (busSprite != null) return busSprite;
            }
        }

        return pickFromList(anyVehicleSprites, v.getId());
    }

    private BufferedImage pickFromList(List<BufferedImage> sprites, int id) {
        if (sprites == null || sprites.isEmpty()) return null;
        int index = Math.floorMod(id, sprites.size());
        return sprites.get(index);
    }

    private void drawVehicleShadow(Graphics2D g, int cx, int cy, Direction dir) {
        int shadowW = Math.max(8, isoHalfW);
        int shadowH = Math.max(4, isoHalfH / 2);
        g.setColor(new Color(0, 0, 0, 80));
        g.fillOval(cx - shadowW / 2, cy - shadowH / 2, shadowW, shadowH);
    }

    private void drawVehicleSprite(Graphics2D g, BufferedImage sprite, int cx, int cy, Direction dir) {
        int boxW = Math.max(10, isoHalfW);
        int boxH = Math.max(6, isoHalfH);
        double scale = Math.min((double) boxW / sprite.getWidth(), (double) boxH / sprite.getHeight());

        double rotation = switch (dir) {
            case NORTH -> Math.toRadians(315);
            case EAST -> Math.toRadians(45);
            case SOUTH -> Math.toRadians(135);
            case WEST -> Math.toRadians(225);
        };

        AffineTransform old = g.getTransform();
        AffineTransform tx = new AffineTransform();
        tx.translate(cx, cy - isoHalfH / 2.0);
        tx.rotate(rotation);
        tx.scale(scale, scale * 0.85);
        tx.translate(-sprite.getWidth() / 2.0, -sprite.getHeight() / 2.0);
        g.drawImage(sprite, tx, null);
        g.setTransform(old);
    }

    private void drawVehicleFallback(Graphics2D g, int cx, int cy, Direction dir) {
        int bodyHalfW = Math.max(4, isoHalfW / 3);
        int bodyHalfH = Math.max(2, isoHalfH / 3);
        Polygon body = diamondAt(cx, cy - isoHalfH / 3, bodyHalfW, bodyHalfH);
        g.setColor(VEHICLE);
        g.fillPolygon(body);
        g.setColor(new Color(0, 0, 0, 90));
        g.drawPolygon(body);
    }

    private static final class SpriteRect {
        private final int x;
        private final int y;
        private final int w;
        private final int h;

        private SpriteRect(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    private record SpriteFrame(BufferedImage image, int anchorX, int anchorY) {
    }

    private static final class TileBounds {
        private final int minX;
        private final int maxX;
        private final int minY;
        private final int maxY;

        private TileBounds(int minX, int maxX, int minY, int maxY) {
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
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

        Point center = isoToScreen(hoverX, hoverY);
        int lift = getTileLift(map.getTile(hoverX, hoverY));
        int px = center.x;
        int py = center.y - lift - isoHalfH;

        int boxX = px - boxWidth / 2;
        int boxY = py - boxHeight - 6;
        double viewW = getWidth() / zoom;
        if (boxY < 0) {
            boxY = py + isoHalfH + 6;
        }
        if (boxX + boxWidth > viewW) {
            boxX = Math.max(2, (int) Math.round(viewW - boxWidth - 2));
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
            int gx = ga.getX();
            int gy = ga.getY();
            if (!map.isInBounds(gx, gy)) continue;
            Point center = isoToScreen(gx, gy);
            int lift = getTileLift(map.getTile(gx, gy));
            int cy = center.y - lift;
            int halfW = Math.max(6, isoHalfW / 2);
            int halfH = Math.max(3, isoHalfH / 2);

            Polygon base = diamondAt(center.x, cy - 1, halfW, halfH);
            g.setColor(new Color(0, 0, 0, 110));
            g.fillPolygon(base);
            Polygon top = diamondAt(center.x, cy - 3, halfW - 1, Math.max(2, halfH - 1));
            g.setColor(GARAGE_C);
            g.fillPolygon(top);
            g.setColor(Color.WHITE);
            g.drawLine(center.x - halfW / 2, cy - 3, center.x + halfW / 2, cy - 3);
            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(1.2f));
            g.drawPolygon(top);
            g.setStroke(new BasicStroke(1f));
        }
    }
}
