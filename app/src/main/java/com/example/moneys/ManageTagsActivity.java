package com.example.moneys;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class ManageTagsActivity extends AppCompatActivity {

    private AppDatabase db;
    private TagAdapter adapter;
    private RecyclerView recyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_tags);

        db = AppDatabase.getInstance(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recycler_view_tags);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        
        adapter = new TagAdapter(new ArrayList<>(), this::editTag, this::deleteTag);
        recyclerView.setAdapter(adapter);

        findViewById(R.id.btn_new_tag).setOnClickListener(v -> showAddTagDialog());

        loadTags();
    }

    private void showAddTagDialog() {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("Tag name");
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setSingleLine(true);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        container.setPadding(padding, padding / 2, padding, padding / 2);
        container.addView(input);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Add New Tag")
                .setView(container)
                .setPositiveButton("Add", (dialog, which) -> {
                    String name = input.getText().toString().trim().toLowerCase();
                    if (!name.isEmpty()) {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            Tag existing = db.tagDao().getTagByName(name);
                            if (existing == null) {
                                Tag tag = new Tag(name, 0xFF808080); // Default grey
                                db.tagDao().insert(tag);
                            }
                        });
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadTags() {
        db.tagDao().getAllTags().observe(this, tags -> {
            adapter.setTags(tags);
        });
    }

    private void editTag(Tag tag) {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setText(tag.getName());
        input.setHint("Tag name");
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setSingleLine(true);
        input.setSelection(tag.getName().length());
        
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        container.setPadding(padding, padding / 2, padding, padding / 2);
        container.addView(input);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Edit Tag")
                .setView(container)
                .setPositiveButton("Update", (dialog, which) -> {
                    String newName = input.getText().toString().trim().toLowerCase();
                    if (!newName.isEmpty() && !newName.equals(tag.getName())) {
                        String oldName = tag.getName();
                        tag.setName(newName);
                        Executors.newSingleThreadExecutor().execute(() -> {
                            // Update the tag itself
                            db.tagDao().update(tag);
                            
                            // Update all transactions that have this tag
                            List<Transaction> transactions = db.transactionDao().getTransactionsWithTag(oldName);
                            for (Transaction t : transactions) {
                                String tagsStr = t.getTags();
                                if (tagsStr != null) {
                                    String[] tagArray = tagsStr.split(",");
                                    boolean changed = false;
                                    java.util.List<String> updatedTags = new java.util.ArrayList<>();
                                    for (String s : tagArray) {
                                        String trimmed = s.trim();
                                        if (trimmed.equalsIgnoreCase(oldName)) {
                                            updatedTags.add(newName);
                                            changed = true;
                                        } else {
                                            updatedTags.add(trimmed);
                                        }
                                    }
                                    if (changed) {
                                        t.setTags(android.text.TextUtils.join(",", updatedTags));
                                        db.transactionDao().update(t);
                                    }
                                }
                            }
                        });
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteTag(Tag tag) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Tag")
                .setMessage("Are you sure you want to delete '" + tag.getName() + "'? This will not remove the tag from existing transactions.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        db.tagDao().delete(tag);
                    });
                })
                .show();
    }

    private static class TagAdapter extends RecyclerView.Adapter<TagAdapter.TagViewHolder> {
        private List<Tag> tags;
        private final OnTagClickListener clickListener;
        private final OnTagDeleteListener deleteListener;

        interface OnTagClickListener {
            void onClick(Tag tag);
        }

        interface OnTagDeleteListener {
            void onDelete(Tag tag);
        }

        TagAdapter(List<Tag> tags, OnTagClickListener clickListener, OnTagDeleteListener deleteListener) {
            this.tags = tags;
            this.clickListener = clickListener;
            this.deleteListener = deleteListener;
        }

        void setTags(List<Tag> tags) {
            this.tags = tags;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public TagViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tag, parent, false);
            return new TagViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull TagViewHolder holder, int position) {
            Tag tag = tags.get(position);
            holder.tagName.setText(tag.getName());
            holder.itemView.setOnClickListener(v -> clickListener.onClick(tag));
            holder.btnDelete.setOnClickListener(v -> deleteListener.onDelete(tag));
        }

        @Override
        public int getItemCount() {
            return tags.size();
        }

        static class TagViewHolder extends RecyclerView.ViewHolder {
            TextView tagName;
            ImageButton btnDelete;

            TagViewHolder(@NonNull View itemView) {
                super(itemView);
                tagName = itemView.findViewById(R.id.text_tag_name);
                btnDelete = itemView.findViewById(R.id.btn_delete_tag);
            }
        }
    }
}