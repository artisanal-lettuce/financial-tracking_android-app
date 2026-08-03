package com.example.moneys;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    public interface OnTransactionClickListener {
        void onTransactionClick(Transaction transaction);
        default void onPhotoClick(Transaction transaction) {}
    }

    private List<Transaction> transactions;
    private List<Wallet> wallets;
    private List<Category> categories;
    private OnTransactionClickListener clickListener;
    private int currentWalletId = -1;
    private static final SimpleDateFormat headerDateFormat = new SimpleDateFormat("EEEE, MMM dd", Locale.getDefault());

    public TransactionAdapter(List<Transaction> transactions, List<Wallet> wallets, List<Category> categories, OnTransactionClickListener clickListener) {
        this.transactions = transactions;
        this.wallets = wallets;
        this.categories = categories;
        this.clickListener = clickListener;
    }

    public List<Transaction> getTransactions() {
        return transactions;
    }

    public void setCurrentWalletId(int walletId) {
        this.currentWalletId = walletId;
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        Transaction transaction = transactions.get(position);
        holder.categoryTextView.setText(transaction.getCategory());
        if (transaction.getNote() != null && !transaction.getNote().isEmpty()) {
            holder.noteTextView.setVisibility(View.VISIBLE);
            holder.noteTextView.setText(transaction.getNote());
        } else {
            holder.noteTextView.setVisibility(View.GONE);
        }
        
        Category category = null;
        if (categories != null) {
            for (Category c : categories) {
                if (c.getName().equalsIgnoreCase(transaction.getCategory())) {
                    category = c;
                    break;
                }
            }
        }
        
        if (category == null) {
            category = CategoryUtils.getCategoryByName(transaction.getCategory());
        }

        CategoryUtils.setFramedIcon(holder.iconImageView, category.getIconName(), category.getColor());

        // Set card background color based on category color with very low opacity (10% = 0x1A)
        int categoryColor = category.getColor();
        int transparentColor = (categoryColor & 0x00FFFFFF) | 0x1A000000;
        holder.cardView.setCardBackgroundColor(ColorStateList.valueOf(transparentColor));

        boolean treatAsExpense = transaction.isExpense();
        boolean treatAsIncome = transaction.isIncome();
        boolean isTransfer = transaction.isTransfer();

        if (isTransfer && currentWalletId != -1) {
            if (transaction.getWalletId() == currentWalletId) {
                treatAsExpense = true;
                treatAsIncome = false;
            } else if (transaction.getToWalletId() == currentWalletId) {
                treatAsIncome = true;
                treatAsExpense = false;
            }
        }

        if (currentWalletId != -1 && transaction.getRoundUpDestinationWalletId() != null && transaction.getRoundUpDestinationWalletId() == currentWalletId) {
             // In the destination wallet of a round-up, the round-up contribution is income
             // (the main transaction is in the source wallet as expense)
             // However, the Transaction object we have here is the main expense.
             // If we are looking at the destination wallet (e.g. Savings), 
             // we want to see the round-up portion as income.
             // But the query returns the transaction if its roundUpDestinationWalletId matches.
             // This is a bit tricky: one transaction, two wallets affected differently.
             // For now, let's treat the transaction itself as income in the destination wallet 
             // but only show the round-up amount.
             if (transaction.getWalletId() != currentWalletId) {
                 treatAsIncome = true;
                 treatAsExpense = false;
             }
        }

        String amountText;
        int colorRes;

        if (treatAsExpense) {
            amountText = CurrencyUtils.formatAmountWithSign(transaction.getAmount(), true, false);
            colorRes = R.color.app_expense;
        } else if (treatAsIncome) {
            double amount = transaction.getAmount();
            if (transaction.getRoundUpDestinationWalletId() != null && transaction.getRoundUpDestinationWalletId() == currentWalletId && transaction.getWalletId() != currentWalletId) {
                amount = transaction.getRoundUpAmount() != null ? transaction.getRoundUpAmount() : 0;
            }
            amountText = CurrencyUtils.formatAmountWithSign(amount, false, false);
            colorRes = R.color.app_income;
        } else if (isTransfer) {
            // Neutral transfer in global view
            amountText = CurrencyUtils.formatAmount(transaction.getAmount());
            colorRes = R.color.text_main;
        } else {
            // Should not happen, but for safety
            amountText = CurrencyUtils.formatAmount(transaction.getAmount());
            colorRes = R.color.text_main;
        }

        holder.amountTextView.setText(amountText);
        holder.amountTextView.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), colorRes));

        String walletName = "Unknown";
        String toWalletName = null;
        if (wallets != null) {
            for (Wallet w : wallets) {
                if (w.getId() == transaction.getWalletId()) {
                    walletName = w.getName();
                }
                if (transaction.isTransfer() && w.getId() == transaction.getToWalletId()) {
                    toWalletName = w.getName();
                }
            }
        }
        if (transaction.isTransfer() && toWalletName != null) {
            holder.walletTextView.setText(walletName + " → " + toWalletName);
        } else {
            holder.walletTextView.setText(walletName);
        }

        if (!"NONE".equals(transaction.getRecurrence()) || transaction.getParentTransactionId() != null) {
            holder.recurrenceIcon.setVisibility(View.VISIBLE);
        } else {
            holder.recurrenceIcon.setVisibility(View.GONE);
        }

        if (transaction.getPhotoPath() != null && !transaction.getPhotoPath().isEmpty()) {
            holder.photoIcon.setVisibility(View.VISIBLE);
            holder.photoIcon.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onPhotoClick(transaction);
                }
            });
        } else {
            holder.photoIcon.setVisibility(View.GONE);
            holder.photoIcon.setOnClickListener(null);
        }

        if (transaction.getTags() != null && !transaction.getTags().isEmpty()) {
            holder.tagsScrollView.setVisibility(View.VISIBLE);
            TagUtils.renderTags(holder.itemView.getContext(), holder.tagsContainer, transaction.getTags());
        } else {
            holder.tagsScrollView.setVisibility(View.GONE);
        }

        if (transaction.getRoundUpAmount() != null && transaction.getRoundUpAmount() > 0) {
            holder.roundUpTextView.setVisibility(View.VISIBLE);
            holder.roundUpTextView.setText(String.format(Locale.getDefault(), "+%,.2f € savings", transaction.getRoundUpAmount()));
        } else if (transaction.getSavingsPercentage() != null && transaction.getSavingsPercentage() > 0) {
            holder.roundUpTextView.setVisibility(View.VISIBLE);
            holder.roundUpTextView.setText(String.format(Locale.getDefault(), "Scheduled savings (%.1f%%)", transaction.getSavingsPercentage()));
        } else {
            holder.roundUpTextView.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onTransactionClick(transaction);
            }
        });

        // Logic to show/hide day headers
        boolean showHeader = false;
        if (position == 0) {
            showHeader = true;
        } else {
            Transaction prevTransaction = transactions.get(position - 1);
            if (!DateUtils.isSameDay(transaction.getDate(), prevTransaction.getDate())) {
                showHeader = true;
            }
        }

        if (showHeader) {
            holder.dayHeaderLayout.setVisibility(View.VISIBLE);
            holder.dayHeaderText.setText(DateUtils.getDayLabel(transaction.getDate()));
        } else {
            holder.dayHeaderLayout.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    static class TransactionViewHolder extends RecyclerView.ViewHolder {
        com.google.android.material.card.MaterialCardView cardView;
        ImageView iconImageView;
        TextView categoryTextView;
        TextView noteTextView;
        TextView amountTextView;
        TextView walletTextView;
        View tagsScrollView;
        LinearLayout tagsContainer;
        ImageView recurrenceIcon;
        ImageView photoIcon;
        LinearLayout dayHeaderLayout;
        TextView dayHeaderText;
        TextView roundUpTextView;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.transaction_card);
            iconImageView = itemView.findViewById(R.id.category_icon);
            categoryTextView = itemView.findViewById(R.id.transaction_category);
            noteTextView = itemView.findViewById(R.id.transaction_note);
            amountTextView = itemView.findViewById(R.id.transaction_amount);
            walletTextView = itemView.findViewById(R.id.transaction_wallet);
            tagsScrollView = itemView.findViewById(R.id.tags_scroll_view);
            tagsContainer = itemView.findViewById(R.id.tags_container);
            recurrenceIcon = itemView.findViewById(R.id.recurrence_icon);
            photoIcon = itemView.findViewById(R.id.photo_icon);
            dayHeaderLayout = itemView.findViewById(R.id.day_header_layout);
            dayHeaderText = itemView.findViewById(R.id.day_header_text);
            roundUpTextView = itemView.findViewById(R.id.text_round_up);
        }
    }
}