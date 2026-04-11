package com.group12.miata.engine;

/**
 * Vehicle Traffic Control Interface
 * 
 * For Vehicle Logic Developer
 * 
 * This interface defines the traffic light API for vehicle movement logic.
 * Use this when implementing vehicle pathfinding and movement at intersections.
 */
public interface VehicleTrafficControl {

    /**
     * Check if vehicle can proceed through an intersection.
     * 
     * USAGE:
     * ------
     * Direction moveDir = getTileDirection(currentX, currentY, nextX, nextY);
     * 
     * if (trafficLightManager.canVehicleProceed(nextX, nextY, moveDir, moveDir)) {
     *     vehicle.move(nextX, nextY);
     * } else {
     *     vehicle.wait();
     * }
     * 

     * 
     * BEHAVIOR:
     * ---------
     * - If no traffic light: returns true (uncontrolled intersection)
     * - If traffic light exists: checks direction rules
     * 
     * PHASE RULES:
     * ---------
     * NS_GREEN: North/South can move, East/West blocked
     * EW_GREEN: East/West can move, North/South blocked
     * 
     * All movements allowed when green: straight, left turn, right turn
     * Opposite direction always blocked: safety rule
     */
    boolean canVehicleProceed(int x, int y, Direction from, Direction to);

   
    TrafficLight getTrafficLight(int x, int y);

    
    boolean hasTrafficLight(int x, int y);
}
