package com.example.moneys;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.SeekBar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Locale;

public class ColorPickerDialog {

    public interface OnColorSelectedListener {
        void onColorSelected(int color);
    }

    public static void show(Context context, int initialColor, OnColorSelectedListener listener) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_color_picker, null);
        View colorPreview = view.findViewById(R.id.color_preview);
        SeekBar hueSeekBar = view.findViewById(R.id.hue_seekbar);
        SeekBar saturationSeekBar = view.findViewById(R.id.saturation_seekbar);
        SeekBar valueSeekBar = view.findViewById(R.id.value_seekbar);
        EditText hexEditText = view.findViewById(R.id.hex_edit_text);
        
        View hueGradient = view.findViewById(R.id.hue_gradient_view);
        View saturationGradient = view.findViewById(R.id.saturation_gradient_view);
        View valueGradient = view.findViewById(R.id.value_gradient_view);

        float[] hsv = new float[3];
        Color.colorToHSV(initialColor, hsv);

        hueSeekBar.setProgress((int) hsv[0]);
        saturationSeekBar.setProgress((int) (hsv[1] * 100));
        valueSeekBar.setProgress((int) (hsv[2] * 100));
        colorPreview.setBackgroundColor(initialColor);
        hexEditText.setText(String.format("#%06X", (0xFFFFFF & initialColor)));
        
        updateGradients(hueGradient, saturationGradient, valueGradient, hsv);

        final boolean[] isUpdating = {false};

        SeekBar.OnSeekBarChangeListener changeListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (isUpdating[0]) return;
                hsv[0] = hueSeekBar.getProgress();
                hsv[1] = saturationSeekBar.getProgress() / 100f;
                hsv[2] = valueSeekBar.getProgress() / 100f;
                int color = Color.HSVToColor(hsv);
                colorPreview.setBackgroundColor(color);
                
                isUpdating[0] = true;
                hexEditText.setText(String.format("#%06X", (0xFFFFFF & color)));
                isUpdating[0] = false;
                
                updateGradients(hueGradient, saturationGradient, valueGradient, hsv);
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        };

        hueSeekBar.setOnSeekBarChangeListener(changeListener);
        saturationSeekBar.setOnSeekBarChangeListener(changeListener);
        valueSeekBar.setOnSeekBarChangeListener(changeListener);

        hexEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (isUpdating[0]) return;
                String hex = s.toString();
                if (hex.matches("^#[0-9A-F]{6}$")) {
                    int color = Color.parseColor(hex);
                    Color.colorToHSV(color, hsv);
                    
                    isUpdating[0] = true;
                    hueSeekBar.setProgress((int) hsv[0]);
                    saturationSeekBar.setProgress((int) (hsv[1] * 100));
                    valueSeekBar.setProgress((int) (hsv[2] * 100));
                    colorPreview.setBackgroundColor(color);
                    updateGradients(hueGradient, saturationGradient, valueGradient, hsv);
                    isUpdating[0] = false;
                }
            }
        });

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.pick_color)
                .setView(view)
                .setPositiveButton(R.string.select, (dialog, which) -> {
                    listener.onColorSelected(Color.HSVToColor(hsv));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static void updateGradients(View hueView, View satView, View valView, float[] hsv) {
        // Hue gradient is static - but use enough points to ensure all hues (including yellow) are present
        int[] hueColors = new int[13];
        for (int i = 0; i < 13; i++) {
            hueColors[i] = Color.HSVToColor(new float[]{i * 30f, 1f, 1f});
        }
        GradientDrawable hueDrawable = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, hueColors);
        hueDrawable.setCornerRadius(8f);
        hueView.setBackground(hueDrawable);

        // Saturation gradient depends on Hue and Value
        int startSat = Color.HSVToColor(new float[]{hsv[0], 0f, hsv[2]});
        int endSat = Color.HSVToColor(new float[]{hsv[0], 1f, hsv[2]});
        GradientDrawable satDrawable = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{startSat, endSat});
        satDrawable.setCornerRadius(8f);
        satView.setBackground(satDrawable);

        // Value gradient depends on Hue and Saturation
        int startVal = Color.HSVToColor(new float[]{hsv[0], hsv[1], 0f});
        int endVal = Color.HSVToColor(new float[]{hsv[0], hsv[1], 1f});
        GradientDrawable valDrawable = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{startVal, endVal});
        valDrawable.setCornerRadius(8f);
        valView.setBackground(valDrawable);
    }
}