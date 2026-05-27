package com.group12.miata.logic.economy;

import com.group12.miata.util.GameLog;

public class EconManager implements Econ {
    private int money;
    private boolean bankrupt;

    public EconManager(int startingMoney) {
        this.money = startingMoney; // Would probably be defined in main during startup or fetched from a save file.
    }

    @Override
    public int getBalance() {
        return money;
    }

    public void setBalance(int balance) {
        this.money = Math.max(0, balance);
        if (this.money > 0) {
            bankrupt = false;
        }
    }

    @Override
    public void addBalance(int amount) {
        money += amount;
    }

    @Override
    public boolean spendBalance(int amount) {
        if (money >= amount) {
            money -= amount;
            return true;
        }
        return false; // Not enough money
    }

    @Override
    public void mandatoryCharge(int amount) {
        if (amount <= 0) {
            return;
        }
        if (money >= amount) {
            money -= amount;
            return;
        }

        money = 0;
        if (!bankrupt) {
            bankrupt = true;
            GameLog.log("Bankruptcy: unable to cover mandatory charge of $" + amount + ".");
        }
    }

    public boolean isBankrupt() {
        return bankrupt;
    }
}
