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
        GameMap map = new GameMap();
        GameEngine engine = new GameEngine(map);
        EconManager economy = new EconManager(40000);
        engine.setEconomy(economy);

        TrafficLightManager trafficLightManager = new TrafficLightManager(map, economy, 500);
        engine.setTrafficLightManager(trafficLightManager);

        if (loadPath != null) {
            SaveService.load(loadPath, engine, map, economy, trafficLightManager);
        }

        Thread engineThread = new Thread(engine, "game-engine");
        engineThread.start();

        MainWindow window = new MainWindow(engine, map, economy);
        window.showWindow();
    }
}
