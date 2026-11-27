package com.ronsmart.app.models;

public class Coupon {
    private int id;
    private String code;
    private double discountPercent;
    private double minOrder;
    private boolean active;

    public Coupon() {}

    public Coupon(int id, String code, double discountPercent, double minOrder, boolean active) {
        this.id = id;
        this.code = code;
        this.discountPercent = discountPercent;
        this.minOrder = minOrder;
        this.active = active;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public double getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(double discountPercent) { this.discountPercent = discountPercent; }

    public double getMinOrder() { return minOrder; }
    public void setMinOrder(double minOrder) { this.minOrder = minOrder; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
