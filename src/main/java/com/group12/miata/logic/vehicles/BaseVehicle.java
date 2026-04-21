package com.group12.miata.logic.vehicles;

import com.group12.miata.engine.Tickable;
import com.group12.miata.engine.TickContext;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.map.GameMap;
import com.group12.miata.engine.Direction;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;


public abstract class BaseVehicle implements Vehicle,  Tickable {
    private long age, wear;
    private final long maxWear;
    private final int id, capacity;
    protected final VehicleType type;

    protected VehicleState state;
    protected final VehicleSpecs specs;
    protected Lane currentLane;

    protected Queue<Lane> route; // Route to next stop
    protected Queue<Stop> stopSequence; // The whole route as assigned by player
    protected Queue<Stop> newSequence; // The vehicle will finish the current

    private long nextTick;
    private long lastRun = -1; // Start from -1 so it definitely runs the first time
    private static int idCounter = 1;
    private int ticksRemaining = 0;

    protected GameMap gameMap;
    protected TrafficController trafficController;
    protected Pathfinder pathFinder;

    protected BaseVehicle(VehicleSpecs specs, GameMap gameMap, TrafficController trafficController, Pathfinder pathFinder) {
        this.gameMap = gameMap;
        this.trafficController = trafficController;
        this.pathFinder = pathFinder;
        this.state = VehicleState.IDLE;
        this.age = 0;
        this.id = idCounter++;

        this.specs = specs;
        this.type = specs.type();
        this.capacity = specs.capacity();
        this.maxWear = specs.maxWear();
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

        if (this.lastRun == currentTick || this.state == VehicleState.IDLE) {
            return; //Has already moved or is idle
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

        if (state == VehicleState.AT_STOP && ticksRemaining > 0) {
            ticksRemaining--;
            return false;
        }

        if (route.isEmpty()) { // Reached stop
            if (!stopSequence.isEmpty()) {
                Stop reachedStop = stopSequence.poll();

                if (reachedStop.isActive()) {
                    state = VehicleState.AT_STOP;
                    ticksRemaining = 3; // 3 second wait at a stop
                    onStop(reachedStop);

                    if (newSequence.isEmpty()) { // No new itinerary has been assigned, continue circular stops
                        stopSequence.add(reachedStop);
                    }
                }

                if (stopSequence.isEmpty() && !newSequence.isEmpty()) { // New itinerary has been assigned and we have finished the current
                    stopSequence.addAll(newSequence);
                    newSequence.clear();
                }

                if (!stopSequence.isEmpty()) { // Recheck
                    route = nextStop();
                }
            }
            else {
                state = VehicleState.WAIT;
            }
            return false;
        }
        else if (state == VehicleState.BLOCKED) { // e.g. User deleted road in front of the car
            if (stopSequence.isEmpty()) {
                state = VehicleState.WAIT;
                return false;
            }
            route = nextStop();
            return false;
        }

        Lane nextLane = route.peek();

        if (!gameMap.isRoad(nextLane.x(), nextLane.y())) {
            state = VehicleState.BLOCKED;
            return false; // Road is blocked, will try to find a new route on the next tick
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
                this.state = VehicleState.WAIT; // The car "behind" will wait to see what the car in front does
                return false;
            }
        }

        actuallyMove(nextLane);
        return true;
    }


    private void actuallyMove(Lane nextLane) {
        state = VehicleState.ENROUTE;
        trafficController.updatePosition(this.currentLane, nextLane, this);
        currentLane = nextLane;
        wear--;
    }

    private Queue<Lane> nextStop() {
        List<Lane> validLanes = new ArrayList<>();
        Queue<Lane> bestRoute = new LinkedList<>();
        int shortestDistance = Integer.MAX_VALUE; // The first route will be considered the best at the start
        Stop stop = stopSequence.peek();

        if (stop == null) { // Failsafe
            return new LinkedList<>();
        }

        // Finds orientation of a road tile (EW/NS) by looking at the neighbors.
        // Can probably break this off onto another method by itself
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
        if (force || stops.isEmpty()) {
            newSequence.clear();
            stopSequence.clear();
            stopSequence.addAll(stops);
        }
        else{
            newSequence.clear();
            newSequence.addAll(stops);
        }
    }

    protected abstract void onStop(Stop stop);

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
    public int getCapacity() { return capacity; }

    @Override
    public VehicleType getType() { return type; }
}
