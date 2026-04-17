package com.group12.miata.logic.transport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FreightStop extends StopClass {
    protected Map<FreightType, Boolean> freightSupported = new HashMap<>(); // 1 is incoming (vehicles unload), 0 is outgoing (vehicles load)

    public FreightStop(int x, int y) {
        super(x, y, CargoType.FREIGHT);
        // Logic to identify the type of facility to determine incoming/outgoing materials
    }

    public List<FreightType> getFreightTypes() {
        List<FreightType> supported = new ArrayList<>();
        for (Map.Entry<FreightType, Boolean> entry : freightSupported.entrySet()) {
            if (entry.getValue()) {
                supported.add(entry.getKey());
            }
        }
        return supported;
    }

    public boolean getFreightDirection(FreightType type) {
        return freightSupported.getOrDefault(type, false);
    }

    public Map<FreightType, Boolean> getFreightSupported() {
        return Map.copyOf(freightSupported);
    }

    public int unloadFreight(FreightType type, int amountCarrying) {
        /* TODO: Will ask the facility nearby how much space it has for the material. Also double check that it needs it. Then it will return the amount that will be unloaded.
            Truck will take care of the rest. In case of harvesters, will just return 0, they only produce materials
         */
        return 0;
    }

    public int loadFreight(FreightType type, int spaceAvailable) {
        /* TODO: The truck will ask for loading by inquiring the provided material (if it is empty), then asking for that material (immediately if it is not full) and the max it can carry.
            It will return the amount of the material loaded. 0 will either mean the inquired material does not exist or that you are full.
            Cities will not be providing freight, only unloading and providing money
         */
        return 0;
    }


}
