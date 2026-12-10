package com.example.healthcare.model;

/**
 * Represents an item in the customer's shopping cart.
 */
public class CartItem {
    private int cartId;
    private String username;
    private int medicineId;
    private String productName;
    private double unitPrice;
    private int quantity;
    private String orderType;

    public CartItem() {
        this.quantity = 1;
    }

    public CartItem(int cartId, String username, int medicineId, String productName,
                    double unitPrice, int quantity, String orderType) {
        this.cartId = cartId;
        this.username = username;
        this.medicineId = medicineId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.orderType = orderType;
    }

    public int getCartId() {
        return cartId;
    }

    public void setCartId(int cartId) {
        this.cartId = cartId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public int getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(int medicineId) {
        this.medicineId = medicineId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getOrderType() {
        return orderType;
    }

    public void setOrderType(String orderType) {
        this.orderType = orderType;
    }

    public double getSubtotal() {
        return unitPrice * quantity;
    }
}
