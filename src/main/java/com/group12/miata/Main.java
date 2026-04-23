package com.group12.miata;

import java.util.Scanner;

import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.logic.vehicles.Pathfinder;
import com.group12.miata.logic.vehicles.TrafficController;
import com.group12.miata.map.GameMap;
import com.group12.miata.ui.MainWindow;

public class Main {
    public static void main(String[] args) {

        System.out.println("Mini Transport Tycoon");
        System.out.println("Commands: normal | fast | veryfast | pause | payforest yes | payforest no | quit");

        GameMap map = new GameMap();
        GameEngine engine = new GameEngine(map);
        EconManager economy = new EconManager(50_000);
        engine.setEconomy(economy);
        TrafficLightManager trafficLightManager = new TrafficLightManager(map, economy, 500);
        engine.setTrafficLightManager(trafficLightManager);
        StopManager stopManager = new StopManager(economy, map);

        // Giorgos' vehicle systems
        TrafficController trafficController = new TrafficController(trafficLightManager);
        Pathfinder pathFinder = new Pathfinder(map);
        FleetManager fleetManager = new FleetManager(economy, map, trafficController, pathFinder);

        Thread engineThread = new Thread(engine);
        engineThread.start();

        MainWindow window = new MainWindow(engine, map, economy, trafficLightManager, stopManager, fleetManager, trafficController);
        window.showWindow();

        Scanner scanner = new Scanner(System.in);
        while (scanner.hasNextLine()) {
            String input = scanner.nextLine().trim().toLowerCase();
            switch (input) {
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
                    System.out.println("Unknown command. Try: normal | fast | veryfast | pause | payforest yes | payforest no | quit");
            }
        }
        scanner.close();

        // Keep main thread alive until the engine stops (e.g. window closed via EXIT_ON_CLOSE)
        try { engineThread.join(); } catch (InterruptedException ignored) {}
    }
}
// fixed main