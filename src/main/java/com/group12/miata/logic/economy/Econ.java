package com.group12.miata.logic.economy;

public interface Econ {
        int getBalance();
        void addBalance(int amount);
        boolean spendBalance(int amount); //If more than available, will return 0, otherwise 1 and a deduction in capital
        void mandatoryCharge(int amount); // Unavoidable charge, MIGHT cause bankruptcy
}
