package com.example.moneys;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class AnalysisAdapter extends RecyclerView.Adapter<AnalysisAdapter.ViewHolder> {

    public interface OnCategoryClickListener {
        void onCategoryClick(CategoryAnalysis category);
    }

    private final List<CategoryAnalysis> data;
    private final double maxAmount;
    private final OnCategoryClickListener listener;

    public static class CategoryAnalysis {
        public Category category;
        public double amount;
        public double percentage;
        public int count;

        public CategoryAnalysis(Category category, double amount, double percentage, int count) {
            this.category = category;
            this.amount = amount;
            this.percentage = percentage;
            this.count = count;
        }
    }

    public AnalysisAdapter(List<CategoryAnalysis> data, double maxAmount, OnCategoryClickListener listener) {
        this.data = data;
        this.maxAmount = maxAmount;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_analysis_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CategoryAnalysis item = data.get(position);
        holder.name.setText(item.category.getName());
        holder.amount.setText(String.format(Locale.getDefault(), "%,.2f €", item.amount));
        holder.percentage.setText(String.format(Locale.getDefault(), "%.1f%%", item.percentage));
        holder.count.setText(item.count + " transactions");
        
        CategoryUtils.setFramedIcon(holder.icon, item.category.getIconName(), item.category.getColor());
        
        holder.progress.setMax(100);
        holder.progress.setProgress((int) item.percentage);
        
        // Dynamic color for progress bar if possible, or just use category color
        holder.progress.getProgressDrawable().setTint(item.category.getColor());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCategoryClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView name, amount, percentage, count;
        ProgressBar progress;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.category_icon);
            name = itemView.findViewById(R.id.category_name);
            count = itemView.findViewById(R.id.category_count);
            amount = itemView.findViewById(R.id.category_amount);
            percentage = itemView.findViewById(R.id.category_percentage);
            progress = itemView.findViewById(R.id.category_progress);
        }
    }
}