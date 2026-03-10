package com.group12.miata;

import java.util.Scanner;
import com.group12.miata.map.GameMap;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
//import ui.StatusWindow;

public class Main {
    public static void main(String[] args) {

        System.out.println("Mini Transport Tycoon");
        System.out.println("Commands: normal | fast | veryfast | pause | quit");
        /*
        System.out.println("=============================");
        System.out.println("Map colours:");
        System.out.println("  Tan   = Empty");
        System.out.println("  Gray  = Road");
        System.out.println("  Blue  = City");
        System.out.println("  Red   = Industry");
        System.out.println("  Green = Forest");
        System.out.println("=============================");
        System.out.println();
        */

        GameMap map = new GameMap();
        // StatusWindow statusWindow = new StatusWindow(map);
        GameEngine engine = new GameEngine(map/*, statusWindow*/);

        Thread engineThread = new Thread(engine);
        engineThread.start();

        Scanner scanner = new Scanner(System.in);
        while (true) {
            String input = scanner.nextLine().trim().toLowerCase();
            switch (input) {
                case "pause":    engine.setSpeed(GameSpeed.PAUSE);      break;
                case "normal":   engine.setSpeed(GameSpeed.NORMAL);     break;
                case "fast":     engine.setSpeed(GameSpeed.FAST);       break;
                case "veryfast": engine.setSpeed(GameSpeed.VERY_FAST);  break;
                case "quit":
                    engine.stopEngine();
                    // statusWindow.close();
                    System.out.println("Game stopped. Goodbye!");
                    scanner.close();
                    return;
                default:
                    System.out.println("Unknown command. Try: normal | fast | veryfast | pause | quit");
            }
        }
    }
}