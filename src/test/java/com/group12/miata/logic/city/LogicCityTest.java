package com.group12.miata.logic.city;

import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.transport.FreightType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicCityTest {

    @Test
    void cityReceivesFreightAndIncreasesBalance() {
        EconManager econ = new EconManager(100);
        CityClass city = new CityClass("Test City", econ);

        assertTrue(city.receiveFreight(FreightType.STEEL, 2));
        assertEquals(130, econ.getBalance());
    }

    @Test
    void cityRejectsInvalidFreightInput() {
        EconManager econ = new EconManager(100);
        CityClass city = new CityClass("Test City", econ);

        assertFalse(city.receiveFreight(null, 10));
        assertFalse(city.receiveFreight(FreightType.IRON, 0));
        assertEquals(100, econ.getBalance());
    }

    @Test
    void cityMaterialPriceAndNameAreExposed() {
        CityClass city = new CityClass("Budapest", new EconManager(0));

        assertEquals("Budapest", city.getName());
        assertEquals(15, city.getMaterialPrice(FreightType.STEEL));
        assertEquals(0, city.getMaterialPrice(null));
    }
}
