package com.group12.miata.persistence;

import com.group12.miata.engine.Direction;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.engine.TrafficLightPhase;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.logic.vehicles.VehicleSnapshot;
import com.group12.miata.map.IndustryType;
import com.group12.miata.map.TileType;

import java.util.List;
import java.util.Map;
import com.group12.miata.persistence.CityPlacement;

public record GameState(
        int version,
        int tickCount,
        GameSpeed speed,
        Integer pendingForestX,
        Integer pendingForestY,
        int economyBalance,
        int loanBalance,
        MapState map,
        List<StopState> busStops,
        List<StopState> freightStops,
        List<TrafficLightState> trafficLights,
        List<GarageState> garages,
        List<VehicleSnapshot> vehicles,
        List<IndustryState> industries,
        List<CityPlacement> cityPlacements,
        List<CityState> cities,
        FinanceState finances
) {
    public record MapState(int width, int height, List<TileState> tiles) { }

    public record TileState(int x, int y, TileType type, IndustryType industryType, boolean cityDriveable) { }

    public record StopState(int x, int y, CargoType type, boolean active) { }

    public record TrafficLightState(int x, int y, int phaseDurationTicks, int ticksUntilSwitch, TrafficLightPhase phase) { }

    public record GarageState(int x, int y, Direction direction, Integer currentVehicleId, List<Integer> waitingVehicleIds) { }

    public record IndustryState(int anchorX, int anchorY, IndustryType type, Map<FreightType, Integer> incoming, Map<FreightType, Integer> outgoing, long nextTick) { }

    /** A city's persistent state, keyed by the top-left tile of its region. */
    public record CityState(int anchorX, int anchorY, int population) { }

    /** Yearly profit-and-loss counters so the finance panel survives a reload. */
    public record FinanceState(long incomeThisYear, long expensesThisYear, long incomeLastYear, long expensesLastYear) { }
}
