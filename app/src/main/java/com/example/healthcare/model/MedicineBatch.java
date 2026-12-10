package com.example.healthcare.model;

/**
 * Represents a single batch of a medicine.
 * Keeping batches separate lets us track different manufacturing and expiry dates
 * for the same medicine.
 */
public class MedicineBatch {
    private int batchId;
    private int medicineId;
    private String batchNumber;
    private String mfgDate;      // Format: yyyy-MM-dd
    private String expiryDate;   // Format: yyyy-MM-dd
    private int quantity;

    public MedicineBatch() {
    }

    public MedicineBatch(int batchId, int medicineId, String batchNumber,
                         String mfgDate, String expiryDate, int quantity) {
        this.batchId = batchId;
        this.medicineId = medicineId;
        this.batchNumber = batchNumber;
        this.mfgDate = mfgDate;
        this.expiryDate = expiryDate;
        this.quantity = quantity;
    }

    public int getBatchId() {
        return batchId;
    }

    public void setBatchId(int batchId) {
        this.batchId = batchId;
    }

    public int getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(int medicineId) {
        this.medicineId = medicineId;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public void setBatchNumber(String batchNumber) {
        this.batchNumber = batchNumber;
    }

    public String getMfgDate() {
        return mfgDate;
    }

    public void setMfgDate(String mfgDate) {
        this.mfgDate = mfgDate;
    }

    public String getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(String expiryDate) {
        this.expiryDate = expiryDate;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
