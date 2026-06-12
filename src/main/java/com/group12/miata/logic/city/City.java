package com.group12.miata.logic.city;

import com.group12.miata.logic.transport.FreightType;

public interface City {
    boolean receiveFreight(FreightType type, int amount); // 1 success 0 failure

    /** Like {@link #receiveFreight(FreightType, int)} but pays a distance-based rate multiplier. */
    default boolean receiveFreight(FreightType type, int amount, double payMultiplier) {
        return receiveFreight(type, amount);
    }

    int getMaterialPrice(FreightType type);
    String getName();

    /** Current number of inhabitants; drives passenger demand at nearby bus stops. */
    default int getPopulation() {
        return 0;
    }

    /** Tells the city its residents were transported — well-served cities grow faster. */
    default void recordPassengerService(int passengers) { }

    /** Tells the city goods were delivered — supplied cities grow faster. */
    default void recordFreightService(int amount) { }
}
