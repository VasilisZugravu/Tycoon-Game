package com.group12.miata.engine;

public enum GameSpeed {
    PAUSE(0),       
    NORMAL(200),   
    FAST(100),      
    VERY_FAST(50); 

    public final int tickIntervalMs;
    
    GameSpeed(int tickIntervalMs) { 
        this.tickIntervalMs = tickIntervalMs; 
    }
}