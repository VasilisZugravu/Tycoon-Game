package com.group12.miata.logic.transport;

import com.group12.miata.logic.city.City;
import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.vehicles.VehicleType;
import com.group12.miata.util.GameLog;

/**
 * A passenger stop. Stops adjacent to a city accumulate waiting passengers over
 * time (the bigger the city, the faster the queue grows). Vehicles board the
 * waiting passengers and earn a distance-based fare when the passengers alight
 * at the next stop — exactly the Transport Tycoon loop: longer routes between
 * bigger cities pay more.
 */
public class BusStop extends StopClass {
    private static final double BASE_FARE = 2.0;
    private static final double FARE_PER_TILE = 0.25;
    private static final double CAR_FARE_MULTIPLIER = 6.0; // premium private ride

    private final Econ econ;
    private final City city;
    private double waiting;

    public BusStop(int x, int y, Econ econ) {
        this(x, y, econ, null);
    }

    public BusStop(int x, int y, Econ econ, City city) {
        super(x, y, CargoType.PASSNGR);
        this.econ = econ;
        this.city = city;
    }

    public City getCity() {
        return city;
    }

    public int getWaitingPassengers() {
        return (int) waiting;
    }

    /** Called periodically by the StopManager; grows the queue of waiting passengers. */
    public void accrueWaiting(long ticksElapsed) {
        if (!active || ticksElapsed <= 0) {
            return;
        }
        double ratePerTick;
        double cap;
        if (city != null) {
            ratePerTick = city.getPopulation() * 0.0005;
            cap = Math.max(15, city.getPopulation() / 40.0);
        } else {
            ratePerTick = 0.02; // a stop in the middle of nowhere sees almost nobody
            cap = 10;
        }
        waiting = Math.min(cap, waiting + ratePerTick * ticksElapsed);
    }

    /** Boards up to {@code freeSeats} waiting passengers and returns how many got on. */
    public int boardPassengers(int freeSeats) {
        int boarding = Math.min(freeSeats, (int) waiting);
        if (boarding <= 0) {
            return 0;
        }
        waiting -= boarding;
        return boarding;
    }

    /**
     * Passengers leave the vehicle here and pay their fare based on how far they
     * travelled (manhattan distance from the boarding stop). Returns the fare earned.
     */
    public int alightPassengers(int count, int fromX, int fromY, VehicleType vehicleType) {
        if (count <= 0) {
            return 0;
        }
        int distance = Math.abs(getX() - fromX) + Math.abs(getY() - fromY);
        double farePerPassenger = BASE_FARE + FARE_PER_TILE * distance;
        if (vehicleType == VehicleType.CAR) {
            farePerPassenger *= CAR_FARE_MULTIPLIER;
        }
        int earned = (int) Math.round(farePerPassenger * count);
        econ.addBalance(earned);
        if (city != null) {
            city.recordPassengerService(count);
        }
        GameLog.log(count + " passenger" + (count == 1 ? "" : "s") + " arrived at ("
                + getX() + "," + getY() + ") — fare $" + earned
                + " (" + distance + " tiles).");
        return earned;
    }

    /**
     * Legacy single-call API kept for compatibility: unloads everyone (no fare
     * distance known, so a flat fare is paid) and boards from the waiting queue.
     * Returns the passenger delta. Prefer boardPassengers/alightPassengers.
     */
    public int busArrival(int currentlyOnboard, int maxSeats, VehicleType type){
        if (currentlyOnboard > 0) {
            alightPassengers(currentlyOnboard, getX(), getY(), type);
        }
        int boarded = boardPassengers(maxSeats);
        return boarded - currentlyOnboard;
    }
}
