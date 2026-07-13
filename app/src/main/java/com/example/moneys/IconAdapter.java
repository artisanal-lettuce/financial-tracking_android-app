package com.example.moneys;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class IconAdapter extends RecyclerView.Adapter<IconAdapter.IconViewHolder> {

    private final List<Object> icons;
    private final OnIconClickListener listener;
    private int selectedPosition = 0;
    private int tintColor = 0xFF755A7E; // Default brand purple

    public interface OnIconClickListener {
        void onIconClick(Object icon);
    }

    public IconAdapter(List<?> icons, OnIconClickListener listener) {
        this.icons = new ArrayList<>(icons);
        this.listener = listener;
    }

    public void setTintColor(int color) {
        this.tintColor = color;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public IconViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_icon, parent, false);
        return new IconViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IconViewHolder holder, int position) {
        Object icon = icons.get(position);
        
        // Use tintColor only for the selected icon, otherwise use a neutral light grey
        int color = (position == selectedPosition) ? tintColor : 0xFFE0E0E0;
        
        if (icon instanceof String) {
            CategoryUtils.setFramedIcon(holder.iconImage, (String) icon, color);
        } else if (icon instanceof Integer) {
            CategoryUtils.setFramedIcon(holder.iconImage, (Integer) icon, color);
        }

        if (position == selectedPosition) {
            holder.iconImage.setAlpha(1.0f);
        } else {
            holder.iconImage.setAlpha(0.5f);
        }

        holder.itemView.setOnClickListener(v -> {
            int currentPosition = holder.getAdapterPosition();
            if (currentPosition != RecyclerView.NO_POSITION && currentPosition != selectedPosition) {
                int oldPosition = selectedPosition;
                selectedPosition = currentPosition;
                notifyItemChanged(oldPosition);
                notifyItemChanged(selectedPosition);
                listener.onIconClick(icons.get(selectedPosition));
            }
        });
    }

    @Override
    public int getItemCount() {
        return icons.size();
    }

    public Object getSelectedIcon() {
        if (selectedPosition >= 0 && selectedPosition < icons.size()) {
            return icons.get(selectedPosition);
        }
        return icons.isEmpty() ? null : icons.get(0);
    }

    public void setSelectedIcon(Object icon) {
        for (int i = 0; i < icons.size(); i++) {
            if (icons.get(i).equals(icon)) {
                int oldPosition = selectedPosition;
                selectedPosition = i;
                notifyItemChanged(oldPosition);
                notifyItemChanged(selectedPosition);
                break;
            }
        }
    }

    static class IconViewHolder extends RecyclerView.ViewHolder {
        ImageView iconImage;

        public IconViewHolder(@NonNull View itemView) {
            super(itemView);
            iconImage = itemView.findViewById(R.id.icon_image);
        }
    }
}
