package com.example.moneys;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;
import java.util.ArrayList;
import java.util.List;

public class CategoryUtils {
    public static void setFramedIcon(ImageView imageView, String iconName, int color) {
        int iconRes = getIconRes(imageView.getContext(), iconName);
        setFramedIcon(imageView, iconRes, color);
    }

    public static void setFramedIcon(ImageView imageView, int iconRes, int color) {
        imageView.setImageResource(iconRes);
        
        float density = imageView.getContext().getResources().getDisplayMetrics().density;
        GradientDrawable frame = new GradientDrawable();
        frame.setShape(GradientDrawable.RECTANGLE);
        frame.setCornerRadius(12 * density); // Standard SquareAppearance corners
        frame.setColor(color);
        
        imageView.setBackground(frame);
        int padding = (int) (8 * density);
        imageView.setPadding(padding, padding, padding, padding);
        imageView.setColorFilter(Color.WHITE);
    }

    public static int getIconRes(Context context, String iconName) {
        if (iconName == null || iconName.isEmpty()) {
            return android.R.drawable.ic_menu_help;
        }
        int resId = context.getResources().getIdentifier(iconName, "drawable", context.getPackageName());
        return resId != 0 ? resId : android.R.drawable.ic_menu_help;
    }

    public static String getIconName(Context context, int iconRes) {
        try {
            return context.getResources().getResourceEntryName(iconRes);
        } catch (Exception e) {
            return "ic_launcher_foreground";
        }
    }

    public static List<Category> getDefaultCategories() {
        List<Category> categories = new ArrayList<>();
        // Expense categories
        categories.add(new Category("Food", "ic_food", 0xFFBF853D, Category.TYPE_EXPENSE));
        categories.add(new Category("Groceries", "ic_groceries", 0xFF387836, Category.TYPE_EXPENSE));
        categories.add(new Category("Car", "ic_car", 0xFFA81111, Category.TYPE_EXPENSE));
        categories.add(new Category("Shopping", "ic_shopping", 0xFFBD5CB6, Category.TYPE_EXPENSE));
        categories.add(new Category("Public Transport", "ic_public_transport", 0xFF074D00, Category.TYPE_EXPENSE));
        categories.add(new Category("Entertainment", "ic_entertainment", 0xFF227574, Category.TYPE_EXPENSE));
        categories.add(new Category("Health", "ic_health", 0xFF54AB5C, Category.TYPE_EXPENSE));
        categories.add(new Category("Work", "ic_briefcase", 0xFF59595C, Category.TYPE_EXPENSE));
        categories.add(new Category("Bank", "ic_bank", 0xFFA8A8AD, Category.TYPE_EXPENSE));
        categories.add(new Category("Gifts", "ic_gifts", 0xFF7A457A, Category.TYPE_EXPENSE));
        categories.add(new Category("Utilities", "ic_utilities", 0xFF79C3C9, Category.TYPE_EXPENSE));
        categories.add(new Category("Home", "ic_home_euro", 0xFF131070, Category.TYPE_EXPENSE));
        categories.add(new Category("Subscriptions", "ic_subscriptions", 0xFF499C7F, Category.TYPE_EXPENSE));
        categories.add(new Category("Travel", "ic_travel", 0xFFDE7D04, Category.TYPE_EXPENSE));
        categories.add(new Category("Culture", "ic_culture", 0xFF593B87, Category.TYPE_EXPENSE));
        categories.add(new Category("Pets", "ic_pets", 0xFF4D2A10, Category.TYPE_EXPENSE));
        categories.add(new Category("Tech", "ic_tech", 0xFF474544, Category.TYPE_EXPENSE));
        categories.add(new Category("Insurance", "ic_wallet_5", 0xFF121111, Category.TYPE_EXPENSE));
        categories.add(new Category("Savings", "ic_wallet_3", 0xFF83A683, Category.TYPE_EXPENSE));
        categories.add(new Category("Responsabilidades civis", "ic_house", 0xFF0C140C, Category.TYPE_EXPENSE));

        // Income categories
        categories.add(new Category("Salary", "ic_wallet_1", 0xFF215C33, Category.TYPE_INCOME));
        categories.add(new Category("Gifts", "ic_gifts", 0xFF2D5C21, Category.TYPE_INCOME));
        categories.add(new Category("Extra Income", "ic_wallet_2", 0xFF215C50, Category.TYPE_INCOME));
        categories.add(new Category("Boas contas bons amigos", "ic_wallet_5", 0xFF2B7842, Category.TYPE_INCOME));
        categories.add(new Category("Returns", "ic_return", 0xFF44BB68, Category.TYPE_INCOME));
        
        return categories;
    }

    public static Category getCategoryByName(String name) {
        return new Category(name, "ic_launcher_foreground", 0xFF90A4AE, Category.TYPE_EXPENSE);
    }

    public static List<String> getAvailableIconNames() {
        List<String> icons = new ArrayList<>();
        icons.add("ic_food");
        icons.add("ic_groceries");
        icons.add("ic_car");
        icons.add("ic_shopping");
        icons.add("ic_public_transport");
        icons.add("ic_entertainment");
        icons.add("ic_health");
        icons.add("ic_briefcase");
        icons.add("ic_bank");
        icons.add("ic_gifts");
        icons.add("ic_utilities");
        icons.add("ic_home_euro");
        icons.add("ic_subscriptions");
        icons.add("ic_travel");
        icons.add("ic_culture");
        icons.add("ic_pets");
        icons.add("ic_tech");
        icons.add("ic_house");
        icons.add("ic_return");
        icons.add("ic_sports");
        icons.add("ic_devices");
        icons.add("ic_parking");
        icons.add("ic_wallets");
        icons.add("ic_analysis");
        icons.add("ic_computer");
        icons.add("ic_grooming");
        icons.add("ic_pet_food");
        icons.add("ic_settings");
        icons.add("ic_vacation");
        icons.add("ic_apartment");
        icons.add("ic_clothes_1");
        icons.add("ic_clothes_2");
        icons.add("ic_education");
        icons.add("ic_home_improvement");
        icons.add("ic_gym");
        icons.add("ic_main");
        icons.add("ic_cat");
        icons.add("ic_dog");
        icons.add("ic_wallet_1");
        icons.add("ic_wallet_2");
        icons.add("ic_wallet_3");
        icons.add("ic_wallet_4");
        icons.add("ic_wallet_5");
        icons.add("ic_wallet_6");
        icons.add("ic_wallet_7");
        return icons;
    }
}
