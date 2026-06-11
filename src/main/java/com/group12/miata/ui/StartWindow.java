package com.group12.miata.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import com.group12.miata.util.GameLog;

public class StartWindow extends JFrame {
    @FunctionalInterface
    public interface StartAction {
        void start() throws Exception;
    }

    @FunctionalInterface
    public interface LoadAction {
        void load(Path path) throws Exception;
    }

    private static final Color BG_SKY_TOP    = new Color(38, 64, 92);
    private static final Color BG_SKY_BOTTOM = new Color(22, 32, 46);
    private static final Color GROUND        = new Color(76, 132, 78);
    private static final Color GROUND_DK     = new Color(54, 108, 64);
    private static final Color ROAD          = new Color(58, 62, 70);
    private static final Color ROAD_EDGE     = new Color(214, 214, 200);
    private static final Color ROAD_LINE     = new Color(244, 208, 80);
    private static final Color CAR_BODY      = new Color(220, 88, 60);
    private static final Color PANEL_BG      = new Color(28, 33, 40, 230);
    private static final Color CARD          = new Color(56, 64, 76);
    private static final Color CARD_HOVER    = new Color(74, 84, 100);
    private static final Color TEXT          = new Color(235, 238, 243);
    private static final Color MUTED         = new Color(170, 180, 192);
    private static final Color ACCENT        = new Color(230, 178, 89);
    private static final Color ACCENT_HOVER  = new Color(245, 200, 110);

    private static final String SAVE_EXTENSION = "json";
    private static final String SAVE_FILTER_DESCRIPTION = "Miata save files (*.json)";
    private static final String VERSION_TEXT = "v1.0";

    private final StartAction onNewGame;
    private final LoadAction onLoadGame;
    private JLabel statusLabel;
    private Path lastSaveDir = Path.of("saves");

    public StartWindow(StartAction onNewGame, LoadAction onLoadGame) {
        this.onNewGame = onNewGame;
        this.onLoadGame = onLoadGame;

        setTitle("Miata Transport Tycoon");
        setSize(640, 440);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        ScenePanel scene = new ScenePanel();
        scene.setLayout(new BorderLayout());
        setContentPane(scene);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(48, 48, 48, 48));
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("MIATA");
        title.setFont(new Font("SansSerif", Font.BOLD, 56));
        title.setForeground(ACCENT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Transport Tycoon");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 18));
        subtitle.setForeground(TEXT);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel hint = new JLabel("Build roads, run a fleet, make a profit.");
        hint.setFont(new Font("SansSerif", Font.ITALIC, 12));
        hint.setForeground(MUTED);
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton newGame = accentBtn("New Game");
        newGame.addActionListener(e -> runNewGame());

        JButton loadGame = btn("Load Game");
        loadGame.addActionListener(e -> runLoadGame());

        JButton quit = btn("Quit");
        quit.addActionListener(e -> dispose());

        center.add(Box.createVerticalGlue());
        center.add(title);
        center.add(Box.createVerticalStrut(2));
        center.add(subtitle);
        center.add(Box.createVerticalStrut(6));
        center.add(hint);
        center.add(Box.createVerticalStrut(28));
        center.add(newGame);
        center.add(Box.createVerticalStrut(10));
        center.add(loadGame);
        center.add(Box.createVerticalStrut(10));
        center.add(quit);
        center.add(Box.createVerticalGlue());

        scene.add(center, BorderLayout.CENTER);
        scene.add(buildFooter(), BorderLayout.SOUTH);
    }

