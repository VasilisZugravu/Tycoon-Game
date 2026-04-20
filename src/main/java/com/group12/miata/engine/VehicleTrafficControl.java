package com.group12.miata.engine;

public interface VehicleTrafficControl {
    
    boolean hasTrafficLight(int x, int y);
    
    int getDirectionTrafficLightState(int x, int y, Direction direction);
}
