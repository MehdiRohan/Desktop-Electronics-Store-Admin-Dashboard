package com.ronsmart.app.utils;

import java.text.DecimalFormat;

/**
 * Formats Bangladeshi Taka currency amounts cleanly for display.
 */
public final class CurrencyFormatter {

    private static final DecimalFormat INT_FORMAT = new DecimalFormat("#,##0");
    private static final DecimalFormat DEC_FORMAT = new DecimalFormat("#,##0.00");

    private CurrencyFormatter() {}

    public static String format(double amount) {
        if (Math.abs(amount - Math.rint(amount)) < 0.005) {
            return "৳ " + INT_FORMAT.format(Math.round(amount));
        }
        return "৳ " + DEC_FORMAT.format(amount);
    }
}
