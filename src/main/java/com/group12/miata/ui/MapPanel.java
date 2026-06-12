package com.group12.miata.ui;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.io.InputStream;
import java.io.File;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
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
import com.group12.miata.map.IndustryType;
import com.group12.miata.map.Tile;
import com.group12.miata.map.TileType;
import com.group12.miata.logic.vehicles.VehicleState;
import com.group12.miata.logic.vehicles.VehicleType;
import com.group12.miata.util.GameLog;

public class MapPanel extends JPanel {

    public enum ClickMode { BUILD_ROAD, PLACE_BUS_STOP, PLACE_FREIGHT_STOP, ADD_ROUTE_POINT, INSPECT, PLACE_TRAFFIC_LIGHT, PLACE_GARAGE, PLACE_CITY_SPRITE, ERASE_CITY_SPRITE, DEMOLISH }

    private final GameMap map;
    private final GameEngine engine;
    private final FleetManager fleetManager;
    private TrafficLightManager trafficLightManager;
    private final int tileSize = 16;
    private final int isoTileWidth = tileSize * 2;
    private final int isoTileHeight = tileSize;
    private final int isoHalfW = isoTileWidth / 2;
    private final int isoHalfH = isoTileHeight / 2;
    private final int tileLift = 0;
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
    private DragBuildHandler externalDragBuildHandler;
    private int selX = -1, selY = -1;
    private int hoverX = -1, hoverY = -1;

    // Drag-to-build state — when in BUILD_ROAD mode, left-click-drag traces a
    // road path that the player confirms on release instead of clicking each tile.
    private boolean dragBuildActive = false;
    private int dragBuildStartTileX = -1, dragBuildStartTileY = -1;
    private int dragBuildEndTileX = -1, dragBuildEndTileY = -1;
    private boolean rightPanning = false;
    private Point rightPanLast;

    /** Callback for confirmed road drag-builds. */
    @FunctionalInterface
    public interface DragBuildHandler {
        void onDragBuild(int startX, int startY, int endX, int endY);
    }

    // Lush grass palette with subtle variation for natural-looking terrain
    private static final Color EMPTY     = new Color(118, 173, 86);
    private static final Color EMPTY_ALT = new Color(132, 186, 95);
    private static final Color EMPTY_DK  = new Color(96, 152, 72);
    private static final Color GRASS_TUFT = new Color(72, 128, 58);
    private static final Color GRASS_FLOWER_A = new Color(248, 232, 110);
    private static final Color GRASS_FLOWER_B = new Color(232, 138, 188);
    private static final Color GRASS_STONE = new Color(150, 150, 152);
    // Asphalt road
    private static final Color ROAD_BASE = new Color(48, 52, 58);
    private static final Color ROAD      = new Color(62, 66, 72);
    private static final Color ROAD_EDGE = new Color(214, 214, 200);
    private static final Color ROAD_LINE = new Color(244, 208, 80);
    // City foundation + procedural buildings
    private static final Color CITY_BASE = new Color(122, 128, 138);
    private static final Color CITY_ROOF_A = new Color(196, 86, 72);
    private static final Color CITY_ROOF_B = new Color(178, 152, 122);
    private static final Color CITY_ROOF_C = new Color(108, 138, 168);
    private static final Color CITY_WALL_A = new Color(220, 205, 178);
    private static final Color CITY_WALL_B = new Color(196, 174, 140);
    private static final Color CITY_WALL_C = new Color(176, 184, 200);
    private static final Color CITY_GLASS  = new Color(244, 230, 142, 220);
    private static final Color CITY_ROAD = new Color(78, 82, 90);
    private static final Color CITY_LINE = new Color(236, 196, 80);
    private static final Color CITY_SIDEWALK = new Color(180, 180, 174);
    // Industry / factory
    private static final Color INDUSTRY  = new Color(176, 90, 78);
    private static final Color INDUSTRY_WALL = new Color(150, 76, 66);
    private static final Color INDUSTRY_ROOF = new Color(100, 100, 108);
    private static final Color INDUSTRY_STACK = new Color(90, 88, 92);
    private static final Color INDUSTRY_SMOKE = new Color(220, 220, 220, 160);
    // Forest
    private static final Color FOREST    = new Color(86, 144, 70);
    private static final Color TREE_TRUNK = new Color(82, 56, 38);
    private static final Color TREE_DARK  = new Color(50, 92, 50);
    private static final Color TREE_MID   = new Color(72, 130, 66);
    private static final Color TREE_LITE  = new Color(112, 172, 90);
    // UI overlay
    private static final Color GRID      = new Color(0, 0, 0, 28);
    private static final Color GARAGE_C  = new Color(190, 110, 220);
    private static final Color BUS_STOP  = new Color(40, 130, 220);
    private static final Color FRT_STOP  = new Color(220, 150, 30);
    private static final Color TL_RED    = new Color(220, 50, 50);
    private static final Color TL_GREEN  = new Color(50, 200, 80);

    private static final String RESOURCE_ROOT = "/com/group12/miata/Sprites";
    private static final String OPENGFX_ROOT = RESOURCE_ROOT + "/opengfx";
    private static final String OPENGFX_HOUSES_ROOT = OPENGFX_ROOT + "/houses";
    private static final String OPENGFX_TREES_ROOT = OPENGFX_ROOT + "/trees";
    private static final String CUSTOM_CITY_SPRITES_DIR = "custom_city_sprites";
    private static final int MAGIC_BLUE = 0x0000FF;

    private final List<SpriteFrame> citySprites = new ArrayList<>();
    private final List<SpriteFrame> forestSprites = new ArrayList<>();
    // Tracks which city tiles (by x,y key) are visually covered by placed sprites
    private final java.util.Set<Long> coveredCityTiles = new java.util.HashSet<>();
    // Manual placements by the user: key = (x<<32)|y
    private final java.util.Map<Long, com.group12.miata.persistence.CityPlacement> manualCityPlacements = new java.util.HashMap<>();
    // When true, user intends to force placement of manual sprites (bypass footprint/type/covered checks)
    private boolean forcePlaceMode = false;
    // Last failure reason for manual placement, if any
    private String lastPlaceFailureReason = null;
    // Preview state for interactive placement
    private SpriteFrame previewSpriteFrame = null;
    // Animation frame counter (ticks once per repaint)
    private long animFrame = 0;
    // Static-tile rendering cache: terrain/roads/forests/cities/industry bodies are
    // rendered once and blitted each frame for fast scrolling. Animated effects
    // (smoke, vehicles, lights, traffic-light state, selection, hover) are drawn
    // dynamically on top.
    private BufferedImage staticCache;
    private boolean staticCacheDirty = true;
    // Cached light blue sky background fill (cheap solid color, no per-frame gradient).
    private static final Color SKY_FILL = new Color(58, 96, 130);

