package com.example.moneys;

import android.content.Context;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executors;

public class RecurrenceManager {
    private final AppDatabase db;

    public RecurrenceManager(Context context) {
        this.db = AppDatabase.getInstance(context);
    }

    public void processRecurrences() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Transaction> recurrentTransactions = db.transactionDao().getRecurrentTransactions();
            long now = System.currentTimeMillis();

            for (Transaction parent : recurrentTransactions) {
                if (parent.getParentTransactionId() != null) {
                    // Only process master recurrent transactions
                    continue;
                }

                generateOccurrences(parent, now);
            }
        });
    }

    private void generateOccurrences(Transaction parent, long now) {
        Calendar nextDate = Calendar.getInstance();
        nextDate.setTimeInMillis(parent.getDate());

        while (true) {
            incrementDate(nextDate, parent.getRecurrence(), parent.getRecurrenceRule());
            long nextTime = nextDate.getTimeInMillis();

            if (nextTime > now) {
                break;
            }

            if (parent.getRecurrenceEndDate() != 0 && nextTime > parent.getRecurrenceEndDate()) {
                break;
            }

            // Check if this occurrence already exists
            if (!occurrenceExists(parent.getId(), nextTime)) {
                Transaction child = new Transaction(
                        parent.getCategory(),
                        parent.getNote(),
                        parent.getAmount(),
                        nextTime,
                        parent.getType(),
                        parent.getWalletId()
                );
                if (parent.isTransfer()) {
                    child.setToWalletId(parent.getToWalletId());
                }
                child.setRecurrence("NONE");
                child.setParentTransactionId(parent.getId());
                db.transactionDao().insert(child);
                
                // Update wallet balance
                Wallet wallet = db.walletDao().getWalletById(parent.getWalletId());
                if (wallet != null) {
                    if (child.isExpense()) {
                        wallet.setBalance(wallet.getBalance() - child.getAmount());
                    } else if (child.isIncome()) {
                        wallet.setBalance(wallet.getBalance() + child.getAmount());
                    } else if (child.isTransfer()) {
                        wallet.setBalance(wallet.getBalance() - child.getAmount());
                        Wallet toWallet = db.walletDao().getWalletById(child.getToWalletId());
                        if (toWallet != null) {
                            toWallet.setBalance(toWallet.getBalance() + child.getAmount());
                            db.walletDao().update(toWallet);
                        }
                    }
                    db.walletDao().update(wallet);
                }
            }
        }
    }

    private void incrementDate(Calendar calendar, String recurrence, String recurrenceRule) {
        if ("CUSTOM".equalsIgnoreCase(recurrence) && recurrenceRule != null) {
            parseAndIncrementCustom(calendar, recurrenceRule);
            return;
        }

        switch (recurrence.toUpperCase(java.util.Locale.ROOT)) {
            case "DAILY":
                calendar.add(Calendar.DAY_OF_YEAR, 1);
                break;
            case "WEEKLY":
                calendar.add(Calendar.WEEK_OF_YEAR, 1);
                break;
            case "MONTHLY":
                calendar.add(Calendar.MONTH, 1);
                break;
            case "YEARLY":
                calendar.add(Calendar.YEAR, 1);
                break;
        }
    }

    private void parseAndIncrementCustom(Calendar calendar, String rule) {
        try {
            if (rule.contains("months on the")) {
                // Format: "Every [interval] months on the [week] [day]"
                String[] parts = rule.split(" ");
                int interval = Integer.parseInt(parts[1]);
                String weekStr = parts[5]; // First, Second, Third, Fourth, Last
                String dayStr = parts[6];  // Monday, Tuesday, ...

                calendar.add(Calendar.MONTH, interval);
                setSpecificDayOfMonth(calendar, weekStr, dayStr);
            } else {
                // Format: "Every [interval] [days|weeks|months|years]"
                String[] parts = rule.split(" ");
                int interval = Integer.parseInt(parts[1]);
                String unit = parts[2].toLowerCase(java.util.Locale.ROOT);

                if (unit.contains("day")) {
                    calendar.add(Calendar.DAY_OF_YEAR, interval);
                } else if (unit.contains("week")) {
                    calendar.add(Calendar.WEEK_OF_YEAR, interval);
                } else if (unit.contains("month")) {
                    calendar.add(Calendar.MONTH, interval);
                } else if (unit.contains("year")) {
                    calendar.add(Calendar.YEAR, interval);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            // Fallback: just add a month if parsing fails
            calendar.add(Calendar.MONTH, 1);
        }
    }

    private void setSpecificDayOfMonth(Calendar calendar, String weekStr, String dayStr) {
        int dayOfWeek = getDayOfWeek(dayStr);
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        
        int week = 1;
        if (weekStr.equalsIgnoreCase("First")) week = 1;
        else if (weekStr.equalsIgnoreCase("Second")) week = 2;
        else if (weekStr.equalsIgnoreCase("Third")) week = 3;
        else if (weekStr.equalsIgnoreCase("Fourth")) week = 4;
        else if (weekStr.equalsIgnoreCase("Last")) week = 5;

        // Find the first occurrence of the day of week in the month
        while (calendar.get(Calendar.DAY_OF_WEEK) != dayOfWeek) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }

        // Add weeks
        if (week <= 4) {
            calendar.add(Calendar.WEEK_OF_MONTH, week - 1);
        } else {
            // Last: go to next month and back down
            calendar.add(Calendar.MONTH, 1);
            calendar.set(Calendar.DAY_OF_MONTH, 1);
            calendar.add(Calendar.DAY_OF_MONTH, -1);
            while (calendar.get(Calendar.DAY_OF_WEEK) != dayOfWeek) {
                calendar.add(Calendar.DAY_OF_MONTH, -1);
            }
        }
    }

    private int getDayOfWeek(String dayStr) {
        switch (dayStr.toLowerCase(java.util.Locale.ROOT)) {
            case "monday": return Calendar.MONDAY;
            case "tuesday": return Calendar.TUESDAY;
            case "wednesday": return Calendar.WEDNESDAY;
            case "thursday": return Calendar.THURSDAY;
            case "friday": return Calendar.FRIDAY;
            case "saturday": return Calendar.SATURDAY;
            case "sunday": return Calendar.SUNDAY;
            default: return Calendar.MONDAY;
        }
    }

    private boolean occurrenceExists(int parentId, long date) {
        List<Transaction> children = db.transactionDao().getChildTransactions(parentId);
        for (Transaction child : children) {
            // Check if dates are on the same day to avoid issues with exact milliseconds
            if (isSameDay(child.getDate(), date)) {
                return true;
            }
        }
        return false;
    }

    private boolean isSameDay(long date1, long date2) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTimeInMillis(date1);
        Calendar cal2 = Calendar.getInstance();
        cal2.setTimeInMillis(date2);
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }
}
