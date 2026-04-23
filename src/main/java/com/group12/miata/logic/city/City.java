package com.group12.miata.logic.city;

import com.group12.miata.logic.transport.FreightType;

public interface City {
    boolean receiveFreight(FreightType type, int amount); // 1 success 0 failure

    int getMaterialPrice(FreightType type);
    String getName();
}
