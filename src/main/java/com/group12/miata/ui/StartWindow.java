package com.group12.miata.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class StartWindow extends JFrame {
    @FunctionalInterface
    public interface StartAction {
        void start() throws Exception;
    }

    @FunctionalInterface
    public interface LoadAction {
        void load(Path path) throws Exception;
    }

    private static final Color BG     = new Color(24, 27, 32);
    private static final Color PANEL  = new Color(34, 39, 46);
    private static final Color CARD   = new Color(43, 49, 58);
    private static final Color TEXT   = new Color(235, 238, 243);
    private static final Color MUTED  = new Color(160, 168, 178);
    private static final Color ACCENT = new Color(230, 178, 89);

    private static final String SAVE_EXTENSION = "json";
    private static final String SAVE_FILTER_DESCRIPTION = "Miata save files (*.json)";

    private final StartAction onNewGame;
    private final LoadAction onLoadGame;
    private JLabel statusLabel;
    private Path lastSaveDir = Path.of("saves");

    public StartWindow(StartAction onNewGame, LoadAction onLoadGame) {
        this.onNewGame = onNewGame;
        this.onLoadGame = onLoadGame;

        setTitle("Miata Transport Tycoon");
        setSize(520, 340);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL);
        header.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("MIATA TRANSPORT TYCOON");
        title.setForeground(ACCENT);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        header.add(title, BorderLayout.WEST);

        return header;
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel();
        center.setBackground(BG);
        center.setBorder(new EmptyBorder(20, 30, 20, 30));
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JLabel hint = new JLabel("Start a new game or load a saved one.");
        hint.setForeground(MUTED);
        hint.setFont(new Font("SansSerif", Font.PLAIN, 12));
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton newGame = accentBtn("New Game");
        newGame.addActionListener(e -> runNewGame());

        JButton loadGame = btn("Load Game");
        loadGame.addActionListener(e -> runLoadGame());

        center.add(hint);
        center.add(Box.createVerticalStrut(18));
        center.add(newGame);
        center.add(Box.createVerticalStrut(10));
        center.add(loadGame);

        return center;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(PANEL);
        footer.setBorder(new EmptyBorder(8, 16, 8, 16));

        statusLabel = new JLabel(" ");
        statusLabel.setForeground(MUTED);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.add(statusLabel, BorderLayout.WEST);

        return footer;
    }

    private void runNewGame() {
        try {
            if (onNewGame != null) {
                onNewGame.start();
            }
            dispose();
        } catch (Exception ex) {
            status("Start failed: " + safeMessage(ex));
        }
    }

    private void runLoadGame() {
        Path path = promptLoadPath();
        if (path == null) {
            status("Load cancelled.");
            return;
        }

        try {
            if (onLoadGame != null) {
                onLoadGame.load(path);
            }
            dispose();
        } catch (Exception ex) {
            status("Load failed: " + safeMessage(ex));
        }
    }

    private Path promptLoadPath() {
        JFileChooser chooser = buildLoadChooser("Load Game");
        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        Path path = chooser.getSelectedFile().toPath();
        lastSaveDir = path.getParent();
        return path;
    }

    private JFileChooser buildLoadChooser(String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setFileFilter(new FileNameExtensionFilter(SAVE_FILTER_DESCRIPTION, SAVE_EXTENSION));
        chooser.setAcceptAllFileFilterUsed(false);
        Path dir = getSaveChooserDirectory();
        if (dir != null) {
            chooser.setCurrentDirectory(dir.toFile());
        }
        return chooser;
    }

    private Path getSaveChooserDirectory() {
        Path dir = lastSaveDir != null ? lastSaveDir : Path.of("saves");
        try {
            Files.createDirectories(dir);
        } catch (Exception ignored) { }
        return dir;
    }

    private void status(String msg) {
        statusLabel.setText(msg == null || msg.isBlank() ? " " : msg);
    }

    private String safeMessage(Exception ex) {
        String msg = ex.getMessage();
        return msg == null || msg.isBlank() ? "Unknown error" : msg;
    }

    private JButton btn(String t) {
        JButton b = new JButton(t);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(false);
        b.setBackground(CARD);
        b.setForeground(TEXT);
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setBorder(new EmptyBorder(10, 20, 10, 20));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(220, 40));
        return b;
    }

    private JButton accentBtn(String t) {
        JButton b = btn(t);
        b.setBackground(ACCENT);
        b.setForeground(new Color(35, 28, 18));
        return b;
    }

    public void showWindow() {
        setVisible(true);
    }
}
