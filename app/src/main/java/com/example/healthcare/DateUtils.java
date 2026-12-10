package com.example.healthcare;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Simple helper methods for working with yyyy-MM-dd dates,
 * checking expired batches, near-expiry batches, and low stock.
 */
public class DateUtils {

    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final int DEFAULT_NEAR_EXPIRY_DAYS = 30;
    public static final int DEFAULT_LOW_STOCK_THRESHOLD = 10;

    /**
     * Returns today's date in yyyy-MM-dd format.
     */
    public static String getTodayDateString() {
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
        return sdf.format(new Date());
    }

    /**
     * Returns a date that is N days from today in yyyy-MM-dd format.
     */
    public static String getDateAfterDays(int days) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, days);
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
        return sdf.format(cal.getTime());
    }

    /**
     * Returns true if expiryDate is strictly before todayDate.
     * Both dates must be in yyyy-MM-dd format.
     */
    public static boolean isExpired(String expiryDate, String todayDate) {
        if (expiryDate == null || expiryDate.trim().isEmpty()
                || todayDate == null || todayDate.trim().isEmpty()) {
            return false;
        }
        return expiryDate.compareTo(todayDate) < 0;
    }

    /**
     * Returns true if expiryDate is NOT expired yet, but will expire within daysThreshold days.
     */
    public static boolean isNearExpiry(String expiryDate, String todayDate, int daysThreshold) {
        if (isExpired(expiryDate, todayDate)) {
            return false;
        }
        if (expiryDate == null || expiryDate.trim().isEmpty()
                || todayDate == null || todayDate.trim().isEmpty()) {
            return false;
        }
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
        sdf.setLenient(false);
        try {
            Date exp = sdf.parse(expiryDate);
            Date today = sdf.parse(todayDate);
            if (exp == null || today == null) {
                return false;
            }
            long diffMillis = exp.getTime() - today.getTime();
            long diffDays = TimeUnit.MILLISECONDS.toDays(diffMillis);
            return diffDays >= 0 && diffDays <= daysThreshold;
        } catch (ParseException e) {
            return false;
        }
    }

    /**
     * Returns true if availableQuantity is greater than 0 and at or below threshold,
     * or 0 (out of stock is also low stock).
     */
    public static boolean isLowStock(int availableQuantity, int threshold) {
        return availableQuantity <= threshold;
    }
}
