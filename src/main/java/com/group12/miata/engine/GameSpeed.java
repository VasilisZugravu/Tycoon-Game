package com.group12.miata.engine;

public enum GameSpeed {
    PAUSE(0),       
    NORMAL(1000),   
    FAST(500),      
    VERY_FAST(250); 

    public final int tickIntervalMs;
    
    GameSpeed(int tickIntervalMs) { 
        this.tickIntervalMs = tickIntervalMs; 
    }
}