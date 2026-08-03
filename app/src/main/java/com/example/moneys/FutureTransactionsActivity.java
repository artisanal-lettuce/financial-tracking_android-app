package com.example.moneys;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

public class FutureTransactionsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private AppDatabase db;
    private List<Wallet> wallets = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_future_transactions);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);

            View fab = findViewById(R.id.fab_add);
            if (fab != null && fab.getLayoutParams() instanceof CoordinatorLayout.LayoutParams) {
                CoordinatorLayout.LayoutParams lp = (CoordinatorLayout.LayoutParams) fab.getLayoutParams();
                int margin = (int) (16 * getResources().getDisplayMetrics().density);
                lp.setMargins(0, 0, margin, margin + systemBars.bottom);
                fab.setLayoutParams(lp);
            }
            return insets;
        });

        recyclerView = findViewById(R.id.future_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        
        boolean showAll = getIntent().getBooleanExtra("SHOW_ALL", false);
        if (showAll) {
            toolbar.setTitle(R.string.scheduled_transactions);
        } else {
            toolbar.setTitle(R.string.future_transactions);
        }

        db = AppDatabase.getInstance(this);

        findViewById(R.id.fab_add).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddTransactionActivity.class);
            startActivity(intent);
        });

        loadData();
    }

    private void loadData() {
        boolean showAll = getIntent().getBooleanExtra("SHOW_ALL", false);
        Executors.newSingleThreadExecutor().execute(() -> {
            wallets = db.walletDao().getAll();
            categories = db.categoryDao().getAll();
            
            runOnUiThread(() -> {
                db.transactionDao().getAllTransactions().observe(this, transactions -> {
                    List<Transaction> futureTransactions = new ArrayList<>();
                    long now = System.currentTimeMillis();
                    
                    long endOfMonth = -1;
                    if (!showAll) {
                        Calendar cal = Calendar.getInstance();
                        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
                        cal.set(Calendar.HOUR_OF_DAY, 23);
                        cal.set(Calendar.MINUTE, 59);
                        cal.set(Calendar.SECOND, 59);
                        cal.set(Calendar.MILLISECOND, 999);
                        endOfMonth = cal.getTimeInMillis();
                    }

                    Map<Integer, Transaction> nextOccurrences = new HashMap<>();
                    for (Transaction t : transactions) {
                        boolean isRecurrentMaster = t.getRecurrence() != null && !"NONE".equals(t.getRecurrence()) && t.getParentTransactionId() == null;
                        boolean isChild = t.getParentTransactionId() != null;

                        if (isRecurrentMaster) {
                            long nextDate = calculateNextOccurrence(t, now);
                            if (nextDate != -1) {
                                Transaction nextT = copyTransaction(t);
                                nextT.setDate(nextDate);
                                if (!nextOccurrences.containsKey(t.getId()) || nextDate < nextOccurrences.get(t.getId()).getDate()) {
                                    nextOccurrences.put(t.getId(), nextT);
                                }
                            }
                        } else if (isChild) {
                            if (t.getDate() > now) {
                                int parentId = t.getParentTransactionId();
                                if (!nextOccurrences.containsKey(parentId) || t.getDate() < nextOccurrences.get(parentId).getDate()) {
                                    nextOccurrences.put(parentId, t);
                                }
                            }
                        } else {
                            // Non-recurrent regular transaction: show ALL
                            if (t.getDate() > now) {
                                if (showAll || t.getDate() <= endOfMonth) {
                                    futureTransactions.add(t);
                                }
                            }
                        }
                    }

                    // Add the earliest future instance for each recurrent series
                    for (Transaction nextT : nextOccurrences.values()) {
                        if (showAll || nextT.getDate() <= endOfMonth) {
                            futureTransactions.add(nextT);
                        }
                    }

                    Collections.sort(futureTransactions, (t1, t2) -> Long.compare(t1.getDate(), t2.getDate()));
                    
                    adapter = new TransactionAdapter(futureTransactions, wallets, categories, new TransactionAdapter.OnTransactionClickListener() {
                    @Override
                    public void onTransactionClick(Transaction transaction) {
                        showEditTransactionDialog(transaction);
                    }

                    @Override
                    public void onPhotoClick(Transaction transaction) {
                        showEditTransactionDialog(transaction, true);
                    }
                });
                    recyclerView.setAdapter(adapter);
                });
            });
        });
    }

    private void showEditTransactionDialog(Transaction transaction) {
        showEditTransactionDialog(transaction, false);
    }

    private void showEditTransactionDialog(Transaction transaction, boolean autoShowPhoto) {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_transaction, findViewById(R.id.main), false);
        bottomSheetDialog.setContentView(view);

        ImageView imageIcon = view.findViewById(R.id.image_icon);
        TextView textAmount = view.findViewById(R.id.text_amount);
        TextView textCategory = view.findViewById(R.id.text_category);
        TextView textNote = view.findViewById(R.id.text_note);
        View btnDelete = view.findViewById(R.id.btn_delete);
        View btnEdit = view.findViewById(R.id.btn_edit);
        ImageView imagePhoto = view.findViewById(R.id.image_photo);
        View photoCard = view.findViewById(R.id.photo_card);

        if (transaction.getPhotoPath() != null && !transaction.getPhotoPath().isEmpty()) {
            photoCard.setVisibility(View.VISIBLE);
            String path = transaction.getPhotoPath();
            Object loadTarget = path;
            if (path.startsWith("/")) {
                loadTarget = new java.io.File(path);
            }
            Glide.with(this).load(loadTarget).into(imagePhoto);
            photoCard.setOnClickListener(v -> showFullPhoto(transaction.getPhotoPath()));
        } else {
            photoCard.setVisibility(View.GONE);
        }

        Category category = null;
        for (Category c : categories) {
            if (c.getName().equalsIgnoreCase(transaction.getCategory())) {
                category = c;
                break;
            }
        }
        if (category == null) {
            category = CategoryUtils.getCategoryByName(transaction.getCategory());
        }

        if (imageIcon != null) {
            CategoryUtils.setFramedIcon(imageIcon, category.getIconName(), category.getColor());
        }

        textAmount.setText(CurrencyUtils.formatAmount(transaction.getAmount()));
        int colorRes = R.color.app_income;
        if (transaction.isExpense()) {
            colorRes = R.color.app_expense;
        } else if (transaction.isTransfer()) {
            colorRes = R.color.text_main;
        }
        textAmount.setTextColor(ContextCompat.getColor(this, colorRes));
        textCategory.setText(transaction.getCategory());
        
        if (transaction.getNote() != null && !transaction.getNote().isEmpty()) {
            textNote.setVisibility(View.VISIBLE);
            textNote.setText(transaction.getNote());
        } else {
            textNote.setVisibility(View.GONE);
        }

        View tagsScrollView = view.findViewById(R.id.tags_scroll_view);
        LinearLayout tagsContainer = view.findViewById(R.id.tags_container);

        if (transaction.getTags() != null && !transaction.getTags().isEmpty()) {
            tagsScrollView.setVisibility(View.VISIBLE);
            TagUtils.renderTags(this, tagsContainer, transaction.getTags());
        } else {
            tagsScrollView.setVisibility(View.GONE);
        }

        btnDelete.setOnClickListener(v -> {
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Delete Transaction")
                .setMessage(transaction.getRecurrence() != null && !"NONE".equals(transaction.getRecurrence()) 
                    ? "This is a recurrent transaction. Do you want to delete all future occurrences as well?" 
                    : "Are you sure you want to delete this transaction?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        SavingsManager.getInstance(FutureTransactionsActivity.this).removeRoundUpSync(transaction);
                        db.transactionDao().delete(transaction);
                        
                        // If it's a master transaction or a child that triggers deletion of the series
                        if (transaction.getRecurrence() != null && !"NONE".equals(transaction.getRecurrence()) && transaction.getParentTransactionId() == null) {
                            db.transactionDao().deleteFutureRecurrences(transaction.getId(), 0);
                        }

                        runOnUiThread(() -> {
                            bottomSheetDialog.dismiss();
                            Toast.makeText(this, "Transaction deleted", Toast.LENGTH_SHORT).show();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
        });

        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddTransactionActivity.class);
            intent.putExtra("TRANSACTION_ID", transaction.getId());
            startActivity(intent);
            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.show();

        if (autoShowPhoto && transaction.getPhotoPath() != null && !transaction.getPhotoPath().isEmpty()) {
            showFullPhoto(transaction.getPhotoPath());
        }
    }

    private void showFullPhoto(String photoPath) {
        if (photoPath == null || photoPath.isEmpty()) return;

        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setContentView(R.layout.dialog_full_photo);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT);
        }

        ImageView fullImage = dialog.findViewById(R.id.full_image);
        View btnClose = dialog.findViewById(R.id.btn_close_photo);

        Object loadTarget = photoPath;
        if (photoPath.startsWith("/")) {
            loadTarget = new java.io.File(photoPath);
        }

        Glide.with(this)
                .load(loadTarget)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_dialog_alert)
                .into(fullImage);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        fullImage.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private Transaction copyTransaction(Transaction t) {
        Transaction copy = new Transaction(
                t.getCategory(),
                t.getNote(),
                t.getAmount(),
                t.getDate(),
                t.getType(),
                t.getWalletId()
        );
        copy.setId(t.getId());
        copy.setToWalletId(t.getToWalletId());
        copy.setRecurrence(t.getRecurrence());
        copy.setRecurrenceRule(t.getRecurrenceRule());
        copy.setRecurrenceEndDate(t.getRecurrenceEndDate());
        copy.setParentTransactionId(t.getParentTransactionId());
        copy.setTags(t.getTags());
        copy.setPhotoPath(t.getPhotoPath());
        copy.setRoundUpAmount(t.getRoundUpAmount());
        copy.setRoundUpDestinationWalletId(t.getRoundUpDestinationWalletId());
        copy.setSavingsPercentage(t.getSavingsPercentage());
        return copy;
    }

    private long calculateNextOccurrence(Transaction master, long now) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(master.getDate());
        
        String recurrence = master.getRecurrence();
        String rule = master.getRecurrenceRule();
        long endDate = master.getRecurrenceEndDate();

        if (cal.getTimeInMillis() > now) {
            return cal.getTimeInMillis();
        }

        while (cal.getTimeInMillis() <= now) {
            long prevTime = cal.getTimeInMillis();
            incrementDate(cal, recurrence, rule);
            if (cal.getTimeInMillis() <= prevTime) {
                return -1; // Safety break
            }
            if (endDate != 0 && cal.getTimeInMillis() > endDate) {
                return -1; // Series has ended
            }
        }
        return cal.getTimeInMillis();
    }

    private void incrementDate(Calendar cal, String recurrence, String rule) {
        if ("CUSTOM".equalsIgnoreCase(recurrence) && rule != null) {
            parseAndIncrementCustom(cal, rule);
            return;
        }

        switch (recurrence.toUpperCase(Locale.ROOT)) {
            case "DAILY":
                cal.add(Calendar.DAY_OF_YEAR, 1);
                break;
            case "WEEKLY":
                cal.add(Calendar.WEEK_OF_YEAR, 1);
                break;
            case "MONTHLY":
                cal.add(Calendar.MONTH, 1);
                break;
            case "YEARLY":
                cal.add(Calendar.YEAR, 1);
                break;
        }
    }

    private void parseAndIncrementCustom(Calendar calendar, String rule) {
        try {
            if (rule.contains("months on the")) {
                String[] parts = rule.split(" ");
                int interval = Integer.parseInt(parts[1]);
                String weekStr = parts[5];
                String dayStr = parts[6];
                calendar.add(Calendar.MONTH, interval);
                setSpecificDayOfMonth(calendar, weekStr, dayStr);
            } else {
                String[] parts = rule.split(" ");
                int interval = Integer.parseInt(parts[1]);
                String unit = parts[2].toLowerCase(Locale.ROOT);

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

        while (calendar.get(Calendar.DAY_OF_WEEK) != dayOfWeek) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }

        if (week <= 4) {
            calendar.add(Calendar.WEEK_OF_MONTH, week - 1);
        } else {
            calendar.add(Calendar.MONTH, 1);
            calendar.set(Calendar.DAY_OF_MONTH, 1);
            calendar.add(Calendar.DAY_OF_MONTH, -1);
            while (calendar.get(Calendar.DAY_OF_WEEK) != dayOfWeek) {
                calendar.add(Calendar.DAY_OF_MONTH, -1);
            }
        }
    }

    private int getDayOfWeek(String dayStr) {
        switch (dayStr.toLowerCase(Locale.ROOT)) {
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
}
