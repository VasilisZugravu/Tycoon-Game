package com.group12.miata.logic.economy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicEconomyTest {

    @Test
    void addAndSpendBalanceBehaveCorrectly() {
        EconManager econ = new EconManager(1_000);

        econ.addBalance(250);
        assertEquals(1_250, econ.getBalance());

        assertTrue(econ.spendBalance(300));
        assertEquals(950, econ.getBalance());

        assertFalse(econ.spendBalance(2_000));
        assertEquals(950, econ.getBalance());
    }

    @Test
    void mandatoryChargeDeductsWhenAffordable() {
        EconManager econ = new EconManager(500);

        econ.mandatoryCharge(120);
        assertEquals(380, econ.getBalance());
    }
}
