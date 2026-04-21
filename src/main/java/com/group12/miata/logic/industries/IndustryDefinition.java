package com.group12.miata.logic.industries;

import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.map.IndustryType;

import java.util.Map;

public record IndustryDefinition (
        IndustryType type,
        IndustryKind kind,
        Map<FreightType, Integer> inputs, // How much of the material will be produced per "production cycle"
        Map<FreightType, Integer> outputs,
        int productionTicks
){ }
