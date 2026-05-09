package com.group12.miata.logic.vehicles;

import com.group12.miata.engine.Direction;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.transport.FreightType;

import java.util.List;

public record VehicleSnapshot(
        int id,
        String modelKey,
        VehicleType type,
        VehicleState state,
        long age,
        long health,
        LaneSnapshot currentLane,
        List<LaneSnapshot> route,
        List<StopSnapshot> stopSequence,
        List<StopSnapshot> newSequence,
        List<StopSnapshot> savedStopSequence,
        List<StopSnapshot> savedNewSequence,
        boolean idleRequested,
        boolean garageArrival,
        boolean repairCompletion,
        int ticksRemaining,
        CargoSnapshot cargo
) {
    public record LaneSnapshot(int x, int y, Direction direction) { }

    public record StopSnapshot(int x, int y, CargoType type) { }

    public record CargoSnapshot(Integer passengers, FreightType freightType, Integer fillLevel) { }
}
