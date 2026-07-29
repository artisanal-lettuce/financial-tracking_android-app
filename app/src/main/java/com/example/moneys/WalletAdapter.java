package com.example.moneys;

import android.content.res.ColorStateList;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WalletAdapter extends RecyclerView.Adapter<WalletAdapter.WalletViewHolder> {

    public interface OnWalletClickListener {
        void onWalletClick(Wallet wallet);
    }

    private List<Wallet> wallets;
    private Map<Integer, Double> balances;
    private OnWalletClickListener listener;

    public WalletAdapter(List<Wallet> wallets, Map<Integer, Double> balances, OnWalletClickListener listener) {
        this.wallets = wallets;
        this.balances = balances;
        this.listener = listener;
    }

    @NonNull
    @Override
    public WalletViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_wallet, parent, false);
        return new WalletViewHolder(view, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull WalletViewHolder holder, int position) {
        Wallet wallet = wallets.get(position);
        holder.bind(wallet, balances.get(wallet.getId()));
    }

    @Override
    public int getItemCount() {
        return wallets.size();
    }

    static class WalletViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView;
        TextView balanceTextView;
        TextView goalTextView;
        ProgressBar goalProgressBar;
        ImageView goalReachedIcon;
        ImageView iconView;
        private Wallet currentWallet;

        public WalletViewHolder(@NonNull View itemView, OnWalletClickListener listener) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.wallet_name);
            balanceTextView = itemView.findViewById(R.id.wallet_balance);
            goalTextView = itemView.findViewById(R.id.wallet_goal);
            goalProgressBar = itemView.findViewById(R.id.wallet_goal_progress);
            goalReachedIcon = itemView.findViewById(R.id.goal_reached_icon);
            iconView = itemView.findViewById(R.id.wallet_icon);

            itemView.setOnClickListener(v -> {
                if (listener != null && currentWallet != null) {
                    listener.onWalletClick(currentWallet);
                }
            });
        }

        public void bind(Wallet wallet, Double balance) {
            currentWallet = wallet;
            nameTextView.setText(wallet.getName());
            CategoryUtils.setFramedIcon(iconView, wallet.getIconRes(), wallet.getColor());
            
            if (balance == null) balance = 0.0;
            balanceTextView.setText(CurrencyUtils.formatAmount(balance));

            if (wallet.getGoal() != null && wallet.getGoal() > 0) {
                goalTextView.setVisibility(View.VISIBLE);
                goalProgressBar.setVisibility(View.VISIBLE);
                goalTextView.setText(itemView.getContext().getString(R.string.goal_format, CurrencyUtils.formatAmount(wallet.getGoal())));
                
                int progress = (int) (balance / wallet.getGoal() * 100);
                goalProgressBar.setProgress(Math.min(progress, 100));

                if (balance >= wallet.getGoal()) {
                    goalReachedIcon.setVisibility(View.VISIBLE);
                } else {
                    goalReachedIcon.setVisibility(View.GONE);
                }
                goalTextView.setTextColor(itemView.getContext().getResources().getColor(R.color.text_secondary));
            } else {
                goalTextView.setVisibility(View.GONE);
                goalProgressBar.setVisibility(View.GONE);
                goalReachedIcon.setVisibility(View.GONE);
            }
        }
    }
}