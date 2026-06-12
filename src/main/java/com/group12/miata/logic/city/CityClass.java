package com.group12.miata.logic.city;

import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.util.GameLog;

import java.util.HashMap;
import java.util.Map;

public class CityClass implements City {
    private final String cityName;
    private final Econ econ;
    private final Map<FreightType, Integer> prices;

    public CityClass(String name, Econ econ) {
        this.cityName = name;
        this.econ = econ;
        this.prices = defaultPrices();
    }

    @Override
    public boolean receiveFreight(FreightType type, int amount) {
        if (type==null || amount <= 0) {
            return false; // Invalid input
        }

        int earned = getMaterialPrice(type) * amount;
        econ.addBalance(earned);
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
