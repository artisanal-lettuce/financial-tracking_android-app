package com.example.moneys;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "wallets")
public class Wallet {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private String name;
    private String currency; // For now default to EUR
    private int iconRes;
    private double initialBalance;
    private int color;
    private Double goal; // Optional goal

    public Wallet(String name) {
        this.name = name;
        this.currency = "EUR";
        this.iconRes = android.R.drawable.ic_menu_save; // Default icon
        this.initialBalance = 0.0;
        this.color = 0xFF558084; // Default spendee_primary
        this.goal = null;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public int getIconRes() { return iconRes; }
    public void setIconRes(int iconRes) { this.iconRes = iconRes; }
    public double getInitialBalance() { return initialBalance; }
    public void setInitialBalance(double initialBalance) { this.initialBalance = initialBalance; }
    public int getColor() { return color; }
    public void setColor(int color) { this.color = color; }

    public Double getGoal() { return goal; }
    public void setGoal(Double goal) { this.goal = goal; }

    public double getBalance() {
        return initialBalance;
    }
    public void setBalance(double balance) {
        this.initialBalance = balance;
    }

    @Override
    public String toString() {
        return name;
    }
}