package com.purchezo.model;

/**
 * Promotional discount coupon.
 */
public class Coupon {
    private String code;
    private double discountPercent;
    private double minOrder;
    private boolean active;
    private String description;

    public Coupon() {}

    public Coupon(String code, double discountPercent, double minOrder, boolean active, String description) {
        this.code = code;
        this.discountPercent = discountPercent;
        this.minOrder = minOrder;
        this.active = active;
        this.description = description;
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public double getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(double discountPercent) { this.discountPercent = discountPercent; }

    public double getMinOrder() { return minOrder; }
    public void setMinOrder(double minOrder) { this.minOrder = minOrder; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
