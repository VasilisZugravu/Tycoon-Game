package com.group12.miata.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.BevelBorder;

public class MinimapPanel extends JPanel {
    private static final Color BEVEL_HI = new Color(118, 104, 88);
    private static final Color BEVEL_LO = new Color(14, 11, 8);
    private static final Color ACTIVE   = new Color(248, 204, 52);
    private static final Color HDR_BG   = new Color(42, 35, 25);

    private final GameUiController controller;
    private final JScrollPane mapScrollPane;

    public MinimapPanel(GameUiController controller, JScrollPane mapScrollPane) {
        this.controller = controller;
        this.mapScrollPane = mapScrollPane;

        setPreferredSize(new Dimension(260, 170));
        setMaximumSize(new Dimension(260, 170));
        setBackground(new Color(28, 24, 18));
        setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO));
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));

        MouseAdapter click = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { panToClick(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { panToClick(e.getX(), e.getY()); }
        };
        addMouseListener(click);
        addMouseMotionListener(click);
    }

    /** Pan the main scroll pane so the clicked minimap point is centered. */
    private void panToClick(int clickX, int clickY) {
        int inset = 6;
        int top   = 28;
        int mapW  = getWidth()  - inset * 2;
        int mapH  = getHeight() - top   - inset;

        // Only respond to clicks inside the map area
        if (clickX < inset || clickY < top || clickX > inset + mapW || clickY > top + mapH) return;

        Dimension viewSize = mapScrollPane.getViewport().getViewSize();
        if (viewSize.width == 0 || viewSize.height == 0) return;

        int worldX = ((clickX - inset) * viewSize.width)  / mapW;
        int worldY = ((clickY - top)   * viewSize.height) / mapH;

        // Centre the viewport on the clicked world position
        Rectangle visible = mapScrollPane.getViewport().getViewRect();
        int scrollX = Math.max(0, worldX - visible.width  / 2);
        int scrollY = Math.max(0, worldY - visible.height / 2);
        mapScrollPane.getViewport().setViewPosition(new Point(scrollX, scrollY));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        int panelWidth = getWidth();
        int panelHeight = getHeight();

        // Header bar
        g2.setColor(HDR_BG);
        g2.fillRect(0, 0, panelWidth, 24);
        g2.setColor(ACTIVE);
        g2.setFont(new Font("Roboto", Font.BOLD, 12));
        g2.drawString("🗺  MINIMAP", 10, 16);

        int inset = 6;
        int top = 28;
        int mapWidth = panelWidth - inset * 2;
        int mapHeight = panelHeight - top - inset;

        // Map background
        g2.setColor(new Color(18, 22, 16));
        g2.fillRect(inset, top, mapWidth, mapHeight);

        // Render tiles
        for (int y = 0; y < controller.getMapHeight(); y++) {
            for (int x = 0; x < controller.getMapWidth(); x++) {
                UiTile tile = controller.getTileAt(x, y);
                int px = inset + (x * mapWidth) / controller.getMapWidth();
                int py = top  + (y * mapHeight) / controller.getMapHeight();
                int nextX = inset + ((x + 1) * mapWidth) / controller.getMapWidth();
                int nextY = top   + ((y + 1) * mapHeight) / controller.getMapHeight();

                g2.setColor(getTileColor(tile.getType()));
                g2.fillRect(px, py, Math.max(1, nextX - px), Math.max(1, nextY - py));
            }
        }

        // Map border
        g2.setColor(new Color(90, 78, 66));
        g2.drawRect(inset, top, mapWidth - 1, mapHeight - 1);

        // Viewport indicator
        Rectangle view = mapScrollPane.getViewport().getViewRect();
        Dimension viewSize = mapScrollPane.getViewport().getViewSize();
        if (viewSize.width > 0 && viewSize.height > 0) {
            int vx = inset + (view.x * mapWidth)  / viewSize.width;
            int vy = top   + (view.y * mapHeight) / viewSize.height;
            int vw = Math.max(8, (view.width  * mapWidth)  / viewSize.width);
            int vh = Math.max(8, (view.height * mapHeight) / viewSize.height);

            g2.setColor(new Color(248, 204, 52, 30));
            g2.fillRect(vx, vy, vw, vh);
            g2.setColor(ACTIVE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRect(vx, vy, vw, vh);
        }

        g2.dispose();
    }

    private Color getTileColor(UiTileType type) {
        return switch (type) {
            case EMPTY        -> new Color(68, 82, 58);
            case ROAD         -> new Color(172, 164, 148);
            case CITY         -> new Color(110, 190, 255);
            case INDUSTRY     -> new Color(252, 210, 90);
            case FOREST       -> new Color(36, 88, 32);
            case BUS_STOP     -> new Color(40, 120, 220);
            case FREIGHT_STOP -> new Color(210, 120, 20);
            case GARAGE       -> new Color(140, 90, 40);
        };
    }
}