    public MapPanel(GameMap map, GameEngine engine, FleetManager fleetManager) {
        this.map = map;
        this.engine = engine;
        this.fleetManager = fleetManager;
        setBackground(SKY_FILL);
        setOpaque(true);
        updateProjection();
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
                // Right-button drag pans the map in any mode (useful in BUILD_ROAD
                // where the left button is repurposed for drag-build).
                if (SwingUtilities.isRightMouseButton(e)) {
                    stopInertia();
                    rightPanning = true;
                    rightPanLast = e.getPoint();
                    setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                    return;
                }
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

                // If we're in road-build mode, capture the start tile so a subsequent
                // drag can preview a path of road tiles.
                if (clickMode == ClickMode.BUILD_ROAD) {
                    Point tile = screenToIso(e.getX(), e.getY());
                    if (map.isInBounds(tile.x, tile.y)) {
                        dragBuildStartTileX = tile.x;
                        dragBuildStartTileY = tile.y;
                        dragBuildEndTileX = tile.x;
                        dragBuildEndTileY = tile.y;
                    }
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (rightPanning) {
                    if (viewport == null || rightPanLast == null) return;
                    int dx = e.getX() - rightPanLast.x;
                    int dy = e.getY() - rightPanLast.y;
                    if (dx != 0 || dy != 0) {
                        Point viewPos = viewport.getViewPosition();
                        setViewPositionClamped(viewPos.x - dx, viewPos.y - dy);
                        rightPanLast = e.getPoint();
                    }
                    return;
                }
                if (viewport == null || dragStart == null) return;
                int startDx = e.getX() - dragStart.x;
                int startDy = e.getY() - dragStart.y;

                // Road drag-build path: don't pan; trace tiles instead.
                if (clickMode == ClickMode.BUILD_ROAD && dragBuildStartTileX >= 0) {
                    if (!dragBuildActive && Math.abs(startDx) + Math.abs(startDy) >= DRAG_THRESHOLD) {
                        dragBuildActive = true;
                    }
                    if (dragBuildActive) {
                        Point tile = screenToIso(e.getX(), e.getY());
                        if (map.isInBounds(tile.x, tile.y)) {
                            dragBuildEndTileX = tile.x;
                            dragBuildEndTileY = tile.y;
                        }
                    }
                    return;
                }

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
                if (SwingUtilities.isRightMouseButton(e)) {
                    rightPanning = false;
                    rightPanLast = null;
                    setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
                    return;
                }
                if (!SwingUtilities.isLeftMouseButton(e)) return;

                // Finalize a road drag-build operation.
                if (dragBuildActive) {
                    boolean handled = false;
                    if (externalDragBuildHandler != null) {
                        externalDragBuildHandler.onDragBuild(
                                dragBuildStartTileX, dragBuildStartTileY,
                                dragBuildEndTileX, dragBuildEndTileY);
                        handled = true;
                    }
                    dragBuildActive = false;
                    dragBuildStartTileX = dragBuildStartTileY = -1;
                    dragBuildEndTileX = dragBuildEndTileY = -1;
                    dragStart = null;
                    dragLast = null;
                    if (handled) return;
                }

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
                // Reset any in-flight drag-build state for non-drag clicks.
                dragBuildStartTileX = dragBuildStartTileY = -1;
                dragBuildEndTileX = dragBuildEndTileY = -1;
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
    public void setExternalDragBuildHandler(DragBuildHandler h)          { this.externalDragBuildHandler = h; }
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
        animFrame++;
        ensureStaticCache();

        Graphics2D g2 = (Graphics2D) g.create();
        // Vertical sea gradient: lighter toward the horizon (top), deep water below.
        // A single GradientPaint per frame is cheap — no per-tile cost.
        g2.setPaint(new java.awt.GradientPaint(
                0, 0, shade(SKY_FILL, 1.35),
                0, Math.max(1, getHeight()), shade(SKY_FILL, 0.55)));
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.scale(zoom, zoom);
        // Bilinear scaling so the cached static layer doesn't look jagged when zoomed.
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                zoom >= 1.0 ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
                             : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(staticCache, 0, 0, null);

        // Dynamic overlays only — these animate every frame.
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawIndustryAnimations(g2);
        drawStops(g2);
        drawTrafficLights(g2);
        drawGarages(g2);
        drawVehicles(g2);
        drawSelection(g2);
        drawHoverIndustryInfo(g2);
        drawPlacementPreview(g2);
        drawRoadDragPreview(g2);
        g2.dispose();
    }

    /**
     * Invalidate the cached static map layer. Call this when the user builds a road,
     * places/removes a city sprite, etc. — anything that changes the visual of a tile.
     */
    public void invalidateMapCache() {
        staticCacheDirty = true;
    }

    private void ensureStaticCache() {
        boolean needSize = staticCache == null
                || staticCache.getWidth() != baseWidth
                || staticCache.getHeight() != baseHeight;
        if (!staticCacheDirty && !needSize) return;

        if (needSize) {
            staticCache = new BufferedImage(baseWidth, baseHeight, BufferedImage.TYPE_INT_ARGB);
        }
        Graphics2D cg = staticCache.createGraphics();
        cg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        cg.setComposite(java.awt.AlphaComposite.Clear);
        cg.fillRect(0, 0, baseWidth, baseHeight);
        cg.setComposite(java.awt.AlphaComposite.SrcOver);

        coveredCityTiles.clear();
        // Iterate ALL tiles (the cache covers the whole world, then the viewport
        // simply blits a sub-region of it).
        for (int sum = 0; sum <= (map.getWidth() - 1) + (map.getHeight() - 1); sum++) {
            int startX = Math.max(0, sum - (map.getHeight() - 1));
            int endX = Math.min(map.getWidth() - 1, sum);
            for (int x = startX; x <= endX; x++) {
                int y = sum - x;
                drawTile(cg, x, y);
            }
        }

        cg.dispose();
        staticCacheDirty = false;
    }

    private void drawPlacementPreview(Graphics2D g) {
        if (previewSpriteFrame == null) return;
        if (hoverX < 0 || hoverY < 0) return;
        int footprint = resolveCitySpriteFootprint(previewSpriteFrame.sourceName());
        int originX = placementOrigin(hoverX, footprint);
        int originY = placementOrigin(hoverY, footprint);
        boolean canPlace = canPlaceManualCitySprite(originX, originY, footprint) || forcePlaceMode;
        Color overlay = canPlace ? new Color(50, 200, 60, 80) : new Color(200, 50, 50, 90);

        // highlight footprint tiles
        for (int dx = 0; dx < footprint; dx++) {
            for (int dy = 0; dy < footprint; dy++) {
                int tx = originX + dx;
                int ty = originY + dy;
                if (!map.isInBounds(tx, ty)) continue;
                Point c = isoToScreen(tx, ty);
                int lift = getTileLift(map.getTile(tx, ty));
                int topY = c.y - lift;
                Polygon d = diamondAt(c.x, topY, isoHalfW, isoHalfH);
                g.setColor(overlay);
                g.fillPolygon(d);
            }
        }

        // draw sprite at 30% opacity anchored on bottom-right tile of footprint
        int anchorTileX = originX + Math.max(1, footprint) - 1;
        int anchorTileY = originY + Math.max(1, footprint) - 1;
        if (!map.isInBounds(anchorTileX, anchorTileY)) return;
        Point mc = isoToScreen(anchorTileX, anchorTileY);
        int mtTopY = mc.y - getTileLift(map.getTile(anchorTileX, anchorTileY));

        java.awt.Composite old = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.3f));
        drawTileSprite(g, previewSpriteFrame, mc.x, mtTopY, 0);
        g.setComposite(old);
    }

    /**
     * Visualize the drag-build road path during a left-click drag in BUILD_ROAD
     * mode. Tiles already containing roads/cities/industries are tinted differently
     * so the player sees which tiles will actually be built vs skipped.
     */
    private void drawRoadDragPreview(Graphics2D g) {
        if (!dragBuildActive) return;
        if (dragBuildStartTileX < 0 || dragBuildEndTileX < 0) return;
        java.util.List<int[]> path = computeRoadPath(
                dragBuildStartTileX, dragBuildStartTileY,
                dragBuildEndTileX,   dragBuildEndTileY);
        if (path.isEmpty()) return;

        java.awt.Composite oldC = g.getComposite();
        for (int[] xy : path) {
            int tx = xy[0], ty = xy[1];
            if (!map.isInBounds(tx, ty)) continue;
            Tile t = map.getTile(tx, ty);
            Color fill;
            TileType type = t.getType();
            if (type == TileType.EMPTY)            fill = new Color(80, 220, 100, 110);   // buildable
            else if (type == TileType.FOREST)      fill = new Color(255, 180, 40, 130);   // extra cost
            else if (type == TileType.ROAD)        fill = new Color(120, 160, 220, 90);   // already road
            else                                   fill = new Color(220, 60, 60, 130);    // blocked
            Point c = isoToScreen(tx, ty);
            int lift = getTileLift(t);
            Polygon diamond = diamondAt(c.x, c.y - lift, isoHalfW, isoHalfH);
            g.setColor(fill);
            g.fillPolygon(diamond);
            g.setColor(new Color(255, 255, 255, 80));
            g.drawPolygon(diamond);
        }
        g.setComposite(oldC);
    }

    /** L-shape path between two tiles (horizontal first, then vertical). Public so
     *  callers can iterate the same tile set used in the preview. */
    public java.util.List<int[]> computeRoadPath(int x1, int y1, int x2, int y2) {
        java.util.List<int[]> path = new java.util.ArrayList<>();
        if (!map.isInBounds(x1, y1) || !map.isInBounds(x2, y2)) return path;
        int cx = x1, cy = y1;
        while (cx != x2) {
            path.add(new int[] { cx, cy });
            cx += (x2 > cx) ? 1 : -1;
        }
        while (cy != y2) {
            path.add(new int[] { cx, cy });
            cy += (y2 > cy) ? 1 : -1;
        }
        path.add(new int[] { cx, cy });
        return path;
    }

    private void drawSelection(Graphics2D g) {
        if (selX < 0 || selY < 0) return;
        if (selX >= map.getWidth() || selY >= map.getHeight()) return;
        Tile tile = map.getTile(selX, selY);
        int lift = getTileLift(tile);
        Point center = isoToScreen(selX, selY);
        int topY = center.y - lift;
        Polygon top = diamondAt(center.x, topY, isoHalfW, isoHalfH);
        // glow
        g.setColor(new Color(255, 230, 120, 70));
        g.fillPolygon(top);
        // outline
        g.setColor(new Color(255, 240, 160, 220));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolygon(top);
        g.setStroke(new BasicStroke(1f));
    }

    /**
     * Draws animated overlays on top of cached industry tile bodies — smoke puffs,
     * furnace glow flicker, saw blade spin, steam rises. Only iterates over actually
     * visible industry tiles for efficiency.
     */
    private void drawIndustryAnimations(Graphics2D g) {
        TileBounds bounds = computeVisibleBounds();
        if (bounds.minX > bounds.maxX || bounds.minY > bounds.maxY) return;
        for (int y = bounds.minY; y <= bounds.maxY; y++) {
            for (int x = bounds.minX; x <= bounds.maxX; x++) {
                Tile tile = map.getTile(x, y);
                if (tile.getType() != TileType.INDUSTRY) continue;
                Point center = isoToScreen(x, y);
                int topY = center.y - getTileLift(tile);
                drawIndustryAnimation(g, x, y, center.x, topY, tile.getIndustryType());
            }
        }
    }

    private void drawTile(Graphics2D g, int x, int y) {
        Tile tile = map.getTile(x, y);
        TileType t = tile.getType();
        int lift = getTileLift(tile);
        Point center = isoToScreen(x, y);
        int topY = center.y - lift;

        // Soil cliff under the two south-facing map borders so the island
        // reads as a landmass instead of a floating diamond.
        if (x == map.getWidth() - 1 || y == map.getHeight() - 1) {
            drawMapEdgeSkirt(g, x, y, center.x, center.y);
        }

        // Handle different tile types, but treat non-driveable city tiles specially so sprites can fully cover them
        if (t == TileType.ROAD) {
            drawIsoTileBase(g, center.x, center.y, lift, ROAD_BASE);
            drawRoadTile(g, x, y, center.x, topY, ROAD, ROAD_LINE);
            return;
        }

        if (t == TileType.CITY) {
            if (tile.isCityDriveable()) {
                drawIsoTileBase(g, center.x, center.y, lift, CITY_BASE);
                drawCityRoadTile(g, x, y, center.x, topY);
                return;
            } else {
                long key = (((long) x) << 32) | (y & 0xffffffffL);
                com.group12.miata.persistence.CityPlacement manual = manualCityPlacements.get(key);
                if (manual != null) {
                    SpriteFrame resolved = resolvePlacedSprite(manual);
                    if (resolved != null) {
                        int anchorTileX = manual.x() + Math.max(1, manual.footprint()) - 1;
                        int anchorTileY = manual.y() + Math.max(1, manual.footprint()) - 1;
                        Point mc = isoToScreen(anchorTileX, anchorTileY);
                        int mtTopY = mc.y - getTileLift(map.getTile(anchorTileX, anchorTileY));
                        drawTileSprite(g, resolved, mc.x, mtTopY, 0);
                        markCoveredFootprint(manual);
                    }
                    return;
                }

                boolean covered = coveredCityTiles.contains(key);
                if (covered) return;

                // City block: sidewalk base, then an OpenGFX house sprite when
                // available (mixed with procedural buildings for skyline variety).
                drawIsoTileBase(g, center.x, center.y, lift, CITY_SIDEWALK);
                int blockHash = tileHash(x, y);
                SpriteFrame house = citySprites.isEmpty() || Math.floorMod(blockHash >> 6, 4) == 0
                        ? null
                        : pickTileSprite(citySprites, x, y);
                if (house != null) {
                    drawTileSprite(g, house, center.x, topY, 0);
                } else {
                    drawProceduralCityBlock(g, x, y, center.x, topY);
                }
                return;
            }
        }

        // Industry / Forest / default (grass)
        if (t == TileType.INDUSTRY) {
            drawIsoTileBase(g, center.x, center.y, lift, EMPTY_DK);
            drawIndustryBuilding(g, x, y, center.x, topY);
            return;
        }

        if (t == TileType.FOREST) {
            // Grass base, then tree sprite (or procedural cluster)
            Color base = pickGrassBase(x, y);
            drawIsoTileBase(g, center.x, center.y, lift, shade(base, 0.92));
            SpriteFrame sprite = pickTileSprite(forestSprites, x, y);
            if (sprite != null) {
                drawTileSprite(g, sprite, center.x, topY, 0);
            } else {
                drawTreeCluster(g, center.x, topY, x, y);
            }
            return;
        }

        // EMPTY -> grass
        Color base = pickGrassBase(x, y);
        drawIsoTileBase(g, center.x, center.y, lift, base);
        drawGrassDetails(g, center.x, topY, x, y);
    }

    private int tileHash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }

    private Color pickGrassBase(int x, int y) {
        int h = tileHash(x, y);
        int pick = Math.floorMod(h, 7);
        Color base;
        if (pick == 0) base = EMPTY_DK;
        else if (pick < 4) base = EMPTY;
        else base = EMPTY_ALT;

        // Low-frequency regional tint (8x8 tile patches) so the plains read as
        // rolling meadows instead of uniform per-tile noise.
        int region = tileHash(x >> 3, y >> 3);
        int regionPick = Math.floorMod(region, 6);
        if (regionPick == 0) return shade(base, 1.06);      // sunlit meadow
        if (regionPick == 1) return shade(base, 0.93);      // damp lowland
        return base;
    }

    private void drawGrassDetails(Graphics2D g, int cx, int topY, int x, int y) {
        int h = tileHash(x, y);
        int kind = Math.floorMod(h, 14);
        int baseY = topY + isoHalfH;

        if (kind < 3) {
            // grass tuft
            int gx = cx + (Math.floorMod(h >> 3, isoTileWidth) - isoHalfW) / 2;
            int gy = baseY + (Math.floorMod(h >> 7, 6) - 3);
            g.setColor(GRASS_TUFT);
            g.fillRect(gx - 1, gy - 1, 1, 2);
            g.fillRect(gx + 1, gy - 1, 1, 2);
            g.fillRect(gx, gy - 2, 1, 3);
        } else if (kind == 3) {
            // small yellow flower
            int gx = cx + (Math.floorMod(h >> 5, isoHalfW)) - isoHalfW / 2;
            int gy = baseY + Math.floorMod(h >> 9, 4) - 2;
            g.setColor(GRASS_FLOWER_A);
            g.fillRect(gx, gy, 2, 2);
            g.setColor(GRASS_TUFT);
            g.fillRect(gx, gy + 2, 1, 1);
        } else if (kind == 4) {
            // small pink flower cluster
            int gx = cx + (Math.floorMod(h >> 5, isoHalfW)) - isoHalfW / 2;
            int gy = baseY + Math.floorMod(h >> 9, 4) - 2;
            g.setColor(GRASS_FLOWER_B);
            g.fillRect(gx, gy, 1, 1);
            g.fillRect(gx + 1, gy + 1, 1, 1);
            g.fillRect(gx - 1, gy + 1, 1, 1);
        } else if (kind == 5) {
            // small stone
            int gx = cx + Math.floorMod(h >> 11, isoHalfW) - isoHalfW / 2;
            int gy = baseY + Math.floorMod(h >> 13, 4) - 2;
            g.setColor(GRASS_STONE);
            g.fillOval(gx - 1, gy - 1, 3, 2);
            g.setColor(shade(GRASS_STONE, 0.7));
            g.fillRect(gx, gy + 1, 2, 1);
        }
    }

    // Earth tones for the map-edge cliff faces.
    private static final Color CLIFF_SOIL = new Color(124, 92, 60);
    private static final Color CLIFF_DARK = new Color(94, 68, 44);
    private static final int CLIFF_DEPTH = 12;

    /** Draws the soil faces hanging below a border tile (south-west and/or south-east). */
    private void drawMapEdgeSkirt(Graphics2D g, int x, int y, int cx, int cy) {
        int bottomY = cy + isoHalfH;
        int h = tileHash(x, y);
        // Slight per-tile tint so the cliff looks like layered earth, not a flat band.
        double tint = 0.94 + Math.floorMod(h, 5) * 0.03;

        if (y == map.getHeight() - 1) { // south-west face
            Polygon face = new Polygon(
                    new int[] { cx - isoHalfW, cx, cx, cx - isoHalfW },
                    new int[] { cy, bottomY, bottomY + CLIFF_DEPTH, cy + CLIFF_DEPTH },
                    4);
            g.setColor(shade(CLIFF_SOIL, tint));
            g.fillPolygon(face);
            g.setColor(shade(CLIFF_DARK, tint));
            g.fillRect(cx - isoHalfW, cy + CLIFF_DEPTH - 3, 1, 3); // tiny crack detail
            g.drawLine(cx - isoHalfW, cy + CLIFF_DEPTH, cx, bottomY + CLIFF_DEPTH);
        }
        if (x == map.getWidth() - 1) { // south-east face (darker: away from light)
            Polygon face = new Polygon(
                    new int[] { cx, cx + isoHalfW, cx + isoHalfW, cx },
                    new int[] { bottomY, cy, cy + CLIFF_DEPTH, bottomY + CLIFF_DEPTH },
                    4);
            g.setColor(shade(CLIFF_DARK, tint * 0.92));
            g.fillPolygon(face);
            g.setColor(shade(CLIFF_DARK, 0.75));
            g.drawLine(cx, bottomY + CLIFF_DEPTH, cx + isoHalfW, cy + CLIFF_DEPTH);
        }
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
            g.setColor(shade(topColor, 0.78));
            g.fillPolygon(left);
            g.setColor(shade(topColor, 0.6));
            g.fillPolygon(right);
        }

        Polygon top = diamondAt(cx, topY, isoHalfW, isoHalfH);
        g.setColor(topColor);
        g.fillPolygon(top);
    }

    private void drawRoadTile(Graphics2D g, int x, int y, int cx, int cy, Color roadColor, Color lineColor) {
        boolean north = isRoadConnection(x, y - 1);
        boolean south = isRoadConnection(x, y + 1);
        boolean west = isRoadConnection(x - 1, y);
        boolean east = isRoadConnection(x + 1, y);

        Polygon top = diamondAt(cx, cy, isoHalfW, isoHalfH);
        g.setColor(shade(roadColor, 1.08));
        g.fillPolygon(top);

        int inset = Math.max(2, isoHalfW / 5);
        int roadHalfW = Math.max(4, isoHalfW - inset);
        int roadHalfH = Math.max(2, isoHalfH - inset / 2);

        Polygon road = diamondAt(cx, cy, roadHalfW, roadHalfH);
        g.setColor(roadColor);
        g.fillPolygon(road);

        if (!(north || south || west || east)) {
            g.setColor(shade(roadColor, 0.85));
            g.drawPolygon(road);
            g.setColor(GRID);
            g.drawPolygon(top);
            return;
        }

        // Asphalt connectors: thick band toward each connected neighbor
        int bandW = Math.max(5, roadHalfH * 2);
        java.awt.Stroke oldStroke = g.getStroke();
        g.setStroke(new BasicStroke(bandW, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.setColor(roadColor);
        if (north) drawRoadBand(g, cx, cy, x, y - 1);
        if (south) drawRoadBand(g, cx, cy, x, y + 1);
        if (west)  drawRoadBand(g, cx, cy, x - 1, y);
        if (east)  drawRoadBand(g, cx, cy, x + 1, y);

        // Light curb edges along connectors
        int edgeW = Math.max(1, bandW / 4);
        g.setStroke(new BasicStroke(Math.max(1, bandW + 2), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        java.awt.Composite oldComp = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.35f));
        g.setColor(shade(roadColor, 0.75));
        if (north) drawRoadBand(g, cx, cy, x, y - 1);
        if (south) drawRoadBand(g, cx, cy, x, y + 1);
        if (west)  drawRoadBand(g, cx, cy, x - 1, y);
        if (east)  drawRoadBand(g, cx, cy, x + 1, y);
        g.setComposite(oldComp);
        // re-fill with road color so edge shading stays subtle
        g.setStroke(new BasicStroke(bandW, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.setColor(roadColor);
        if (north) drawRoadBand(g, cx, cy, x, y - 1);
        if (south) drawRoadBand(g, cx, cy, x, y + 1);
        if (west)  drawRoadBand(g, cx, cy, x - 1, y);
        if (east)  drawRoadBand(g, cx, cy, x + 1, y);

        // Center yellow dashed marking
        float dashLen = Math.max(2f, bandW * 0.55f);
        float dashGap = Math.max(2f, bandW * 0.45f);
        g.setStroke(new BasicStroke(Math.max(1, edgeW), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                10f, new float[] { dashLen, dashGap }, 0f));
        g.setColor(lineColor);
        if (north) drawRoadBand(g, cx, cy, x, y - 1);
        if (south) drawRoadBand(g, cx, cy, x, y + 1);
        if (west)  drawRoadBand(g, cx, cy, x - 1, y);
        if (east)  drawRoadBand(g, cx, cy, x + 1, y);

        g.setStroke(oldStroke);
        g.setColor(GRID);
        g.drawPolygon(top);
    }

    private void drawRoadBand(Graphics2D g, int cx, int cy, int nx, int ny) {
        if (!map.isInBounds(nx, ny)) return;
        Tile nextTile = map.getTile(nx, ny);
        int lift = getTileLift(nextTile);
        Point next = isoToScreen(nx, ny);
        int ncy = next.y - lift;
        int mx = (cx + next.x) / 2;
        int my = (cy + ncy) / 2;
        g.drawLine(cx, cy, mx, my);
    }

    private void drawCityRoadTile(Graphics2D g, int x, int y, int cx, int cy) {
        drawRoadTile(g, x, y, cx, cy, CITY_ROAD, CITY_LINE);
    }

    private void drawProceduralCityBlock(Graphics2D g, int x, int y, int cx, int topY) {
        // baseline tile center
        int baseY = topY + isoHalfH;
        int h = tileHash(x, y);
        int variant = Math.floorMod(h, 5);
        Color wall;
        Color roof;
        switch (Math.floorMod(h >> 4, 3)) {
            case 0 -> { wall = CITY_WALL_A; roof = CITY_ROOF_A; }
            case 1 -> { wall = CITY_WALL_B; roof = CITY_ROOF_B; }
            default -> { wall = CITY_WALL_C; roof = CITY_ROOF_C; }
        }
        int floors = 2 + Math.floorMod(h >> 8, 5); // 2..6
        if (variant == 0) floors = 1 + Math.floorMod(h >> 8, 2); // small house

        int halfW = isoHalfW - 3;
        int halfH = isoHalfH - 1;
        int buildingH = floors * 3 + 2;

        drawBoxBuilding(g, cx, baseY - 1, halfW, halfH, buildingH, wall, roof, h, floors);
    }

    private void drawBoxBuilding(Graphics2D g, int cx, int baseY, int halfW, int halfH,
                                 int buildingH, Color wall, Color roof, int seed, int floors) {
        // Bottom diamond of the building footprint sits at (cx, baseY)
        // Walls rise to topY = baseY - buildingH
        int topY = baseY - buildingH;

        Color wallLeft = shade(wall, 0.78);
        Color wallRight = shade(wall, 0.62);

        // Left wall quad
        Polygon left = new Polygon(
                new int[] { cx - halfW, cx,         cx,                 cx - halfW },
                new int[] { baseY - halfH, baseY,    baseY - buildingH, baseY - buildingH - halfH },
                4);
        g.setColor(wallLeft);
        g.fillPolygon(left);

        // Right wall quad
        Polygon right = new Polygon(
                new int[] { cx,         cx + halfW, cx + halfW,         cx },
                new int[] { baseY,      baseY - halfH, baseY - buildingH - halfH, baseY - buildingH },
                4);
        g.setColor(wallRight);
        g.fillPolygon(right);

        // Wall outlines
        g.setColor(new Color(0, 0, 0, 70));
        g.drawPolygon(left);
        g.drawPolygon(right);

        // Windows: rows = floors, columns ~2 per face
        drawWindowsOnFace(g, true,  cx, baseY, halfW, halfH, buildingH, floors, seed);
        drawWindowsOnFace(g, false, cx, baseY, halfW, halfH, buildingH, floors, seed);

        // Roof diamond
        Polygon roofPoly = diamondAt(cx, topY, halfW, halfH);
        g.setColor(roof);
        g.fillPolygon(roofPoly);
        g.setColor(shade(roof, 0.65));
        g.drawPolygon(roofPoly);
        // Roof highlight
        g.setColor(shade(roof, 1.15));
        g.drawLine(cx - halfW + 1, topY, cx, topY - halfH + 1);
    }

    private void drawWindowsOnFace(Graphics2D g, boolean leftFace, int cx, int baseY,
                                   int halfW, int halfH, int buildingH, int floors, int seed) {
        int cols = 2;
        int floorH = Math.max(2, buildingH / Math.max(1, floors));
        for (int f = 0; f < floors; f++) {
            int yMid = baseY - f * floorH - floorH / 2 - 1;
            for (int c = 0; c < cols; c++) {
                double t = (c + 1) / (double) (cols + 1); // 0..1 along face width
                int dx = leftFace ? (int) Math.round(-halfW * (1 - t)) : (int) Math.round(halfW * t);
                int dyOffset = leftFace ? (int) Math.round(-halfH * (1 - t)) : (int) Math.round(-halfH * t);
                int wx = cx + dx;
                int wy = yMid + dyOffset;
                int bit = (seed >>> (f * 2 + c)) & 1;
                Color winColor = bit == 1 ? CITY_GLASS : new Color(80, 90, 110, 200);
                g.setColor(winColor);
                g.fillRect(wx, wy - 1, 2, 2);
            }
        }
    }

    private void drawIndustryBuilding(Graphics2D g, int x, int y, int cx, int topY) {
        IndustryType type = map.getTile(x, y).getIndustryType();
        switch (type) {
            case IRON_MINE -> drawIronMine(g, x, y, cx, topY);
            case STEEL_MILL -> drawSteelMill(g, x, y, cx, topY);
            case LUMBER_CAMP -> drawLumberCamp(g, x, y, cx, topY);
            case PAPER_MILL -> drawPaperMill(g, x, y, cx, topY);
            default -> drawGenericFactory(g, x, y, cx, topY);
        }
    }

    private void drawGenericFactory(Graphics2D g, int x, int y, int cx, int topY) {
        int baseY = topY + isoHalfH;
        int h = tileHash(x, y);
        int halfW = isoHalfW - 2;
        int halfH = isoHalfH - 1;
        int factoryH = 6 + Math.floorMod(h, 3);
        drawBoxBuilding(g, cx, baseY - 1, halfW, halfH, factoryH, INDUSTRY_WALL, INDUSTRY_ROOF, h, 2);
        drawStackColumn(g, cx - halfW / 2, baseY, factoryH + 6 + Math.floorMod(h >> 6, 4));
    }

    // ----- IRON MINE: rocky mound with mine entrance + ore pile -----
    private void drawIronMine(Graphics2D g, int x, int y, int cx, int topY) {
        int baseY = topY + isoHalfH;
        int halfW = isoHalfW - 2;

        Color rock = new Color(108, 96, 86);
        Color rockDk = new Color(78, 66, 58);
        Color rockHi = new Color(140, 124, 112);
        Color ore = new Color(168, 84, 52);
        Color oreHi = new Color(206, 124, 76);

        int hillH = 9;
        Polygon mound = new Polygon(
                new int[] { cx - halfW + 1, cx - halfW / 2, cx + halfW / 2, cx + halfW - 1, cx + halfW - 2, cx - halfW + 2 },
                new int[] { baseY - 1,      baseY - hillH,   baseY - hillH - 1, baseY - 2, baseY,            baseY },
                6);
        g.setColor(rockDk);
        g.fillPolygon(mound);
        g.setColor(rock);
        Polygon moundInner = new Polygon(
                new int[] { cx - halfW + 3, cx - halfW / 2 + 1, cx + halfW / 2 - 1, cx + halfW - 3 },
                new int[] { baseY - 2,      baseY - hillH + 1,   baseY - hillH, baseY - 2 },
                4);
        g.fillPolygon(moundInner);

        g.setColor(rockHi);
        g.fillOval(cx - 4, baseY - hillH - 1, 3, 2);
        g.fillOval(cx + 1, baseY - hillH + 1, 3, 2);
        g.setColor(rockDk);
        g.drawLine(cx - 2, baseY - hillH + 2, cx + 3, baseY - hillH + 1);

        int doorW = 6;
        int doorH = 5;
        int dx = cx - 3;
        int dy = baseY - doorH - 1;
        g.setColor(new Color(20, 14, 10));
        g.fillRect(dx, dy + 1, doorW, doorH - 1);
        g.fillArc(dx, dy, doorW, doorH, 0, 180);
        Color wood = new Color(110, 72, 40);
        g.setColor(wood);
        g.fillRect(dx - 1, dy + 1, 1, doorH);
        g.fillRect(dx + doorW, dy + 1, 1, doorH);
        g.fillRect(dx - 1, dy, doorW + 2, 1);

        int oxC = cx + halfW - 4;
        int oy = baseY - 2;
        g.setColor(shade(ore, 0.7));
        g.fillOval(oxC - 3, oy - 2, 6, 3);
        g.setColor(ore);
        g.fillOval(oxC - 2, oy - 3, 4, 3);
        g.setColor(oreHi);
        g.fillRect(oxC - 1, oy - 3, 1, 1);
        g.fillRect(oxC + 1, oy - 2, 1, 1);

        g.setColor(new Color(60, 50, 42));
        g.drawLine(dx, baseY - 1, dx - 4, baseY + 1);
        g.drawLine(dx + doorW - 1, baseY - 1, dx + doorW + 3, baseY + 1);
    }

    private void drawIronMineAnim(Graphics2D g, int x, int y, int cx, int topY) {
        int baseY = topY + isoHalfH;
        int h = tileHash(x, y);
        int doorW = 6;
        int doorH = 5;
        int dx = cx - 3;
        int dy = baseY - doorH - 1;
        if (((h ^ (int)(animFrame >> 4)) & 0x3) == 0) {
            java.awt.Composite old = g.getComposite();
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.35f));
            g.setColor(new Color(180, 160, 140));
            int puff = (int) (animFrame % 12);
            g.fillOval(dx + 2 - puff / 4, dy - 1 - puff / 3, 4, 3);
            g.setComposite(old);
        }
    }

    // ----- STEEL MILL: red-brick industrial complex with twin smokestacks + furnace glow -----
    private void drawSteelMill(Graphics2D g, int x, int y, int cx, int topY) {
        int baseY = topY + isoHalfH;
        int h = tileHash(x, y);
        int halfW = isoHalfW - 2;
        int halfH = isoHalfH - 1;

        Color brick = new Color(146, 70, 56);
        Color brickRoof = new Color(74, 58, 56);
        int buildingH = 10;

        drawBoxBuilding(g, cx, baseY - 1, halfW, halfH, buildingH, brick, brickRoof, h, 2);

        // Static black furnace cavity (glow drawn in anim pass)
        int gx = cx - halfW / 2;
        int gy = baseY - 4;
        g.setColor(new Color(20, 8, 6));
        g.fillRect(gx - 2, gy, 5, 3);

        // Static smokestack columns (smoke drawn in anim pass)
        int stack1X = cx - halfW / 2 - 1;
        int stack2X = cx + halfW / 3;
        drawStackColumn(g, stack1X, baseY, buildingH + 9);
        drawStackColumn(g, stack2X, baseY, buildingH + 12);

        // brick texture lines
        g.setColor(shade(brick, 0.7));
        for (int row = 0; row < 3; row++) {
            int rowY = baseY - 3 - row * 3;
            g.drawLine(cx - halfW + 2, rowY, cx, rowY + halfH - 1);
        }
    }

    private void drawSteelMillAnim(Graphics2D g, int x, int y, int cx, int topY) {
        int baseY = topY + isoHalfH;
        int h = tileHash(x, y);
        int halfW = isoHalfW - 2;
        int buildingH = 10;

        // Animated furnace flicker
        int gx = cx - halfW / 2;
        int gy = baseY - 4;
        java.awt.Composite oldC = g.getComposite();
        double flicker = 0.55 + 0.35 * Math.sin(animFrame * 0.18);
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) flicker));
        g.setColor(new Color(255, 140, 40));
        g.fillRect(gx - 1, gy + 1, 3, 2);
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.45f));
        g.setColor(new Color(255, 200, 80));
        g.fillOval(gx - 3, gy - 1, 7, 5);
        g.setComposite(oldC);

        // Animated smoke from both stacks
        int stack1X = cx - halfW / 2 - 1;
        int stack2X = cx + halfW / 3;
        drawStackSmoke(g, stack1X, baseY - (buildingH + 9), new Color(70, 70, 76, 200), h);
        drawStackSmoke(g, stack2X, baseY - (buildingH + 12), new Color(80, 80, 86, 200), h ^ 0xA5A5);
    }

    // ----- LUMBER CAMP: log cabin sawmill with log pile and saw blade -----
    private void drawLumberCamp(Graphics2D g, int x, int y, int cx, int topY) {
        int baseY = topY + isoHalfH;
        int h = tileHash(x, y);
        int halfW = isoHalfW - 2;
        int halfH = isoHalfH - 1;

        Color logBrown = new Color(132, 88, 52);
        Color logShadow = new Color(86, 54, 32);
        Color logHi = new Color(170, 124, 80);
        Color roof = new Color(74, 102, 64);
        int buildingH = 8;

        drawBoxBuilding(g, cx, baseY - 1, halfW, halfH, buildingH, logBrown, roof, h, 2);
        g.setColor(logShadow);
        for (int row = 0; row < 3; row++) {
            int rowY = baseY - 2 - row * 3;
            g.drawLine(cx - halfW + 1, rowY, cx - 1, rowY + halfH - 1);
            g.drawLine(cx + 1, rowY + halfH - 1, cx + halfW - 1, rowY);
        }
        g.setColor(logHi);
        g.drawLine(cx - halfW + 2, baseY - buildingH + 1, cx - 1, baseY - buildingH + halfH);

        int lx = cx + halfW / 2 - 2;
        int ly = baseY - 2;
        g.setColor(logBrown);
        for (int i = 0; i < 3; i++) g.fillOval(lx + i * 2, ly, 3, 2);
        g.setColor(logShadow);
        for (int i = 0; i < 3; i++) g.drawOval(lx + i * 2, ly, 3, 2);
        g.setColor(logBrown);
        g.fillOval(lx + 1, ly - 2, 3, 2);
        g.fillOval(lx + 3, ly - 2, 3, 2);
        g.setColor(logShadow);
        g.drawOval(lx + 1, ly - 2, 3, 2);
        g.drawOval(lx + 3, ly - 2, 3, 2);

        // Static saw blade disc (teeth drawn in anim pass)
        int sx = cx - halfW / 2 + 1;
        int sy = baseY - buildingH / 2 - 2;
        int sr = 3;
        g.setColor(new Color(200, 200, 210));
        g.fillOval(sx - sr, sy - sr, sr * 2, sr * 2);
        g.setColor(new Color(120, 120, 130));
        g.drawOval(sx - sr, sy - sr, sr * 2, sr * 2);
        g.setColor(new Color(60, 60, 70));
        g.fillRect(sx, sy, 1, 1);
    }

    private void drawLumberCampAnim(Graphics2D g, int x, int y, int cx, int topY) {
        int baseY = topY + isoHalfH;
        int halfW = isoHalfW - 2;
        int buildingH = 8;
        int sx = cx - halfW / 2 + 1;
        int sy = baseY - buildingH / 2 - 2;
        int sr = 3;
        double ang = animFrame * 0.25;
        g.setColor(new Color(80, 80, 90));
        for (int t = 0; t < 4; t++) {
            double a = ang + t * Math.PI / 2;
            int tx = (int) Math.round(sx + Math.cos(a) * sr);
            int ty = (int) Math.round(sy + Math.sin(a) * sr);
            g.fillRect(tx, ty, 1, 1);
        }
    }

    // ----- PAPER MILL: white industrial building with water tank + steam -----
    private void drawPaperMill(Graphics2D g, int x, int y, int cx, int topY) {
        int baseY = topY + isoHalfH;
        int h = tileHash(x, y);
        int halfW = isoHalfW - 2;
        int halfH = isoHalfH - 1;

        Color wall = new Color(230, 226, 216);
        Color trim = new Color(186, 180, 168);
        Color roof = new Color(96, 110, 124);
        Color water = new Color(96, 142, 184);
        int buildingH = 9;

        drawBoxBuilding(g, cx, baseY - 1, halfW, halfH, buildingH, wall, roof, h, 2);

        g.setColor(trim);
        for (int i = 0; i < 3; i++) {
            int xCol = cx - halfW + 3 + i * 3;
            int topYY = baseY - buildingH + (int) ((cx - xCol) * halfH / (double) halfW);
            g.drawLine(xCol, topYY + 2, xCol, baseY - 3);
        }

        int tankX = cx + halfW / 2;
        int tankBase = baseY - 1;
        int tankR = 3;
        int tankH = 6;
        g.setColor(shade(water, 0.75));
        g.fillRect(tankX - tankR, tankBase - tankH, tankR * 2, tankH);
        g.setColor(water);
        g.fillRect(tankX - tankR + 1, tankBase - tankH, tankR * 2 - 1, tankH);
        g.setColor(shade(water, 1.15));
        g.fillOval(tankX - tankR, tankBase - tankH - 1, tankR * 2, 3);
        g.setColor(shade(water, 0.5));
        g.drawLine(tankX - tankR, tankBase - tankH + 2, tankX + tankR - 1, tankBase - tankH + 2);
        g.setColor(new Color(240, 240, 240));
        g.fillRect(tankX - 1, tankBase - tankH / 2 - 1, 2, 2);

        // Static steam chimney column (puffs drawn in anim pass)
        int stackX = cx - halfW / 2 - 1;
        drawStackColumn(g, stackX, baseY, buildingH + 7);
    }

    private void drawPaperMillAnim(Graphics2D g, int x, int y, int cx, int topY) {
        int baseY = topY + isoHalfH;
        int h = tileHash(x, y);
        int halfW = isoHalfW - 2;
        int buildingH = 9;
        int stackX = cx - halfW / 2 - 1;
        int stackTopY = baseY - (buildingH + 7);

        // White stack smoke
        drawStackSmoke(g, stackX, stackTopY, new Color(220, 230, 235, 220), h);

        // Rising steam puffs (white, slower, lighter than smoke)
        int puffPhase = (int) (animFrame % 24);
        java.awt.Composite oldC = g.getComposite();
        for (int p = 0; p < 3; p++) {
            int rise = (puffPhase + p * 8) % 24;
            float alpha = Math.max(0f, 0.5f - rise / 48f);
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
            g.setColor(new Color(240, 246, 250));
            int psize = 4 + rise / 6;
            g.fillOval(stackX - 1, baseY - buildingH - 8 - rise, psize, psize);
        }
        g.setComposite(oldC);
    }

    /** Draws only the static column of a smokestack (no smoke puffs). */
    private void drawStackColumn(Graphics2D g, int stackX, int baseY, int stackH) {
        int stackW = Math.max(2, isoHalfW / 5);
        int stackTopY = baseY - stackH;
        g.setColor(INDUSTRY_STACK);
        g.fillRect(stackX, stackTopY, stackW, stackH);
        g.setColor(shade(INDUSTRY_STACK, 0.55));
        g.fillRect(stackX, stackTopY, 1, stackH);
        g.setColor(new Color(240, 80, 60));
        g.fillRect(stackX, stackTopY + 1, stackW, 1);
    }

    /** Draws only the drifting animated puffs above a smokestack. */
    private void drawStackSmoke(Graphics2D g, int stackX, int stackTopY, Color smokeColor, int seed) {
        int stackW = Math.max(2, isoHalfW / 5);
        int sx = stackX + stackW / 2;
        int phase = (int) ((animFrame + (seed & 0xff)) % 30);
        java.awt.Composite oldC = g.getComposite();
        for (int p = 0; p < 3; p++) {
            int rise = (phase + p * 10) % 30;
            float alpha = Math.max(0f, 0.65f - rise / 50f);
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
            g.setColor(smokeColor);
            int psize = 4 + rise / 5;
            int drift = rise / 6;
            g.fillOval(sx - psize / 2 - drift, stackTopY - 2 - rise, psize, psize);
        }
        g.setComposite(oldC);
    }

    private void drawIndustryAnimation(Graphics2D g, int x, int y, int cx, int topY, IndustryType type) {
        switch (type) {
            case IRON_MINE -> drawIronMineAnim(g, x, y, cx, topY);
            case STEEL_MILL -> drawSteelMillAnim(g, x, y, cx, topY);
            case LUMBER_CAMP -> drawLumberCampAnim(g, x, y, cx, topY);
            case PAPER_MILL -> drawPaperMillAnim(g, x, y, cx, topY);
            default -> { /* generic factory has no animation */ }
        }
    }

    private void drawTreeCluster(Graphics2D g, int cx, int topY, int x, int y) {
        int baseY = topY + isoHalfH;
        int h = tileHash(x, y);
        int kind = Math.floorMod(h, 3);
        int[][] positions = {
                { -4,  0 },
                {  3, -2 },
                {  0,  2 },
        };
        for (int i = 0; i < positions.length; i++) {
            int px = cx + positions[i][0];
            int py = baseY + positions[i][1];
            int variant = (h >> (i * 3)) & 0x3;
            if (i > 0 && variant == 0) continue; // leave space sometimes
            if (kind == 0) drawConiferTree(g, px, py, variant);
            else if (kind == 1) drawLeafyTree(g, px, py, variant);
            else if (i == 0) drawLeafyTree(g, px, py, variant); else drawConiferTree(g, px, py, variant);
        }
    }

    private void drawLeafyTree(Graphics2D g, int cx, int baseY, int variant) {
        int trunkH = 3 + (variant & 1);
        int trunkW = 1;
        int crownR = 4 + ((variant >> 1) & 1);
        // shadow
        g.setColor(new Color(0, 0, 0, 60));
        g.fillOval(cx - crownR + 1, baseY - 1, crownR * 2 - 2, 3);
        // trunk
        g.setColor(TREE_TRUNK);
        g.fillRect(cx, baseY - trunkH - 1, trunkW, trunkH);
        // canopy
        g.setColor(TREE_DARK);
        g.fillOval(cx - crownR, baseY - trunkH - crownR * 2, crownR * 2, crownR * 2);
        g.setColor(TREE_MID);
        g.fillOval(cx - crownR + 1, baseY - trunkH - crownR * 2 + 1, crownR * 2 - 2, crownR * 2 - 2);
        g.setColor(TREE_LITE);
        g.fillOval(cx - crownR + 1, baseY - trunkH - crownR * 2 + 1, crownR, crownR);
    }

    private void drawConiferTree(Graphics2D g, int cx, int baseY, int variant) {
        int height = 8 + (variant & 1) * 2;
        int width = 5 + ((variant >> 1) & 1);
        // shadow
        g.setColor(new Color(0, 0, 0, 60));
        g.fillOval(cx - width / 2, baseY - 1, width, 3);
        // trunk
        g.setColor(TREE_TRUNK);
        g.fillRect(cx - 1, baseY - 2, 1, 2);
        // triangle layers
        int topY = baseY - height;
        Polygon p1 = new Polygon(new int[] { cx, cx - width / 2, cx + width / 2 + 1 },
                                  new int[] { topY, baseY - 2, baseY - 2 }, 3);
        g.setColor(TREE_DARK);
        g.fillPolygon(p1);
        // highlight
        g.setColor(TREE_MID);
        g.drawLine(cx, topY + 1, cx, baseY - 3);
        g.setColor(TREE_LITE);
        g.drawLine(cx - 1, topY + 2, cx - width / 2 + 1, baseY - 3);
    }

    private boolean isRoadConnection(int x, int y) {
        if (!map.isInBounds(x, y)) return false;
        TileType type = map.getTile(x, y).getType();
        if (type == TileType.ROAD) return true;
        if (type == TileType.CITY) return map.getTile(x, y).isCityDriveable();
        return type == TileType.INDUSTRY;
    }

    private void loadOpenGfxSprites() {
        citySprites.clear();
        // If a local custom sprites folder exists, load those images and use them exclusively.
        File customDir = new File(CUSTOM_CITY_SPRITES_DIR);
        if (customDir.exists() && customDir.isDirectory()) {
            GameLog.log("Loading custom city sprites from folder: " + customDir.getPath());
            File[] files = customDir.listFiles();
                if (files != null) {
                for (File f : files) {
                    String name = f.getName().toLowerCase();
                    if (!(name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"))) continue;
                    try {
                        BufferedImage raw = ImageIO.read(f);
                        if (raw == null) continue;
                        BufferedImage converted = trimDarkTopBorder(convertImageBackgroundToAlpha(raw));
                        BufferedImage normalized = normalizeSprite(converted, isoTileWidth * 2, isoTileHeight * 6);
                        SpriteFrame frame = buildSpriteFrame(normalized, f.getName());
                        if (frame != null) citySprites.add(frame);
                    } catch (IOException e) {
                        GameLog.log("Failed to load custom sprite: " + f.getPath() + " (" + e.getMessage() + ")");
                    }
                }
            }
            GameLog.log("Custom city sprites loaded: " + citySprites.size());
            if (!citySprites.isEmpty()) {
                return;
            }
            // fallthrough to OpenGFX loading if none loaded
        }
        // Check for sprites placed under src/main/resources/City Sprites
        File resSprites = new File("src/main/resources/City Sprites");
        if (resSprites.exists() && resSprites.isDirectory()) {
            GameLog.log("Loading custom city sprites from resources folder: " + resSprites.getPath());
            File[] files = resSprites.listFiles();
            if (files != null) {
                for (File f : files) {
                    String name = f.getName().toLowerCase();
                    if (!(name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"))) continue;
                    try {
                        BufferedImage raw = ImageIO.read(f);
                        if (raw == null) continue;
                        BufferedImage converted = trimDarkTopBorder(convertImageBackgroundToAlpha(raw));
                        BufferedImage normalized = normalizeSprite(converted, isoTileWidth * 2, isoTileHeight * 6);
                        SpriteFrame frame = buildSpriteFrame(normalized, f.getName());
                        if (frame != null) citySprites.add(frame);
                    } catch (IOException e) {
                        GameLog.log("Failed to load resource sprite: " + f.getPath() + " (" + e.getMessage() + ")");
                    }
                }
            }
            GameLog.log("Resource city sprites loaded: " + citySprites.size());
            if (!citySprites.isEmpty()) {
                return;
            }
        }
        GameLog.log("Loading OpenGFX city sprite sheets...");
        addHouseSpritesFromSheet(OPENGFX_HOUSES_ROOT + "/base-1497.png");
        addHouseSpritesFromSheet(OPENGFX_HOUSES_ROOT + "/base-1498.png");
        addHouseSpritesFromSheet(OPENGFX_HOUSES_ROOT + "/base-1500.png");

        forestSprites.clear();
        addForestSpritesFromSheet(OPENGFX_TREES_ROOT + "/tree_wide_01_leaf.png");
        addForestSpritesFromSheet(OPENGFX_TREES_ROOT + "/tree_wide_03_conifer.png");
        addForestSpritesFromSheet(OPENGFX_TREES_ROOT + "/tree_wide_07_leaf.png");
        GameLog.log("City sprites loaded: " + citySprites.size() + ", forest sprites: " + forestSprites.size());
    }

    private void addCitySpritesFromSheet(String resourcePath, boolean lastOnly) {
        BufferedImage sheet = loadSprite(resourcePath);
        if (sheet == null) {
            return;
        }

        GameLog.log("Splitting sheet: " + resourcePath + " (" + sheet.getWidth() + "x" + sheet.getHeight() + ")");

        List<BufferedImage> sprites = splitSpriteSheet(sheet);
        if (lastOnly) {
            BufferedImage chosen = pickTallestSprite(sprites);
            sprites = chosen == null ? List.of() : List.of(chosen);
        }
        int idx = 0;
        for (BufferedImage sprite : sprites) {
            int minHeight = isoTileHeight * 4;
            if (sprite.getWidth() < 8 || sprite.getHeight() < minHeight) {
                continue;
            }
            if (!isCompleteBuildingSprite(sprite)) {
                continue;
            }
            BufferedImage normalized = normalizeSprite(sprite, isoTileWidth * 2, isoTileHeight * 6);
            SpriteFrame frame = buildSpriteFrame(normalized, resourcePath + "#" + idx);
            if (frame != null) {
                citySprites.add(frame);
            }
            idx++;
        }
        GameLog.log("-> after sheet " + resourcePath + " citySprites=" + citySprites.size());
    }

    /**
     * Loads small OpenGFX house sprites (one TTD tile each). Unlike the office
     * sheets these are short buildings, so the tall-sprite filters don't apply;
     * we just skip tiny fragments (sheet page-number glyphs) and scale each
     * house down to our 32px tile width.
     */
    private void addHouseSpritesFromSheet(String resourcePath) {
        BufferedImage sheet = loadSprite(resourcePath);
        if (sheet == null) {
            return;
        }

        List<BufferedImage> sprites = splitSpriteSheet(sheet);
        int idx = 0;
        for (BufferedImage sprite : sprites) {
            if (sprite.getWidth() < 24 || sprite.getHeight() < 16) {
                continue; // fragment or page-number label, not a house
            }
            BufferedImage normalized = normalizeSprite(sprite, isoTileWidth, isoTileHeight * 5);
            SpriteFrame frame = buildSpriteFrame(normalized, resourcePath + "#" + idx);
            if (frame != null) {
                citySprites.add(frame);
            }
            idx++;
        }
        GameLog.log("-> after house sheet " + resourcePath + " citySprites=" + citySprites.size());
    }

    private BufferedImage pickTallestSprite(List<BufferedImage> sprites) {
        BufferedImage best = null;
        int bestHeight = -1;
        int bestOpaque = -1;
        for (BufferedImage sprite : sprites) {
            if (sprite == null) {
                continue;
            }
            int height = sprite.getHeight();
            int opaque = countOpaquePixels(sprite);
            if (height > bestHeight || (height == bestHeight && opaque > bestOpaque)) {
                best = sprite;
                bestHeight = height;
                bestOpaque = opaque;
            }
        }
        return best;
    }

    private boolean isCompleteBuildingSprite(BufferedImage sprite) {
        int w = sprite.getWidth();
        int h = sprite.getHeight();
        if (w <= 0 || h <= 0) {
            return false;
        }

        int opaque = 0;
        int upperOpaque = 0;
        int midY = h / 2;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = (sprite.getRGB(x, y) >>> 24) & 0xFF;
                if (alpha == 0) {
                    continue;
                }
                opaque++;
                if (y < midY) {
                    upperOpaque++;
                }
            }
        }

        if (opaque == 0) {
            return false;
        }

        double fillRatio = opaque / (double) (w * h);
        double upperRatio = upperOpaque / (double) opaque;
        return fillRatio >= 0.2 && upperRatio >= 0.35;
    }

    private int countOpaquePixels(BufferedImage sprite) {
        int w = sprite.getWidth();
        int h = sprite.getHeight();
        int opaque = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = (sprite.getRGB(x, y) >>> 24) & 0xFF;
                if (alpha != 0) {
                    opaque++;
                }
            }
        }
        return opaque;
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
        return buildSpriteFrame(sprite, "unknown");
    }

    private SpriteFrame buildSpriteFrame(BufferedImage sprite, String sourceName) {
        if (sprite == null) {
            return null;
        }
        int[] anchor = findAnchor(sprite);
        int anchorX = anchor == null ? sprite.getWidth() / 2 : anchor[0];
        int anchorY = anchor == null ? sprite.getHeight() - 1 : anchor[1];
        return new SpriteFrame(sprite, anchorX, anchorY, sourceName);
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

    private BufferedImage convertImageBackgroundToAlpha(BufferedImage raw) {
        if (raw == null) return null;
        int w = raw.getWidth();
        int h = raw.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = raw.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                // Treat the MAGIC_BLUE background as transparent, and pure white as transparent too
                if ((b > 220 && r < 60 && g < 60) || (r > 240 && g > 240 && b > 240)) {
                    out.setRGB(x, y, 0x00000000);
                } else {
                    // preserve original color and set alpha to fully opaque
                    out.setRGB(x, y, 0xFF000000 | (rgb & 0x00FFFFFF));
                }
            }
        }
        return out;
    }

    private BufferedImage trimDarkTopBorder(BufferedImage image) {
        if (image == null) return null;

        int startY = 0;
        while (startY + 1 < image.getHeight() && isDarkOpaqueRow(image, startY)) {
            startY++;
        }

        if (startY <= 0) {
            return image;
        }

        int newH = image.getHeight() - startY;
        BufferedImage trimmed = new BufferedImage(image.getWidth(), newH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = trimmed.createGraphics();
        g.drawImage(image, 0, 0, image.getWidth(), newH, 0, startY, image.getWidth(), image.getHeight(), null);
        g.dispose();
        return trimmed;
    }

    private boolean isDarkOpaqueRow(BufferedImage image, int y) {
        int w = image.getWidth();
        int opaque = 0;
        int dark = 0;
        for (int x = 0; x < w; x++) {
            int argb = image.getRGB(x, y);
            int a = (argb >>> 24) & 0xFF;
            if (a == 0) {
                continue;
            }
            opaque++;
            int r = (argb >> 16) & 0xFF;
            int g = (argb >> 8) & 0xFF;
            int b = argb & 0xFF;
            int lum = (r + g + b) / 3;
            if (lum <= 35) {
                dark++;
            }
        }

        if (opaque == 0) {
            return false;
        }

        double opaqueRatio = opaque / (double) w;
        double darkRatio = dark / (double) opaque;
        return opaqueRatio >= 0.75 && darkRatio >= 0.85;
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

    public boolean placeManualCitySprite(int x, int y, String sourceName, int rotation) {
        int footprint = resolveCitySpriteFootprint(sourceName);
        int originX = placementOrigin(x, footprint);
        int originY = placementOrigin(y, footprint);
        if (!canPlaceManualCitySprite(originX, originY, footprint)) {
            return false;
        }
        long key = (((long) originX) << 32) | (originY & 0xffffffffL);
        com.group12.miata.persistence.CityPlacement placement = new com.group12.miata.persistence.CityPlacement(originX, originY, sourceName, normalizeRotation(rotation), footprint);
        manualCityPlacements.put(key, placement);
        markCoveredFootprint(placement);
        lastPlaceFailureReason = null;
        invalidateMapCache();
        return true;
    }

    public void setPreviewSprite(String name, int rotation) {
        if (name == null) {
            previewSpriteFrame = null;
            return;
        }
        SpriteFrame base = findCitySpriteByName(name);
        if (base == null) {
            previewSpriteFrame = null;
            return;
        }
        previewSpriteFrame = rotateSpriteFrame(base, rotation);
    }

    public void clearPreviewSprite() {
        previewSpriteFrame = null;
    }

    public void setForcePlaceMode(boolean v) {
        this.forcePlaceMode = v;
    }

    public void placeManualCitySprite(int x, int y, String sourceName) {
        placeManualCitySprite(x, y, sourceName, 0);
    }

    public java.util.List<java.util.Map<String, Object>> getManualCityPlacements() {
        java.util.List<java.util.Map<String, Object>> out = new java.util.ArrayList<>();
        for (var e : manualCityPlacements.entrySet()) {
            com.group12.miata.persistence.CityPlacement p = e.getValue();
            java.util.Map<String, Object> m = new java.util.HashMap<>();
            m.put("x", p.x()); m.put("y", p.y()); m.put("sprite", p.sprite()); m.put("rotation", p.rotation()); m.put("footprint", p.footprint());
            out.add(m);
        }
        return out;
    }

    public java.util.List<com.group12.miata.persistence.CityPlacement> getManualCityPlacementsTyped() {
        java.util.List<com.group12.miata.persistence.CityPlacement> out = new java.util.ArrayList<>();
        for (var e : manualCityPlacements.entrySet()) {
            out.add(e.getValue());
        }
        return out;
    }

    private SpriteFrame findCitySpriteByName(String name) {
        if (name == null) return null;
        for (SpriteFrame f : citySprites) {
            if (name.equals(f.sourceName())) return f;
        }
        return null;
    }

    private SpriteFrame resolvePlacedSprite(com.group12.miata.persistence.CityPlacement placement) {
        if (placement == null) {
            return null;
        }
        SpriteFrame base = findCitySpriteByName(placement.sprite());
        if (base == null) {
            return null;
        }
        return rotateSpriteFrame(base, placement.rotation());
    }

    private SpriteFrame rotateSpriteFrame(SpriteFrame frame, int rotation) {
        if (frame == null) {
            return null;
        }
        int normalized = normalizeRotation(rotation);
        if (normalized == 0) {
            return frame;
        }

        BufferedImage src = frame.image();
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage rotated;
        int anchorX;
        int anchorY;

        if (normalized == 180) {
            rotated = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = rotated.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.translate(w, h);
            g.rotate(Math.PI);
            g.drawImage(src, 0, 0, null);
            g.dispose();
            anchorX = w - 1 - frame.anchorX();
            anchorY = h - 1 - frame.anchorY();
        } else if (normalized == 90) {
            rotated = new BufferedImage(h, w, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = rotated.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.translate(h, 0);
            g.rotate(Math.PI / 2.0);
            g.drawImage(src, 0, 0, null);
            g.dispose();
            anchorX = h - 1 - frame.anchorY();
            anchorY = frame.anchorX();
        } else {
            rotated = new BufferedImage(h, w, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = rotated.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.translate(0, w);
            g.rotate(-Math.PI / 2.0);
            g.drawImage(src, 0, 0, null);
            g.dispose();
            anchorX = frame.anchorY();
            anchorY = w - 1 - frame.anchorX();
        }

        return new SpriteFrame(rotated, anchorX, anchorY, frame.sourceName());
    }

    private int resolveCitySpriteFootprint(String sourceName) {
        if (sourceName == null) {
            return 1;
        }
        String lower = sourceName.toLowerCase();
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)").matcher(lower);
        if (matcher.find()) {
            try {
                int value = Integer.parseInt(matcher.group(1));
                if (value == 2 || value == 4) {
                    return value;
                }
            } catch (NumberFormatException ignored) { }
        }
        return 1;
    }

    private int normalizeRotation(int rotation) {
        int value = rotation % 360;
        if (value < 0) value += 360;
        if (value == 90 || value == 180 || value == 270) {
            return value;
        }
        return 0;
    }

    private int placementOrigin(int coordinate, int footprint) {
        int size = Math.max(1, footprint);
        return coordinate - (size / 2);
    }

    private boolean canPlaceManualCitySprite(int x, int y, int footprint) {
        int size = Math.max(1, footprint);
        lastPlaceFailureReason = null;
        for (int dx = 0; dx < size; dx++) {
            for (int dy = 0; dy < size; dy++) {
                int tx = x + dx;
                int ty = y + dy;
                if (!map.isInBounds(tx, ty)) {
                    lastPlaceFailureReason = "Out of bounds at " + tx + "," + ty;
                    return false;
                }
                if (forcePlaceMode) {
                    // In force mode only require in-bounds; allow placement anywhere (useful for manual overrides)
                    continue;
                }
                Tile tile = map.getTile(tx, ty);
                if (tile.getType() != TileType.CITY || tile.isCityDriveable()) {
                    lastPlaceFailureReason = "Tile not suitable (not city or driveable) at " + tx + "," + ty;
                    return false;
                }
                long key = (((long) tx) << 32) | (ty & 0xffffffffL);
                if (coveredCityTiles.contains(key)) {
                    lastPlaceFailureReason = "Tile already covered by another placement at " + tx + "," + ty;
                    return false;
                }
            }
        }
        return true;
    }

    public String getLastPlaceFailureReason() {
        return lastPlaceFailureReason;
    }

    private long findManualPlacementKeyAt(int tileX, int tileY) {
        for (var entry : manualCityPlacements.entrySet()) {
            com.group12.miata.persistence.CityPlacement placement = entry.getValue();
            int size = Math.max(1, placement.footprint());
            if (tileX >= placement.x() && tileX < placement.x() + size && tileY >= placement.y() && tileY < placement.y() + size) {
                return entry.getKey();
            }
        }
        return Long.MIN_VALUE;
    }

    private void markCoveredFootprint(com.group12.miata.persistence.CityPlacement placement) {
        if (placement == null) {
            return;
        }
        int size = Math.max(1, placement.footprint());
        for (int dx = 0; dx < size; dx++) {
            for (int dy = 0; dy < size; dy++) {
                int tx = placement.x() + dx;
                int ty = placement.y() + dy;
                if (!map.isInBounds(tx, ty)) {
                    continue;
                }
                long key = (((long) tx) << 32) | (ty & 0xffffffffL);
                coveredCityTiles.add(key);
            }
        }
    }

    private void recomputeCoveredCityTiles() {
        coveredCityTiles.clear();
        for (com.group12.miata.persistence.CityPlacement placement : manualCityPlacements.values()) {
            markCoveredFootprint(placement);
        }
    }

    public java.util.List<String> getCitySpriteNames() {
        java.util.List<String> names = new java.util.ArrayList<>();
        for (SpriteFrame f : citySprites) names.add(f.sourceName());
        return names;
    }

    public java.awt.image.BufferedImage getCitySpriteImageByName(String name) {
        SpriteFrame f = findCitySpriteByName(name);
        return f == null ? null : f.image();
    }

    public java.awt.image.BufferedImage getCitySpriteImageByName(String name, int rotation) {
        SpriteFrame f = findCitySpriteByName(name);
        return f == null ? null : rotateSpriteFrame(f, rotation).image();
    }

    public int getCitySpriteFootprint(String name) {
        return resolveCitySpriteFootprint(name);
    }

    public void removeManualCitySprite(int x, int y) {
        long key = findManualPlacementKeyAt(x, y);
        if (key != Long.MIN_VALUE) {
            manualCityPlacements.remove(key);
        }
        recomputeCoveredCityTiles();
        invalidateMapCache();
    }

    public void loadManualCityPlacements(java.util.List<java.util.Map<String, Object>> placements) {
        manualCityPlacements.clear(); coveredCityTiles.clear();
        if (placements == null) return;
        for (java.util.Map<String, Object> m : placements) {
            try {
                Object ox = m.get("x"); Object oy = m.get("y"); Object os = m.get("sprite");
                if (ox == null || oy == null || os == null) continue;
                int x = (ox instanceof Number) ? ((Number) ox).intValue() : Integer.parseInt(ox.toString());
                int y = (oy instanceof Number) ? ((Number) oy).intValue() : Integer.parseInt(oy.toString());
                String sprite = os.toString();
                int rotation = 0;
                Object or = m.get("rotation");
                if (or != null) rotation = (or instanceof Number) ? ((Number) or).intValue() : Integer.parseInt(or.toString());
                int footprint = resolveCitySpriteFootprint(sprite);
                Object of = m.get("footprint");
                if (of != null) footprint = (of instanceof Number) ? ((Number) of).intValue() : Integer.parseInt(of.toString());
                int originX = placementOrigin(x, footprint);
                int originY = placementOrigin(y, footprint);
                long key = (((long) originX) << 32) | (originY & 0xffffffffL);
                com.group12.miata.persistence.CityPlacement placement = new com.group12.miata.persistence.CityPlacement(originX, originY, sprite, normalizeRotation(rotation), footprint);
                manualCityPlacements.put(key, placement);
                markCoveredFootprint(placement);
            } catch (Exception ignored) { }
        }
        invalidateMapCache();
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
        int w = Math.max(10, isoHalfW - 4);
        int h = Math.max(6, isoHalfH - 2);

        // post / pole below sign
        g.setColor(new Color(80, 80, 88));
        g.fillRect(center.x - 1, cy, 2, isoHalfH);
        // shadow
        g.setColor(new Color(0, 0, 0, 90));
        g.fillOval(center.x - w / 2 + 1, cy - h / 2 + 1, w, h);
        // sign body
        g.setColor(color);
        g.fillRoundRect(center.x - w / 2, cy - h / 2 - 4, w, h, 4, 4);
        // border
        g.setColor(shade(color, 0.65));
        g.drawRoundRect(center.x - w / 2, cy - h / 2 - 4, w, h, 4, 4);
        // label
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 9));
        java.awt.FontMetrics fm = g.getFontMetrics();
        int tx = center.x - fm.stringWidth(label) / 2;
        int ty = cy - h / 2 - 4 + fm.getAscent() + (h - fm.getAscent()) / 2 - 1;
        g.drawString(label, tx, ty);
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

            VehicleState state = v.getState();
            boolean moving = state == VehicleState.ENROUTE || state == VehicleState.MAINTENANCE;
            boolean braking = state == VehicleState.WAIT || state == VehicleState.BLOCKED || state == VehicleState.AT_STOP;

            // Per-vehicle animation phase
            double phase = animFrame * 0.32 + v.getId() * 1.7;
            int bobY = 0;
            int bobX = 0;
            if (moving) {
                // larger bob for trucks/buses
                double amp = (v.getType() == VehicleType.TRUCK || v.getType() == VehicleType.BUS) ? 1.4 : 1.0;
                bobY = (int) Math.round(Math.sin(phase) * amp);
                bobX = (int) Math.round(Math.cos(phase * 0.5) * amp * 0.5);
            }

            int drawCx = center.x + bobX;
            int drawCy = cy + bobY;

            drawVehicleShadow(g, center.x, cy, pos.direction());
            drawIsoVehicleBody(g, drawCx, drawCy, pos.direction(), v.getType(), v.getId());
            drawVehicleLights(g, drawCx, drawCy, pos.direction(), braking, moving);
            if (braking) {
                drawBrakeGlow(g, drawCx, drawCy, pos.direction());
            }
        }
    }

    private static final Color[] CAR_PALETTE = new Color[] {
            new Color(220, 88, 60),    // orange-red
            new Color(80, 130, 200),   // sky blue
            new Color(72, 156, 96),    // green
            new Color(240, 232, 220),  // pearl white
            new Color(48, 56, 72),     // navy
            new Color(196, 168, 80),   // mustard
            new Color(180, 78, 120),   // magenta
            new Color(60, 60, 64),     // charcoal
            new Color(160, 80, 200),   // purple
            new Color(232, 198, 86),   // yellow
    };
    private static final Color[] TRUCK_PALETTE = new Color[] {
            new Color(168, 60, 50),    // red
            new Color(54, 90, 140),    // blue
            new Color(128, 96, 64),    // brown
            new Color(72, 100, 64),    // dark green
            new Color(70, 78, 90),     // slate
    };
    private static final Color[] BUS_PALETTE = new Color[] {
            new Color(232, 184, 60),   // school-bus yellow
            new Color(180, 70, 80),    // burgundy
            new Color(58, 130, 184),   // city blue
            new Color(72, 156, 96),    // transit green
    };

    private Color vehicleColor(VehicleType type, int id) {
        Color[] palette = switch (type) {
            case TRUCK -> TRUCK_PALETTE;
            case BUS   -> BUS_PALETTE;
            default    -> CAR_PALETTE;
        };
        int idx = Math.floorMod(id * 2654435761L + (id >> 4), palette.length);
        return palette[(int) idx];
    }

    private void drawIsoVehicleBody(Graphics2D g, int cx, int cy, Direction dir, VehicleType type, int id) {
        int len, wid, hgt, cabH;
        boolean truckLike = false;
        switch (type) {
            case TRUCK -> { len = 18; wid = 8; hgt = 6;  cabH = 7; truckLike = true; }
            case BUS   -> { len = 22; wid = 8; hgt = 7;  cabH = 7; truckLike = false; }
            default    -> { len = 14; wid = 7; hgt = 4;  cabH = 4; truckLike = false; }
        }

        // Iso forward/side vectors (unit) in screen space
        double fx, fy, sx, sy;
        switch (dir) {
            case NORTH -> { fx =  isoHalfW; fy = -isoHalfH; sx =  isoHalfW; sy =  isoHalfH; }
            case EAST  -> { fx =  isoHalfW; fy =  isoHalfH; sx = -isoHalfW; sy =  isoHalfH; }
            case SOUTH -> { fx = -isoHalfW; fy =  isoHalfH; sx = -isoHalfW; sy = -isoHalfH; }
            case WEST  -> { fx = -isoHalfW; fy = -isoHalfH; sx =  isoHalfW; sy = -isoHalfH; }
            default    -> { fx = 1; fy = 0; sx = 0; sy = 1; }
        }
        double mag = Math.sqrt(fx * fx + fy * fy);
        fx /= mag; fy /= mag;
        sx /= mag; sy /= mag;

        double hl = len / 2.0;
        double hw = wid / 2.0;

        // Bottom corners: front-right, back-right, back-left, front-left (clockwise on top view)
        int[] bx = new int[4];
        int[] by = new int[4];
        bx[0] = (int) Math.round(cx + fx * hl + sx * hw);
        by[0] = (int) Math.round(cy + fy * hl + sy * hw);
        bx[1] = (int) Math.round(cx - fx * hl + sx * hw);
        by[1] = (int) Math.round(cy - fy * hl + sy * hw);
        bx[2] = (int) Math.round(cx - fx * hl - sx * hw);
        by[2] = (int) Math.round(cy - fy * hl - sy * hw);
        bx[3] = (int) Math.round(cx + fx * hl - sx * hw);
        by[3] = (int) Math.round(cy + fy * hl - sy * hw);

        // Top corners (body roof)
        int[] tx = bx.clone();
        int[] ty = new int[4];
        for (int i = 0; i < 4; i++) ty[i] = by[i] - hgt;

        Color body  = vehicleColor(type, id);
        Color side  = shade(body, 0.72);
        Color front = shade(body, 0.86);
        Color roof  = shade(body, 1.05);
        Color trim  = shade(body, 0.45);
        Color window = new Color(70, 110, 150, 235);
        Color windowHi = new Color(170, 210, 240, 220);

        // Which side is camera-facing
        boolean rightSideVisible = sy > 0;
        boolean frontVisible = fy > 0;

        // Side face (visible)
        int[] sFaceX, sFaceY;
        if (rightSideVisible) {
            sFaceX = new int[] { bx[0], bx[1], tx[1], tx[0] };
            sFaceY = new int[] { by[0], by[1], ty[1], ty[0] };
        } else {
            sFaceX = new int[] { bx[2], bx[3], tx[3], tx[2] };
            sFaceY = new int[] { by[2], by[3], ty[3], ty[2] };
        }
        g.setColor(side);
        g.fillPolygon(sFaceX, sFaceY, 4);

        // End face (visible: front or back)
        int[] eFaceX, eFaceY;
        if (frontVisible) {
            eFaceX = new int[] { bx[3], bx[0], tx[0], tx[3] };
            eFaceY = new int[] { by[3], by[0], ty[0], ty[3] };
        } else {
            eFaceX = new int[] { bx[1], bx[2], tx[2], tx[1] };
            eFaceY = new int[] { by[1], by[2], ty[2], ty[1] };
        }
        g.setColor(front);
        g.fillPolygon(eFaceX, eFaceY, 4);

        // Top (roof)
        g.setColor(roof);
        g.fillPolygon(tx, ty, 4);

        // Windshield: tinted front half of top
        int mid01x = (tx[0] + tx[1]) / 2;
        int mid01y = (ty[0] + ty[1]) / 2;
        int mid32x = (tx[3] + tx[2]) / 2;
        int mid32y = (ty[3] + ty[2]) / 2;
        int[] wsX = { mid01x, mid32x, tx[3], tx[0] };
        int[] wsY = { mid01y, mid32y, ty[3], ty[0] };
        g.setColor(window);
        g.fillPolygon(wsX, wsY, 4);
        // Rear window (smaller darker tint at back)
        int qBackX = (tx[1] * 3 + tx[0]) / 4;
        int qBackY = (ty[1] * 3 + ty[0]) / 4;
        int qBackX2 = (tx[2] * 3 + tx[3]) / 4;
        int qBackY2 = (ty[2] * 3 + ty[3]) / 4;
        int[] rwX = { tx[1], tx[2], qBackX2, qBackX };
        int[] rwY = { ty[1], ty[2], qBackY2, qBackY };
        g.setColor(new Color(40, 60, 80, 210));
        g.fillPolygon(rwX, rwY, 4);

        // Side stripe / paint highlight
        if (rightSideVisible) {
            g.setColor(shade(body, 0.94));
            int sMidYTop = (ty[0] + ty[1]) / 2;
            int sMidYBot = (by[0] + by[1]) / 2;
            int sMidYBand = (sMidYTop + sMidYBot) / 2;
            int sMidYBand2 = sMidYBand + 1;
            g.drawLine(bx[0], (by[0] + ty[0]) / 2, bx[1], (by[1] + ty[1]) / 2);
            // suppress unused warning
            if (sMidYBand2 < 0) { /* noop */ }
        } else {
            g.setColor(shade(body, 0.94));
            g.drawLine(bx[3], (by[3] + ty[3]) / 2, bx[2], (by[2] + ty[2]) / 2);
        }

        // Truck cargo box: a taller block at the back half (looks distinct from cab)
        if (truckLike) {
            int cabFwd = (int) Math.round(hl * 0.25);
            // Back half (from -hl to +cabFwd) is the cargo box rising higher
            int extra = cabH - hgt;
            // Back-right top
            int cbx0 = (int) Math.round(cx + fx * cabFwd + sx * hw);
            int cby0 = (int) Math.round(cy + fy * cabFwd + sy * hw) - hgt;
            int cbx1 = (int) Math.round(cx - fx * hl + sx * hw);
            int cby1 = (int) Math.round(cy - fy * hl + sy * hw) - hgt;
            int cbx2 = (int) Math.round(cx - fx * hl - sx * hw);
            int cby2 = (int) Math.round(cy - fy * hl - sy * hw) - hgt;
            int cbx3 = (int) Math.round(cx + fx * cabFwd - sx * hw);
            int cby3 = (int) Math.round(cy + fy * cabFwd - sy * hw) - hgt;
            int[] ctx = new int[] { cbx0, cbx1, cbx2, cbx3 };
            int[] cty = new int[] { cby0 - extra, cby1 - extra, cby2 - extra, cby3 - extra };

            // visible side of cargo
            int[] csX, csY;
            if (rightSideVisible) {
                csX = new int[] { cbx0, cbx1, ctx[1], ctx[0] };
                csY = new int[] { cby0, cby1, cty[1], cty[0] };
            } else {
                csX = new int[] { cbx2, cbx3, ctx[3], ctx[2] };
                csY = new int[] { cby2, cby3, cty[3], cty[2] };
            }
            g.setColor(shade(body, 0.55));
            g.fillPolygon(csX, csY, 4);

            // visible end of cargo (back-facing if rear-visible, otherwise the divider to cab)
            int[] ceX, ceY;
            if (!frontVisible) {
                ceX = new int[] { cbx1, cbx2, cty[2] != cby2 ? ctx[2] : cbx2, ctx[1] };
                ceY = new int[] { cby1, cby2, cty[2], cty[1] };
            } else {
                // show the front divider between cargo and cab
                ceX = new int[] { cbx3, cbx0, ctx[0], ctx[3] };
                ceY = new int[] { cby3, cby0, cty[0], cty[3] };
            }
            g.setColor(shade(body, 0.65));
            g.fillPolygon(ceX, ceY, 4);

            // cargo top
            g.setColor(shade(body, 0.78));
            g.fillPolygon(ctx, cty, 4);

            // outline
            g.setColor(trim);
            g.drawPolygon(ctx, cty, 4);
            g.drawPolygon(csX, csY, 4);
        }

        // Outline (subtle but defined)
        g.setColor(trim);
        g.drawPolygon(tx, ty, 4);
        g.drawPolygon(sFaceX, sFaceY, 4);
        g.drawPolygon(eFaceX, eFaceY, 4);

        // Windshield highlight reflection
        g.setColor(windowHi);
        int hlx1 = (wsX[2] + wsX[0]) / 2;
        int hly1 = (wsY[2] + wsY[0]) / 2;
        int hlx2 = (wsX[3] + wsX[1]) / 2;
        int hly2 = (wsY[3] + wsY[1]) / 2;
        g.drawLine(hlx1, hly1, hlx2, hly2);

        // Wheel hints: tiny dark marks at the bottom of the visible side
        g.setColor(new Color(20, 20, 24));
        double sideMul = rightSideVisible ? 1.0 : -1.0;
        for (double t = -0.65; t <= 0.65; t += 1.3) {
            int wx = (int) Math.round(cx + fx * hl * t + sx * hw * sideMul);
            int wy = (int) Math.round(cy + fy * hl * t + sy * hw * sideMul);
            g.fillRect(wx - 1, wy, 2, 1);
        }
    }

    private void drawVehicleLights(Graphics2D g, int cx, int cy, Direction dir, boolean braking, boolean moving) {
        // Position headlights at the front and tail lights at the rear, based on direction.
        // In iso projection, dir maps to a 2D vector: N=upper-right, E=lower-right, S=lower-left, W=upper-left.
        double fx, fy; // forward unit-ish vector in screen space
        switch (dir) {
            case NORTH -> { fx =  0.9; fy = -0.5; }
            case EAST  -> { fx =  0.9; fy =  0.5; }
            case SOUTH -> { fx = -0.9; fy =  0.5; }
            case WEST  -> { fx = -0.9; fy = -0.5; }
            default    -> { fx =  0; fy = 0; }
        }
        // perpendicular for left/right offset of the pair of lights
        double px = -fy, py = fx;

        int fwd = Math.max(4, isoHalfW / 3);
        int side = 2;

        int hx1 = (int) Math.round(cx + fx * fwd + px * side);
        int hy1 = (int) Math.round(cy + fy * fwd + py * side - 1);
        int hx2 = (int) Math.round(cx + fx * fwd - px * side);
        int hy2 = (int) Math.round(cy + fy * fwd - py * side - 1);

        int tx1 = (int) Math.round(cx - fx * fwd + px * side);
        int ty1 = (int) Math.round(cy - fy * fwd + py * side - 1);
        int tx2 = (int) Math.round(cx - fx * fwd - px * side);
        int ty2 = (int) Math.round(cy - fy * fwd - py * side - 1);

        // Headlights: warm yellow with subtle glow when moving
        if (moving) {
            java.awt.Composite oldC = g.getComposite();
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.5f));
            g.setColor(new Color(255, 240, 180));
            g.fillOval(hx1 - 2, hy1 - 2, 5, 5);
            g.fillOval(hx2 - 2, hy2 - 2, 5, 5);
            g.setComposite(oldC);
        }
        g.setColor(new Color(255, 245, 200));
        g.fillRect(hx1, hy1, 1, 1);
        g.fillRect(hx2, hy2, 1, 1);

        // Tail lights: dim red, bright when braking
        if (braking) {
            java.awt.Composite oldC = g.getComposite();
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.55f));
            g.setColor(new Color(255, 90, 60));
            g.fillOval(tx1 - 2, ty1 - 2, 5, 5);
            g.fillOval(tx2 - 2, ty2 - 2, 5, 5);
            g.setComposite(oldC);
            g.setColor(new Color(255, 140, 110));
            g.fillRect(tx1, ty1, 1, 1);
            g.fillRect(tx2, ty2, 1, 1);
        } else {
            g.setColor(new Color(160, 40, 40));
            g.fillRect(tx1, ty1, 1, 1);
            g.fillRect(tx2, ty2, 1, 1);
        }
    }

    private void drawBrakeGlow(Graphics2D g, int cx, int cy, Direction dir) {
        // Pulsing red glow under stopped vehicle to make it obvious it's waiting.
        double pulse = 0.4 + 0.25 * Math.sin(animFrame * 0.3);
        int r = Math.max(4, isoHalfW / 3);
        java.awt.Composite oldC = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) pulse));
        g.setColor(new Color(255, 60, 40));
        g.fillOval(cx - r, cy - r / 2, r * 2, r);
        g.setComposite(oldC);
    }

    private void drawVehicleShadow(Graphics2D g, int cx, int cy, Direction dir) {
        int shadowW = Math.max(8, isoHalfW - 2);
        int shadowH = Math.max(3, isoHalfH / 2);
        java.awt.Composite oldC = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.55f));
        g.setColor(new Color(0, 0, 0, 130));
        g.fillOval(cx - shadowW / 2 + 1, cy - shadowH / 2 + 1, shadowW, shadowH);
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.25f));
        g.fillOval(cx - shadowW / 2, cy - shadowH / 2, shadowW + 2, shadowH + 1);
        g.setComposite(oldC);
    }

    private record SpriteFrame(BufferedImage image, int anchorX, int anchorY, String sourceName) {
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
            int cx = center.x;
            int cy = center.y - lift;
            int baseY = cy + isoHalfH;
            int halfW = isoHalfW - 4;
            int halfH = isoHalfH - 1;
            int buildingH = 9;

            // shadow
            g.setColor(new Color(0, 0, 0, 100));
            g.fillOval(cx - halfW, baseY - 2, halfW * 2, 4);

            drawBoxBuilding(g, cx, baseY - 1, halfW, halfH, buildingH, GARAGE_C, shade(GARAGE_C, 0.7), gx * 7 + gy * 13, 1);

            // garage door (front-left face)
            int doorW = halfW - 2;
            int doorH = buildingH - 2;
            Polygon door = new Polygon(
                    new int[] { cx - doorW + 1, cx - 1,           cx - 1,                          cx - doorW + 1 },
                    new int[] { baseY - halfH - 1,   baseY - 2,    baseY - 2 - doorH,               baseY - halfH - 1 - doorH },
                    4);
            g.setColor(new Color(36, 38, 44));
            g.fillPolygon(door);
            g.setColor(new Color(80, 84, 92));
            for (int i = 1; i < doorH; i += 2) {
                g.drawLine(cx - doorW + 2, baseY - 2 - i, cx - 2, baseY - 2 - i);
            }
        }
    }
}
