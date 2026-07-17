package com.example.moneys;

import java.util.Locale;

public class CurrencyUtils {
    public static String formatAmount(double amount) {
        return String.format(Locale.getDefault(), "%,.2f €", amount);
    }

    public static String formatAmountWithSign(double amount, boolean isExpense, boolean isTransfer) {
        String prefix = "";
        if (isExpense) {
            prefix = "-";
        } else if (!isTransfer) {
            prefix = "+";
        }
        return String.format(Locale.getDefault(), "%s%,.2f €", prefix, amount);
    }
}
