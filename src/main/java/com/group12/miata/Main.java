package com.group12.miata;


import java.nio.file.Path;
import javax.swing.SwingUtilities;
import com.group12.miata.map.GameMap;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.persistence.SaveService;
import com.group12.miata.ui.MainWindow;
import com.group12.miata.ui.StartWindow;
import com.group12.miata.util.GameLog;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::showStartMenu);
    }

    private static void showStartMenu() {
        StartWindow startWindow = new StartWindow(
                () -> launchGame(null),
                Main::launchGame
        );
        startWindow.showWindow();
    }

    private static void launchGame(Path loadPath) throws Exception {
        GameLog.log("Main: launching new game" + (loadPath == null ? "" : " from save " + loadPath));
        GameMap map = new GameMap();
        GameEngine engine = new GameEngine(map);
        EconManager economy = new EconManager(75000);
        engine.setEconomy(economy);

        TrafficLightManager trafficLightManager = new TrafficLightManager(map, economy, 500);
        engine.setTrafficLightManager(trafficLightManager);

        java.util.List<com.group12.miata.persistence.CityPlacement> loadedPlacements = null;
        if (loadPath != null) {
            try {
                loadedPlacements = SaveService.load(loadPath, engine, map, economy, trafficLightManager);
            } catch (Exception e) {
                System.err.println("Failed to load save: " + e.getMessage());
                javax.swing.JOptionPane.showMessageDialog(null,
                        "Could not load \"" + loadPath.getFileName() + "\":\n" + e.getMessage()
                                + "\n\nStarting a new game instead.",
                        "Load failed", javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        }

        Thread engineThread = new Thread(engine, "game-engine");
        engineThread.start();

        GameLog.log("Main: showing main window");
        MainWindow window = new MainWindow(engine, map, economy);
        if (loadedPlacements != null) {
            // Sync the UI (sprite placements, map cache, speed buttons) with the loaded game.
            window.applyLoadedCityPlacements(loadedPlacements);
        }
        window.showWindow();
    }
}
