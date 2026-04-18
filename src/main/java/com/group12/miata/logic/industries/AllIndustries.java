package com.group12.miata.logic.industries;

import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.map.IndustryType;

import java.util.Map;

public enum AllIndustries {
    MINE(new IndustryDefinition(
            IndustryType.IRON_MINE, // TODO: Change when Engine does
            IndustryKind.HARVESTER,
            Map.of(),
            Map.of(FreightType.IRON, 2,
                    FreightType.COAL, 1),
            6)),

    LUMBER_CAMP(new IndustryDefinition(
          IndustryType.LUMBER_CAMP,
          IndustryKind.HARVESTER,
          Map.of(),
          Map.of(FreightType.WOOD, 2),
          4)),

    STEEL_MILL(new  IndustryDefinition(
            IndustryType.STEEL_MILL,
            IndustryKind.FACTORY,
            Map.of(FreightType.IRON, 4,
                    FreightType.COAL, 2),
            Map.of(FreightType.STEEL, 1),
            8)),

    PAPER_MILL(new IndustryDefinition(
            IndustryType.PAPER_MILL,
            IndustryKind.FACTORY,
            Map.of(FreightType.WOOD, 3),
            Map.of(FreightType.PAPER, 1),
            6
    )),
    NONE(new IndustryDefinition(
            IndustryType.NONE,
            IndustryKind.NONE,
            Map.of(),
            Map.of(),
            1
    ));

    private final IndustryDefinition definition;

    AllIndustries(IndustryDefinition definition) {
        this.definition = definition;
    }

    public static IndustryDefinition getDefinition(IndustryType type) {
        return switch (type){
            case IRON_MINE -> MINE.definition;
            case LUMBER_CAMP -> LUMBER_CAMP.definition;
            case STEEL_MILL -> STEEL_MILL.definition;
            case PAPER_MILL -> PAPER_MILL.definition;
            case NONE -> NONE.definition;
        };
    }
}