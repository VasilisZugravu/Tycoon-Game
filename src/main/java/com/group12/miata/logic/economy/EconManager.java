package com.group12.miata.logic.economy;

public class EconManager implements Econ{
    private int money;

    public EconManager(int startingMoney) {
        this.money = startingMoney; // Would probably be defined in main during startup or fetched from a save file.
    }

    @Override
    public int getBalance() {
        return money;
    }

    public void setBalance(int balance) {
        this.money = Math.max(0, balance);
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
        if (money >= amount) {
            money -= amount;
        } else if (money < amount) {
            System.out.println("Bankruptcy");
        }

    }
    // TODO Add bankruptcy actions (Game over screen?)
}
