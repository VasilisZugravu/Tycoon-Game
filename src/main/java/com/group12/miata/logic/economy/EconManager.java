package com.group12.miata.logic.economy;

import com.group12.miata.util.GameLog;

public class EconManager implements Econ {
    public static final int MAX_LOAN = 100_000;
    private static final double LOAN_INTEREST_RATE = 0.02; // 2% per in-game year

    private int money;
    private boolean bankrupt;
    private int loanBalance;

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
        if (money > 0) {
            bankrupt = false;
        }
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

    @Override
    public int getLoanBalance() {
        return loanBalance;
    }

    @Override
    public int getMaxLoan() {
        return MAX_LOAN;
    }

    @Override
    public boolean takeLoan(int amount) {
        if (amount <= 0 || loanBalance + amount > MAX_LOAN) {
            return false;
        }
        loanBalance += amount;
        addBalance(amount);
        GameLog.log("Took out a loan of $" + amount + ". Outstanding loan: $" + loanBalance + ".");
        return true;
    }

    @Override
    public boolean repayLoan(int amount) {
        if (amount <= 0 || loanBalance <= 0) {
            return false;
        }
        int repayment = Math.min(amount, loanBalance);
        if (!spendBalance(repayment)) {
            return false;
        }
        loanBalance -= repayment;
        GameLog.log("Repaid $" + repayment + " of loan. Outstanding loan: $" + loanBalance + ".");
        return true;
    }

    @Override
    public void accrueLoanInterest() {
        if (loanBalance <= 0) {
            return;
        }
        int interest = (int) Math.round(loanBalance * LOAN_INTEREST_RATE);
        if (interest <= 0) {
            return;
        }
        mandatoryCharge(interest);
        GameLog.log("Loan interest charged: $" + interest + ".");
    }

    public void setLoanBalance(int loanBalance) {
        this.loanBalance = Math.max(0, loanBalance);
    }
}
