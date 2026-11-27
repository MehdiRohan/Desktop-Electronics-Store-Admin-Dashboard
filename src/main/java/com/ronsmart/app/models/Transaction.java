package com.ronsmart.app.models;

public class Transaction {
    private int id;
    private int orderId;
    private double amount;
    private String paymentMethod;
    private String createdAt;

    public Transaction() {}

    public Transaction(int id, int orderId, double amount) {
        this(id, orderId, amount, "Cash on Delivery", "");
    }

    public Transaction(int id, int orderId, double amount, String paymentMethod, String createdAt) {
        this.id = id;
        this.orderId = orderId;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
