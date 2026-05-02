package com.group12.miata.logic.transport;

import java.util.*;

public class FreightStop extends StopClass {

    public FreightStop(int x, int y) {
        super(x, y, CargoType.FREIGHT);
    }

    // Simplified constructor compatible with StopManager
    public FreightStop(int x, int y, Object mapOrAnything) {
        super(x, y, CargoType.FREIGHT);
    }

    public Set<FreightType> getIncomingSupported() {
        return EnumSet.allOf(FreightType.class);
    }

    public Set<FreightType> getOutgoingSupported() {
        return Collections.emptySet();
    }

    public int unloadFreight(FreightType type, int amountCarrying) {
        return amountCarrying; // Accept everything for now
    }

    public int loadFreight(FreightType type, int spaceAvailable) {
        return -1; // Nothing to load from a basic stop
    }

    public FreightType getFirstAvailable() {
        return null;
    }
}
