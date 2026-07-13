package com.example.moneys;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "transactions")
public class Transaction {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private String category;
    private String note;
    private double amount;
    private long date;
    private String type; // EXPENSE, INCOME, TRANSFER
    private int toWalletId; // For transfers
    private int walletId;
    private String recurrence; // NONE, DAILY, WEEKLY, MONTHLY, YEARLY, CUSTOM
    private String recurrenceRule;
    private long recurrenceEndDate;
    private Integer parentTransactionId; // If this is a child of a recurrent transaction
    private String photoPath; // Path to attached photo
    private String tags; // Comma separated tags
    private Double roundUpAmount; // Amount rounded up for savings
    private Integer roundUpDestinationWalletId;
    private Double savingsPercentage; // For percentage-based scheduled savings

    public Transaction(String category, String note, double amount, long date, String type, int walletId) {
        this.category = category;
        this.note = note;
        this.amount = amount;
        this.date = date;
        this.type = type;
        this.walletId = walletId;
        this.recurrence = "NONE";
        this.recurrenceRule = null;
        this.recurrenceEndDate = 0;
        this.toWalletId = -1;
        this.tags = "";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public long getDate() { return date; }
    public void setDate(long date) { this.date = date; }

    public boolean isExpense() { return "EXPENSE".equals(type); }
    public boolean isIncome() { return "INCOME".equals(type); }
    public boolean isTransfer() { return "TRANSFER".equals(type); }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public int getToWalletId() { return toWalletId; }
    public void setToWalletId(int toWalletId) { this.toWalletId = toWalletId; }
    public int getWalletId() { return walletId; }
    public void setWalletId(int walletId) { this.walletId = walletId; }

    public String getRecurrence() { return recurrence; }
    public void setRecurrence(String recurrence) { this.recurrence = recurrence; }
    public String getRecurrenceRule() { return recurrenceRule; }
    public void setRecurrenceRule(String recurrenceRule) { this.recurrenceRule = recurrenceRule; }
    public long getRecurrenceEndDate() { return recurrenceEndDate; }
    public void setRecurrenceEndDate(long recurrenceEndDate) { this.recurrenceEndDate = recurrenceEndDate; }
    public Integer getParentTransactionId() { return parentTransactionId; }
    public void setParentTransactionId(Integer parentTransactionId) { this.parentTransactionId = parentTransactionId; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }

    public Double getRoundUpAmount() { return roundUpAmount; }
    public void setRoundUpAmount(Double roundUpAmount) { this.roundUpAmount = roundUpAmount; }

    public Integer getRoundUpDestinationWalletId() { return roundUpDestinationWalletId; }
    public void setRoundUpDestinationWalletId(Integer roundUpDestinationWalletId) { this.roundUpDestinationWalletId = roundUpDestinationWalletId; }

    public Double getSavingsPercentage() { return savingsPercentage; }
    public void setSavingsPercentage(Double savingsPercentage) { this.savingsPercentage = savingsPercentage; }
}