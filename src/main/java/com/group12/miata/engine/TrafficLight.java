package com.group12.miata.engine;

public class TrafficLight {
    private final int x;
    private final int y;
    private int phaseDurationTicks;
    private int ticksUntilSwitch;
    private TrafficLightPhase currentPhase;

    public TrafficLight(int x, int y, int phaseDurationTicks) {
        if (phaseDurationTicks <= 0) {
            throw new IllegalArgumentException("Phase duration must be positive.");
        }

        this.x = x;
        this.y = y;
        this.phaseDurationTicks = phaseDurationTicks;
        this.ticksUntilSwitch = phaseDurationTicks;
        this.currentPhase = TrafficLightPhase.NS_GREEN;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getPhaseDurationTicks() {
        return phaseDurationTicks;
    }

    public int getTicksUntilSwitch() {
        return ticksUntilSwitch;
    }

    public TrafficLightPhase getCurrentPhase() {
        return currentPhase;
    }

    public void setPhaseDurationTicks(int phaseDurationTicks) {
        if (phaseDurationTicks <= 0) {
            throw new IllegalArgumentException("Phase duration must be positive.");
        }

        this.phaseDurationTicks = phaseDurationTicks;
        this.ticksUntilSwitch = phaseDurationTicks;
    }

    public void tick() {
        ticksUntilSwitch--;
        if (ticksUntilSwitch <= 0) {
            currentPhase = currentPhase == TrafficLightPhase.NS_GREEN
                    ? TrafficLightPhase.EW_GREEN
                    : TrafficLightPhase.NS_GREEN;
            ticksUntilSwitch = phaseDurationTicks;
        }
    }
}