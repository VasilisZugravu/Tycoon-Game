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

    public TrafficLight(int x, int y, int phaseDurationTicks, int ticksUntilSwitch, TrafficLightPhase currentPhase) {
        if (phaseDurationTicks <= 0) {
            throw new IllegalArgumentException("Phase duration must be positive.");
        }
        if (ticksUntilSwitch <= 0) {
            throw new IllegalArgumentException("Ticks until switch must be positive.");
        }

        this.x = x;
        this.y = y;
        this.phaseDurationTicks = phaseDurationTicks;
        this.ticksUntilSwitch = ticksUntilSwitch;
        this.currentPhase = currentPhase == null ? TrafficLightPhase.NS_GREEN : currentPhase;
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

    public boolean canProceed(Direction from, Direction to) {
        if (currentPhase == TrafficLightPhase.NS_GREEN) {
            if (from == Direction.NORTH) {
                return to == Direction.NORTH || to == Direction.EAST || to == Direction.WEST;
            } else if (from == Direction.SOUTH) {
                return false;
            }
            return false;
        } else {
            if (from == Direction.EAST) {
                return to == Direction.EAST || to == Direction.NORTH || to == Direction.SOUTH;
            } else if (from == Direction.WEST) {
                return false;
            }
            return false;
        }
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