package com.group12.miata.logic.transport;

import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.vehicles.VehicleType;

public class BusStop extends StopClass {
    Econ econ;

    public BusStop(int x, int y, Econ econ) {
        super(x, y, CargoType.PASSNGR);
        this.econ = econ;
    }

    public int busArrival(int currentlyOnboard, int maxSeats, VehicleType type){
        int unboarded = 0;
        int boarded = 0;

        if (currentlyOnboard > 0) {
            unboarded = (int)(Math.random() * (currentlyOnboard + 1)); // +1 for normalization
        }

        int freeSeats = maxSeats - currentlyOnboard - unboarded;

        final int maxBoarding = 10; // For realism
        int maxBoardingNow = Math.min(freeSeats, maxBoarding);

        if (maxBoardingNow > 0) {
            boarded = (int)(Math.random() * (maxBoardingNow + 1));
        }

        if (type == VehicleType.CAR) {
            econ.addBalance(boarded * 12); // Standard fare of 12 for a private car ride (road tax?)
        }
        else if (type == VehicleType.BUS) {
            econ.addBalance(boarded * 2); // 2 buck ticket per passenger
        }
        return boarded - unboarded;
    }
}
