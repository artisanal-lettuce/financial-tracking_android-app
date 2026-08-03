package com.example.moneys;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class AddTransactionActivity extends AppCompatActivity {

    private EditText editAmount;
    private TextView textSelectedCategory, textSelectedDate;
    private ImageView selectedCategoryIcon;
    private TextInputEditText editNote;
    private RadioGroup radioGroupType;
    private Spinner spinnerWallet, spinnerRecurrence, spinnerToWallet;
    private boolean isLoadingTransaction = false;
    private String customRecurrenceRule = null;
    private TextView textRecurrenceSummary, textWalletLabel;
    private LinearLayout recurrenceEndDateLayout, layoutTransferWallets;
    private TextView textRecurrenceEndDate;
    private Button buttonSave;
    private AppDatabase db;
    private int editingTransactionId = -1;
    private String selectedCategoryName = "";
    private Calendar selectedDate = Calendar.getInstance();
    private Calendar recurrenceEndDate = null;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.getDefault());
    private List<Wallet> dbWallets = new ArrayList<>();
    private List<Wallet> allWallets = new ArrayList<>();
    private List<Wallet> wallets = new ArrayList<>();

    private ChipGroup chipGroupTags;
    private AutoCompleteTextView editTags;
    private List<String> allTagNames = new ArrayList<>();

    private MaterialCardView photoPreviewContainer;
    private ImageView imagePhotoPreview;
    private Button btnAddPhoto;
    private ImageButton btnRemovePhoto;
    private String currentPhotoPath;
    private Uri photoURI;

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    showPhotoPreview(currentPhotoPath);
                }
            }
    );

    private final ActivityResultLauncher<String> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    try {
                        // Copy the gallery image to our app's internal storage for persistent access
                        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
                        String imageFileName = "IMG_" + timeStamp + ".jpg";
                        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
                        File destFile = new File(storageDir, imageFileName);

                        try (java.io.InputStream is = getContentResolver().openInputStream(uri);
                             java.io.OutputStream os = new java.io.FileOutputStream(destFile)) {
                            byte[] buffer = new byte[1024];
                            int length;
                            while ((length = is.read(buffer)) > 0) {
                                os.write(buffer, 0, length);
                            }
                        }
                        currentPhotoPath = destFile.getAbsolutePath();
                        showPhotoPreview(currentPhotoPath);
                    } catch (IOException e) {
                        e.printStackTrace();
                        Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        db = AppDatabase.getInstance(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        editAmount = findViewById(R.id.edit_amount);
        editAmount.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        textSelectedCategory = findViewById(R.id.text_selected_category);
        selectedCategoryIcon = findViewById(R.id.selected_category_icon);
        textSelectedDate = findViewById(R.id.text_selected_date);
        editNote = findViewById(R.id.edit_note);
        radioGroupType = findViewById(R.id.radio_group_type);
        spinnerWallet = findViewById(R.id.spinner_wallet);
        spinnerToWallet = findViewById(R.id.spinner_to_wallet);
        spinnerRecurrence = findViewById(R.id.spinner_recurrence);
        textRecurrenceSummary = findViewById(R.id.text_recurrence_summary);
        recurrenceEndDateLayout = findViewById(R.id.recurrence_end_date_layout);
        layoutTransferWallets = findViewById(R.id.layout_transfer_wallets);
        textWalletLabel = findViewById(R.id.text_wallet_label);
        textRecurrenceEndDate = findViewById(R.id.text_recurrence_end_date);
        buttonSave = findViewById(R.id.button_save);

        chipGroupTags = findViewById(R.id.chip_group_tags);
        editTags = findViewById(R.id.edit_tags);
        setupTags();

        photoPreviewContainer = findViewById(R.id.photo_preview_container);
        imagePhotoPreview = findViewById(R.id.image_photo_preview);
        btnAddPhoto = findViewById(R.id.btn_add_photo);
        btnRemovePhoto = findViewById(R.id.btn_remove_photo);

        btnAddPhoto.setOnClickListener(v -> showPhotoOptions());
        btnRemovePhoto.setOnClickListener(v -> {
            currentPhotoPath = null;
            photoPreviewContainer.setVisibility(View.GONE);
            btnAddPhoto.setVisibility(View.VISIBLE);
        });

        radioGroupType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radio_transfer) {
                layoutTransferWallets.setVisibility(View.VISIBLE);
                textWalletLabel.setText("FROM WALLET");
            } else {
                layoutTransferWallets.setVisibility(View.GONE);
                textWalletLabel.setText("WALLET");
            }
            updateWalletSpinners();
        });

        setupRecurrenceSpinner();

        editingTransactionId = getIntent().getIntExtra("TRANSACTION_ID", -1);
        if (editingTransactionId != -1) {
            loadTransactionData();
            buttonSave.setText("Update");
        }

        loadWallets();

        LinearLayout categorySelector = findViewById(R.id.category_selector);
        categorySelector.setOnClickListener(v -> showCategoryPicker());

        LinearLayout dateSelector = findViewById(R.id.date_selector);
        dateSelector.setOnClickListener(v -> showDatePicker());

        findViewById(R.id.recurrence_end_date_selector).setOnClickListener(v -> showRecurrenceEndDatePicker());

        updateDateDisplay();

        textRecurrenceSummary.setOnClickListener(v -> showCustomRecurrenceDialog());

        buttonSave.setOnClickListener(v -> saveTransaction());
    }

    private void setupTags() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Tag> tags = db.tagDao().getAllTagsSync();
            allTagNames.clear();
            for (Tag t : tags) {
                allTagNames.add(t.getName());
            }

            runOnUiThread(() -> {
                ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                        android.R.layout.simple_dropdown_item_1line, allTagNames);
                editTags.setAdapter(adapter);
            });
        });

        editTags.setOnItemClickListener((parent, view, position, id) -> {
            String tagName = (String) parent.getItemAtPosition(position);
            addTagChip(tagName);
            editTags.setText("");
        });

        editTags.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT ||
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                String tagName = editTags.getText().toString().trim();
                if (!tagName.isEmpty()) {
                    addTagChip(tagName);
                    editTags.setText("");
                }
                return true;
            }
            return false;
        });

        editTags.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN) {
                String tagName = editTags.getText().toString().trim();
                if (!tagName.isEmpty()) {
                    addTagChip(tagName);
                    editTags.setText("");
                }
                return true;
            }
            return false;
        });

        editTags.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String str = s.toString();
                if (str.contains(",") || str.contains(" ")) {
                    String[] parts = str.split("[, ]");
                    for (String part : parts) {
                        String tagName = part.trim();
                        if (!tagName.isEmpty()) {
                            addTagChip(tagName);
                        }
                    }
                    editTags.setText("");
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void addTagChip(String tagName) {
        String normalizedTag = tagName.trim().toLowerCase();
        if (normalizedTag.isEmpty()) return;

        // Check if already added
        for (int i = 0; i < chipGroupTags.getChildCount(); i++) {
            Chip chip = (Chip) chipGroupTags.getChildAt(i);
            if (chip.getText().toString().equalsIgnoreCase(normalizedTag)) {
                return;
            }
        }

        Chip chip = new Chip(this);
        chip.setText(normalizedTag);
        chip.setCloseIconVisible(true);
        chip.setChipBackgroundColor(ColorStateList.valueOf(0x00000000));
        chip.setTextColor(0xFF808080);
        chip.setCloseIconTint(ColorStateList.valueOf(0xFF808080));
        chip.setChipStrokeWidth(0);
        chip.setOnCloseIconClickListener(v -> chipGroupTags.removeView(chip));

        // Find alphabetical position to insert
        int insertIndex = 0;
        for (int i = 0; i < chipGroupTags.getChildCount(); i++) {
            Chip existingChip = (Chip) chipGroupTags.getChildAt(i);
            if (normalizedTag.compareTo(existingChip.getText().toString().toLowerCase()) < 0) {
                break;
            }
            insertIndex++;
        }
        chipGroupTags.addView(chip, insertIndex);
    }

    private void setupRecurrenceSpinner() {
        String[] options = {"None", "Daily", "Weekly", "Monthly", "Yearly", "Custom"};
        String[] internalRecurrences = {"NONE", "DAILY", "WEEKLY", "MONTHLY", "YEARLY", "CUSTOM"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRecurrence.setAdapter(adapter);

        spinnerRecurrence.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    recurrenceEndDateLayout.setVisibility(View.GONE);
                } else {
                    recurrenceEndDateLayout.setVisibility(View.VISIBLE);
                }

                if (options[position].equals("Custom")) {
                    if (!isLoadingTransaction) {
                        showCustomRecurrenceDialog();
                    }
                } else {
                    customRecurrenceRule = null;
                    textRecurrenceSummary.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
    }

    private void showCustomRecurrenceDialog() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.layout_custom_recurrence, null, false);
        bottomSheetDialog.setContentView(view);

        EditText editInterval = view.findViewById(R.id.edit_interval);
        Spinner spinnerFrequency = view.findViewById(R.id.spinner_frequency);
        LinearLayout layoutMonthlyOptions = view.findViewById(R.id.layout_monthly_options);
        Spinner spinnerWeekOfMonth = view.findViewById(R.id.spinner_week_of_month);
        Spinner spinnerDayOfWeek = view.findViewById(R.id.spinner_day_of_week);
        Button buttonApply = view.findViewById(R.id.button_apply_custom);

        String[] frequencies = {"Days", "Weeks", "Months", "Years"};
        ArrayAdapter<String> freqAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, frequencies);
        freqAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFrequency.setAdapter(freqAdapter);

        String[] weeks = {"First", "Second", "Third", "Fourth", "Last"};
        ArrayAdapter<String> weekAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, weeks);
        weekAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerWeekOfMonth.setAdapter(weekAdapter);

        String[] days = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, days);
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDayOfWeek.setAdapter(dayAdapter);

        // Pre-fill if rule exists
        if (customRecurrenceRule != null && !customRecurrenceRule.isEmpty()) {
            try {
                String[] parts = customRecurrenceRule.split(" ");
                if (parts.length >= 2) {
                    editInterval.setText(parts[1]);
                    if (customRecurrenceRule.contains("months on the")) {
                        spinnerFrequency.setSelection(2); // Months
                        layoutMonthlyOptions.setVisibility(View.VISIBLE);
                        String week = parts[5];
                        String day = parts[6];
                        for (int i = 0; i < weeks.length; i++) {
                            if (weeks[i].equalsIgnoreCase(week)) {
                                spinnerWeekOfMonth.setSelection(i);
                                break;
                            }
                        }
                        for (int i = 0; i < days.length; i++) {
                            if (days[i].equalsIgnoreCase(day)) {
                                spinnerDayOfWeek.setSelection(i);
                                break;
                            }
                        }
                    } else {
                        String unit = parts[2].toLowerCase(java.util.Locale.ROOT);
                        if (unit.contains("day")) spinnerFrequency.setSelection(0);
                        else if (unit.contains("week")) spinnerFrequency.setSelection(1);
                        else if (unit.contains("month")) spinnerFrequency.setSelection(2);
                        else if (unit.contains("year")) spinnerFrequency.setSelection(3);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        spinnerFrequency.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                layoutMonthlyOptions.setVisibility(frequencies[position].equals("Months") ? View.VISIBLE : View.GONE);
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        buttonApply.setOnClickListener(v -> {
            String interval = editInterval.getText().toString();
            String freq = spinnerFrequency.getSelectedItem().toString();
            if (freq.equals("Months")) {
                String week = spinnerWeekOfMonth.getSelectedItem().toString();
                String day = spinnerDayOfWeek.getSelectedItem().toString();
                customRecurrenceRule = "Every " + interval + " months on the " + week + " " + day;
            } else {
                customRecurrenceRule = "Every " + interval + " " + freq.toLowerCase(java.util.Locale.ROOT);
            }
            textRecurrenceSummary.setText(customRecurrenceRule);
            textRecurrenceSummary.setVisibility(View.VISIBLE);
            
            // Call recurrence manager to generate occurrences if needed, or wait for next sync
            new RecurrenceManager(this).processRecurrences();

            Toast.makeText(this, "Custom recurrence set: " + customRecurrenceRule, Toast.LENGTH_SHORT).show();
            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d("Moneys", "AddTransactionActivity onResume");
    }

    private final ActivityResultLauncher<String> requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) {
                    launchCamera();
                } else {
                    Toast.makeText(this, "Camera permission is required to take photos", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private void showPhotoOptions() {
        String[] options = {"Take Photo", "Choose from Gallery"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Add Photo")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA)
                                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            launchCamera();
                        } else {
                            requestPermissionLauncher.launch(android.Manifest.permission.CAMERA);
                        }
                    } else {
                        galleryLauncher.launch("image/*");
                    }
                })
                .show();
    }

    private void launchCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException ex) {
                Toast.makeText(this, "Error creating file", Toast.LENGTH_SHORT).show();
            }
            if (photoFile != null) {
                photoURI = FileProvider.getUriForFile(this,
                        getApplicationContext().getPackageName() + ".fileprovider",
                        photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
                try {
                    cameraLauncher.launch(takePictureIntent);
                } catch (SecurityException e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Camera permission denied by system. Please check settings.", Toast.LENGTH_LONG).show();
                }
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private void showPhotoPreview(String path) {
        if (path != null && !path.isEmpty()) {
            photoPreviewContainer.setVisibility(View.VISIBLE);
            btnAddPhoto.setVisibility(View.GONE);
            
            Object loadTarget = path;
            if (path.startsWith("/")) {
                loadTarget = new java.io.File(path);
            }
            
            Glide.with(this).load(loadTarget).into(imagePhotoPreview);
            imagePhotoPreview.setOnClickListener(v -> showFullPhoto(path));
        }
    }

    private void showFullPhoto(String photoPath) {
        if (photoPath == null || photoPath.isEmpty()) return;

        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setContentView(R.layout.dialog_full_photo);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT);
        }

        ImageView fullImage = dialog.findViewById(R.id.full_image);
        View btnClose = dialog.findViewById(R.id.btn_close_photo);

        Object loadTarget = photoPath;
        if (photoPath.startsWith("/")) {
            loadTarget = new java.io.File(photoPath);
        }

        Glide.with(this)
                .load(loadTarget)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_dialog_alert)
                .into(fullImage);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        fullImage.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void showRecurrenceEndDatePicker() {
        String[] options = {"Forever (No end date)", "Select Date"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Recurrence End Date")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        recurrenceEndDate = null;
                        textRecurrenceEndDate.setText("Forever");
                    } else {
                        Calendar start = recurrenceEndDate != null ? recurrenceEndDate : (Calendar) selectedDate.clone();
                        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                            recurrenceEndDate = Calendar.getInstance();
                            recurrenceEndDate.set(year, month, dayOfMonth);
                            textRecurrenceEndDate.setText(dateFormat.format(recurrenceEndDate.getTime()));
                        }, start.get(Calendar.YEAR), start.get(Calendar.MONTH), start.get(Calendar.DAY_OF_MONTH)).show();
                    }
                })
                .show();
    }

    private void showDatePicker() {
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            selectedDate.set(Calendar.YEAR, year);
            selectedDate.set(Calendar.MONTH, month);
            selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            updateDateDisplay();
        }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDateDisplay() {
        Calendar now = Calendar.getInstance();
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DATE, -1);

        String formattedDate = dateFormat.format(selectedDate.getTime());

        if (isSameDay(selectedDate, now)) {
            textSelectedDate.setText(getString(R.string.today_format, formattedDate));
        } else if (isSameDay(selectedDate, yesterday)) {
            textSelectedDate.setText(getString(R.string.yesterday_format, formattedDate));
        } else {
            textSelectedDate.setText(formattedDate);
        }
    }

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    private void showCategoryPicker() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View bottomSheetView = LayoutInflater.from(this).inflate(R.layout.layout_category_picker, null, false);
        bottomSheetDialog.setContentView(bottomSheetView);

        RecyclerView recyclerView = bottomSheetView.findViewById(R.id.category_recycler_view);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 3));

        int checkedId = radioGroupType.getCheckedRadioButtonId();
        String currentType = "EXPENSE";
        if (checkedId == R.id.radio_income) currentType = "INCOME";

        final String filterType = currentType;

        Executors.newSingleThreadExecutor().execute(() -> {
            List<Category> allCategories = db.categoryDao().getAll();
            List<Category> filteredCategories = new ArrayList<>();
            for (Category c : allCategories) {
                if (filterType.equals(c.getType())) {
                    filteredCategories.add(c);
                }
            }
            
            runOnUiThread(() -> {
                CategoryAdapter adapter = new CategoryAdapter(filteredCategories, category -> {
                    selectedCategoryName = category.getName();
                    textSelectedCategory.setText(category.getName());
                    CategoryUtils.setFramedIcon(selectedCategoryIcon, category.getIconName(), category.getColor());
                    bottomSheetDialog.dismiss();
                });
                recyclerView.setAdapter(adapter);
            });
        });

        bottomSheetDialog.show();
    }

    private void loadTransactionData() {
        isLoadingTransaction = true;
        Executors.newSingleThreadExecutor().execute(() -> {
            Transaction t = db.transactionDao().getTransactionById(editingTransactionId);
            if (t != null) {
                runOnUiThread(() -> {
                    editAmount.setText(String.valueOf(t.getAmount()));
                    editNote.setText(t.getNote());
                    selectedCategoryName = t.getCategory();
                    textSelectedCategory.setText(t.getCategory());
                    radioGroupType.check(t.isExpense() ? R.id.radio_expense : (t.isIncome() ? R.id.radio_income : R.id.radio_transfer));
                    selectedDate.setTimeInMillis(t.getDate());
                    updateDateDisplay();

                    String recurrence = t.getRecurrence();
                    if (recurrence == null) recurrence = "None";
                    customRecurrenceRule = t.getRecurrenceRule();
                    if (customRecurrenceRule != null && !customRecurrenceRule.isEmpty()) {
                        textRecurrenceSummary.setText(customRecurrenceRule);
                        textRecurrenceSummary.setVisibility(View.VISIBLE);
                    }
                    String[] options = {"None", "Daily", "Weekly", "Monthly", "Yearly", "Custom"};
                    for (int i = 0; i < options.length; i++) {
                        if (options[i].equalsIgnoreCase(recurrence)) {
                            spinnerRecurrence.setSelection(i);
                            break;
                        }
                    }

                    if (t.getRecurrenceEndDate() > 0) {
                        recurrenceEndDate = Calendar.getInstance();
                        recurrenceEndDate.setTimeInMillis(t.getRecurrenceEndDate());
                        textRecurrenceEndDate.setText(dateFormat.format(recurrenceEndDate.getTime()));
                    } else {
                        recurrenceEndDate = null;
                        textRecurrenceEndDate.setText("Forever");
                    }

                    currentPhotoPath = t.getPhotoPath();
                    showPhotoPreview(currentPhotoPath);

                    if (t.getTags() != null && !t.getTags().isEmpty()) {
                        String[] tags = t.getTags().split(",");
                        for (String tag : tags) {
                            if (!tag.trim().isEmpty()) {
                                addTagChip(tag.trim());
                            }
                        }
                    }

                    if (t.isTransfer()) {
                        for (int i = 0; i < wallets.size(); i++) {
                            if (wallets.get(i).getId() == t.getToWalletId()) {
                                spinnerToWallet.setSelection(i);
                                break;
                            }
                        }
                    }

                    isLoadingTransaction = false;

                    Executors.newSingleThreadExecutor().execute(() -> {
                        List<Category> dbCategories = db.categoryDao().getAll();
                        Category foundCat = null;
                        for (Category c : dbCategories) {
                            if (c.getName().equalsIgnoreCase(t.getCategory())) {
                                foundCat = c;
                                break;
                            }
                        }
                        if (foundCat == null) {
                            foundCat = CategoryUtils.getCategoryByName(t.getCategory());
                        }
                        Category finalCat = foundCat;
                        runOnUiThread(() -> {
                            CategoryUtils.setFramedIcon(selectedCategoryIcon, finalCat.getIconName(), finalCat.getColor());
                        });
                    });
                });
            }
        });
    }

    private void updateWalletSpinners() {
        if (dbWallets.isEmpty()) return;

        boolean isTransfer = radioGroupType.getCheckedRadioButtonId() == R.id.radio_transfer;
        
        // Prepare list for To Wallet (includes Out of Wallet)
        List<Wallet> toWallets = new ArrayList<>();
        Wallet outOfWallet = new Wallet("Out of Wallet");
        outOfWallet.setId(-1);
        toWallets.add(outOfWallet);
        toWallets.addAll(dbWallets);

        // From Wallet is just real wallets
        List<Wallet> fromWallets = new ArrayList<>(dbWallets);

        // Save IDs of current selections
        int selectedFromId = -2;
        int selectedToId = -2;
        if (spinnerWallet.getSelectedItem() != null) {
            selectedFromId = ((Wallet) spinnerWallet.getSelectedItem()).getId();
        }
        if (spinnerToWallet.getSelectedItem() != null) {
            selectedToId = ((Wallet) spinnerToWallet.getSelectedItem()).getId();
        }

        ArrayAdapter<Wallet> fromAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, fromWallets);
        fromAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerWallet.setAdapter(fromAdapter);

        ArrayAdapter<Wallet> toAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, toWallets);
        toAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerToWallet.setAdapter(toAdapter);

        // Restore selections if they exist in the new lists
        boolean fromRestored = false;
        boolean toRestored = false;
        
        for (int i = 0; i < fromWallets.size(); i++) {
            if (fromWallets.get(i).getId() == selectedFromId) {
                spinnerWallet.setSelection(i);
                fromRestored = true;
                break;
            }
        }
        
        for (int i = 0; i < toWallets.size(); i++) {
            if (toWallets.get(i).getId() == selectedToId) {
                spinnerToWallet.setSelection(i);
                toRestored = true;
                break;
            }
        }
        
        // Defaults if not restored
        if (!fromRestored && !fromWallets.isEmpty()) {
            // Try to find "Main Wallet"
            int defaultIdx = 0;
            for (int i = 0; i < fromWallets.size(); i++) {
                if (fromWallets.get(i).getName().equalsIgnoreCase("Main Wallet")) {
                    defaultIdx = i;
                    break;
                }
            }
            spinnerWallet.setSelection(defaultIdx);
        }
        if (!toRestored && !toWallets.isEmpty()) {
            spinnerToWallet.setSelection(0); // "Out of Wallet"
        }
    }

    private void loadWallets() {
        Executors.newSingleThreadExecutor().execute(() -> {
            dbWallets = db.walletDao().getAll();
            runOnUiThread(() -> {
                updateWalletSpinners();

                if (editingTransactionId != -1) {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        Transaction t = db.transactionDao().getTransactionById(editingTransactionId);
                        if (t != null) {
                            runOnUiThread(() -> {
                                for (int i = 0; i < spinnerWallet.getAdapter().getCount(); i++) {
                                    if (((Wallet)spinnerWallet.getAdapter().getItem(i)).getId() == t.getWalletId()) {
                                        spinnerWallet.setSelection(i);
                                        break;
                                    }
                                }
                                for (int i = 0; i < spinnerToWallet.getAdapter().getCount(); i++) {
                                    if (((Wallet)spinnerToWallet.getAdapter().getItem(i)).getId() == t.getToWalletId()) {
                                        spinnerToWallet.setSelection(i);
                                        break;
                                    }
                                }
                            });
                        }
                    });
                }
            });
        });
    }

    private void saveTransaction() {
        String amountStr = editAmount.getText().toString();
        String note = editNote.getText().toString();
        Wallet selectedWallet = (Wallet) spinnerWallet.getSelectedItem();
        Wallet toWallet = (Wallet) spinnerToWallet.getSelectedItem();
        String[] internalRecurrences = {"NONE", "DAILY", "WEEKLY", "MONTHLY", "YEARLY", "CUSTOM"};
        String recurrence = internalRecurrences[spinnerRecurrence.getSelectedItemPosition()];

        if (amountStr.isEmpty() || selectedCategoryName.isEmpty() || selectedWallet == null) {
            Toast.makeText(this, "Please fill in amount, select a category and wallet", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            int checkedId = radioGroupType.getCheckedRadioButtonId();
            String type = "EXPENSE";
            if (checkedId == R.id.radio_income) type = "INCOME";
            else if (checkedId == R.id.radio_transfer) type = "TRANSFER";

            if (type.equals("TRANSFER") && toWallet == null) {
                Toast.makeText(this, "Please select destination wallet", Toast.LENGTH_SHORT).show();
                return;
            }

            final String finalType = type;
            long date = selectedDate.getTimeInMillis();
            long endDate = recurrenceEndDate != null ? recurrenceEndDate.getTimeInMillis() : 0;

            List<String> tagList = new ArrayList<>();
            for (int i = 0; i < chipGroupTags.getChildCount(); i++) {
                Chip chip = (Chip) chipGroupTags.getChildAt(i);
                tagList.add(chip.getText().toString().trim().toLowerCase());
            }
            java.util.Collections.sort(tagList);
            StringBuilder tagsBuilder = new StringBuilder();
            for (int i = 0; i < tagList.size(); i++) {
                tagsBuilder.append(tagList.get(i));
                if (i < tagList.size() - 1) {
                    tagsBuilder.append(",");
                }
            }
            String tagsString = tagsBuilder.toString();

            Executors.newSingleThreadExecutor().execute(() -> {
                // Ensure all tags exist in the tags table
                String[] tagArray = tagsString.split(",");
                for (String tagName : tagArray) {
                    if (!tagName.trim().isEmpty()) {
                        Tag existing = db.tagDao().getTagByName(tagName.trim());
                        if (existing == null) {
                            db.tagDao().insert(new Tag(tagName.trim(), 0xFF808080));
                        }
                    }
                }

                if (editingTransactionId != -1) {
                    Transaction oldTransaction = db.transactionDao().getTransactionById(editingTransactionId);
                    if (oldTransaction != null) {
                        // Create a copy for updateRoundUp comparison
                        Transaction transaction = db.transactionDao().getTransactionById(editingTransactionId);
                        transaction.setCategory(selectedCategoryName);
                        transaction.setNote(note);
                        transaction.setAmount(amount);
                        transaction.setDate(date);
                        transaction.setType(finalType);
                        transaction.setWalletId(selectedWallet.getId());
                        if (finalType.equals("TRANSFER") && toWallet != null) {
                            transaction.setToWalletId(toWallet.getId());
                        } else {
                            transaction.setToWalletId(-1);
                        }
                        transaction.setRecurrence(recurrence);
                        transaction.setRecurrenceRule(customRecurrenceRule);
                        transaction.setRecurrenceEndDate(endDate);
                        transaction.setPhotoPath(currentPhotoPath);
                        transaction.setTags(tagsString);
                        
                        db.transactionDao().update(transaction);
                        
                        // Update round-up if it's an expense or was an expense
                        SavingsManager.getInstance(AddTransactionActivity.this).updateRoundUpSync(oldTransaction, transaction);
                    }
                } else {
                    Transaction transaction = new Transaction(selectedCategoryName, note, amount, date, finalType, selectedWallet.getId());
                    if (finalType.equals("TRANSFER") && toWallet != null) {
                        transaction.setToWalletId(toWallet.getId());
                    }
                    transaction.setRecurrence(recurrence);
                    transaction.setRecurrenceRule(customRecurrenceRule);
                    transaction.setRecurrenceEndDate(endDate);
                    transaction.setPhotoPath(currentPhotoPath);
                    transaction.setTags(tagsString);
                    
                    long id = db.transactionDao().insert(transaction);
                    transaction.setId((int) id);
                    
                    // Apply Round-up if applicable
                    if ("EXPENSE".equals(finalType)) {
                        SavingsManager.getInstance(AddTransactionActivity.this).processRoundUpSync(transaction);
                    }

                    
                    // Trigger immediate occurrence generation for new recurrent transactions
                    if (!recurrence.equals("NONE")) {
                        new RecurrenceManager(AddTransactionActivity.this).processRecurrences();
                    }
                }
                runOnUiThread(() -> {
                    Toast.makeText(AddTransactionActivity.this, editingTransactionId != -1 ? "Transaction updated" : "Transaction saved", Toast.LENGTH_SHORT).show();
                    finish();
                });
            });
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
        }
    }
}