package com.group12.miata.logic.industries;

import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.map.IndustryType;

import java.util.Set;

public interface Industry { // Requires one IndustryType parameter during init
    // Operations
    int incomingMaterial(FreightType type, int amount);
    int outgoingMaterial(FreightType type, int amount);

    // Informational methods
    IndustryType getType();
    IndustryKind getKind();
    Set<FreightType> getInputs();
    Set<FreightType> getOutputs();
    int getEmptySpace(FreightType type);
    int getStoredAmount(FreightType type);
}
