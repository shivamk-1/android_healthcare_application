package com.example.healthcare.model;

/**
 * Represents a medicine in the pharmacy catalog.
 * Stock quantity and nearest expiry are calculated from its active batches.
 */
public class Medicine {
    private int id;
    private String name;
    private String description;
    private String category;
    private String manufacturer;
    private double price;
    private String imageName;
    private boolean isActive;

    // Calculated from non-expired batches in the database
    private int totalAvailableQuantity;
    private String nearestExpiryDate;

    public Medicine() {
        this.isActive = true;
    }

    public Medicine(int id, String name, String description, String category,
                    String manufacturer, double price, String imageName, boolean isActive) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.manufacturer = manufacturer;
        this.price = price;
        this.imageName = imageName;
        this.isActive = isActive;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getImageName() {
        return imageName;
    }

    public void setImageName(String imageName) {
        this.imageName = imageName;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public int getTotalAvailableQuantity() {
        return totalAvailableQuantity;
    }

    public void setTotalAvailableQuantity(int totalAvailableQuantity) {
        this.totalAvailableQuantity = totalAvailableQuantity;
    }

    public String getNearestExpiryDate() {
        return nearestExpiryDate;
    }

    public void setNearestExpiryDate(String nearestExpiryDate) {
        this.nearestExpiryDate = nearestExpiryDate;
    }
}
