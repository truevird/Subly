package com.example.subly;

public class PaymentHistory {

    private int id;
    private int subscriptionId;
    private String subscriptionName;
    private String category;
    private String paymentMethod;
    private String paidDate;
    private long paidAmount;

    public PaymentHistory(
            int id,
            int subscriptionId,
            String subscriptionName,
            String category,
            String paymentMethod,
            String paidDate,
            long paidAmount) {

        this.id = id;
        this.subscriptionId = subscriptionId;
        this.subscriptionName = subscriptionName;
        this.category = category;
        this.paymentMethod = paymentMethod;
        this.paidDate = paidDate;
        this.paidAmount = paidAmount;
    }

    public int getId() { return id; }
    public int getSubscriptionId() { return subscriptionId; }
    public String getSubscriptionName() { return subscriptionName; }
    public String getCategory() { return category; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getPaidDate() { return paidDate; }
    public long getPaidAmount() { return paidAmount; }
}