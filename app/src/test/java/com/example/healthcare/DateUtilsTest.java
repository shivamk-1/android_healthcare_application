package com.example.healthcare;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for DateUtils (expiry, near-expiry, and low-stock checks).
 */
public class DateUtilsTest {

    @Test
    public void expiredDate_isDetected() {
        assertTrue(DateUtils.isExpired("2026-12-01", "2026-12-10"));
        assertFalse(DateUtils.isExpired("2026-12-10", "2026-12-10"));
        assertFalse(DateUtils.isExpired("2027-01-01", "2026-12-10"));
    }

    @Test
    public void nearExpiryDate_isDetectedWithinThreshold() {
        assertTrue(DateUtils.isNearExpiry("2026-12-25", "2026-12-10", 30));
        assertFalse(DateUtils.isNearExpiry("2026-12-01", "2026-12-10", 30)); // already expired
        assertFalse(DateUtils.isNearExpiry("2027-03-01", "2026-12-10", 30)); // far in future
    }

    @Test
    public void lowStock_isDetectedAtOrBelowThreshold() {
        assertTrue(DateUtils.isLowStock(0, 10));
        assertTrue(DateUtils.isLowStock(10, 10));
        assertFalse(DateUtils.isLowStock(11, 10));
    }
}
