package com.example.moneys;

import android.graphics.Color;
import java.util.ArrayList;
import java.util.List;

public class ColorUtils {
    public static List<Integer> getGradientColors() {
        List<Integer> colors = new ArrayList<>();
        // Brand Colors
        colors.add(0xFF558084); // brand_primary
        colors.add(0xFF3B3B56); // brand_secondary
        colors.add(0xFF755A7E); // brand_tertiary (Default)
        
        // Curated palette
        colors.add(0xFFE57373); // Red
        colors.add(0xFFF06292); // Pink
        colors.add(0xFFBA68C8); // Purple
        colors.add(0xFF9575CD); // Deep Purple
        colors.add(0xFF7986CB); // Indigo
        colors.add(0xFF64B5F6); // Blue
        colors.add(0xFF4FC3F7); // Light Blue
        colors.add(0xFF4DD0E1); // Cyan
        colors.add(0xFF4DB6AC); // Teal
        colors.add(0xFF81C784); // Green
        colors.add(0xFFAED581); // Light Green
        colors.add(0xFFFFD54F); // Amber
        colors.add(0xFFFFB74D); // Orange
        colors.add(0xFFFF7043); // Deep Orange
        colors.add(0xFFA1887F); // Brown
        colors.add(0xFF90A4AE); // Blue Gray
        return colors;
    }
}