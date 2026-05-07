package com.group12.miata;

import java.nio.file.Path;
import java.util.Scanner;
import com.group12.miata.map.GameMap;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.persistence.SaveService;
import com.group12.miata.ui.MainWindow;

public class Main {
    public static void main(String[] args) {
        System.out.println("Mini Transport Tycoon");
        System.out.println("Commands: normal | fast | veryfast | pause | payforest yes | payforest no | save [file] | load [file] | quit");

        GameMap map = new GameMap();
        GameEngine engine = new GameEngine(map);
        EconManager economy = new EconManager(40000);
        engine.setEconomy(economy);
        TrafficLightManager trafficLightManager = new TrafficLightManager(map, economy, 500);
        engine.setTrafficLightManager(trafficLightManager);

        Thread engineThread = new Thread(engine);
        engineThread.start();

        MainWindow window = new MainWindow(engine, map, economy);
        window.showWindow();

        Scanner scanner = new Scanner(System.in);
        while (true) {
            String input = scanner.nextLine().trim();
            String lower = input.toLowerCase();

            if (lower.startsWith("save")) {
                Path path = parsePath(input, "save", "savegame.json");
                GameSpeed previous = engine.getSpeed();
                engine.setSpeed(GameSpeed.PAUSE);
                try {
                    SaveService.save(path, engine, map, economy, trafficLightManager);
                    System.out.println("Saved game to: " + path.toAbsolutePath());
                } catch (Exception e) {
                    System.out.println("Save failed: " + e.getMessage());
                } finally {
                    engine.setSpeed(previous);
                }
                continue;
            }

            if (lower.startsWith("load")) {
                Path path = parsePath(input, "load", "savegame.json");
                engine.setSpeed(GameSpeed.PAUSE);
                try {
                    SaveService.load(path, engine, map, economy, trafficLightManager);
                    System.out.println("Loaded game from: " + path.toAbsolutePath());
                } catch (Exception e) {
                    System.out.println("Load failed: " + e.getMessage());
                }
                continue;
            }

            switch (lower) {
                case "pause":
                    engine.setSpeed(GameSpeed.PAUSE);
                    break;
                case "normal":
                    engine.setSpeed(GameSpeed.NORMAL);
                    break;
                case "fast":
                    engine.setSpeed(GameSpeed.FAST);
                    break;
                case "veryfast":
                    engine.setSpeed(GameSpeed.VERY_FAST);
                    break;
                case "quit":
                    engine.stopEngine();
                    System.out.println("Game stopped. Goodbye!");
                    scanner.close();
                    return;
                case "payforest yes":
                    System.out.println("Forest payment decision: " + engine.respondToForestRoadPayment(true));
                    break;
                case "payforest no":
                    System.out.println("Forest payment decision: " + engine.respondToForestRoadPayment(false));
                    break;
                default:
                    System.out.println("Unknown command. Try: normal | fast | veryfast | pause | payforest yes | payforest no | save [file] | load [file] | quit");
            }
        }
    }

    private static Path parsePath(String input, String prefix, String defaultFile) {
        String[] parts = input.trim().split("\\s+", 2);
        if (parts.length < 2 || parts[1].isBlank()) {
            return Path.of(defaultFile);
        }
        return Path.of(parts[1].trim());
    }
}
