package com.example.moneys;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class ManageCategoriesActivity extends AppCompatActivity {

    private AppDatabase db;
    private RecyclerView recyclerView;
    private TabLayout tabLayout;
    private SettingsCategoryAdapter adapter;
    private List<Category> allCategories = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_categories);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);

        recyclerView = findViewById(R.id.categories_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SettingsCategoryAdapter(categories, this::showEditCategoryDialog);
        recyclerView.setAdapter(adapter);

        tabLayout = findViewById(R.id.tab_layout);
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                filterCategories();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        findViewById(R.id.btn_new_category).setOnClickListener(v -> showAddCategoryDialog());

        loadData();
    }

    private void loadData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Category> fetched = db.categoryDao().getAll();
            runOnUiThread(() -> {
                allCategories.clear();
                allCategories.addAll(fetched);
                filterCategories();
            });
        });
    }

    private void filterCategories() {
        int position = tabLayout.getSelectedTabPosition();
        String type = (position == 0) ? Category.TYPE_EXPENSE : Category.TYPE_INCOME;
        
        categories.clear();
        for (Category c : allCategories) {
            if (type.equals(c.getType())) {
                categories.add(c);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void showAddCategoryDialog() {
        showCategoryDialog(null);
    }

    private void showEditCategoryDialog(Category category) {
        showCategoryDialog(category);
    }

    private void showCategoryDialog(Category category) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_category, findViewById(R.id.main), false);
        dialog.setContentView(view);

        // Find views in dialog_add_category.xml
        NestedScrollView scrollView = (NestedScrollView) view;
        LinearLayout contentLayout = (LinearLayout) scrollView.getChildAt(0);
        
        TextView title = (TextView) contentLayout.getChildAt(0);
        EditText editName = view.findViewById(R.id.category_name_input);
        RecyclerView iconRecyclerView = view.findViewById(R.id.icon_recycler_view);
        View selectedColorBox = view.findViewById(R.id.selected_color_box);
        RadioGroup typeGroup = view.findViewById(R.id.category_type_group);

        final String[] selectedIcon = {category != null ? category.getIconName() : "ic_category_other"};
        final int[] selectedColor = {category != null ? category.getColor() : 0xFF808080};
        final String[] selectedType = {category != null ? category.getType() : 
                (tabLayout.getSelectedTabPosition() == 0 ? Category.TYPE_EXPENSE : Category.TYPE_INCOME)};

        if (category != null) {
            title.setText("Edit Category");
            editName.setText(category.getName());
            if (Category.TYPE_INCOME.equals(category.getType())) {
                typeGroup.check(R.id.radio_income);
            } else {
                typeGroup.check(R.id.radio_expense);
            }
        } else {
            title.setText("New Category");
            if (tabLayout.getSelectedTabPosition() == 1) {
                typeGroup.check(R.id.radio_income);
            }
        }

        selectedColorBox.setBackgroundColor(selectedColor[0]);

        // Type selection (Simple RadioGroup or toggle could be added here, 
        // but for now let's use the existing dialog structure or default to Expense if new)
        // If we want to allow picking type, we'd need a RadioGroup in dialog_add_category.xml

        // Icon picker setup
        iconRecyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        IconAdapter iconAdapter = new IconAdapter(CategoryUtils.getAvailableIconNames(), iconName -> {
            selectedIcon[0] = (String) iconName;
        });
        iconRecyclerView.setAdapter(iconAdapter);

        selectedColorBox.setOnClickListener(v -> {
            ColorPickerDialog.show(this, selectedColor[0], color -> {
                selectedColor[0] = color;
                selectedColorBox.setBackgroundColor(color);
            });
        });

        if (category != null) {
            MaterialButton btnDelete = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnDelete.setText("Delete Category");
            btnDelete.setTextColor(ColorStateList.valueOf(getColor(R.color.spendee_expense)));
            btnDelete.setStrokeColor(ColorStateList.valueOf(getColor(R.color.spendee_expense)));
            btnDelete.setOnClickListener(v -> {
                deleteCategory(category);
                dialog.dismiss();
            });
            contentLayout.addView(btnDelete);
        }

        MaterialButton btnSave = new MaterialButton(this);
        btnSave.setText("Save Category");
        btnSave.setOnClickListener(v -> {
            String name = editName.getText().toString().trim();
            if (name.isEmpty()) {
                editName.setError("Name is required");
                return;
            }
            
            String finalType = typeGroup.getCheckedRadioButtonId() == R.id.radio_income ? 
                    Category.TYPE_INCOME : Category.TYPE_EXPENSE;

            if (category == null) {
                saveCategory(name, selectedIcon[0], selectedColor[0], finalType);
            } else {
                updateCategory(category, name, selectedIcon[0], selectedColor[0], finalType);
            }
            dialog.dismiss();
        });
        contentLayout.addView(btnSave);

        dialog.show();
    }

    private void saveCategory(String name, String icon, int color, String type) {
        Executors.newSingleThreadExecutor().execute(() -> {
            Category category = new Category(name, icon, color, type);
            db.categoryDao().insert(category);
            loadData();
        });
    }

    private void updateCategory(Category category, String name, String icon, int color, String type) {
        category.setName(name);
        category.setIconName(icon);
        category.setColor(color);
        category.setType(type);
        Executors.newSingleThreadExecutor().execute(() -> {
            db.categoryDao().update(category);
            loadData();
        });
    }

    private void deleteCategory(Category category) {
        Executors.newSingleThreadExecutor().execute(() -> {
            db.categoryDao().delete(category);
            loadData();
        });
    }
}
