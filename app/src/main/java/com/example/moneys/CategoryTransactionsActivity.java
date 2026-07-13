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

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class CategoryTransactionsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private AppDatabase db;
    private List<Wallet> wallets = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    private String categoryName;
    private String analysisType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category_transactions);

        categoryName = getIntent().getStringExtra("CATEGORY_NAME");
        analysisType = getIntent().getStringExtra("ANALYSIS_TYPE");

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(categoryName);
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.category_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        db = AppDatabase.getInstance(this);

        loadData();
    }

    private void loadData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            wallets = db.walletDao().getAll();
            categories = db.categoryDao().getAll();
            
            List<Transaction> allTransactions = db.transactionDao().getAllTransactionsList();
            List<Transaction> filteredTransactions = new ArrayList<>();

            for (Transaction t : allTransactions) {
                if (analysisType.equals("EXPENSE") && t.isExpense() && t.getCategory().equalsIgnoreCase(categoryName)) {
                    filteredTransactions.add(t);
                } else if (analysisType.equals("INCOME") && t.isIncome() && t.getCategory().equalsIgnoreCase(categoryName)) {
                    filteredTransactions.add(t);
                } else if (analysisType.equals("TRANSFER") && t.isTransfer()) {
                    // For transfers, we matched by wallet name in showAnalysis
                    // This logic might need refinement if categoryName is a wallet name
                    // But for now, let's assume categoryName matches the destination wallet name
                    for (Wallet w : wallets) {
                        if (w.getId() == t.getToWalletId() && w.getName().equalsIgnoreCase(categoryName)) {
                            filteredTransactions.add(t);
                            break;
                        }
                    }
                } else if (analysisType.equals("TAG")) {
                    if (t.getTags() != null && !t.getTags().isEmpty()) {
                        String[] tagList = t.getTags().split(",");
                        for (String tag : tagList) {
                            if (tag.trim().equalsIgnoreCase(categoryName)) {
                                filteredTransactions.add(t);
                                break;
                            }
                        }
                    }
                }
            }
            
            runOnUiThread(() -> {
                adapter = new TransactionAdapter(filteredTransactions, wallets, categories, this::showEditTransactionDialog);
                recyclerView.setAdapter(adapter);
            });
        });
    }

    private void showEditTransactionDialog(Transaction transaction) {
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
            Glide.with(this).load(transaction.getPhotoPath()).into(imagePhoto);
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

        textAmount.setText(String.format(Locale.getDefault(), "%,.2f €", transaction.getAmount()));
        int colorRes = R.color.spendee_income;
        if (transaction.isExpense()) {
            colorRes = R.color.spendee_expense;
        } else if (transaction.isTransfer()) {
            colorRes = R.color.text_main;
        }
        textAmount.setTextColor(ContextCompat.getColor(this, colorRes));
        textCategory.setText(transaction.getCategory());
        textNote.setText(transaction.getNote());

        if (transaction.getTags() != null && !transaction.getTags().isEmpty()) {
            tagsScrollView.setVisibility(View.VISIBLE);
            tagsContainer.removeAllViews();
            String[] tags = transaction.getTags().split(",");
            java.util.Arrays.sort(tags);
            for (String tag : tags) {
                if (!tag.trim().isEmpty()) {
                    TextView tv = new TextView(this);
                    tv.setText("#" + tag.trim());
                    tv.setTextSize(10);
                    tv.setTextColor(0xFF808080);
                    tv.setPadding(0, 4, 12, 4);

                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    params.setMargins(0, 0, 8, 0);
                    tv.setLayoutParams(params);

                    tagsContainer.addView(tv);
                }
            }
        } else {
            tagsScrollView.setVisibility(View.GONE);
        }

        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                .setTitle("Delete Transaction")
                .setMessage("Are you sure you want to delete this transaction?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        SavingsManager.getInstance(CategoryTransactionsActivity.this).removeRoundUpSync(transaction);
                        db.transactionDao().delete(transaction);
                        runOnUiThread(() -> {
                            bottomSheetDialog.dismiss();
                            Toast.makeText(this, "Transaction deleted", Toast.LENGTH_SHORT).show();
                            loadData(); // Refresh list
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
    }
}
