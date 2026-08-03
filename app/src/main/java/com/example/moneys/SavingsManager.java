package com.example.moneys;

import android.content.Context;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SavingsManager {
    private static SavingsManager instance;
    private final AppDatabase db;
    private final Context context;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private SavingsManager(Context context) {
        this.context = context.getApplicationContext();
        this.db = AppDatabase.getInstance(this.context);
    }

    public static synchronized SavingsManager getInstance(Context context) {
        if (instance == null) {
            instance = new SavingsManager(context);
        }
        return instance;
    }

    public void processScheduledSavings() {
        executor.execute(this::processScheduledSavingsSync);
    }

    public void processScheduledSavingsSync() {
        List<SavingsAction> actions = db.savingsActionDao().getActiveActions();
        long now = System.currentTimeMillis();
        for (SavingsAction action : actions) {
            if ("SCHEDULED".equals(action.getType())) {
                if (shouldProcess(action, now)) {
                    executeScheduledTransfer(action, now);
                }
            }
        }
    }

    private boolean shouldProcess(SavingsAction action, long now) {
        if (action.getLastProcessedDate() == 0) return true;

        Calendar last = Calendar.getInstance();
        last.setTimeInMillis(action.getLastProcessedDate());
        Calendar current = Calendar.getInstance();
        current.setTimeInMillis(now);

        switch (action.getRecurrenceInterval()) {
            case "DAILY":
                return current.get(Calendar.DAY_OF_YEAR) != last.get(Calendar.DAY_OF_YEAR) ||
                        current.get(Calendar.YEAR) != last.get(Calendar.YEAR);
            case "WEEKLY":
                return current.get(Calendar.WEEK_OF_YEAR) != last.get(Calendar.WEEK_OF_YEAR) ||
                        current.get(Calendar.YEAR) != last.get(Calendar.YEAR);
            case "MONTHLY":
                return current.get(Calendar.MONTH) != last.get(Calendar.MONTH) ||
                        current.get(Calendar.YEAR) != last.get(Calendar.YEAR);
            case "YEARLY":
                return current.get(Calendar.YEAR) != last.get(Calendar.YEAR);
        }
        return false;
    }

    private void executeScheduledTransfer(SavingsAction action, long now) {
        double amountToTransfer = action.getAmount();
        
        if (action.isPercentage()) {
            Wallet source = db.walletDao().getWalletById(action.getSourceWalletId());
            if (source != null) {
                long intervalStart = calculateIntervalStart(action, now);
                List<Transaction> transactions = db.transactionDao().getAllTransactionsList();
                double balanceChange = 0;
                for (Transaction t : transactions) {
                    if (t.getDate() >= intervalStart && t.getDate() < now) {
                        if (t.getWalletId() == source.getId()) {
                            if (t.isExpense() || t.isTransfer()) balanceChange -= t.getAmount();
                            else if (t.isIncome()) balanceChange += t.getAmount();
                        }
                        if (t.isTransfer() && t.getToWalletId() == source.getId()) {
                            balanceChange += t.getAmount();
                        }
                    }
                }
                // Percentage is of the net positive income in that interval
                // If the user spent more than they earned, we don't save anything
                if (balanceChange > 0) {
                    amountToTransfer = balanceChange * (action.getAmount() / 100.0);
                } else {
                    amountToTransfer = 0;
                }
            }
        }

        if (amountToTransfer <= 0.01) return;

        Transaction transfer = new Transaction(
                "Savings",
                "Scheduled Savings Action",
                amountToTransfer,
                now,
                "TRANSFER",
                action.getSourceWalletId()
        );
        transfer.setToWalletId(action.getDestinationWalletId());
        if (action.isPercentage()) {
            transfer.setSavingsPercentage(action.getAmount());
        }
        
        db.transactionDao().insert(transfer);

        action.setLastProcessedDate(now);
        db.savingsActionDao().update(action);
    }

    private long calculateIntervalStart(SavingsAction action, long now) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        switch (action.getRecurrenceInterval()) {
            case "DAILY":
                cal.add(Calendar.DAY_OF_YEAR, -1);
                break;
            case "WEEKLY":
                cal.add(Calendar.WEEK_OF_YEAR, -1);
                break;
            case "MONTHLY":
                cal.add(Calendar.MONTH, -1);
                break;
            case "YEARLY":
                cal.add(Calendar.YEAR, -1);
                break;
        }
        return cal.getTimeInMillis();
    }

    public void processRoundUp(Transaction transaction) {
        executor.execute(() -> processRoundUpSync(transaction));
    }

    public void processRoundUpSync(Transaction transaction) {
        if (!"EXPENSE".equals(transaction.getType())) return;

        List<SavingsAction> actions = db.savingsActionDao().getActiveActions();
        for (SavingsAction action : actions) {
            if ("ROUND_UP".equals(action.getType()) && action.getSourceWalletId() == transaction.getWalletId()) {
                double roundUp = calculateRoundUp(transaction.getAmount(), action.getRoundingType());
                if (roundUp > 0.009) {
                    applyRoundUp(transaction, roundUp, action.getDestinationWalletId());
                    db.transactionDao().update(transaction);
                }
                break;
            }
        }
    }

    private double calculateRoundUp(double amount, String roundingType) {
        if (roundingType == null) return 0;
        
        // If amount is already a whole number, don't round up
        if (amount % 1.0 == 0) return 0;

        double target;
        switch (roundingType) {
            case "NEAREST_EURO":
                target = Math.ceil(amount);
                break;
            case "NEAREST_5":
                target = Math.ceil(amount / 5.0) * 5.0;
                if (target == amount) target += 5.0;
                break;
            case "NEAREST_10":
                target = Math.ceil(amount / 10.0) * 10.0;
                if (target == amount) target += 10.0;
                break;
            default:
                return 0;
        }
        
        return target - amount;
    }

    private void applyRoundUp(Transaction transaction, double roundUpAmount, int destWalletId) {
        transaction.setRoundUpAmount(roundUpAmount);
        transaction.setRoundUpDestinationWalletId(destWalletId);

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(transaction.getDate());
        int month = cal.get(Calendar.MONTH);
        int year = cal.get(Calendar.YEAR);

        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        long endOfMonth = cal.getTimeInMillis();

        String note = "Accumulated Round-up - " + (month + 1) + "/" + year;
        String category = "Savings";

        Transaction accumulated = db.transactionDao().findAccumulatedRoundUp(
                transaction.getWalletId(), destWalletId, category, note);

        if (accumulated != null) {
            accumulated.setAmount(accumulated.getAmount() + roundUpAmount);
            db.transactionDao().update(accumulated);
        } else {
            accumulated = new Transaction(
                    category,
                    note,
                    roundUpAmount,
                    endOfMonth,
                    "TRANSFER",
                    transaction.getWalletId()
            );
            accumulated.setToWalletId(destWalletId);
            db.transactionDao().insert(accumulated);
        }
    }

    public void updateRoundUp(Transaction oldTransaction, Transaction newTransaction) {
        executor.execute(() -> updateRoundUpSync(oldTransaction, newTransaction));
    }

    public void updateRoundUpSync(Transaction oldTransaction, Transaction newTransaction) {
        // 1. Remove old contribution if it existed
        if (oldTransaction != null && oldTransaction.getRoundUpAmount() != null && oldTransaction.getRoundUpAmount() > 0.009) {
            removeRoundUpSync(oldTransaction);
        }

        // 2. Clear round-up info from new transaction initially
        newTransaction.setRoundUpAmount(0.0);
        newTransaction.setRoundUpDestinationWalletId(null);

        // 3. If it's an expense, check for round-up
        if ("EXPENSE".equals(newTransaction.getType())) {
            List<SavingsAction> actions = db.savingsActionDao().getActiveActions();
            SavingsAction action = null;
            for (SavingsAction a : actions) {
                if ("ROUND_UP".equals(a.getType()) && a.getSourceWalletId() == newTransaction.getWalletId()) {
                    action = a;
                    break;
                }
            }

            if (action != null) {
                double newRoundUp = calculateRoundUp(newTransaction.getAmount(), action.getRoundingType());
                if (newRoundUp > 0.009) {
                    applyRoundUp(newTransaction, newRoundUp, action.getDestinationWalletId());
                }
            }
        }
        
        // 4. Always update the transaction in DB to reflect current round-up state
        db.transactionDao().update(newTransaction);
    }

    public void removeRoundUp(Transaction transaction) {
        executor.execute(() -> removeRoundUpSync(transaction));
    }

    public void removeRoundUpSync(Transaction transaction) {
        if (transaction.getRoundUpAmount() == null || transaction.getRoundUpAmount() <= 0.009) return;
        if (transaction.getRoundUpDestinationWalletId() == null) return;

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(transaction.getDate());
        String note = "Accumulated Round-up - " + (cal.get(Calendar.MONTH) + 1) + "/" + cal.get(Calendar.YEAR);
        String category = "Savings";

        Transaction accumulated = db.transactionDao().findAccumulatedRoundUp(
                transaction.getWalletId(), transaction.getRoundUpDestinationWalletId(), category, note);

        if (accumulated != null) {
            double newAmount = accumulated.getAmount() - transaction.getRoundUpAmount();
            if (newAmount <= 0.009) {
                db.transactionDao().delete(accumulated);
            } else {
                accumulated.setAmount(newAmount);
                db.transactionDao().update(accumulated);
            }
        }
        
        transaction.setRoundUpAmount(0.0);
        transaction.setRoundUpDestinationWalletId(null);
    }
}
