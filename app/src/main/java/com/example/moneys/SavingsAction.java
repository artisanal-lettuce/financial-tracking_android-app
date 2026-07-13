package com.example.moneys;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "savings_actions")
public class SavingsAction {
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private String type; // "SCHEDULED" or "ROUND_UP"
    private boolean active = true;

    // Common
    private int destinationWalletId;

    // For SCHEDULED
    private double amount; // Fixed value or percentage
    private boolean isPercentage;
    private String recurrenceInterval; // DAILY, WEEKLY, MONTHLY, YEARLY
    private String moment; // BEGINNING, END, SPECIFIC_DAY
    private int specificDay; // Day of month or day of week
    private long lastProcessedDate;

    // For ROUND_UP
    private int sourceWalletId;
    private String roundingType; // "NEAREST_EURO", "NEAREST_5", "NEAREST_10"

    public SavingsAction() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public int getDestinationWalletId() { return destinationWalletId; }
    public void setDestinationWalletId(int destinationWalletId) { this.destinationWalletId = destinationWalletId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public boolean isPercentage() { return isPercentage; }
    public void setPercentage(boolean percentage) { isPercentage = percentage; }

    public String getRecurrenceInterval() { return recurrenceInterval; }
    public void setRecurrenceInterval(String recurrenceInterval) { this.recurrenceInterval = recurrenceInterval; }

    public String getMoment() { return moment; }
    public void setMoment(String moment) { this.moment = moment; }

    public int getSpecificDay() { return specificDay; }
    public void setSpecificDay(int specificDay) { this.specificDay = specificDay; }

    public long getLastProcessedDate() { return lastProcessedDate; }
    public void setLastProcessedDate(long lastProcessedDate) { this.lastProcessedDate = lastProcessedDate; }

    public int getSourceWalletId() { return sourceWalletId; }
    public void setSourceWalletId(int sourceWalletId) { this.sourceWalletId = sourceWalletId; }

    public String getRoundingType() { return roundingType; }
    public void setRoundingType(String roundingType) { this.roundingType = roundingType; }
}
