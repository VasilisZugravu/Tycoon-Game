package com.group12.miata.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.BevelBorder;
import javax.swing.border.EmptyBorder;

public class SelectedTilePanel extends JPanel {
    private static final Color PANEL_BG    = new Color(54, 46, 38);
    private static final Color BLOCK_BG    = new Color(68, 58, 48);
    private static final Color BEVEL_HI    = new Color(118, 104, 88);
    private static final Color BEVEL_LO    = new Color(14, 11, 8);
    private static final Color TEXT        = new Color(245, 238, 220);
    private static final Color MUTED       = new Color(195, 182, 162);
    private static final Color SOFT        = new Color(148, 136, 118);
    private static final Color ACTIVE      = new Color(248, 204, 52);
    private static final Color HDR_BG      = new Color(42, 35, 25);  // panel header bg
    private final JLabel sectionTitleLabel;
    private final JLabel subtitleLabel;
    private final JLabel coordLabel;
    private final JLabel typeLabel;
    private final JLabel buildableLabel;
    private final JLabel connectionLabel;
    private final JLabel valueLabel;
    private final JTextArea detailsArea;
    private JPanel actionPanel;
    private GameUiController controller;
    private GameMapPanel mapPanel;

    public SelectedTilePanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(PANEL_BG);
        setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED, BEVEL_HI, BEVEL_LO));

        // — Header strip (dark, like tycoon panel title)
        JPanel headerStrip = new JPanel(new BorderLayout(0, 4));
        headerStrip.setOpaque(true);
        headerStrip.setBackground(HDR_BG);
        headerStrip.setBorder(new EmptyBorder(8, 12, 8, 12));

        sectionTitleLabel = new JLabel("TILE INSPECTOR");
        sectionTitleLabel.setForeground(ACTIVE);
        sectionTitleLabel.setFont(new Font("Roboto", Font.BOLD, 15));

        subtitleLabel = new JLabel("Select a tile to inspect");
        subtitleLabel.setForeground(SOFT);
        subtitleLabel.setFont(new Font("Roboto", Font.PLAIN, 11));

        headerStrip.add(sectionTitleLabel, BorderLayout.NORTH);
        headerStrip.add(subtitleLabel, BorderLayout.SOUTH);

        // — Info grid
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setOpaque(true);
        infoPanel.setBackground(BLOCK_BG);
        infoPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createBevelBorder(BevelBorder.LOWERED, BEVEL_LO, BEVEL_HI),
                new EmptyBorder(10, 12, 10, 12)
        ));

        coordLabel      = createInfoRow("📍 Location", "-");
        typeLabel       = createInfoRow("🔷 Type", "-");
        buildableLabel  = createInfoRow("🔨 Buildable", "-");
        connectionLabel = createInfoRow("🔗 Connection", "-");
        valueLabel      = createInfoRow("💰 Value", "-");

        infoPanel.add(coordLabel);
        infoPanel.add(Box.createVerticalStrut(7));
        infoPanel.add(typeLabel);
        infoPanel.add(Box.createVerticalStrut(7));
        infoPanel.add(buildableLabel);
        infoPanel.add(Box.createVerticalStrut(7));
        infoPanel.add(connectionLabel);
        infoPanel.add(Box.createVerticalStrut(7));
        infoPanel.add(valueLabel);

        // — Description area
        detailsArea = new JTextArea();
        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsArea.setBackground(BLOCK_BG);
        detailsArea.setForeground(MUTED);
        detailsArea.setFont(new Font("Roboto", Font.PLAIN, 12));
        detailsArea.setBorder(new EmptyBorder(10, 12, 10, 12));
        detailsArea.setText("A world tile overview will appear here.");

        JScrollPane scrollPane = new JScrollPane(detailsArea);
        scrollPane.setBorder(BorderFactory.createBevelBorder(BevelBorder.LOWERED, BEVEL_LO, BEVEL_HI));
        scrollPane.getViewport().setBackground(BLOCK_BG);

        // — Action buttons panel (for delete, assign route, etc.)
        actionPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        actionPanel.setOpaque(true);
        actionPanel.setBackground(BLOCK_BG);
        actionPanel.setBorder(BorderFactory.createBevelBorder(BevelBorder.LOWERED, BEVEL_LO, BEVEL_HI));
        actionPanel.setVisible(false); // hidden by default

        JPanel bodyPanel = new JPanel(new BorderLayout(0, 8));
        bodyPanel.setOpaque(false);
        bodyPanel.setBorder(new EmptyBorder(8, 8, 8, 8));
        bodyPanel.add(infoPanel, BorderLayout.NORTH);
        bodyPanel.add(scrollPane, BorderLayout.CENTER);
        bodyPanel.add(actionPanel, BorderLayout.SOUTH);

        add(headerStrip, BorderLayout.NORTH);
        add(bodyPanel, BorderLayout.CENTER);
    }

    public void setController(GameUiController controller) {
        this.controller = controller;
    }
    
    public void setMapPanel(GameMapPanel mapPanel) {
        this.mapPanel = mapPanel;
    }

    private JLabel createInfoRow(String label, String value) {
        JLabel infoLabel = new JLabel(
            "<html><span style='color:#9A8A78'>" + label + "</span>  "
            + "<span style='color:#F5EEE0'><b>" + value + "</b></span></html>"
        );
        infoLabel.setFont(new Font("Roboto", Font.PLAIN, 12));
        return infoLabel;
    }

    private JLabel createInfoLabel(String label, String value) {
        return createInfoRow(label, value);
    }

    private JButton createActionButton(String text) {
        JButton button = new JButton(text);
        button.setEnabled(false);
        button.setFocusPainted(false);
        button.setBackground(new Color(51, 51, 51));
        button.setForeground(new Color(150, 150, 150));
        button.setFont(new Font("Roboto", Font.BOLD, 12));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(23, 23, 23)),
                        BorderFactory.createLineBorder(new Color(74, 74, 74))
                ),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        return button;
    }

    public void setTile(UiTile tile) {
        actionPanel.setVisible(false); // hide action buttons for regular tiles
        actionPanel.removeAll();
        
        if (tile == null) {
            sectionTitleLabel.setText("TILE INSPECTOR");
            subtitleLabel.setText("Select a tile to inspect");
            updateRow(coordLabel,      "📍 Location",   "-");
            updateRow(typeLabel,       "🔷 Type",        "-");
            updateRow(buildableLabel,  "🔨 Buildable",   "-");
            updateRow(connectionLabel, "🔗 Connection",  "-");
            updateRow(valueLabel,      "💰 Value",       "-");
            detailsArea.setText("A world tile overview will appear here.");
            return;
        }

        sectionTitleLabel.setText(getPanelTitle(tile));
        subtitleLabel.setText(getSubtitle(tile));
        updateRow(coordLabel,      "📍 Location",   "(" + tile.getX() + ", " + tile.getY() + ")");
        updateRow(typeLabel,       "🔷 Type",        getTypeText(tile.getType()));
        updateRow(buildableLabel,  "🔨 Buildable",   getBuildableText(tile.getType()));
        updateRow(connectionLabel, "🔗 Connection",  getConnectionText(tile.getType()));
        updateRow(valueLabel,      "💰 Value",       getValueText(tile.getType()));
        detailsArea.setText(getDescription(tile));
    }

    private void updateRow(JLabel label, String key, String value) {
        label.setText(
            "<html><span style='color:#9A8A78'>" + key + "</span>&nbsp;&nbsp;"
            + "<span style='color:#F5EEE0'><b>" + value + "</b></span></html>"
        );
    }

    private String getPanelTitle(UiTile tile) {
        return switch (tile.getType()) {
            case CITY         -> "CITY - " + getNamedLocation(tile.getX(), tile.getY());
            case INDUSTRY     -> "INDUSTRY - " + getNamedLocation(tile.getX(), tile.getY());
            case ROAD         -> "ROAD SEGMENT";
            case EMPTY        -> "OPEN LAND";
            case FOREST       -> "FOREST";
            case BUS_STOP     -> "BUS STOP";
            case FREIGHT_STOP -> "FREIGHT STOP";
            case GARAGE       -> "GARAGE";
        };
    }

    private String getSubtitle(UiTile tile) {
        return switch (tile.getType()) {
            case CITY         -> "Urban center";
            case INDUSTRY     -> "Production site";
            case ROAD         -> "Connected to network";
            case EMPTY        -> "Ready for development";
            case FOREST       -> "Dense woodland";
            case BUS_STOP     -> "Passenger transport stop";
            case FREIGHT_STOP -> "Cargo transport stop";
            case GARAGE       -> "Vehicle depot";
        };
    }

    private String getTypeText(UiTileType type) {
        return switch (type) {
            case EMPTY        -> "Open terrain";
            case ROAD         -> "Transport route";
            case CITY         -> "Urban area";
            case INDUSTRY     -> "Industry";
            case FOREST       -> "Forest";
            case BUS_STOP     -> "Bus Stop";
            case FREIGHT_STOP -> "Freight Stop";
            case GARAGE       -> "Garage";
        };
    }

    private String getBuildableText(UiTileType type) {
        return switch (type) {
            case EMPTY, FOREST                                       -> "Yes (extra cost for forest)";
            case ROAD, CITY, INDUSTRY, BUS_STOP, FREIGHT_STOP, GARAGE -> "No";
        };
    }

    private String getConnectionText(UiTileType type) {
        return switch (type) {
            case EMPTY        -> "No network";
            case ROAD         -> "Supports traffic flow";
            case CITY         -> "Passenger hub";
            case INDUSTRY     -> "Freight demand";
            case FOREST       -> "No network";
            case BUS_STOP     -> "Passenger pickup/dropoff";
            case FREIGHT_STOP -> "Cargo loading/unloading";
            case GARAGE       -> "Vehicle depot";
        };
    }

    private String getValueText(UiTileType type) {
        return switch (type) {
            case EMPTY        -> "$100";
            case ROAD         -> "$240";
            case CITY         -> "$8,500";
            case INDUSTRY     -> "$12,000";
            case FOREST       -> "$350 (+ clearing)";
            case BUS_STOP     -> "$300";
            case FREIGHT_STOP -> "$500";
            case GARAGE       -> "$2,000";
        };
    }

    private String getDescription(UiTile tile) {
        return switch (tile.getType()) {
            case EMPTY        -> "Open terrain ready for development. Build options can expand the network from this parcel.";
            case ROAD         -> "This road segment is part of the transport network and can support future traffic systems.";
            case CITY         -> "A populated city zone. Generates transport demand, growth pressure, and passenger movement.";
            case INDUSTRY     -> "An industrial site that benefits from reliable road access and future freight links.";
            case FOREST       -> "Dense forest. A road can be built here but requires clearing costs on top of the standard build fee.";
            case BUS_STOP     -> "A bus stop for passenger transport. Buses pick up and drop off riders here, generating ticket revenue.";
            case FREIGHT_STOP -> "A freight stop for cargo transport. Trucks load and unload goods to connect industries and cities.";
            case GARAGE       -> "A vehicle garage. Vehicles are stored and dispatched from here. Use the dealership to buy new vehicles.";
        };
    }

    private String getNamedLocation(int x, int y) {
        if (x >= 4 && x <= 6 && y >= 4 && y <= 6) {
            return "WESTHAVEN";
        }
        if (x >= 20 && x <= 22 && y >= 10 && y <= 12) {
            return "NORTHPORT";
        }
        if (x >= 35 && x <= 37 && y >= 30 && y <= 32) {
            return "SOUTHGATE";
        }
        if (x >= 28 && x <= 29 && y >= 8 && y <= 9) {
            return "IRON MINE";
        }
        if (x >= 40 && x <= 41 && y >= 18 && y <= 19) {
            return "STEEL WORKS";
        }
        if (x >= 15 && x <= 16 && y >= 38 && y <= 39) {
            return "LOGISTICS YARD";
        }
        return "LOCAL ZONE";
    }

    // ── Vehicle / Garage display ──────────────────────────────────────────────

    public void showVehicleInfo(com.group12.miata.logic.vehicles.Vehicle vehicle) {
        if (vehicle == null) return;
        sectionTitleLabel.setText("VEHICLE #" + vehicle.getId());
        subtitleLabel.setText(vehicle.getType() + " - " + vehicle.getModel());
        updateRow(coordLabel,      "📍 Location",   "(" + vehicle.getCurrentPosition().x() + ", " + vehicle.getCurrentPosition().y() + ")");
        updateRow(typeLabel,       "🚗 Type",       vehicle.getType().toString());
        updateRow(buildableLabel,  "📦 Capacity",   String.valueOf(vehicle.getCapacity()));
        updateRow(connectionLabel, "⚙️ State",      vehicle.getState().toString());
        updateRow(valueLabel,      "🧭 Direction",  vehicle.getDirection().toString());
        detailsArea.setText("This vehicle is part of your fleet. Model: " + vehicle.getModel());
        
        // Show action buttons
        actionPanel.removeAll();
        
        // Assign Route button
        JButton assignRouteButton = createActionButton("🗺️ Assign Route");
        assignRouteButton.setEnabled(true);
        assignRouteButton.setBackground(new Color(70, 130, 180)); // Steel blue
        assignRouteButton.setForeground(Color.WHITE);
        assignRouteButton.addActionListener(e -> {
            if (controller != null && mapPanel != null) {
                controller.enterAssignRouteMode(vehicle);
                mapPanel.setMode(UiMode.ASSIGN_ROUTE);
                javax.swing.JOptionPane.showMessageDialog(this, 
                    "Click stops to build route.\nPress ENTER to confirm or ESC to cancel.", 
                    "Assign Route Mode", 
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
            }
        });
        actionPanel.add(assignRouteButton);
        
        // Delete button
        JButton deleteButton = createActionButton("❌ Sell Vehicle");
        deleteButton.setEnabled(true);
        deleteButton.setBackground(new Color(180, 50, 50));
        deleteButton.setForeground(Color.WHITE);
        deleteButton.addActionListener(e -> {
            if (controller != null && controller.removeVehicle(vehicle)) {
                javax.swing.JOptionPane.showMessageDialog(this, 
                    "Vehicle #" + vehicle.getId() + " sold!", 
                    "Vehicle Sold", 
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
                setTile(null); // clear panel
            }
        });
        actionPanel.add(deleteButton);
        
        actionPanel.setVisible(true);
        actionPanel.revalidate();
        actionPanel.repaint();
    }

    public void showGarageInfo(int x, int y, java.util.List<com.group12.miata.logic.vehicles.Vehicle> vehicles) {
        sectionTitleLabel.setText("GARAGE");
        subtitleLabel.setText("Vehicle depot at (" + x + "," + y + ")");
        updateRow(coordLabel,      "📍 Location",   "(" + x + ", " + y + ")");
        updateRow(typeLabel,       "🏠 Type",       "Garage");
        updateRow(buildableLabel,  "🚗 Vehicles",   String.valueOf(vehicles.size()));
        updateRow(connectionLabel, "💰 Value",     "$500");
        updateRow(valueLabel,      "🔧 Status",    vehicles.isEmpty() ? "Empty" : "Active");
        StringBuilder sb = new StringBuilder("Owned vehicles:\n");
        if (vehicles.isEmpty()) {
            sb.append("No vehicles yet. Click to buy one!");
        } else {
            for (com.group12.miata.logic.vehicles.Vehicle v : vehicles) {
                sb.append("• #").append(v.getId()).append(" ")
                  .append(v.getType()).append(" - ")
                  .append(v.getModel()).append("\n");
            }
        }
        detailsArea.setText(sb.toString());
    }
}
