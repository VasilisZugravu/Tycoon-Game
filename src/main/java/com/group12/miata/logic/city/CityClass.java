package com.group12.miata.logic.city;

import com.group12.miata.engine.TickContext;
import com.group12.miata.engine.Tickable;
import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.util.GameLog;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class CityClass implements City, Tickable {
    private static final int GROWTH_INTERVAL_TICKS = 30; // one in-game month
    private static final int MAX_POPULATION = 25_000;

    private final String cityName;
    private final Econ econ;
    private final Map<FreightType, Integer> prices;

    private int population;
    private int passengersServedThisMonth;
    private int freightReceivedThisMonth;
    private long nextTick;

    public CityClass(String name, Econ econ) {
        this.cityName = name;
        this.econ = econ;
        this.prices = defaultPrices();
        this.population = 900 + new Random().nextInt(1500);
    }

    @Override
    public boolean receiveFreight(FreightType type, int amount) {
        return receiveFreight(type, amount, 1.0);
    }

    @Override
    public boolean receiveFreight(FreightType type, int amount, double payMultiplier) {
        if (type==null || amount <= 0) {
            return false; // Invalid input
        }

        int earned = (int) Math.round(getMaterialPrice(type) * amount * Math.max(0.0, payMultiplier));
        econ.addBalance(earned);
        recordFreightService(amount);
        if (earned > 0) {
            GameLog.log("City " + cityName + " earned $" + earned + " from " + amount + " " + type + ".");
        }
        return true;
    }

    @Override
    public int getMaterialPrice(FreightType type) {
        if (type == null) {
            return 0;
        }
        return prices.get(type);
    }

    @Override
    public String getName() {
        return cityName;
    }

    @Override
    public int getPopulation() {
        return population;
    }

    public void setPopulation(int population) {
        this.population = Math.max(0, Math.min(MAX_POPULATION, population));
    }

    @Override
    public void recordPassengerService(int passengers) {
        if (passengers > 0) {
            passengersServedThisMonth += passengers;
        }
    }

    @Override
    public void recordFreightService(int amount) {
        if (amount > 0) {
            freightReceivedThisMonth += amount;
        }
    }

    @Override
    public long getTickInterval() {
        return GROWTH_INTERVAL_TICKS;
    }

    @Override
    public long getNextTick() {
        return nextTick;
    }

    @Override
    public void setNextTick(long nextTick) {
        this.nextTick = nextTick;
    }

    /**
     * Monthly growth: every city creeps up by ~0.1% on its own, but a city whose
     * residents ride buses and whose shops receive goods grows several times
     * faster — the Transport Tycoon feedback loop (better service → bigger city
     * → more passengers and higher demand).
     */
    @Override
    public void onTick(TickContext context) {
        int baseGrowth = Math.max(1, population / 1000);
        int serviceGrowth = Math.min(population / 25,
                passengersServedThisMonth / 2 + freightReceivedThisMonth);
        int newPopulation = Math.min(MAX_POPULATION, population + baseGrowth + serviceGrowth);

        if (serviceGrowth > 0 && newPopulation > population) {
            GameLog.log("City " + cityName + " grew to " + newPopulation
                    + " inhabitants thanks to your service.");
        }
        population = newPopulation;
        passengersServedThisMonth = 0;
        freightReceivedThisMonth = 0;
    }

    /**
     * City pays-per-unit for delivered freight. Tuned so that:
     *  - raw materials (COAL/IRON/WOOD) give a decent profit on a direct
     *    industry-to-city route so the player can ramp up;
     *  - refined goods (PAPER/STEEL) pay enough extra to make the supply chain
     *    (LUMBER → PAPER MILL → CITY, IRON MINE → STEEL MILL → CITY) the better
     *    long-term play instead of just selling raw materials.
     *
     *  Conversion ratios (industry inputs → 1 output):
     *    PAPER : 3 WOOD  → 1 PAPER   → break-even = 3 × WOOD = 36, set 55 (~53% chain bonus)
     *    STEEL : 4 IRON + 2 COAL → 1 STEEL → break-even = 4×25 + 2×18 = 136, set 200 (~47% chain bonus)
     */
    private static Map<FreightType, Integer> defaultPrices() {
        Map<FreightType, Integer> prices = new HashMap<>();
        prices.put(FreightType.COAL, 18);
        prices.put(FreightType.IRON, 25);
        prices.put(FreightType.WOOD, 12);
        prices.put(FreightType.PAPER, 55);
        prices.put(FreightType.STEEL, 200);
        return prices;
    }
}
