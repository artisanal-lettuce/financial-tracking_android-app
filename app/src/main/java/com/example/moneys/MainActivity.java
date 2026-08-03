package com.example.moneys;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView, walletsRecyclerView, analysisRecyclerView;
    private View walletsContainer;
    private TransactionAdapter adapter;
    private WalletAdapter walletAdapter;
    private AnalysisAdapter analysisAdapter;
    private View analysisView, futureTransactionsCard, settingsContainer, incomeBar, expenseBar;
    private TextView totalBalanceText, incomeTotalText, expenseTotalText, futureTransactionsAmount;
    private TextView analysisNetBalance, analysisTotalIncome, analysisTotalExpense, analysisListTitle;
    private DonutChartView analysisDonutChart;
    private LineChartView analysisLineChart;
    private String currentAnalysisType = "EXPENSE";
    private Spinner intervalSpinner, walletSpinner;
    private EditText searchInput;
    private LinearLayout placeholderLayout;
    private TextView placeholderText;
    private AppDatabase db;
    private List<Transaction> allTransactions = new ArrayList<>();
    private List<Wallet> wallets = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    private Wallet selectedWallet = null;
    private androidx.lifecycle.LiveData<List<Transaction>> currentTransactionsLiveData;
    private BottomNavigationView bottomNav;
    private List<String> intervalLabels = new ArrayList<>();
    private ArrayAdapter<String> intervalSpinnerAdapter;
    private Calendar currentViewingDate = Calendar.getInstance();
    private ActivityResultLauncher<String> importLauncher;
    private ActivityResultLauncher<String> createDocumentLauncher;
    private String pendingExportData;
    private String pendingExportType; // "csv" or "tsv"

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.coordinator_layout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);

            View bn = findViewById(R.id.bottom_navigation);
            if (bn != null) {
                float density = v.getContext().getResources().getDisplayMetrics().density;
                int baseHeight = (int) (80 * density);
                ViewGroup.LayoutParams params = bn.getLayoutParams();
                params.height = baseHeight + systemBars.bottom;
                bn.setLayoutParams(params);
                bn.setPadding(0, 0, 0, systemBars.bottom);
            }

            View fab = findViewById(R.id.fab_add);
            if (fab != null) {
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) fab.getLayoutParams();
                float density = v.getContext().getResources().getDisplayMetrics().density;
                // Position FAB in the middle of the 80dp bar
                // 80dp / 2 = 40dp (center of bar)
                // FAB is 56dp, so 40dp - (56dp / 2) = 12dp from bottom of functional bar
                params.bottomMargin = systemBars.bottom + (int)(12 * density);
                fab.setLayoutParams(params);
                fab.setZ(1000f); // Force it to the very top
                fab.bringToFront();
            }

            return insets;
        });

        totalBalanceText = findViewById(R.id.total_balance);
        incomeTotalText = findViewById(R.id.income_total);
        expenseTotalText = findViewById(R.id.expense_total);
        incomeBar = findViewById(R.id.income_bar);
        expenseBar = findViewById(R.id.expense_bar);
        intervalSpinner = findViewById(R.id.interval_spinner);
        walletSpinner = findViewById(R.id.wallet_spinner);
        searchInput = findViewById(R.id.search_input);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                // Already handled by TextWatcher, but this hides the keyboard
                return false;
            }
            return false;
        });
        recyclerView = findViewById(R.id.transaction_recycler_view);
        walletsRecyclerView = findViewById(R.id.wallets_recycler_view);
        analysisView = findViewById(R.id.fragment_analysis_include);
        analysisRecyclerView = findViewById(R.id.analysis_recycler_view);
        walletsContainer = findViewById(R.id.wallets_container);
        futureTransactionsCard = findViewById(R.id.future_transactions_card);
        futureTransactionsAmount = findViewById(R.id.future_transactions_amount);
        placeholderLayout = findViewById(R.id.placeholder_layout);
        placeholderText = findViewById(R.id.placeholder_text);
        settingsContainer = findViewById(R.id.settings_container);
        
        analysisNetBalance = findViewById(R.id.analysis_net_balance);
        analysisTotalIncome = findViewById(R.id.analysis_total_income);
        analysisTotalExpense = findViewById(R.id.analysis_total_expense);
        analysisDonutChart = findViewById(R.id.analysis_donut_chart);
        analysisLineChart = findViewById(R.id.analysis_line_chart);
        analysisListTitle = findViewById(R.id.analysis_list_title);
        
        com.google.android.material.button.MaterialButtonToggleGroup toggleGroup = findViewById(R.id.analysis_toggle_group);
        if (toggleGroup != null) {
            toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
                if (isChecked) {
                    if (checkedId == R.id.btn_show_expenses) {
                        currentAnalysisType = "EXPENSE";
                        analysisListTitle.setText("Spending by Category");
                    } else if (checkedId == R.id.btn_show_income) {
                        currentAnalysisType = "INCOME";
                        analysisListTitle.setText("Income by Category");
                    } else if (checkedId == R.id.btn_show_transfers) {
                        currentAnalysisType = "TRANSFER";
                        analysisListTitle.setText("Transfers by Wallet");
                    } else if (checkedId == R.id.btn_show_tags) {
                        currentAnalysisType = "TAG";
                        analysisListTitle.setText("Analysis by Tag");
                    }
                    showAnalysis();
                }
            });
        }

        View btnToday = findViewById(R.id.btn_today);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add);
        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_timeline);

        ImageView futureIcon = findViewById(R.id.future_icon);
        if (futureIcon != null) {
            CategoryUtils.setFramedIcon(futureIcon, android.R.drawable.ic_menu_recent_history, 0xFF3B3B56); // Secondary color
        }

        // FAB is now elevated and anchored in XML to sit above the bottom navigation.
        // We ensure no programmatic overrides interfere with the Z-axis or anchoring.

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        walletsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        analysisRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        
        db = AppDatabase.getInstance(this);

        loadCategories();
        setupSpinner();
        setupWalletSpinner();
        
        importLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                String path = uri.getPath();
                if (path != null && path.endsWith(".csv")) {
                    importFromCsv(uri);
                } else {
                    importFromTsv(uri);
                }
            }
        });

        createDocumentLauncher = registerForActivityResult(new ActivityResultContracts.CreateDocument(), uri -> {
            if (uri != null && pendingExportData != null) {
                Executors.newSingleThreadExecutor().execute(() -> {
                    try (java.io.OutputStream os = getContentResolver().openOutputStream(uri)) {
                        if (os != null) {
                            os.write(pendingExportData.getBytes());
                            runOnUiThread(() -> Toast.makeText(this, "Exported successfully", Toast.LENGTH_SHORT).show());
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        runOnUiThread(() -> Toast.makeText(this, "Failed to save file", Toast.LENGTH_SHORT).show());
                    } finally {
                        pendingExportData = null;
                    }
                });
            }
        });
        setupSettingsPage();

        btnToday.setOnClickListener(v -> {
            currentViewingDate = Calendar.getInstance();
            updateSpinnerLabels();
            Toast.makeText(this, "Jumped to today", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btn_add_wallet_main).setOnClickListener(v -> showAddWalletDialog());

        // This button is in activity_main.xml, ensure it matches the style of others if needed
        // but the user asked for "similar to categories and wallets" which usually refers to the 
        // ManageActivities.

        futureTransactionsCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, FutureTransactionsActivity.class);
            startActivity(intent);
        });
        
        observeTransactions();

        fabAdd.setOnClickListener(v -> {
            Log.d("Moneys", "FAB clicked");
            Intent intent = new Intent(MainActivity.this, AddTransactionActivity.class);
            startActivity(intent);
        });

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_timeline) {
                recyclerView.setVisibility(View.VISIBLE);
                walletsContainer.setVisibility(View.GONE);
                analysisView.setVisibility(View.GONE);
                settingsContainer.setVisibility(View.GONE);
                placeholderLayout.setVisibility(View.GONE);
                findViewById(R.id.header_layout).setVisibility(View.VISIBLE);
                findViewById(R.id.bars_layout).setVisibility(View.VISIBLE);
                findViewById(R.id.spinner_container).setVisibility(View.VISIBLE);
                filterAndDisplay();
                return true;
            } else if (itemId == R.id.nav_wallets) {
                futureTransactionsCard.setVisibility(View.GONE);
                settingsContainer.setVisibility(View.GONE);
                showWalletsOverview();
                return true;
            } else if (itemId == R.id.nav_analysis) {
                futureTransactionsCard.setVisibility(View.GONE);
                settingsContainer.setVisibility(View.GONE);
                showAnalysis();
                return true;
            } else if (itemId == R.id.nav_settings) {
                futureTransactionsCard.setVisibility(View.GONE);
                showSettings();
                return true;
            }
            return false;
        });

        setupSwipeNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        SavingsManager.getInstance(this).processScheduledSavings();
        new RecurrenceManager(this).processRecurrences();
        loadCategories();
        setupWalletSpinner();
        
        // If we are on the wallets tab, refresh it
        if (bottomNav != null && bottomNav.getSelectedItemId() == R.id.nav_wallets) {
            showWalletsOverview();
        }
    }

    private void setupWalletSpinner() {
        Executors.newSingleThreadExecutor().execute(() -> {
            wallets = db.walletDao().getAll();
            
            // Add "All Wallets" option
            Wallet allWallets = new Wallet("All Wallets");
            allWallets.setId(-1);
            allWallets.setIconRes(android.R.drawable.ic_menu_agenda);
            
            List<Wallet> spinnerList = new ArrayList<>(wallets);
            spinnerList.add(allWallets);

            runOnUiThread(() -> {
                ArrayAdapter<Wallet> walletAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, spinnerList);
                walletAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                walletSpinner.setAdapter(walletAdapter);

                // Find "Main Wallet" and set it as default
                int defaultSelection = -1;
                for (int i = 0; i < spinnerList.size(); i++) {
                    if (spinnerList.get(i).getName().equalsIgnoreCase("Main Wallet")) {
                        defaultSelection = i;
                        break;
                    }
                }
                
                // If no "Main Wallet" found, use the first available wallet if it exists
                if (defaultSelection == -1 && !wallets.isEmpty()) {
                    // Find the index of the first real wallet in spinnerList
                    for (int i = 0; i < spinnerList.size(); i++) {
                        if (spinnerList.get(i).getId() != -1) {
                            defaultSelection = i;
                            break;
                        }
                    }
                }

                if (defaultSelection != -1) {
                    walletSpinner.setSelection(defaultSelection);
                    selectedWallet = spinnerList.get(defaultSelection);
                } else {
                    // Fallback to "All Wallets" which is at the end
                    walletSpinner.setSelection(spinnerList.size() - 1);
                    selectedWallet = spinnerList.get(spinnerList.size() - 1);
                }

                walletSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        selectedWallet = spinnerList.get(position);
                        observeTransactions();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });
            });
        });
    }

    private void observeTransactions() {
        if (currentTransactionsLiveData != null) {
            currentTransactionsLiveData.removeObservers(this);
        }

        if (selectedWallet == null || selectedWallet.getId() == -1) {
            currentTransactionsLiveData = db.transactionDao().getAllTransactions();
        } else {
            currentTransactionsLiveData = db.transactionDao().getTransactionsByWallet(selectedWallet.getId());
        }

        currentTransactionsLiveData.observe(this, transactions -> {
            allTransactions = transactions;
            filterAndDisplay();
        });
    }

    private void setupSpinner() {
        intervalSpinnerAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, intervalLabels);
        intervalSpinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        intervalSpinner.setAdapter(intervalSpinnerAdapter);

        intervalSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filterAndDisplay();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        currentViewingDate = Calendar.getInstance();
        updateSpinnerLabels();
        intervalSpinner.setSelection(1); // Default to "Month"

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterAndDisplay();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadCategories() {
        Executors.newSingleThreadExecutor().execute(() -> {
            categories = db.categoryDao().getAll();
        });
    }

    private void filterAndDisplay() {
        if (intervalSpinner == null) return;
        int position = intervalSpinner.getSelectedItemPosition();
        if (position == AdapterView.INVALID_POSITION) position = 1;

        List<Transaction> filtered = new ArrayList<>(); // To be shown in RecyclerView (Past/Current)
        List<Transaction> futureTransactions = new ArrayList<>(); // All future transactions matching search
        List<Transaction> intervalTransactions = new ArrayList<>(); // All transactions in interval matching search

        long startTime = 0;
        long endTime = Long.MAX_VALUE;
        long now = System.currentTimeMillis();

        if (position != 3) {
            Calendar cal = (Calendar) currentViewingDate.clone();
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            if (position == 0) { // Week
                cal.set(Calendar.DAY_OF_WEEK, cal.getFirstDayOfWeek());
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                startTime = cal.getTimeInMillis();
                cal.add(Calendar.DAY_OF_YEAR, 7);
                endTime = cal.getTimeInMillis();
            } else if (position == 1) { // Month
                cal.set(Calendar.DAY_OF_MONTH, 1);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                startTime = cal.getTimeInMillis();
                cal.add(Calendar.MONTH, 1);
                endTime = cal.getTimeInMillis();
            } else if (position == 2) { // Year
                cal.set(Calendar.DAY_OF_YEAR, 1);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                startTime = cal.getTimeInMillis();
                cal.add(Calendar.YEAR, 1);
                endTime = cal.getTimeInMillis();
            }
        }

        String query = searchInput.getText().toString().toLowerCase(java.util.Locale.getDefault()).trim();

        Map<Integer, Transaction> nextOccurrences = new HashMap<>();

        // Thresholds for the "Future Transactions" summary card
        // We only show future transactions that pertain to the currently viewed interval.
        // If viewing a past interval, futureStartThreshold > futureEndThreshold, so no transactions match.
        long futureStartThreshold = Math.max(now, startTime);
        long futureEndThreshold = endTime;

        for (Transaction t : allTransactions) {
            boolean isFuture = t.getDate() > now;
            boolean matchesInterval = (position == 3 || (t.getDate() >= startTime && t.getDate() < endTime));
            boolean matchesSearch = query.isEmpty() || 
                (t.getNote() != null && t.getNote().toLowerCase(java.util.Locale.getDefault()).contains(query)) || 
                (t.getCategory() != null && t.getCategory().toLowerCase(java.util.Locale.getDefault()).contains(query)) ||
                (t.getTags() != null && t.getTags().toLowerCase(java.util.Locale.getDefault()).contains(query));

            if (matchesSearch) {
                if (matchesInterval) {
                    intervalTransactions.add(t);
                    if (!isFuture) {
                        filtered.add(t);
                    }
                }

                // Process recurrent/future logic for the Summary Card
                boolean isRecurrentMaster = t.getRecurrence() != null && !"NONE".equals(t.getRecurrence()) && t.getParentTransactionId() == null;
                boolean isChild = t.getParentTransactionId() != null;

                if (isRecurrentMaster) {
                    long nextDate = calculateNextOccurrence(t, now);
                    if (nextDate != -1 && nextDate >= futureStartThreshold && nextDate < futureEndThreshold) {
                        Transaction nextT = copyTransaction(t);
                        nextT.setDate(nextDate);
                        if (!nextOccurrences.containsKey(t.getId()) || nextDate < nextOccurrences.get(t.getId()).getDate()) {
                            nextOccurrences.put(t.getId(), nextT);
                        }
                    }
                } else if (isChild) {
                    if (t.getDate() > now && t.getDate() >= futureStartThreshold && t.getDate() < futureEndThreshold) {
                        int parentId = t.getParentTransactionId();
                        if (!nextOccurrences.containsKey(parentId) || t.getDate() < nextOccurrences.get(parentId).getDate()) {
                            nextOccurrences.put(parentId, t);
                        }
                    }
                } else if (isFuture && t.getDate() >= futureStartThreshold && t.getDate() < futureEndThreshold) {
                    // Non-recurrent regular future transaction
                    futureTransactions.add(t);
                }
            }
        }

        // Add the earliest future instance for each recurrent series into futureTransactions for the summary card
        for (Transaction nextT : nextOccurrences.values()) {
            futureTransactions.add(nextT);
        }

        // Sort to show newest first
        filtered.sort((t1, t2) -> Long.compare(t2.getDate(), t1.getDate()));

        if (bottomNav != null && bottomNav.getSelectedItemId() == R.id.nav_timeline) {
            if (filtered.isEmpty()) {
                recyclerView.setVisibility(View.GONE);
                placeholderLayout.setVisibility(View.VISIBLE);
                placeholderText.setText("No transactions for this period.");
                findViewById(R.id.header_layout).setVisibility(View.VISIBLE);
                findViewById(R.id.bars_layout).setVisibility(View.VISIBLE);
                findViewById(R.id.spinner_container).setVisibility(View.VISIBLE);
            } else {
                recyclerView.setVisibility(View.VISIBLE);
                placeholderLayout.setVisibility(View.GONE);
                findViewById(R.id.header_layout).setVisibility(View.VISIBLE);
                findViewById(R.id.bars_layout).setVisibility(View.VISIBLE);
                findViewById(R.id.spinner_container).setVisibility(View.VISIBLE);
            }
        }

        adapter = new TransactionAdapter(filtered, wallets, categories, new TransactionAdapter.OnTransactionClickListener() {
            @Override
            public void onTransactionClick(Transaction transaction) {
                showEditTransactionDialog(transaction);
            }

            @Override
            public void onPhotoClick(Transaction transaction) {
                showEditTransactionDialog(transaction, true);
            }
        });
        if (selectedWallet != null) {
            adapter.setCurrentWalletId(selectedWallet.getId());
        }
        recyclerView.setAdapter(adapter);
        updateSummary(intervalTransactions);
        updateFutureSummary(futureTransactions);
    }

    private void updateFutureSummary(List<Transaction> futureTransactions) {
        if (futureTransactions.isEmpty() || (bottomNav != null && bottomNav.getSelectedItemId() != R.id.nav_timeline)) {
            futureTransactionsCard.setVisibility(View.GONE);
            return;
        }

        futureTransactionsCard.setVisibility(View.VISIBLE);
        double total = 0;
        for (Transaction t : futureTransactions) {
            if (t.isExpense()) {
                total -= t.getAmount();
            } else if (t.isIncome()) {
                total += t.getAmount();
            } else if (t.isTransfer()) {
                if (selectedWallet != null && selectedWallet.getId() != -1) {
                    if (t.getWalletId() == selectedWallet.getId()) {
                        total -= t.getAmount();
                    } else if (t.getToWalletId() == selectedWallet.getId()) {
                        total += t.getAmount();
                    }
                } else if (t.getNote() != null && t.getNote().startsWith("Accumulated Round-up")) {
                    // Show the impact of future round-ups in the card for All Wallets
                    total -= t.getAmount();
                } else {
                    // Global view: internal transfers cancel out (total += amount, total -= amount)
                    // No change to net total.
                }
            }
        }

        if (total < 0) {
            futureTransactionsAmount.setText(CurrencyUtils.formatAmountWithSign(Math.abs(total), true, false));
            futureTransactionsAmount.setTextColor(ContextCompat.getColor(this, R.color.app_expense));
        } else if (total > 0) {
            futureTransactionsAmount.setText(CurrencyUtils.formatAmountWithSign(total, false, false));
            futureTransactionsAmount.setTextColor(ContextCompat.getColor(this, R.color.app_income));
        } else {
            futureTransactionsAmount.setText(CurrencyUtils.formatAmount(0.0));
            futureTransactionsAmount.setTextColor(ContextCompat.getColor(this, R.color.text_main));
        }
    }

    private void updateSpinnerLabels() {
        Calendar cal = currentViewingDate;
        String monthLabel = new SimpleDateFormat("MMMM", Locale.getDefault()).format(cal.getTime());
        String yearLabel = new SimpleDateFormat("yyyy", Locale.getDefault()).format(cal.getTime());

        Calendar weekStart = (Calendar) cal.clone();
        weekStart.set(Calendar.DAY_OF_WEEK, weekStart.getFirstDayOfWeek());
        Calendar weekEnd = (Calendar) weekStart.clone();
        weekEnd.add(Calendar.DAY_OF_YEAR, 6);
        SimpleDateFormat weekFormat = new SimpleDateFormat("MMM d", Locale.getDefault());
        String weekLabel = weekFormat.format(weekStart.getTime()) + " - " + weekFormat.format(weekEnd.getTime());

        intervalLabels.clear();
        intervalLabels.add(weekLabel);
        intervalLabels.add(monthLabel);
        intervalLabels.add(yearLabel);
        intervalLabels.add("All time");
        
        if (intervalSpinnerAdapter != null) {
            intervalSpinnerAdapter.notifyDataSetChanged();
        }
        
        filterAndDisplay();
    }

    private void navigateInterval(int delta) {
        int position = intervalSpinner.getSelectedItemPosition();
        if (position == 3 || position == AdapterView.INVALID_POSITION) return;

        if (position == 0) { // Week
            currentViewingDate.add(Calendar.WEEK_OF_YEAR, delta);
        } else if (position == 1) { // Month
            currentViewingDate.add(Calendar.MONTH, delta);
        } else if (position == 2) { // Year
            currentViewingDate.add(Calendar.YEAR, delta);
        }
        updateSpinnerLabels();
    }

    private void setupSwipeNavigation() {
        final GestureDetector gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            private static final int SWIPE_THRESHOLD = 100;
            private static final int SWIPE_VELOCITY_THRESHOLD = 100;

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null) return false;
                float diffX = e2.getX() - e1.getX();
                float diffY = e2.getY() - e1.getY();
                if (Math.abs(diffX) > Math.abs(diffY) &&
                        Math.abs(diffX) > SWIPE_THRESHOLD &&
                        Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                    if (diffX > 0) {
                        navigateInterval(-1); // Swipe Right -> Previous
                    } else {
                        navigateInterval(1);  // Swipe Left -> Next
                    }
                    return true;
                }
                return false;
            }

            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }
        });

        recyclerView.setOnTouchListener((v, event) -> {
            gestureDetector.onTouchEvent(event);
            return false;
        });

        placeholderLayout.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                v.performClick();
            }
            gestureDetector.onTouchEvent(event);
            return true;
        });

        findViewById(R.id.header_layout).setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                v.performClick();
            }
            gestureDetector.onTouchEvent(event);
            return true;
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
        View tagsScrollView = view.findViewById(R.id.tags_scroll_view);
        LinearLayout tagsContainer = view.findViewById(R.id.tags_container);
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

        if (transaction.getTags() != null && !transaction.getTags().isEmpty()) {
            tagsScrollView.setVisibility(View.VISIBLE);
            TagUtils.renderTags(this, tagsContainer, transaction.getTags());
        } else {
            tagsScrollView.setVisibility(View.GONE);
        }

        btnDelete.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Transaction")
                .setMessage("Are you sure you want to delete this transaction?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        SavingsManager.getInstance(MainActivity.this).removeRoundUpSync(transaction);
                        db.transactionDao().delete(transaction);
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

    private void showWalletsOverview() {
        recyclerView.setVisibility(View.GONE);
        walletsContainer.setVisibility(View.VISIBLE);
        analysisView.setVisibility(View.GONE);
        placeholderLayout.setVisibility(View.GONE);
        findViewById(R.id.header_layout).setVisibility(View.GONE);
        findViewById(R.id.bars_layout).setVisibility(View.GONE);
        findViewById(R.id.spinner_container).setVisibility(View.GONE);

        Executors.newSingleThreadExecutor().execute(() -> {
            List<Wallet> allWallets = db.walletDao().getAll();
            List<Transaction> transactions = db.transactionDao().getAllTransactionsList();
            
            java.util.Map<Integer, Double> balances = new java.util.HashMap<>();
            for (Wallet w : allWallets) {
                balances.put(w.getId(), w.getInitialBalance());
            }
            
            for (Transaction t : transactions) {
                Double currentFrom = balances.get(t.getWalletId());
                if (currentFrom != null) {
                    if (t.isExpense()) {
                        balances.put(t.getWalletId(), currentFrom - t.getAmount());
                    } else if (t.isIncome()) {
                        balances.put(t.getWalletId(), currentFrom + t.getAmount());
                    } else if (t.isTransfer()) {
                        balances.put(t.getWalletId(), currentFrom - t.getAmount());
                        Double currentTo = balances.get(t.getToWalletId());
                        if (currentTo != null) {
                            balances.put(t.getToWalletId(), currentTo + t.getAmount());
                        }
                    }
                }
            }

            runOnUiThread(() -> {
                walletAdapter = new WalletAdapter(allWallets, balances, this::showEditWalletDialog);
                walletsRecyclerView.setAdapter(walletAdapter);
            });
        });
    }

    private void showEditWalletDialog(Wallet wallet) {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_wallet, findViewById(R.id.main), false);
        bottomSheetDialog.setContentView(view);

        TextView textWalletName = view.findViewById(R.id.text_wallet_name);
        View btnDelete = view.findViewById(R.id.btn_delete_wallet);
        View btnEdit = view.findViewById(R.id.btn_edit_wallet);

        textWalletName.setText(wallet.getName());

        btnDelete.setOnClickListener(v -> {
            Executors.newSingleThreadExecutor().execute(() -> {
                db.walletDao().delete(wallet);
                runOnUiThread(() -> {
                    bottomSheetDialog.dismiss();
                    showWalletsOverview();
                    Toast.makeText(this, "Wallet deleted", Toast.LENGTH_SHORT).show();
                });
            });
        });

        btnEdit.setOnClickListener(v -> {
            // Reusing logic for opening a similar dialog
            bottomSheetDialog.dismiss();
            showUpdateWalletDialog(wallet);
        });

        bottomSheetDialog.show();
    }

    private void showUpdateWalletDialog(Wallet wallet) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle("Edit Wallet");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_wallet, null, false);
        final android.widget.EditText input = view.findViewById(R.id.wallet_name_input);
        final android.widget.EditText amountInput = view.findViewById(R.id.wallet_initial_amount);
        final android.widget.EditText goalInput = view.findViewById(R.id.wallet_goal_input);
        RecyclerView iconList = view.findViewById(R.id.icon_recycler_view);
        final View colorBox = view.findViewById(R.id.selected_color_box);

        input.setText(wallet.getName());
        amountInput.setText(String.valueOf(wallet.getInitialBalance()));
        if (wallet.getGoal() != null) {
            goalInput.setText(String.valueOf(wallet.getGoal()));
        }
        
        List<Integer> availableIcons = getAvailableIcons(true);

        final int[] currentSelectedColor = {wallet.getColor()};
        IconAdapter iconAdapter = new IconAdapter(availableIcons, iconRes -> {});
        iconAdapter.setTintColor(currentSelectedColor[0]);
        iconList.setLayoutManager(new GridLayoutManager(this, 5));
        iconList.setAdapter(iconAdapter);
        iconAdapter.setSelectedIcon(wallet.getIconRes());

        colorBox.setBackgroundColor(currentSelectedColor[0]);
        colorBox.setOnClickListener(v -> {
            ColorPickerDialog.show(this, currentSelectedColor[0], color -> {
                currentSelectedColor[0] = color;
                colorBox.setBackgroundColor(color);
                iconAdapter.setTintColor(color);
            });
        });

        builder.setView(view);

        builder.setPositiveButton("Update", (dialog, which) -> {
            String name = input.getText().toString().trim();
            String amountStr = amountInput.getText().toString().trim();
            String goalStr = goalInput.getText().toString().trim();

            double initialAmount = wallet.getInitialBalance();
            try {
                if (!amountStr.isEmpty()) {
                    initialAmount = Double.parseDouble(amountStr);
                }
            } catch (NumberFormatException e) {
                // Keep original
            }

            Double goal = null;
            try {
                if (!goalStr.isEmpty()) {
                    goal = Double.parseDouble(goalStr);
                }
            } catch (NumberFormatException e) {
                // Keep null
            }

            if (!name.isEmpty()) {
                final double finalAmount = initialAmount;
                final Double finalGoal = goal;
                Executors.newSingleThreadExecutor().execute(() -> {
                    wallet.setName(name);
                    wallet.setIconRes((Integer) iconAdapter.getSelectedIcon());
                    wallet.setInitialBalance(finalAmount);
                    wallet.setGoal(finalGoal);
                    wallet.setColor(currentSelectedColor[0]);
                    db.walletDao().update(wallet);
                    runOnUiThread(() -> {
                        showWalletsOverview();
                        Toast.makeText(this, "Wallet updated", Toast.LENGTH_SHORT).show();
                    });
                });
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showAddWalletDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle("Add New Wallet");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_wallet, null, false);
        final EditText input = view.findViewById(R.id.wallet_name_input);
        final EditText amountInput = view.findViewById(R.id.wallet_initial_amount);
        final EditText goalInput = view.findViewById(R.id.wallet_goal_input);
        final RecyclerView iconList = view.findViewById(R.id.icon_recycler_view);
        final View colorBox = view.findViewById(R.id.selected_color_box);

        List<Integer> availableIcons = getAvailableIcons(true);

        final int[] currentSelectedColor = {0xFF755A7E}; // Default
        IconAdapter iconAdapter = new IconAdapter(availableIcons, iconRes -> {});
        
        colorBox.setBackgroundColor(currentSelectedColor[0]);
        colorBox.setOnClickListener(v -> {
            ColorPickerDialog.show(this, currentSelectedColor[0], color -> {
                currentSelectedColor[0] = color;
                colorBox.setBackgroundColor(color);
                iconAdapter.setTintColor(color);
            });
        });

        iconAdapter.setTintColor(currentSelectedColor[0]);
        iconList.setLayoutManager(new GridLayoutManager(this, 5));
        iconList.setAdapter(iconAdapter);

        builder.setView(view);

        builder.setPositiveButton("Add", (dialog, which) -> {
            String name = input.getText().toString().trim();
            String amountStr = amountInput.getText().toString().trim();
            String goalStr = goalInput.getText().toString().trim();

            double initialAmount = 0;
            try {
                if (!amountStr.isEmpty()) {
                    initialAmount = Double.parseDouble(amountStr);
                }
            } catch (NumberFormatException e) {
                // Keep 0
            }

            Double goal = null;
            try {
                if (!goalStr.isEmpty()) {
                    goal = Double.parseDouble(goalStr);
                }
            } catch (NumberFormatException e) {
                // Keep null
            }

            if (!name.isEmpty()) {
                saveWallet(name, (Integer) iconAdapter.getSelectedIcon(), initialAmount, goal, currentSelectedColor[0]);
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void saveWallet(String name, int iconRes, double initialAmount, Double goal, int color) {
        Executors.newSingleThreadExecutor().execute(() -> {
            Wallet wallet = new Wallet(name);
            wallet.setCurrency("€");
            wallet.setIconRes(iconRes);
            wallet.setInitialBalance(initialAmount);
            wallet.setGoal(goal);
            wallet.setColor(color);
            db.walletDao().insert(wallet);
            runOnUiThread(() -> {
                showWalletsOverview();
                Toast.makeText(this, "Wallet added", Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void showAnalysis() {
        recyclerView.setVisibility(View.GONE);
        walletsContainer.setVisibility(View.GONE);
        analysisView.setVisibility(View.VISIBLE);
        placeholderLayout.setVisibility(View.GONE);
        findViewById(R.id.header_layout).setVisibility(View.GONE);
        findViewById(R.id.bars_layout).setVisibility(View.GONE);
        findViewById(R.id.spinner_container).setVisibility(View.GONE);

        Executors.newSingleThreadExecutor().execute(() -> {
            List<Transaction> transactions = db.transactionDao().getAllTransactionsList();
            
            java.util.Map<String, Double> categoryAmounts = new java.util.HashMap<>();
            java.util.Map<String, Integer> categoryCounts = new java.util.HashMap<>();
            double totalExpense = 0;
            double totalIncome = 0;

            for (Transaction t : transactions) {
                // Update totals for generic progress bars
                if (t.isExpense()) {
                    totalExpense += t.getAmount();
                } else if (t.isIncome()) {
                    totalIncome += t.getAmount();
                } else if (t.isTransfer() && t.getNote() != null && t.getNote().startsWith("Accumulated Round-up")) {
                    totalExpense += t.getAmount();
                }

                if (currentAnalysisType.equals("TAG")) {
                    if (t.getTags() != null && !t.getTags().isEmpty()) {
                        String[] tagList = t.getTags().split(",");
                        for (String tag : tagList) {
                            String trimmedTag = tag.trim();
                            if (!trimmedTag.isEmpty()) {
                                // For tags, sum expenses and incomes (absolute amount)
                                if (!t.isTransfer() || (t.getNote() != null && t.getNote().startsWith("Accumulated Round-up"))) {
                                    categoryAmounts.put(trimmedTag, categoryAmounts.getOrDefault(trimmedTag, 0.0) + t.getAmount());
                                    categoryCounts.put(trimmedTag, categoryCounts.getOrDefault(trimmedTag, 0) + 1);
                                }
                            }
                        }
                    }
                } else if (currentAnalysisType.equals("EXPENSE")) {
                    if (t.isExpense() || (t.isTransfer() && t.getNote() != null && t.getNote().startsWith("Accumulated Round-up"))) {
                        String cat = t.getCategory();
                        categoryAmounts.put(cat, categoryAmounts.getOrDefault(cat, 0.0) + t.getAmount());
                        categoryCounts.put(cat, categoryCounts.getOrDefault(cat, 0) + 1);
                    }
                } else if (currentAnalysisType.equals("INCOME")) {
                    if (t.isIncome()) {
                        String cat = t.getCategory();
                        categoryAmounts.put(cat, categoryAmounts.getOrDefault(cat, 0.0) + t.getAmount());
                        categoryCounts.put(cat, categoryCounts.getOrDefault(cat, 0) + 1);
                    }
                } else if (currentAnalysisType.equals("TRANSFER")) {
                    if (t.isTransfer()) {
                        String label = "To Wallet #" + t.getToWalletId();
                        for (Wallet w : wallets) {
                            if (w.getId() == t.getToWalletId()) {
                                label = w.getName();
                                break;
                            }
                        }
                        categoryAmounts.put(label, categoryAmounts.getOrDefault(label, 0.0) + t.getAmount());
                        categoryCounts.put(label, categoryCounts.getOrDefault(label, 0) + 1);
                    }
                }
            }

            double activeTotal = 0;
            if (currentAnalysisType.equals("EXPENSE")) activeTotal = totalExpense;
            else if (currentAnalysisType.equals("INCOME")) activeTotal = totalIncome;
            else if (currentAnalysisType.equals("TAG")) {
                for (double val : categoryAmounts.values()) activeTotal += val;
            } else {
                for (double val : categoryAmounts.values()) activeTotal += val;
            }

            List<AnalysisAdapter.CategoryAnalysis> analysisList = new ArrayList<>();
            List<Tag> allTags = db.tagDao().getAllTagsSync();
            
            for (java.util.Map.Entry<String, Double> entry : categoryAmounts.entrySet()) {
                Category category = null;
                if (currentAnalysisType.equals("TRANSFER")) {
                    category = new Category(entry.getKey(), "ic_bank", 0xFF90A4AE, Category.TYPE_EXPENSE);
                } else if (currentAnalysisType.equals("TAG")) {
                    int tagColor = 0xFF90A4AE;
                    for (Tag tag : allTags) {
                        if (tag.getName().equalsIgnoreCase(entry.getKey())) {
                            tagColor = tag.getColor();
                            break;
                        }
                    }
                    category = new Category(entry.getKey(), "ic_launcher_foreground", tagColor, Category.TYPE_EXPENSE);
                } else {
                    for (Category c : categories) {
                        if (c.getName().equalsIgnoreCase(entry.getKey())) {
                            category = c;
                            break;
                        }
                    }
                    if (category == null) category = CategoryUtils.getCategoryByName(entry.getKey());
                }
                
                double percentage = (activeTotal > 0) ? (entry.getValue() / activeTotal * 100) : 0;
                analysisList.add(new AnalysisAdapter.CategoryAnalysis(category, entry.getValue(), percentage, categoryCounts.getOrDefault(entry.getKey(), 0)));
            }

            // Sort by amount descending
            Collections.sort(analysisList, (a, b) -> Double.compare(b.amount, a.amount));

            // Prepare line chart data (Last 12 months)
            float[] incomeValues = new float[12];
            float[] expenseValues = new float[12];
            String[] monthLabels = new String[12];
            
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.MONTH, -11);
            cal.set(Calendar.DAY_OF_MONTH, 1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            
            SimpleDateFormat monthFormat = new SimpleDateFormat("MMM", Locale.getDefault());
            for (int i = 0; i < 12; i++) {
                monthLabels[i] = monthFormat.format(cal.getTime());
                long start = cal.getTimeInMillis();
                cal.add(Calendar.MONTH, 1);
                long end = cal.getTimeInMillis();
                
                float inc = 0;
                float exp = 0;
                for (Transaction t : transactions) {
                    if (t.getDate() >= start && t.getDate() < end) {
                        if (t.isIncome()) inc += t.getAmount();
                        else if (t.isExpense()) exp += t.getAmount();
                    }
                }
                incomeValues[i] = inc;
                expenseValues[i] = exp;
            }

            final double finalTotalExpense = totalExpense;
            final double finalTotalIncome = totalIncome;
            final double finalActiveTotal = activeTotal;

            List<DonutChartView.DataPoint> donutData = new ArrayList<>();
            for (AnalysisAdapter.CategoryAnalysis ca : analysisList) {
                donutData.add(new DonutChartView.DataPoint((float) ca.amount, ca.category.getColor()));
            }
            
            runOnUiThread(() -> {
                analysisNetBalance.setText(CurrencyUtils.formatAmount(finalTotalIncome - finalTotalExpense));
                analysisTotalIncome.setText(CurrencyUtils.formatAmount(finalTotalIncome));
                analysisTotalExpense.setText(CurrencyUtils.formatAmount(finalTotalExpense));

                analysisDonutChart.setData(donutData);

                analysisAdapter = new AnalysisAdapter(analysisList, finalActiveTotal, item -> {
                    // Could show transactions for this category/tag
                });
                analysisRecyclerView.setAdapter(analysisAdapter);

                List<LineChartView.LineData> lineDataSets = new ArrayList<>();
                lineDataSets.add(new LineChartView.LineData(incomeValues, ContextCompat.getColor(MainActivity.this, R.color.app_income)));
                lineDataSets.add(new LineChartView.LineData(expenseValues, ContextCompat.getColor(MainActivity.this, R.color.app_expense)));
                analysisLineChart.setData(lineDataSets, monthLabels);
                
                analysisAdapter = new AnalysisAdapter(analysisList, finalActiveTotal, ca -> {
                    Intent intent = new Intent(MainActivity.this, CategoryTransactionsActivity.class);
                    intent.putExtra("CATEGORY_NAME", ca.category.getName());
                    intent.putExtra("ANALYSIS_TYPE", currentAnalysisType);
                    startActivity(intent);
                });
                analysisRecyclerView.setAdapter(analysisAdapter);
            });
        });
    }

    private void showSettings() {
        recyclerView.setVisibility(View.GONE);
        walletsContainer.setVisibility(View.GONE);
        analysisView.setVisibility(View.GONE);
        settingsContainer.setVisibility(View.VISIBLE);
        placeholderLayout.setVisibility(View.GONE);
        findViewById(R.id.header_layout).setVisibility(View.GONE);
        findViewById(R.id.bars_layout).setVisibility(View.GONE);
        findViewById(R.id.spinner_container).setVisibility(View.GONE);

        // Debug log to confirm visibility
        android.util.Log.d("Moneys", "showSettings() called, settingsContainer visible=" + (settingsContainer.getVisibility() == View.VISIBLE));
    }

    private void setupSettingsPage() {
        // Categories
        findViewById(R.id.btn_manage_categories).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageCategoriesActivity.class);
            startActivity(intent);
        });

        // Scheduled
        findViewById(R.id.btn_manage_scheduled).setOnClickListener(v -> {
            Intent intent = new Intent(this, FutureTransactionsActivity.class);
            intent.putExtra("SHOW_ALL", true);
            startActivity(intent);
        });

        // Tags
        findViewById(R.id.btn_manage_tags).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageTagsActivity.class);
            startActivity(intent);
        });

        // Savings
        findViewById(R.id.btn_manage_savings).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageSavingsActivity.class);
            startActivity(intent);
        });

        // Export / Import
        findViewById(R.id.btn_export).setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Export Format")
                    .setItems(new String[]{"TSV (Tab-separated)", "CSV (Comma-separated)"}, (dialog, which) -> {
                        if (which == 0) exportToTsv();
                        else exportToCsv();
                    })
                    .show();
        });
        findViewById(R.id.btn_import).setOnClickListener(v -> importLauncher.launch("*/*"));

        com.google.android.material.switchmaterial.SwitchMaterial darkModeSwitch = findViewById(R.id.switch_dark_mode);
        SharedPreferences prefs = getSharedPreferences("prefs", MODE_PRIVATE);
        boolean isDarkMode = prefs.getBoolean("dark_mode", false);
        darkModeSwitch.setChecked(isDarkMode);

        darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("dark_mode", isChecked).apply();
            if (isChecked) {
                androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
            }
        });
    }

    private void exportToCsv() {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                List<Transaction> all = db.transactionDao().getAllTransactionsList();
                List<Wallet> allWallets = db.walletDao().getAll();
                StringBuilder sb = new StringBuilder();
                sb.append("date,wallet,type,category,value,note,tags\n");

                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

                for (Transaction t : all) {
                    String walletName = "Unknown";
                    for (Wallet w : allWallets) {
                        if (w.getId() == t.getWalletId()) {
                            walletName = w.getName();
                            break;
                        }
                    }
                    
                    String note = t.getNote() == null ? "" : t.getNote().replace("\n", " ").replace(",", ";");
                    String tags = t.getTags() == null ? "" : t.getTags().replace(",", ";");
                    sb.append(sdf.format(t.getDate())).append(",")
                      .append(walletName.replace(",", ";")).append(",")
                      .append(t.getType()).append(",")
                      .append(t.getCategory().replace(",", ";")).append(",")
                      .append(String.format(Locale.US, "%.2f", t.getAmount())).append(",")
                      .append(note).append(",")
                      .append(tags).append("\n");
                }

                pendingExportData = sb.toString();
                runOnUiThread(() -> createDocumentLauncher.launch("moneys_export.csv"));

            } catch (Exception e) {
                e.printStackTrace();
                String errorMessage = e.getMessage() != null ? e.getMessage() : e.toString();
                runOnUiThread(() -> Toast.makeText(this, "Export failed: " + errorMessage, Toast.LENGTH_LONG).show());
            }
        });
    }

    private void importFromCsv(Uri uri) {
        if (uri == null) return;
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                java.io.InputStream is = getContentResolver().openInputStream(uri);
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(is));
                String line;
                boolean firstLine = true;
                
                List<Wallet> allWalletsList = db.walletDao().getAll();
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

                int importedCount = 0;
                while ((line = reader.readLine()) != null) {
                    if (firstLine) {
                        firstLine = false;
                        continue;
                    }
                    // Simple CSV split, note that we replaced commas with semicolons in export
                    String[] parts = line.split(",");
                    if (parts.length >= 5) {
                        long date = sdf.parse(parts[0]).getTime();
                        String walletName = parts[1].replace(";", ",");
                        String type = parts[2];
                        String category = parts[3].replace(";", ",");
                        double value = Double.parseDouble(parts[4].replace(",", "."));
                        String note = parts.length > 5 ? parts[5].replace(";", ",") : "";
                        String tags = parts.length > 6 ? parts[6].replace(";", ",") : "";

                        int walletId = -1;
                        for (Wallet w : allWalletsList) {
                            if (w.getName().equalsIgnoreCase(walletName)) {
                                walletId = w.getId();
                                break;
                            }
                        }

                        if (walletId == -1 && !allWalletsList.isEmpty()) {
                            walletId = allWalletsList.get(0).getId();
                        }

                        if (walletId != -1) {
                            Transaction t = new Transaction(category, note, value, date, type, walletId);
                            t.setTags(tags);
                            db.transactionDao().insert(t);
                            importedCount++;
                        }
                    }
                }
                reader.close();
                int finalCount = importedCount;
                runOnUiThread(() -> {
                    Toast.makeText(this, "Imported " + finalCount + " transactions from CSV", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this, "Import failed", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void exportToTsv() {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                List<Transaction> all = db.transactionDao().getAllTransactionsList();
                List<Wallet> allWallets = db.walletDao().getAll();
                StringBuilder sb = new StringBuilder();
                sb.append("date\twallet\ttype\tcategory\tvalue\tnote\ttags\n");

                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

                for (Transaction t : all) {
                    String walletName = "Unknown";
                    for (Wallet w : allWallets) {
                        if (w.getId() == t.getWalletId()) {
                            walletName = w.getName();
                            break;
                        }
                    }
                    
                    sb.append(sdf.format(t.getDate())).append("\t")
                      .append(walletName).append("\t")
                      .append(t.getType()).append("\t")
                      .append(t.getCategory()).append("\t")
                      .append(String.format(Locale.US, "%.2f", t.getAmount())).append("\t")
                      .append(t.getNote() == null ? "" : t.getNote().replace("\n", " ")).append("\t")
                      .append(t.getTags() == null ? "" : t.getTags()).append("\n");
                }

                pendingExportData = sb.toString();
                runOnUiThread(() -> createDocumentLauncher.launch("moneys_export.tsv"));

            } catch (Exception e) {
                e.printStackTrace();
                String errorMessage = e.getMessage() != null ? e.getMessage() : e.toString();
                runOnUiThread(() -> Toast.makeText(this, "Export failed: " + errorMessage, Toast.LENGTH_LONG).show());
            }
        });
    }

    private void importFromTsv(Uri uri) {
        if (uri == null) return;
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                java.io.InputStream is = getContentResolver().openInputStream(uri);
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(is));
                String line;
                boolean firstLine = true;
                
                List<Wallet> allWalletsList = db.walletDao().getAll();
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

                int importedCount = 0;
                int skippedCount = 0;
                int lineIndex = 0;
                
                while ((line = reader.readLine()) != null) {
                    lineIndex++;
                    if (firstLine) {
                        firstLine = false;
                        continue;
                    }
                    if (line.trim().isEmpty()) continue;

                    String[] parts = line.split("\t");
                    if (parts.length >= 5) {
                        try {
                            long date = sdf.parse(parts[0]).getTime();
                            String walletName = parts[1];
                            String type = parts[2];
                            String category = parts[3];
                            double value = Double.parseDouble(parts[4].replace(",", "."));
                            String note = parts.length > 5 ? parts[5] : "";
                            String tags = parts.length > 6 ? parts[6] : "";

                            int walletId = -1;
                            for (Wallet w : allWalletsList) {
                                if (w.getName().equalsIgnoreCase(walletName)) {
                                    walletId = w.getId();
                                    break;
                                }
                            }

                            if (walletId == -1 && !allWalletsList.isEmpty()) {
                                walletId = allWalletsList.get(0).getId();
                            }

                            if (walletId != -1) {
                                Transaction t = new Transaction(category, note, value, date, type, walletId);
                                t.setTags(tags);
                                db.transactionDao().insert(t);
                                importedCount++;
                            } else {
                                skippedCount++;
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                            skippedCount++;
                        }
                    } else {
                        skippedCount++;
                    }
                }
                reader.close();
                int finalCount = importedCount;
                int finalSkipped = skippedCount;
                runOnUiThread(() -> {
                    String msg = "Imported " + finalCount + " transactions";
                    if (finalSkipped > 0) msg += " (" + finalSkipped + " skipped/invalid)";
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                    filterAndDisplay(); // Refresh list
                });
            } catch (Exception e) {
                e.printStackTrace();
                String errorMessage = e.getMessage() != null ? e.getMessage() : e.toString();
                runOnUiThread(() -> Toast.makeText(this, "Import failed: " + errorMessage, Toast.LENGTH_LONG).show());
            }
        });
    }

    private void showFullPhoto(String photoPath) {
        if (photoPath == null || photoPath.isEmpty()) return;

        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setContentView(R.layout.dialog_full_photo);

        // Ensure the dialog window takes up the full screen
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

    private void showPlaceholder(String title) {
        recyclerView.setVisibility(View.GONE);
        walletsContainer.setVisibility(View.GONE);
        analysisView.setVisibility(View.GONE);
        futureTransactionsCard.setVisibility(View.GONE);
        settingsContainer.setVisibility(View.GONE);
        placeholderLayout.setVisibility(View.VISIBLE);
        findViewById(R.id.header_layout).setVisibility(View.GONE);
        findViewById(R.id.bars_layout).setVisibility(View.GONE);
        findViewById(R.id.spinner_container).setVisibility(View.GONE);
        placeholderText.setText(getString(R.string.coming_soon_format, title));
    }

    private void updateSummary(List<Transaction> intervalTransactions) {
        double income = 0;
        double expense = 0;

        for (Transaction t : intervalTransactions) {
            if (t.isExpense()) {
                expense += t.getAmount();
            } else if (t.isIncome()) {
                income += t.getAmount();
            } else if (t.isTransfer()) {
                if (selectedWallet != null && selectedWallet.getId() != -1) {
                    if (t.getWalletId() == selectedWallet.getId()) {
                        expense += t.getAmount();
                    } else if (t.getToWalletId() == selectedWallet.getId()) {
                        income += t.getAmount();
                    }
                } else if (t.getNote() != null && t.getNote().startsWith("Accumulated Round-up")) {
                    expense += t.getAmount();
                } else {
                    // Global view: internal transfers cancel out (income += amount, expense += amount)
                    // This keeps net balance (income - expense) unchanged while showing the volume.
                    income += t.getAmount();
                    expense += t.getAmount();
                }
            }

            // Check for round-up income in destination wallet
            if (selectedWallet != null && selectedWallet.getId() != -1 
                    && t.getRoundUpDestinationWalletId() != null 
                    && t.getRoundUpDestinationWalletId() == selectedWallet.getId()
                    && t.getWalletId() != selectedWallet.getId()) {
                income += (t.getRoundUpAmount() != null ? t.getRoundUpAmount() : 0);
            }
        }

        double intervalBalance = income - expense;
        
        if (intervalBalance < 0) {
            totalBalanceText.setText(CurrencyUtils.formatAmountWithSign(Math.abs(intervalBalance), true, false));
        } else {
            totalBalanceText.setText(CurrencyUtils.formatAmount(intervalBalance));
        }

        incomeTotalText.setText(CurrencyUtils.formatAmount(income));
        expenseTotalText.setText(CurrencyUtils.formatAmount(expense));

        updateBars(income, expense);
    }

    private List<Integer> getAvailableIcons(boolean prioritizeWallets) {
        List<Integer> icons = new ArrayList<>();
        if (prioritizeWallets) {
            icons.add(R.drawable.ic_wallet_1);
            icons.add(R.drawable.ic_wallet_2);
            icons.add(R.drawable.ic_wallet_3);
            icons.add(R.drawable.ic_wallet_4);
            icons.add(R.drawable.ic_wallet_5);
            icons.add(R.drawable.ic_wallet_6);
            icons.add(R.drawable.ic_wallet_7);
            icons.add(R.drawable.ic_wallets);
        }
        
        icons.add(R.drawable.ic_analysis);
        icons.add(R.drawable.ic_apartment);
        icons.add(R.drawable.ic_bank);
        icons.add(R.drawable.ic_briefcase);
        icons.add(R.drawable.ic_car);
        icons.add(R.drawable.ic_cat);
        icons.add(R.drawable.ic_clothes_1);
        icons.add(R.drawable.ic_clothes_2);
        icons.add(R.drawable.ic_computer);
        icons.add(R.drawable.ic_culture);
        icons.add(R.drawable.ic_devices);
        icons.add(R.drawable.ic_dog);
        icons.add(R.drawable.ic_education);
        icons.add(R.drawable.ic_entertainment);
        icons.add(R.drawable.ic_food);
        icons.add(R.drawable.ic_gifts);
        icons.add(R.drawable.ic_groceries);
        icons.add(R.drawable.ic_grooming);
        icons.add(R.drawable.ic_gym);
        icons.add(R.drawable.ic_health);
        icons.add(R.drawable.ic_home_euro);
        icons.add(R.drawable.ic_home_improvement);
        icons.add(R.drawable.ic_house);
        icons.add(R.drawable.ic_main);
        icons.add(R.drawable.ic_parking);
        icons.add(R.drawable.ic_pet_food);
        icons.add(R.drawable.ic_pets);
        icons.add(R.drawable.ic_public_transport);
        icons.add(R.drawable.ic_return);
        icons.add(R.drawable.ic_settings);
        icons.add(R.drawable.ic_shopping);
        icons.add(R.drawable.ic_sports);
        icons.add(R.drawable.ic_subscriptions);
        icons.add(R.drawable.ic_tech);
        icons.add(R.drawable.ic_travel);
        icons.add(R.drawable.ic_utilities);
        icons.add(R.drawable.ic_vacation);

        if (!prioritizeWallets) {
            icons.add(R.drawable.ic_wallet_1);
            icons.add(R.drawable.ic_wallet_2);
            icons.add(R.drawable.ic_wallet_3);
            icons.add(R.drawable.ic_wallet_4);
            icons.add(R.drawable.ic_wallet_5);
            icons.add(R.drawable.ic_wallet_6);
            icons.add(R.drawable.ic_wallet_7);
            icons.add(R.drawable.ic_wallets);
        }
        return icons;
    }

    private void updateBars(double income, double expense) {
        double max = Math.max(income, expense);
        findViewById(R.id.expense_bar_container).post(() -> {
            int containerWidth = findViewById(R.id.expense_bar_container).getWidth();
            if (max == 0) {
                incomeBar.getLayoutParams().width = 0;
                expenseBar.getLayoutParams().width = 0;
            } else {
                incomeBar.getLayoutParams().width = (int) (containerWidth * (income / max));
                expenseBar.getLayoutParams().width = (int) (containerWidth * (expense / max));
            }
            incomeBar.requestLayout();
            expenseBar.requestLayout();
        });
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