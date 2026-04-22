package com.group12.miata.logic.vehicles;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

import com.group12.miata.engine.Direction;
import com.group12.miata.engine.TickContext;
import com.group12.miata.engine.Tickable;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.map.GameMap;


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

    protected GameMap gameMap;
    protected TrafficController trafficController;
    protected Pathfinder pathFinder;
    protected com.group12.miata.logic.economy.EconManager econManager;

    protected BaseVehicle(VehicleSpecs specs, GameMap gameMap, TrafficController trafficController, Pathfinder pathFinder, com.group12.miata.logic.economy.EconManager econManager) {
        this.gameMap = gameMap;
        this.trafficController = trafficController;
        this.pathFinder = pathFinder;
        this.econManager = econManager;
        this.state = VehicleState.IDLE;
        this.age = 0;
        this.id = idCounter++;

        this.specs = specs;
        this.type = specs.type();
        this.capacity = specs.capacity();
        this.maxWear = specs.maxWear();

        // initialise queues so they are never null
        this.route        = new LinkedList<>();
        this.stopSequence = new LinkedList<>();
        this.newSequence  = new LinkedList<>();
    }

    /** Place the vehicle on the map at the given lane (called by FleetManager after construction). */
    public void spawn(Lane startLane) {
        this.currentLane = startLane;
        this.state       = VehicleState.ENROUTE; // start moving immediately
        trafficController.registerVehicle(this, startLane);
    }

    @Override
    public long getNextTick() {
        return this.nextTick;
    }

    @Override
    public void setNextTick(long nextTick) {
        this.nextTick = nextTick;
    }

    @Override
    public void onTick(TickContext context) {
        long currentTick = context.currentTick();
        if (this.lastRun == currentTick) return;
        tryMoving(currentTick);
    }

    @Override
    public boolean tryMoving(long currentTick) {
        if (this.lastRun == currentTick) return false;

        this.age++;
        this.lastRun = currentTick;

        // ── No stop sequence → wander randomly along any adjacent road ────────
        if (stopSequence.isEmpty() && newSequence.isEmpty()) {
            state = VehicleState.ENROUTE;
            if (route.isEmpty()) {
                route = pickRandomNeighbour();
            }
            if (route.isEmpty()) return false; // completely isolated tile
        }

        if (route.isEmpty()) {
            if (!stopSequence.isEmpty()) {
                Stop reachedStop = stopSequence.poll();
                // ── Earn money when reaching stop ────────
                if (reachedStop != null && econManager != null) {
                    int earning = switch (this.type) {
                        case BUS -> 50;   // buses earn from passengers
                        case TRUCK -> 100; // trucks earn from cargo
                        case CAR -> 20;    // cars earn small amount
                    };
                    econManager.addBalance(earning);
                    System.out.println("[Vehicle #" + id + "] Reached stop, earned $" + earning);
                }
                if (newSequence.isEmpty()) {
                    stopSequence.add(reachedStop); // circular
                }
                route = nextStop();
            } else if (!newSequence.isEmpty()) {
                stopSequence.addAll(newSequence);
                newSequence.clear();
                route = nextStop();
            }
            return false;
        } else if (state == VehicleState.BLOCKED) {
            route = stopSequence.isEmpty() ? pickRandomNeighbour() : nextStop();
            return false;
        }

        Lane nextLane = route.poll(); // consume from queue so we don't re-enter the same tile

        if (!gameMap.isRoad(nextLane.x(), nextLane.y())) {
            state = VehicleState.BLOCKED;
            route = pickRandomNeighbour(); // find a new path around the obstacle
            return false;
        }

        if (gameMap.isCrossroad(nextLane.x(), nextLane.y())) {
            boolean permission = trafficController.enterIntersection(this, nextLane);
            if (!permission) {
                // put it back so we retry next tick
                ((java.util.LinkedList<Lane>) route).addFirst(nextLane);
                state = VehicleState.WAIT;
                return false;
            }
        }

        Vehicle vehInFront = trafficController.getVehicle(nextLane);
        if (vehInFront != null) {
            if (!vehInFront.tryMoving(currentTick)) {
                // put it back so we retry next tick
                ((java.util.LinkedList<Lane>) route).addFirst(nextLane);
                this.state = VehicleState.WAIT;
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

    /** Pick a random adjacent road lane for wandering when no stops are assigned. */
    private Queue<Lane> pickRandomNeighbour() {
        int x = currentLane.x();
        int y = currentLane.y();
        Direction coming = currentLane.direction();

        // Build candidates — exclude the reverse direction to avoid bouncing
        List<Lane> options = new ArrayList<>();
        if (coming != Direction.SOUTH && gameMap.isRoad(x, y - 1)) options.add(new Lane(x, y - 1, Direction.NORTH));
        if (coming != Direction.NORTH && gameMap.isRoad(x, y + 1)) options.add(new Lane(x, y + 1, Direction.SOUTH));
        if (coming != Direction.WEST  && gameMap.isRoad(x + 1, y)) options.add(new Lane(x + 1, y, Direction.EAST));
        if (coming != Direction.EAST  && gameMap.isRoad(x - 1, y)) options.add(new Lane(x - 1, y, Direction.WEST));

        // If all forwards are blocked, allow reversing
        if (options.isEmpty()) {
            if (gameMap.isRoad(x, y - 1)) options.add(new Lane(x, y - 1, Direction.NORTH));
            if (gameMap.isRoad(x, y + 1)) options.add(new Lane(x, y + 1, Direction.SOUTH));
            if (gameMap.isRoad(x + 1, y)) options.add(new Lane(x + 1, y, Direction.EAST));
            if (gameMap.isRoad(x - 1, y)) options.add(new Lane(x - 1, y, Direction.WEST));
        }

        if (options.isEmpty()) return new LinkedList<>();
        // Prefer continuing straight if possible
        Lane straight = options.stream().filter(l -> l.direction() == coming).findFirst().orElse(null);
        Lane next = straight != null && Math.random() < 0.6 ? straight
                  : options.get((int)(Math.random() * options.size()));
        Queue<Lane> q = new LinkedList<>();
        q.add(next);
        return q;
    }

    private Queue<Lane> nextStop() {
        List<Lane> validLanes = new ArrayList<>();
        Queue<Lane> bestRoute = new LinkedList<>();
        int shortestDistance = Integer.MAX_VALUE; // The first route will be considered the best at the start
        Stop stop = stopSequence.peek();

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
