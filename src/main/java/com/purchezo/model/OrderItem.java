package com.purchezo.model;

/**
 * Line item within a customer order.
 */
public class OrderItem {
    private int productId;
    private String productName;
    private double unitPrice;
    private int quantity;
    private String image;

    public OrderItem() {}

    public OrderItem(int productId, String productName, double unitPrice, int quantity, String image) {
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.image = image;
    }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    public double getLineTotal() {
        return Math.round(unitPrice * quantity * 100.0) / 100.0;
    }
}
