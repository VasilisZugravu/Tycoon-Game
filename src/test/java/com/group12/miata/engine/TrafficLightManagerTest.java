package com.group12.miata.engine;

import com.group12.miata.logic.economy.Econ;
import com.group12.miata.map.GameMap;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrafficLightManagerTest {

    @Test
    void purchaseAndPlaceTrafficLightSucceedsOnCrossroad() {
        GameMap map = new GameMap();
        FakeEcon econ = new FakeEcon(1000);
        TrafficLightManager manager = new TrafficLightManager(map, econ, 100);

        Point crossroad = findCrossroad(map).orElseThrow(() -> new IllegalStateException("No crossroads found on map."));

        TrafficLightBuildResult result = manager.purchaseAndPlaceTrafficLight(crossroad.x, crossroad.y, 3);

        assertEquals(TrafficLightBuildResult.SUCCESS, result);
        assertTrue(manager.hasTrafficLight(crossroad.x, crossroad.y));
        assertNotNull(manager.getTrafficLight(crossroad.x, crossroad.y));
        assertEquals(900, econ.getBalance());
    }

    @Test
    void purchaseAndPlaceTrafficLightFailsWhenBalanceIsTooLow() {
        GameMap map = new GameMap();
        FakeEcon econ = new FakeEcon(10);
        TrafficLightManager manager = new TrafficLightManager(map, econ, 100);

        Point crossroad = findCrossroad(map).orElseThrow(() -> new IllegalStateException("No crossroads found on map."));

        TrafficLightBuildResult result = manager.purchaseAndPlaceTrafficLight(crossroad.x, crossroad.y, 3);

        assertEquals(TrafficLightBuildResult.ERROR_NOT_ENOUGH_MONEY, result);
        assertEquals(10, econ.getBalance());
    }

    @Test
    void setPhaseDurationReturnsNotFoundWhenLightDoesNotExist() {
        GameMap map = new GameMap();
        FakeEcon econ = new FakeEcon(1000);
        TrafficLightManager manager = new TrafficLightManager(map, econ, 100);

        TrafficLightBuildResult result = manager.setPhaseDuration(1, 1, 5);

        assertEquals(TrafficLightBuildResult.ERROR_NOT_FOUND, result);
    }

    private static Optional<Point> findCrossroad(GameMap map) {
        for (int x = 0; x < map.getWidth(); x++) {
            for (int y = 0; y < map.getHeight(); y++) {
                if (map.isCrossroad(x, y)) {
                    return Optional.of(new Point(x, y));
                }
            }
        }
        return Optional.empty();
    }

    private record Point(int x, int y) {
    }

    private static final class FakeEcon implements Econ {
        private int balance;

        private FakeEcon(int initialBalance) {
            this.balance = initialBalance;
        }

        @Override
        public int getBalance() {
            return balance;
        }

        @Override
        public void addBalance(int amount) {
            balance += amount;
        }

        @Override
        public boolean spendBalance(int amount) {
            if (amount > balance) {
                return false;
            }
            balance -= amount;
            return true;
        }

        @Override
        public void mandatoryCharge(int amount) {
            balance -= amount;
        }

        @Override
        public int getLoanBalance() {
            return 0;
        }

        @Override
        public int getMaxLoan() {
            return 0;
        }

        @Override
        public boolean takeLoan(int amount) {
            return false;
        }

        @Override
        public boolean repayLoan(int amount) {
            return false;
        }

        @Override
        public void accrueLoanInterest() {
        }
    }
}
