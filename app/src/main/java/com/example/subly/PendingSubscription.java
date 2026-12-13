package com.example.subly;

final class PendingSubscription {
    final long id;
    final String serviceName;
    final long amount;
    final String paidDate;

    PendingSubscription(long id, String serviceName, long amount, String paidDate) {
        this.id = id;
        this.serviceName = serviceName;
        this.amount = amount;
        this.paidDate = paidDate;
    }
}
