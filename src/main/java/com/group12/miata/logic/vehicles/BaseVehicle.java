package com.group12.miata.logic.vehicles;

import com.group12.miata.engine.Tickable;
import com.group12.miata.engine.TickContext;
import com.group12.miata.map.GameMap;

import java.util.Queue;


public abstract class BaseVehicle implements Vehicle,  Tickable {
    protected long age;
    protected long wear;

    protected VehicleState state;
    protected VehicleType type;
    protected Lane currentLane;

    protected Queue<Lane> route; // Route to next stop
    protected Queue<Lane> stopSequence; // The whole route as assigned by player

    private long nextTick;
    private long lastRun = -1; // Start from -1 so it definitely runs the first time
    private static int idCounter = 1;
    private final int id;

    protected GameMap gameMap;
    protected TrafficController trafficController;
    protected Pathfinder pathFinder;

    public BaseVehicle(long initialWear, GameMap gameMap, TrafficController trafficController, Pathfinder pathFinder) {
        this.gameMap = gameMap;
        this.trafficController = trafficController;
        this.pathFinder = pathFinder;
        this.state = VehicleState.IDLE;
        this.age = 0;
        this.wear = initialWear;
        this.id = idCounter++;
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

        if (route.isEmpty()) {
            stopSequence.poll();
            pathFinder.findPath(currentLane, stopSequence.peek());
            return false; // Reached a stop, will be implemented later...
        }
       else if (this.state == VehicleState.BLOCKED) { // e.g. User deleted road in front of the car
            pathFinder.findPath(currentLane, stopSequence.peek());
            return false;
        }

        Lane nextLane = route.peek();

        if (!gameMap.isRoad(nextLane.x(), nextLane.y()) || !gameMap.isCrossroad(nextLane.x(), nextLane.y())) {
            this.state = VehicleState.BLOCKED;
            return false; // Road is blocked, will try to find a new route on the next tick
        }

        if (gameMap.isCrossroad(nextLane.x(), nextLane.y())) {
            boolean permission = trafficController.enterIntersection(this, nextLane);
            if (!permission) {
                this.state = VehicleState.WAIT;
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
        this.state = VehicleState.ENROUTE;
        trafficController.updatePosition(this.currentLane, nextLane, this);
        this.currentLane = nextLane;
        this.wear--;
    }


    // Informational functions
    @Override
    public int getId() {
        return id;
    }
    @Override
    public Lane getCurrentPosition() {
        return this.currentLane;
    }
    @Override
    public Direction getDirection() {
        return this.currentLane.direction(); // For ease of use in the UI
    }
    @Override
    public VehicleState getState() {
        return state;
    }

}
