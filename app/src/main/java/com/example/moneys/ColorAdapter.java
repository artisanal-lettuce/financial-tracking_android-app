package com.example.moneys;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ColorAdapter extends RecyclerView.Adapter<ColorAdapter.ColorViewHolder> {

    private final List<Integer> colors;
    private final OnColorClickListener listener;
    private int selectedPosition = 0;

    public interface OnColorClickListener {
        void onColorClick(int color);
    }

    public ColorAdapter(List<Integer> colors, OnColorClickListener listener) {
        this.colors = colors;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ColorViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_color, parent, false);
        return new ColorViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ColorViewHolder holder, int position) {
        int color = colors.get(position);
        holder.colorView.setBackgroundColor(color);

        if (position == selectedPosition) {
            holder.checkMark.setVisibility(View.VISIBLE);
        } else {
            holder.checkMark.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            int oldPosition = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(oldPosition);
            notifyItemChanged(selectedPosition);
            listener.onColorClick(color);
        });
    }

    @Override
    public int getItemCount() {
        return colors.size();
    }

    public int getSelectedColor() {
        return colors.get(selectedPosition);
    }

    public void setSelectedColor(int color) {
        for (int i = 0; i < colors.size(); i++) {
            if (colors.get(i) == color) {
                int oldPosition = selectedPosition;
                selectedPosition = i;
                notifyItemChanged(oldPosition);
                notifyItemChanged(selectedPosition);
                break;
            }
        }
    }

    static class ColorViewHolder extends RecyclerView.ViewHolder {
        View colorView;
        View checkMark;

        public ColorViewHolder(@NonNull View itemView) {
            super(itemView);
            colorView = itemView.findViewById(R.id.color_view);
            checkMark = itemView.findViewById(R.id.check_mark);
        }
    }
}