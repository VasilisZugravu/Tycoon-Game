package com.group12.miata.logic.vehicles;

import com.group12.miata.engine.Tickable;
import com.group12.miata.engine.TickContext;
import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.map.GameMap;
import com.group12.miata.engine.Direction;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public abstract class BaseVehicle implements Vehicle, Tickable {
    private long age;
    private long health;
    private final long maxHealth;

    private final int id;
    private final int capacity;
    protected final VehicleType type;

    protected VehicleState state;
    protected final VehicleSpecs specs;
    protected Lane currentLane;

    protected Queue<Lane> route; // Route to next stop (or to garage)
    protected Queue<Stop> stopSequence; // The whole route as assigned by player
    protected Queue<Stop> newSequence; // The vehicle will finish the current then apply this

    // Will be needed when maintenance
    private Queue<Stop> savedStopSequence;
    private Queue<Stop> savedNewSequence;

    private long nextTick;
    private long lastRun = -1; // Start from -1 so it definitely runs the first time
    private static int idCounter = 1;
    private int ticksRemaining = 0;
    private static final int RUNNING_COST_INTERVAL = 10; // ticks between upkeep charges

    // Flags - will be needed later
    private boolean idleRequested = false;
    private boolean garageArrival = false;
    private boolean repairCompletion = false;

    protected GameMap gameMap;
    protected TrafficController trafficController;
    protected Pathfinder pathFinder;
    private FleetManager fleetManager;

    protected BaseVehicle(VehicleSpecs specs, GameMap gameMap, TrafficController trafficController, Pathfinder pathFinder, FleetManager fleetManager) {
        this(specs, gameMap, trafficController, pathFinder, fleetManager, idCounter++);
    }

    protected BaseVehicle(VehicleSpecs specs, GameMap gameMap, TrafficController trafficController, Pathfinder pathFinder, FleetManager fleetManager, int forcedId) {
        this.gameMap = gameMap;
        this.trafficController = trafficController;
        this.pathFinder = pathFinder;
        this.fleetManager = fleetManager;

        this.state = VehicleState.IDLE;
        this.age = 0;
        this.id = forcedId;
        if (forcedId >= idCounter) {
            idCounter = forcedId + 1;
        }

        this.specs = specs;
        this.type = specs.type();
        this.capacity = specs.capacity();
        this.maxHealth = specs.maxWear();
        this.health = this.maxHealth;

        this.route = new LinkedList<>();
        this.stopSequence = new LinkedList<>();
        this.newSequence = new LinkedList<>();
        this.savedStopSequence = new LinkedList<>();
        this.savedNewSequence = new LinkedList<>();
    }

    public VehicleSnapshot toSnapshot() {
        String modelKey = null;
        for (VehicleModels m : VehicleModels.values()) {
            if (m.getSpecs().equals(specs)) {
                modelKey = m.name();
                break;
            }
        }

        return new VehicleSnapshot(
                id,
                modelKey,
                type,
                state,
                age,
                health,
                currentLane == null ? null : new VehicleSnapshot.LaneSnapshot(currentLane.x(), currentLane.y(), currentLane.direction()),
                toLaneSnapshots(route),
                toStopSnapshots(stopSequence),
                toStopSnapshots(newSequence),
                toStopSnapshots(savedStopSequence),
                toStopSnapshots(savedNewSequence),
                idleRequested,
                garageArrival,
                repairCompletion,
                ticksRemaining,
                exportCargo()
        );
    }

    public void restoreSnapshot(VehicleSnapshot snapshot, StopManager stopManager) {
        if (snapshot == null) {
            return;
        }

        this.age = Math.max(0, snapshot.age());
        this.health = Math.min(maxHealth, Math.max(0, snapshot.health()));
        this.state = snapshot.state() == null ? VehicleState.IDLE : snapshot.state();

        VehicleSnapshot.LaneSnapshot lane = snapshot.currentLane();
        this.currentLane = lane == null ? null : new Lane(lane.x(), lane.y(), lane.direction());

        this.route = toLaneQueue(snapshot.route());
        this.stopSequence = resolveStops(snapshot.stopSequence(), stopManager);
        this.newSequence = resolveStops(snapshot.newSequence(), stopManager);
        this.savedStopSequence = resolveStops(snapshot.savedStopSequence(), stopManager);
        this.savedNewSequence = resolveStops(snapshot.savedNewSequence(), stopManager);

        this.idleRequested = snapshot.idleRequested();
        this.garageArrival = snapshot.garageArrival();
        this.repairCompletion = snapshot.repairCompletion();
        this.ticksRemaining = Math.max(0, snapshot.ticksRemaining());
        this.lastRun = -1;
        this.nextTick = 0;

        restoreCargo(snapshot.cargo());
    }

    private static List<VehicleSnapshot.LaneSnapshot> toLaneSnapshots(Queue<Lane> lanes) {
        List<VehicleSnapshot.LaneSnapshot> snapshots = new ArrayList<>();
        if (lanes == null) {
            return snapshots;
        }

        for (Lane lane : lanes) {
            snapshots.add(new VehicleSnapshot.LaneSnapshot(lane.x(), lane.y(), lane.direction()));
        }
        return snapshots;
    }

    private static List<VehicleSnapshot.StopSnapshot> toStopSnapshots(Queue<Stop> stops) {
        List<VehicleSnapshot.StopSnapshot> snapshots = new ArrayList<>();
        if (stops == null) {
            return snapshots;
        }

        for (Stop stop : stops) {
            snapshots.add(new VehicleSnapshot.StopSnapshot(stop.getX(), stop.getY(), stop.getType()));
        }
        return snapshots;
    }

    private static Queue<Lane> toLaneQueue(List<VehicleSnapshot.LaneSnapshot> snapshots) {
        Queue<Lane> lanes = new LinkedList<>();
        if (snapshots == null) {
            return lanes;
        }

        for (VehicleSnapshot.LaneSnapshot lane : snapshots) {
            lanes.add(new Lane(lane.x(), lane.y(), lane.direction()));
        }
        return lanes;
    }

    private static Queue<Stop> resolveStops(List<VehicleSnapshot.StopSnapshot> snapshots, StopManager stopManager) {
        Queue<Stop> stops = new LinkedList<>();
        if (snapshots == null || stopManager == null) {
            return stops;
        }

        for (VehicleSnapshot.StopSnapshot stop : snapshots) {
            Stop resolved = stopManager.getStopAt(stop.x(), stop.y());
            if (resolved != null && resolved.getType() == stop.type()) {
                stops.add(resolved);
            }
        }
        return stops;
    }

    @Override
    public long getNextTick() {
        return this.nextTick; //Notifies the engine when asked that it needs to run
    }

    @Override
    public void setNextTick(long nextTick) {
        this.nextTick = nextTick; //Schedules it to run again
    }

    @Override
    public void onTick(TickContext context) {
        long currentTick = context.currentTick();

        if (this.lastRun == currentTick) {
            return;
        }

        if (state == VehicleState.REPAIRING) {
            this.age++;
            this.lastRun = currentTick;
            this.health = Math.min(maxHealth, this.health + 5);

            if (this.health >= maxHealth && !repairCompletion) {
                repairCompletion = true;
                if (fleetManager != null) {
                    fleetManager.repairCompleted(this.id);
                }
            }
            return;
        }

        if (state == VehicleState.IDLE && !hasPendingRoute()) {
            return;
        }
        tryMoving(currentTick);
    }

    @Override
    public boolean tryMoving(long currentTick) {
        if (this.lastRun == currentTick) {
            return false; // Already "played" this tick
        }

        this.age++;
        this.lastRun = currentTick;
        chargeRunningCost();

        if (state == VehicleState.AT_STOP && ticksRemaining > 0) {
            ticksRemaining--;
            return false;
        }

        if (route.isEmpty()) {
            if (state == VehicleState.MAINTENANCE) {
                if (!garageArrival) { // Prevent duplicate calls
                    garageArrival = fleetManager.vehicleArrivedAtGarage(this.id);
                }
                return false;
            }

            if (!stopSequence.isEmpty()) {
                if (currentLane == null) {
                    route = nextStop();
                    return false;
                }

                Stop reachedStop = stopSequence.poll();

                if (reachedStop.isActive()) {
                    state = VehicleState.AT_STOP;
                    ticksRemaining = 3; // 3 second wait at a stop
                    onStop(reachedStop);

                    if (newSequence.isEmpty() && !idleRequested) { // No new itinerary has been assigned, continue circular stops
                        stopSequence.add(reachedStop);
                    }
                }

                if (stopSequence.isEmpty() && !newSequence.isEmpty()) { // New itinerary has been assigned and we have finished the current
                    if (idleRequested){
                        newSequence.clear();
                        goIdle();
                        return false;
                    }

                    stopSequence.addAll(newSequence);
                    newSequence.clear();
                }

                if (!stopSequence.isEmpty()) { // Recheck
                    route = nextStop();
                }
            } else {
                if (idleRequested) {
                    goIdle();
                } else {
                    state = VehicleState.WAIT;
                }
            }
            return false;
        } else if (state == VehicleState.BLOCKED) {
            if (stopSequence.isEmpty()) {
                state = VehicleState.WAIT;
                return false;
            }
            route = nextStop();
            return false;
        }

        Lane nextLane = route.peek();

        if (!gameMap.isDriveable(nextLane.x(), nextLane.y())) {
            state = VehicleState.BLOCKED;
            return false;
        }

        if (gameMap.isCrossroad(nextLane.x(), nextLane.y())) {
            boolean permission = trafficController.enterIntersection(this, nextLane);
            if (!permission) {
                state = VehicleState.WAIT;
                return false;
            }
        }

        Vehicle vehInFront = trafficController.getVehicle(nextLane);
        if (vehInFront != null) {
            if (!vehInFront.tryMoving(currentTick)) {
                this.state = VehicleState.WAIT;
                return false;
            }
        }

        actuallyMove(nextLane);
        return true;
    }

    /** Periodic upkeep cost while the vehicle is in service (driving, waiting, at a stop, etc.). */
    private void chargeRunningCost() {
        if (age % RUNNING_COST_INTERVAL != 0) {
            return;
        }
        int cost = specs.runningCost();
        if (cost <= 0) {
            return;
        }
        Econ economy = fleetManager.getEconomy();
        if (economy != null) {
            economy.mandatoryCharge(cost);
        }
    }

    private void actuallyMove(Lane nextLane) {
        trafficController.updatePosition(this.currentLane, nextLane, this);
        currentLane = nextLane;
        route.poll();

        if (state != VehicleState.MAINTENANCE) {
            state = VehicleState.ENROUTE;
            health--;

            if (health <= 0) {
                state = VehicleState.MAINTENANCE;
                fleetManager.vehicleToMaintenance(this.id);
            }
        }
    }

    private Queue<Lane> nextStop() {
        List<Lane> validLanes = new ArrayList<>();
        Queue<Lane> bestRoute = new LinkedList<>();
        int shortestDistance = Integer.MAX_VALUE;
        Stop stop = stopSequence.peek();

        if (stop == null || currentLane == null) {
            return new LinkedList<>();
        }

        boolean roadNorth = gameMap.isRoad(stop.getX(), stop.getY() - 1);
        boolean roadSouth = gameMap.isRoad(stop.getX(), stop.getY() + 1);
        boolean roadEast = gameMap.isRoad(stop.getX() + 1, stop.getY());
        boolean roadWest = gameMap.isRoad(stop.getX() - 1, stop.getY());

        if (roadNorth || roadSouth) {
            validLanes.add(new Lane(stop.getX(), stop.getY(), Direction.NORTH));
            validLanes.add(new Lane(stop.getX(), stop.getY(), Direction.SOUTH));
        }
        if (roadEast || roadWest) {
            validLanes.add(new Lane(stop.getX(), stop.getY(), Direction.EAST));
            validLanes.add(new Lane(stop.getX(), stop.getY(), Direction.WEST));
        }

        for (Lane l : validLanes) {
            Queue<Lane> testRoute = pathFinder.findPath(currentLane, l);
            if (!testRoute.isEmpty() && testRoute.size() < shortestDistance) {
                shortestDistance = testRoute.size();
                bestRoute = testRoute;
            }
        }

        return bestRoute;
    }

    @Override
    public void assignRoute(Queue<Stop> stops, boolean force) {
        if (stops == null) {
            return;
        }

        if (force || stops.isEmpty()) {
            newSequence.clear();
            stopSequence.clear();
            stopSequence.addAll(stops);
        } else {
            newSequence.clear();
            newSequence.addAll(stops);
        }

        // Vehicle is just now spawning on the road
        if (state == VehicleState.IDLE && !stopSequence.isEmpty()) {
            route = nextStop();
            state = VehicleState.WAIT;
        }
    }

    @Override
    public void setCurrentLane(Lane lane) {
        // !DO NOT TOUCH! Used exclusively by the fleetmanager. Can lead to unexpected behavior.
        this.currentLane = lane;
    }

    @Override
    public void idleAfterCurrentRoute() {
        this.idleRequested = true;

        if (!hasPendingRoute()) {
            goIdle();
        }
    }

    @Override
    public boolean hasPendingRoute() {
        return !route.isEmpty() || !stopSequence.isEmpty() || !newSequence.isEmpty();
    }

    @Override
    public void forceIdleNow() {
        clearAllRoutes();
        resetCargo();
        this.idleRequested = false;
        this.state = VehicleState.IDLE;
        fleetManager.vehicleGoIdle(this.id);
    }

    @Override
    public void assignMaintenanceRoute(Queue<Lane> laneRoute) {
        if (laneRoute == null || laneRoute.isEmpty()) {
            return;
        }

        savedStopSequence = new LinkedList<>(stopSequence);
        savedNewSequence = new LinkedList<>(newSequence);

        stopSequence.clear();
        newSequence.clear();
        route = new LinkedList<>(laneRoute);

        state = VehicleState.MAINTENANCE;
        garageArrival = false;
        repairCompletion = false;
        idleRequested = false;
    }

    @Override
    public void startRepairing() {
        this.state = VehicleState.REPAIRING;
        this.repairCompletion = false;
    }

    @Override
    public void restoreRoute() {
        stopSequence.clear();
        newSequence.clear();

        if (savedStopSequence != null) {
            stopSequence.addAll(savedStopSequence);
        }
        if (savedNewSequence != null) {
            newSequence.addAll(savedNewSequence);
        }

        route.clear();
        if (!stopSequence.isEmpty()) {
            // route = nextStop();
            state = VehicleState.WAIT;
        } else {
            state = VehicleState.IDLE;
        }

        garageArrival = false;
        repairCompletion = false;
    }

    public void setState (VehicleState state) {
        this.state = state;
    }

    private void clearAllRoutes() {
        route.clear();
        stopSequence.clear();
        newSequence.clear();
    }

    private void goIdle() {
        clearAllRoutes();
        resetCargo();
        idleRequested = false;
        state = VehicleState.IDLE;
        fleetManager.vehicleGoIdle(this.id);
    }

    protected abstract void onStop(Stop stop);

    public abstract String getCarryingType();
    public abstract int getCarryingAmount();

    protected abstract void resetCargo();
    protected abstract VehicleSnapshot.CargoSnapshot exportCargo();
    protected abstract void restoreCargo(VehicleSnapshot.CargoSnapshot cargo);

    // Informational functions
    @Override
    public int getId() { return id; }

    @Override
    public Lane getCurrentPosition() { return currentLane; }

    @Override
    public Direction getDirection() { return currentLane.direction(); }

    @Override
    public VehicleState getState() { return state; }

    @Override
    public String getModel() { return specs.model(); }

    @Override
    public int getInitPrice() { return specs.price(); }

    @Override
    public int getRunningCost() { return specs.runningCost(); }

    @Override
    public int getCapacity() { return capacity; }

    @Override
    public VehicleType getType() { return type; }

    @Override
    public long getAge () { return age; }
}