    private JComponent buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(8, 16, 10, 16));

        statusLabel = new JLabel(" ");
        statusLabel.setForeground(MUTED);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.add(statusLabel, BorderLayout.WEST);

        JLabel version = new JLabel(VERSION_TEXT);
        version.setForeground(MUTED);
        version.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.add(version, BorderLayout.EAST);

        return footer;
    }

    private void runNewGame() {
        GameLog.log("StartWindow: New Game clicked.");
        try {
            if (onNewGame != null) {
                onNewGame.start();
            }
            dispose();
        } catch (Exception ex) {
            String message = safeMessage(ex);
            status("Start failed: " + message);
            JOptionPane.showMessageDialog(this, message, "Start failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void runLoadGame() {
        Path path = promptLoadPath();
        if (path == null) {
            status("Load cancelled.");
            return;
        }
        try {
            if (onLoadGame != null) onLoadGame.load(path);
            dispose();
        } catch (Exception ex) {
            status("Load failed: " + safeMessage(ex));
        }
    }

    private Path promptLoadPath() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Load Game");
        chooser.setFileFilter(new FileNameExtensionFilter(SAVE_FILTER_DESCRIPTION, SAVE_EXTENSION));
        chooser.setAcceptAllFileFilterUsed(false);
        Path dir = lastSaveDir != null ? lastSaveDir : Path.of("saves");
        try { Files.createDirectories(dir); } catch (Exception ignored) { }
        chooser.setCurrentDirectory(dir.toFile());
        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return null;
        Path path = chooser.getSelectedFile().toPath();
        lastSaveDir = path.getParent();
        return path;
    }

    private void status(String msg) {
        statusLabel.setText(msg == null || msg.isBlank() ? " " : msg);
    }

    private String safeMessage(Exception ex) {
        String msg = ex.getMessage();
        return msg == null || msg.isBlank() ? "Unknown error" : msg;
    }

    private JButton btn(String t) {
        return btn(t, CARD, CARD_HOVER, TEXT);
    }

    private JButton btn(String t, Color baseColor, Color hoverColor, Color foregroundColor) {
        JButton b = new JButton(t) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setBackground(baseColor);
        b.setForeground(foregroundColor);
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setBorder(new EmptyBorder(11, 24, 11, 24));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(260, 44));
        b.setPreferredSize(new Dimension(260, 44));
        Color base = b.getBackground();
        Color hover = hoverColor;
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { b.setBackground(hover); b.repaint(); }
            @Override public void mouseExited(MouseEvent e)  { b.setBackground(base);  b.repaint(); }
        });
        return b;
    }

    private JButton accentBtn(String t) {
        return btn(t, ACCENT, ACCENT_HOVER, new Color(35, 28, 18));
    }

    public void showWindow() {
        setVisible(true);
    }

    /**
     * Painted background: sky gradient + rolling hills + a tiny iso road with a car
     * driving across at the bottom — gives the menu a sense of the game's vibe.
     */
    private static final class ScenePanel extends JPanel {
        private final Timer animTimer;
        private long frame = 0;

        ScenePanel() {
            setOpaque(true);
            animTimer = new Timer(33, e -> { frame++; repaint(); });
            animTimer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            // Sky gradient
            g2.setPaint(new GradientPaint(0, 0, BG_SKY_TOP, 0, h, BG_SKY_BOTTOM));
            g2.fillRect(0, 0, w, h);

            // Distant hills
            int hill1Y = h - 170;
            g2.setColor(GROUND_DK);
            Polygon hill1 = new Polygon(
                    new int[] { -20, w / 4, w / 2, 3 * w / 4, w + 20 },
                    new int[] { hill1Y + 40, hill1Y - 20, hill1Y + 10, hill1Y - 10, hill1Y + 50 },
                    5);
            g2.fillPolygon(hill1);

            // Foreground ground
            int groundY = h - 90;
            g2.setColor(GROUND);
            g2.fillRect(0, groundY, w, h - groundY);

            // Iso-style road band at the bottom
            int roadY = h - 50;
            int roadH = 22;
            g2.setColor(ROAD);
            g2.fillRect(0, roadY, w, roadH);
            // road edges
            g2.setColor(ROAD_EDGE);
            g2.fillRect(0, roadY - 1, w, 2);
            g2.fillRect(0, roadY + roadH - 1, w, 2);
            // dashed yellow line
            g2.setColor(ROAD_LINE);
            int dashY = roadY + roadH / 2 - 1;
            for (int x = 0; x < w; x += 26) {
                g2.fillRect(x + 4, dashY, 14, 2);
            }

            // Driving car (loops left-to-right)
            double speed = 1.4;
            int carW = 22;
            int carH = 10;
            int cycle = w + 80;
            int carX = (int) ((frame * speed) % cycle) - 60;
            int carY = roadY + roadH / 2 - carH / 2;
            // shadow
            g2.setColor(new Color(0, 0, 0, 110));
            g2.fillOval(carX, carY + carH - 1, carW, 4);
            // body
            g2.setColor(CAR_BODY);
            g2.fillRoundRect(carX, carY, carW, carH, 6, 6);
            // roof
            g2.setColor(new Color(200, 70, 50));
            g2.fillRoundRect(carX + 5, carY - 3, 12, 5, 4, 4);
            // headlight
            g2.setColor(new Color(255, 240, 180));
            g2.fillRect(carX + carW - 2, carY + 2, 2, 2);
            g2.fillRect(carX + carW - 2, carY + carH - 4, 2, 2);
            // wheels
            g2.setColor(new Color(30, 30, 35));
            g2.fillOval(carX + 2, carY + carH - 2, 4, 4);
            g2.fillOval(carX + carW - 6, carY + carH - 2, 4, 4);

            // A second car a bit behind, different color
            int car2X = (int) ((frame * speed + cycle / 2.0) % cycle) - 60;
            int car2Y = carY;
            g2.setColor(new Color(0, 0, 0, 110));
            g2.fillOval(car2X, car2Y + carH - 1, carW, 4);
            g2.setColor(new Color(80, 130, 200));
            g2.fillRoundRect(car2X, car2Y, carW, carH, 6, 6);
            g2.setColor(new Color(60, 100, 160));
            g2.fillRoundRect(car2X + 5, car2Y - 3, 12, 5, 4, 4);
            g2.setColor(new Color(255, 240, 180));
            g2.fillRect(car2X + carW - 2, car2Y + 2, 2, 2);
            g2.fillRect(car2X + carW - 2, car2Y + carH - 4, 2, 2);
            g2.setColor(new Color(30, 30, 35));
            g2.fillOval(car2X + 2, car2Y + carH - 2, 4, 4);
            g2.fillOval(car2X + carW - 6, car2Y + carH - 2, 4, 4);

            // Distant tree silhouettes on the horizon
            int treeBase = groundY + 4;
            for (int i = 0; i < 7; i++) {
                int tx = 30 + i * 90 + (int) ((frame / 200) % 12);
                g2.setColor(GROUND_DK);
                g2.fillOval(tx - 6, treeBase - 14, 12, 14);
                g2.fillRect(tx - 1, treeBase - 4, 2, 4);
            }

            // Dimming card behind the central content for readability
            int cardX = w / 2 - 180;
            int cardW = 360;
            int cardH = 280;
            int cardY = (h - cardH) / 2 - 20;
            g2.setColor(PANEL_BG);
            g2.fillRoundRect(cardX, cardY, cardW, cardH, 20, 20);
            g2.setColor(new Color(255, 255, 255, 24));
            g2.drawRoundRect(cardX, cardY, cardW, cardH, 20, 20);

            g2.dispose();
        }
    }
}
