package com.example.moneys;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class ManageSavingsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private SavingsActionAdapter adapter;
    private AppDatabase db;
    private List<Wallet> wallets = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_savings);

        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        recyclerView = findViewById(R.id.savings_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.btn_new_savings).setOnClickListener(v -> showAddSavingsDialog());

        loadData();
    }

    private void loadData() {
        // Initial load of wallets to ensure they are available for dialogs immediately
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Wallet> allWallets = db.walletDao().getAll();
            runOnUiThread(() -> {
                this.wallets = allWallets;
                if (adapter != null) {
                    adapter.updateWallets(allWallets);
                }
            });
        });

        // Observe wallets for any changes
        db.walletDao().getAllLiveData().observe(this, walletList -> {
            this.wallets = walletList;
            if (adapter != null) {
                adapter.updateWallets(walletList);
            }
        });

        // Observe savings actions
        db.savingsActionDao().getAllLiveData().observe(this, actions -> {
            if (adapter == null) {
                adapter = new SavingsActionAdapter(actions, wallets);
                recyclerView.setAdapter(adapter);
            } else {
                adapter.updateActions(actions);
                adapter.updateWallets(wallets);
            }
        });
    }

    private void showAddSavingsDialog() {
        if (wallets == null || wallets.isEmpty()) {
            Toast.makeText(this, "Please create a wallet first", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] options = {"Scheduled Savings", "Round-up Savings"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Select Action Type")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showScheduledSavingsDialog(null);
                    } else {
                        showRoundUpSavingsDialog(null);
                    }
                })
                .show();
    }

    private void showScheduledSavingsDialog(SavingsAction action) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_scheduled_savings, null, false);
        EditText editAmount = view.findViewById(R.id.edit_amount);
        com.google.android.material.button.MaterialButtonToggleGroup toggleAmountType = view.findViewById(R.id.toggle_amount_type);
        Spinner spinnerSource = view.findViewById(R.id.spinner_source_wallet);
        Spinner spinnerDest = view.findViewById(R.id.spinner_destination_wallet);
        Spinner spinnerInterval = view.findViewById(R.id.spinner_interval);
        Spinner spinnerMoment = view.findViewById(R.id.spinner_moment);
        EditText editSpecificDay = view.findViewById(R.id.edit_specific_day);
        Button btnCancel = view.findViewById(R.id.btn_cancel);
        Button btnSave = view.findViewById(R.id.btn_save);

        ArrayAdapter<Wallet> walletAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, wallets);
        walletAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSource.setAdapter(walletAdapter);
        spinnerDest.setAdapter(walletAdapter);

        String[] intervals = {"Daily", "Weekly", "Monthly", "Yearly"};
        String[] intervalValues = {"DAILY", "WEEKLY", "MONTHLY", "YEARLY"};
        ArrayAdapter<String> intervalAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, intervals);
        spinnerInterval.setAdapter(intervalAdapter);

        String[] moments = {"Beginning of time period", "End of time period", "Specific day"};
        String[] momentValues = {"BEGINNING", "END", "SPECIFIC_DAY"};
        ArrayAdapter<String> momentAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, moments);
        spinnerMoment.setAdapter(momentAdapter);

        spinnerMoment.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                editSpecificDay.setVisibility(momentValues[position].equals("SPECIFIC_DAY") ? View.VISIBLE : View.GONE);
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(this).setView(view).create();

        if (action != null) {
            editAmount.setText(String.valueOf(action.getAmount()));
            toggleAmountType.check(action.isPercentage() ? R.id.btn_percentage : R.id.btn_fixed);
            for (int i = 0; i < wallets.size(); i++) {
                if (wallets.get(i).getId() == action.getSourceWalletId()) {
                    spinnerSource.setSelection(i);
                }
                if (wallets.get(i).getId() == action.getDestinationWalletId()) {
                    spinnerDest.setSelection(i);
                }
            }
            for (int i = 0; i < intervalValues.length; i++) {
                if (intervalValues[i].equals(action.getRecurrenceInterval())) {
                    spinnerInterval.setSelection(i);
                    break;
                }
            }
            for (int i = 0; i < momentValues.length; i++) {
                if (momentValues[i].equals(action.getMoment())) {
                    spinnerMoment.setSelection(i);
                    break;
                }
            }
            if (action.getSpecificDay() > 0) editSpecificDay.setText(String.valueOf(action.getSpecificDay()));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String amountStr = editAmount.getText().toString();
            if (amountStr.isEmpty()) return;

            SavingsAction sa = action != null ? action : new SavingsAction();
            sa.setType("SCHEDULED");
            sa.setAmount(Double.parseDouble(amountStr));
            sa.setPercentage(toggleAmountType.getCheckedButtonId() == R.id.btn_percentage);
            sa.setSourceWalletId(((Wallet) spinnerSource.getSelectedItem()).getId());
            sa.setDestinationWalletId(((Wallet) spinnerDest.getSelectedItem()).getId());
            sa.setRecurrenceInterval(intervalValues[spinnerInterval.getSelectedItemPosition()]);
            sa.setMoment(momentValues[spinnerMoment.getSelectedItemPosition()]);
            if (sa.getMoment().equals("SPECIFIC_DAY")) {
                sa.setSpecificDay(Integer.parseInt(editSpecificDay.getText().toString()));
            }

            Executors.newSingleThreadExecutor().execute(() -> {
                if (action == null) db.savingsActionDao().insert(sa);
                else db.savingsActionDao().update(sa);
                // Trigger scheduled savings processing
                SavingsManager.getInstance(ManageSavingsActivity.this).processScheduledSavings();
            });
            dialog.dismiss();
        });

        dialog.show();
    }

    private void showRoundUpSavingsDialog(SavingsAction action) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_round_up_savings, null, false);
        Spinner spinnerSource = view.findViewById(R.id.spinner_source_wallet);
        Spinner spinnerDest = view.findViewById(R.id.spinner_destination_wallet);
        Spinner spinnerRounding = view.findViewById(R.id.spinner_rounding_type);
        Button btnCancel = view.findViewById(R.id.btn_cancel);
        Button btnSave = view.findViewById(R.id.btn_save);

        ArrayAdapter<Wallet> walletAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, wallets);
        walletAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSource.setAdapter(walletAdapter);
        spinnerDest.setAdapter(walletAdapter);

        String[] roundingTypes = {"Nearest Euro", "Nearest 5", "Nearest 10"};
        String[] roundingValues = {"NEAREST_EURO", "NEAREST_5", "NEAREST_10"};
        ArrayAdapter<String> roundingAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, roundingTypes);
        spinnerRounding.setAdapter(roundingAdapter);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this).setView(view).create();

        if (action != null) {
            for (int i = 0; i < wallets.size(); i++) {
                if (wallets.get(i).getId() == action.getSourceWalletId()) spinnerSource.setSelection(i);
                if (wallets.get(i).getId() == action.getDestinationWalletId()) spinnerDest.setSelection(i);
            }
            for (int i = 0; i < roundingValues.length; i++) {
                if (roundingValues[i].equals(action.getRoundingType())) spinnerRounding.setSelection(i);
            }
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            SavingsAction sa = action != null ? action : new SavingsAction();
            sa.setType("ROUND_UP");
            sa.setSourceWalletId(((Wallet) spinnerSource.getSelectedItem()).getId());
            sa.setDestinationWalletId(((Wallet) spinnerDest.getSelectedItem()).getId());
            sa.setRoundingType(roundingValues[spinnerRounding.getSelectedItemPosition()]);

            Executors.newSingleThreadExecutor().execute(() -> {
                if (action == null) db.savingsActionDao().insert(sa);
                else db.savingsActionDao().update(sa);
            });
            dialog.dismiss();
        });

        dialog.show();
    }

    private class SavingsActionAdapter extends RecyclerView.Adapter<SavingsActionAdapter.ViewHolder> {
        private List<SavingsAction> actions;
        private List<Wallet> wallets;

        public SavingsActionAdapter(List<SavingsAction> actions, List<Wallet> wallets) {
            this.actions = actions;
            this.wallets = wallets;
        }

        public void updateWallets(List<Wallet> wallets) {
            this.wallets = wallets;
            notifyDataSetChanged();
        }

        public void updateActions(List<SavingsAction> actions) {
            this.actions = actions;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_savings_action, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            SavingsAction action = actions.get(position);
            Wallet destWallet = null;
            for (Wallet w : wallets) {
                if (w.getId() == action.getDestinationWalletId()) {
                    destWallet = w;
                    break;
                }
            }

            if ("SCHEDULED".equals(action.getType())) {
                holder.title.setText("Scheduled Savings");
                String value = action.isPercentage() ? action.getAmount() + "%" : String.format(Locale.getDefault(), "%,.2f €", action.getAmount());
                Wallet sourceWallet = null;
                for (Wallet w : wallets) {
                    if (w.getId() == action.getSourceWalletId()) {
                        sourceWallet = w;
                        break;
                    }
                }
                holder.subtitle.setText(value + " from " + (sourceWallet != null ? sourceWallet.getName() : "Unknown") + " to " + (destWallet != null ? destWallet.getName() : "Unknown"));
                holder.icon.setImageResource(android.R.drawable.ic_menu_today);
                
                holder.detail1.setText(getDisplayInterval(action.getRecurrenceInterval()));
                holder.detail2.setText(getDisplayMoment(action.getMoment()));
                holder.detail3.setText("To: " + (destWallet != null ? destWallet.getName() : "Unknown"));
            } else {
                holder.title.setText("Round-up Savings");
                Wallet sourceWallet = null;
                for (Wallet w : wallets) {
                    if (w.getId() == action.getSourceWalletId()) {
                        sourceWallet = w;
                        break;
                    }
                }
                holder.subtitle.setText("From " + (sourceWallet != null ? sourceWallet.getName() : "Unknown") + " to " + (destWallet != null ? destWallet.getName() : "Unknown"));
                holder.icon.setImageResource(android.R.drawable.ic_menu_save);

                holder.detail1.setText("Rounding: " + getDisplayRounding(action.getRoundingType()));
                holder.detail2.setVisibility(View.GONE);
                holder.detail3.setText("To: " + (destWallet != null ? destWallet.getName() : "Unknown"));
            }

            holder.switchActive.setChecked(action.isActive());
            holder.switchActive.setOnCheckedChangeListener((buttonView, isChecked) -> {
                action.setActive(isChecked);
                Executors.newSingleThreadExecutor().execute(() -> db.savingsActionDao().update(action));
            });

            holder.itemView.setOnClickListener(v -> {
                if ("SCHEDULED".equals(action.getType())) {
                    showScheduledSavingsDialog(action);
                } else {
                    showRoundUpSavingsDialog(action);
                }
            });

            holder.itemView.setOnLongClickListener(v -> {
                new MaterialAlertDialogBuilder(ManageSavingsActivity.this)
                        .setTitle("Delete Action")
                        .setMessage("Are you sure you want to delete this savings action?")
                        .setPositiveButton("Delete", (dialog, which) -> {
                            Executors.newSingleThreadExecutor().execute(() -> db.savingsActionDao().delete(action));
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            });
        }

        private String getDisplayInterval(String interval) {
            if (interval == null) return "";
            switch (interval) {
                case "DAILY": return "Daily";
                case "WEEKLY": return "Weekly";
                case "MONTHLY": return "Monthly";
                case "YEARLY": return "Yearly";
                default: return interval;
            }
        }

        private String getDisplayMoment(String moment) {
            if (moment == null) return "";
            switch (moment) {
                case "BEGINNING": return "Beginning of time period";
                case "END": return "End of time period";
                case "SPECIFIC_DAY": return "Specific day";
                default: return moment;
            }
        }

        private String getDisplayRounding(String rounding) {
            if (rounding == null) return "";
            switch (rounding) {
                case "NEAREST_EURO": return "Nearest Euro";
                case "NEAREST_5": return "Nearest 5";
                case "NEAREST_10": return "Nearest 10";
                default: return rounding;
            }
        }

        @Override
        public int getItemCount() {
            return actions.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView title, subtitle, detail1, detail2, detail3;
            ImageView icon;
            SwitchMaterial switchActive;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.action_title);
                subtitle = itemView.findViewById(R.id.action_subtitle);
                detail1 = itemView.findViewById(R.id.detail_1);
                detail2 = itemView.findViewById(R.id.detail_2);
                detail3 = itemView.findViewById(R.id.detail_3);
                icon = itemView.findViewById(R.id.action_type_icon);
                switchActive = itemView.findViewById(R.id.switch_active);
            }
        }
    }
}
