package com.group12.miata.engine;

import com.group12.miata.logic.economy.Econ;
import com.group12.miata.map.GameMap;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class TrafficLightManager implements Tickable, VehicleTrafficControl {
    private final GameMap map;
    private final Econ economy;
    private final int trafficLightPrice;
    private final Map<String, TrafficLight> trafficLights = new HashMap<>();
    private long nextTick = 0L;

    public TrafficLightManager(GameMap map, Econ economy, int trafficLightPrice) {
        this.map = map;
        this.economy = economy;
        this.trafficLightPrice = trafficLightPrice;
    }

    public TrafficLightBuildResult purchaseAndPlaceTrafficLight(int x, int y, int phaseDurationTicks) {
        if (!map.isInBounds(x, y)) {
            return TrafficLightBuildResult.ERROR_OUT_OF_BOUNDS;
        }

        if (phaseDurationTicks <= 0) {
            return TrafficLightBuildResult.ERROR_INVALID_PHASE_DURATION;
        }

        String key = key(x, y);
        if (trafficLights.containsKey(key)) {
            return TrafficLightBuildResult.ERROR_ALREADY_HAS_TRAFFIC_LIGHT;
        }

        if (!map.isCrossroad(x, y)) {
            return TrafficLightBuildResult.ERROR_NOT_ON_CROSSROAD;
        }

        if (!economy.spendBalance(trafficLightPrice)) {
            return TrafficLightBuildResult.ERROR_NOT_ENOUGH_MONEY;
        }

        trafficLights.put(key, new TrafficLight(x, y, phaseDurationTicks));
        return TrafficLightBuildResult.SUCCESS;
    }

    public TrafficLightBuildResult setPhaseDuration(int x, int y, int phaseDurationTicks) {
        if (phaseDurationTicks <= 0) {
            return TrafficLightBuildResult.ERROR_INVALID_PHASE_DURATION;
        }

        TrafficLight light = trafficLights.get(key(x, y));
        if (light == null) {
            return TrafficLightBuildResult.ERROR_NOT_FOUND;
        }

        light.setPhaseDurationTicks(phaseDurationTicks);
        return TrafficLightBuildResult.SUCCESS;
    }

    public TrafficLight getTrafficLight(int x, int y) {
        return trafficLights.get(key(x, y));
    }

    public boolean hasTrafficLight(int x, int y) {
        return trafficLights.containsKey(key(x, y));
    }

    public int getDirectionTrafficLightState(int x, int y, Direction direction) {
        TrafficLight light = getTrafficLight(x, y);
        TrafficLightPhase phase = light.getCurrentPhase();
        
        if (phase == TrafficLightPhase.NS_GREEN) {
            if (direction == Direction.NORTH || direction == Direction.SOUTH) {
                return 1;  // Green
            } else {
                return 0;  // Red
            }
        } else {  // EW_GREEN
            if (direction == Direction.EAST || direction == Direction.WEST) {
                return 1;  // Green
            } else {
                return 0;  // Red
            }
        }
    }

    public Collection<TrafficLight> getAllTrafficLights() {
        return Collections.unmodifiableCollection(trafficLights.values());
    }

    public void clearTrafficLights() {
        trafficLights.clear();
    }

    /** Removes the traffic light at (x, y); returns true if one existed. */
    public boolean removeTrafficLight(int x, int y) {
        return trafficLights.remove(key(x, y)) != null;
    }

    public void addTrafficLight(TrafficLight light) {
        if (light == null) {
            return;
        }
        trafficLights.put(key(light.getX(), light.getY()), light);
    }

    public void tickAll() {
        for (TrafficLight light : trafficLights.values()) {
            light.tick();
        }
    }

    @Override
    public void onTick(TickContext context) {
        tickAll();
    }

    @Override
    public long getNextTick() {
        return nextTick;
    }

    @Override
    public void setNextTick(long nextTick) {
        this.nextTick = Math.max(0L, nextTick);
    }

    public boolean canVehicleProceed(int x, int y, Direction from, Direction to) {
        TrafficLight light = getTrafficLight(x, y);
        if (light == null) {
            return true;
        }
        return light.canProceed(from, to);
    }

    private String key(int x, int y) {
        return x + ":" + y;
    }
}