package com.group12.miata.logic.industries;

import com.group12.miata.engine.GameSpeed;
import com.group12.miata.engine.TickContext;
import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.map.IndustryType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogicIndustriesTest {

    @Test
    void factoryConsumesInputsAndProducesOutputsOnTick() {
        IndustryClass steelMill = new IndustryClass(IndustryType.STEEL_MILL);

        assertEquals(4, steelMill.incomingMaterial(FreightType.IRON, 4));
        assertEquals(2, steelMill.incomingMaterial(FreightType.COAL, 2));

        steelMill.onTick(new TickContext(1, GameSpeed.NORMAL));

        assertEquals(1, steelMill.getStoredAmount(FreightType.STEEL));
        assertEquals(30, steelMill.getEmptySpace(FreightType.IRON));
    }

    @Test
    void factoryDoesNotProduceWithoutRequiredInputs() {
        IndustryClass steelMill = new IndustryClass(IndustryType.STEEL_MILL);

        steelMill.onTick(new TickContext(1, GameSpeed.NORMAL));

        assertEquals(0, steelMill.getStoredAmount(FreightType.STEEL));
    }

    @Test
    void harvesterProducesAndRejectsIncomingMaterials() {
        IndustryClass mine = new IndustryClass(IndustryType.IRON_MINE);

        assertEquals(0, mine.incomingMaterial(FreightType.WOOD, 3));

        mine.onTick(new TickContext(1, GameSpeed.NORMAL));

        assertEquals(2, mine.getStoredAmount(FreightType.IRON));
        assertEquals(1, mine.outgoingMaterial(FreightType.IRON, 1));
    }
}
