package com.group12.miata.ui;

import javax.swing.*;
import javax.swing.border.BevelBorder;
import java.awt.*;

public class LegendPanel extends JPanel {
    private static final Color PANEL_BG = new Color(54, 46, 38);
    private static final Color BLOCK_BG = new Color(68, 58, 48);
    private static final Color BEVEL_HI = new Color(118, 104, 88);
    private static final Color BEVEL_LO = new Color(14, 11, 8);
    private static final Color HDR_BG   = new Color(42, 35, 25);
    private static final Color ACTIVE   = new Color(248, 204, 52);
    private static final Color SOFT     = new Color(148, 136, 118);
    private static final Color MUTED    = new Color(195, 182, 162);

    public LegendPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(PANEL_BG);
        setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO));

        // Header strip
        JPanel hdr = new JPanel(new BorderLayout());
        hdr.setBackground(HDR_BG);
        hdr.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        JLabel title = new JLabel("🗺  MAP LEGEND");
        title.setForeground(ACTIVE);
        title.setFont(new Font("Roboto", Font.BOLD, 13));
        hdr.add(title, BorderLayout.WEST);
        hdr.setMaximumSize(new Dimension(Integer.MAX_VALUE, hdr.getPreferredSize().height));
        add(hdr);

        // Body
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        body.add(createLegendRow(new Color(76, 92, 68),   "Open Terrain"));
        body.add(Box.createVerticalStrut(8));
        body.add(createLegendRow(new Color(168, 168, 168), "Road Network"));
        body.add(Box.createVerticalStrut(8));
        body.add(createLegendRow(new Color(97, 176, 255),  "City Zone"));
        body.add(Box.createVerticalStrut(8));
        body.add(createLegendRow(new Color(224, 184, 76),  "Industry"));
        body.add(Box.createVerticalStrut(12));

        JLabel tip = new JLabel("<html><body style='width:195px; color:#C3B6A2'>"
                + "<b style='color:#F8CC34'>Inspect:</b> click any tile to review it.<br><br>"
                + "<b style='color:#F8CC34'>Build Roads:</b> link cities and industries to earn bonuses."
                + "</body></html>");
        tip.setFont(new Font("Roboto", Font.PLAIN, 11));
        tip.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(tip);

        add(body);
    }

    private JPanel createLegendRow(Color color, String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel swatch = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setColor(color);
                g2.fillRect(2, 2, getWidth() - 4, getHeight() - 4);
            }
        };
        swatch.setPreferredSize(new Dimension(18, 18));
        swatch.setBackground(color);
        swatch.setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO));

        JLabel label = new JLabel(text);
        label.setForeground(new Color(220, 210, 194));
        label.setFont(new Font("Roboto", Font.BOLD, 12));

        row.add(swatch);
        row.add(label);
        return row;
    }
}
