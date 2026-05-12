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

    private static Map<FreightType, Integer> defaultPrices() {
        Map<FreightType, Integer> prices = new HashMap<>();
        prices.put(FreightType.COAL, 8);
        prices.put(FreightType.IRON, 10);
        prices.put(FreightType.WOOD, 7);
        prices.put(FreightType.PAPER, 12);
        prices.put(FreightType.STEEL, 15);
        return prices;
    }
}
