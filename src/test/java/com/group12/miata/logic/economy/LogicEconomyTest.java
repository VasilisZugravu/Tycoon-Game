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

    @Test
    void takeLoanAddsCashAndIncreasesLoanBalance() {
        EconManager econ = new EconManager(1_000);

        assertTrue(econ.takeLoan(10_000));
        assertEquals(11_000, econ.getBalance());
        assertEquals(10_000, econ.getLoanBalance());
    }

    @Test
    void takeLoanRejectsAmountsBeyondMaxLoan() {
        EconManager econ = new EconManager(1_000);

        assertTrue(econ.takeLoan(econ.getMaxLoan()));
        assertFalse(econ.takeLoan(1));
        assertEquals(econ.getMaxLoan(), econ.getLoanBalance());
    }

    @Test
    void repayLoanReducesCashAndLoanBalance() {
        EconManager econ = new EconManager(1_000);
        econ.takeLoan(10_000);

        assertTrue(econ.repayLoan(4_000));
        assertEquals(7_000, econ.getBalance()); // 1,000 + 10,000 - 4,000
        assertEquals(6_000, econ.getLoanBalance());

        assertFalse(econ.repayLoan(0));
    }

    @Test
    void accrueLoanInterestChargesPercentageOfLoan() {
        EconManager econ = new EconManager(1_000);
        econ.takeLoan(10_000);

        econ.accrueLoanInterest(); // 2% of 10,000 = 200
        assertEquals(10_800, econ.getBalance()); // 11,000 - 200
        assertEquals(10_000, econ.getLoanBalance()); // interest doesn't change principal
    }

    @Test
    void accrueLoanInterestIsNoOpWithoutLoan() {
        EconManager econ = new EconManager(1_000);

        econ.accrueLoanInterest();
        assertEquals(1_000, econ.getBalance());
    }
}
