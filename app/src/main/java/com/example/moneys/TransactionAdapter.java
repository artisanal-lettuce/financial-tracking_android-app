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
    }

    private List<Transaction> transactions;
    private List<Wallet> wallets;
    private List<Category> categories;
    private OnTransactionClickListener clickListener;
    private static final SimpleDateFormat headerDateFormat = new SimpleDateFormat("EEEE, MMM dd", Locale.getDefault());

    public TransactionAdapter(List<Transaction> transactions, List<Wallet> wallets, List<Category> categories, OnTransactionClickListener clickListener) {
        this.transactions = transactions;
        this.wallets = wallets;
        this.categories = categories;
        this.clickListener = clickListener;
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
        holder.noteTextView.setText(transaction.getNote());
        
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

        String amountPrefix = "+";
        int colorRes = R.color.spendee_income;

        if (transaction.isExpense()) {
            amountPrefix = "-";
            colorRes = R.color.spendee_expense;
        } else if (transaction.isTransfer()) {
            amountPrefix = ""; // Or some transfer icon
            colorRes = R.color.text_main;
        }

        String amountText = String.format(Locale.getDefault(), "%s%,.2f €",
                amountPrefix, 
                transaction.getAmount());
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
        } else {
            holder.photoIcon.setVisibility(View.GONE);
        }

        if (transaction.getTags() != null && !transaction.getTags().isEmpty()) {
            holder.tagsScrollView.setVisibility(View.VISIBLE);
            holder.tagsContainer.removeAllViews();
            String[] tags = transaction.getTags().split(",");
            java.util.Arrays.sort(tags);
            for (String tag : tags) {
                if (!tag.trim().isEmpty()) {
                    TextView tv = new TextView(holder.itemView.getContext());
                    tv.setText("#" + tag.trim());
                    tv.setTextSize(10);
                    tv.setTextColor(0xFF808080);
                    tv.setPadding(0, 4, 12, 4);
                    
                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    params.setMargins(0, 0, 8, 0);
                    tv.setLayoutParams(params);
                    
                    holder.tagsContainer.addView(tv);
                }
            }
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
            if (!isSameDay(transaction.getDate(), prevTransaction.getDate())) {
                showHeader = true;
            }
        }

        if (showHeader) {
            holder.dayHeaderLayout.setVisibility(View.VISIBLE);
            holder.dayHeaderText.setText(getDayLabel(transaction.getDate()));
        } else {
            holder.dayHeaderLayout.setVisibility(View.GONE);
        }
    }

    private boolean isSameDay(long date1, long date2) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTimeInMillis(date1);
        Calendar cal2 = Calendar.getInstance();
        cal2.setTimeInMillis(date2);
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    private String getDayLabel(long date) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(date);
        Calendar now = Calendar.getInstance();
        
        if (isSameDay(date, now.getTimeInMillis())) {
            return "Today";
        }
        
        now.add(Calendar.DAY_OF_YEAR, -1);
        if (isSameDay(date, now.getTimeInMillis())) {
            return "Yesterday";
        }
        
        return headerDateFormat.format(new Date(date));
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