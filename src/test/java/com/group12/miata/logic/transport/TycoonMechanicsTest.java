package com.group12.miata.logic.transport;

import com.group12.miata.engine.TickContext;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.logic.city.CityClass;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.vehicles.VehicleType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Covers the Transport-Tycoon-style mechanics: demand accrual, distance fares,
 *  city growth and the yearly profit-and-loss rollover. */
class TycoonMechanicsTest {

    @Test
    void busStopAccruesWaitingPassengersFromCityPopulation() {
        EconManager econ = new EconManager(0);
        CityClass city = new CityClass("Testville", econ);
        city.setPopulation(2000);

        BusStop stop = new BusStop(3, 3, econ, city);
        assertEquals(0, stop.getWaitingPassengers());

        stop.accrueWaiting(100); // 2000 * 0.0005 * 100 = 100, capped at pop/40 = 50
        assertEquals(50, stop.getWaitingPassengers());

        int boarded = stop.boardPassengers(30);
        assertEquals(30, boarded);
        assertEquals(20, stop.getWaitingPassengers());
    }

    @Test
    void alightingPassengersPaysDistanceBasedFare() {
        EconManager econ = new EconManager(0);
        CityClass city = new CityClass("Fareville", econ);
        BusStop stop = new BusStop(20, 0, econ, city);

        // 10 passengers travelling 20 tiles in a bus: (2 + 0.25*20) * 10 = $70
        int earned = stop.alightPassengers(10, 0, 0, VehicleType.BUS);
        assertEquals(70, earned);
        assertEquals(70, econ.getBalance());

        // The same trip in a car pays the 6x premium fare.
        int carEarned = stop.alightPassengers(10, 0, 0, VehicleType.CAR);
        assertEquals(420, carEarned);
    }

    @Test
    void cityGrowsFasterWhenServiced() {
        EconManager econ = new EconManager(0);
        CityClass idle = new CityClass("Sleepy", econ);
        idle.setPopulation(1000);
        CityClass served = new CityClass("Boomtown", econ);
        served.setPopulation(1000);

        served.recordPassengerService(40);
        served.recordFreightService(10);

        TickContext context = new TickContext(30, GameSpeed.NORMAL);
        idle.onTick(context);
        served.onTick(context);

        assertTrue(served.getPopulation() > idle.getPopulation(),
                "a serviced city must outgrow an unserved one");
        assertTrue(idle.getPopulation() > 1000, "even unserved cities creep upward");
    }

    @Test
    void freightDeliveryPaysDistanceMultiplier() {
        EconManager econ = new EconManager(0);
        CityClass city = new CityClass("Marketville", econ);

        city.receiveFreight(FreightType.WOOD, 10); // base: 12 * 10 = 120
        assertEquals(120, econ.getBalance());

        city.receiveFreight(FreightType.WOOD, 10, 2.0); // long haul pays double
        assertEquals(120 + 240, econ.getBalance());
    }

    @Test
    void yearlyFinancialRolloverMovesCountersToLastYear() {
        EconManager econ = new EconManager(1000);
        econ.addBalance(500);
        econ.spendBalance(200);

        assertEquals(500, econ.getIncomeThisYear());
        assertEquals(200, econ.getExpensesThisYear());

        econ.rollFinancialYear();

        assertEquals(0, econ.getIncomeThisYear());
        assertEquals(0, econ.getExpensesThisYear());
        assertEquals(500, econ.getIncomeLastYear());
        assertEquals(200, econ.getExpensesLastYear());
    }

    @Test
    void loansAreNotCountedAsIncomeOrExpenses() {
        EconManager econ = new EconManager(0);
        econ.takeLoan(10_000);
        assertEquals(0, econ.getIncomeThisYear());

        econ.repayLoan(4_000);
        assertEquals(0, econ.getExpensesThisYear());
    }
}
