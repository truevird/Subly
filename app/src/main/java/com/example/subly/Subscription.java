package com.example.subly;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

public class Subscription {

    private final Integer id;
    private final String name;
    private final String category;
    private final long amount;
    private final String payment_cycle;
    private final String billing_day;
    private final String startPayment_day;
    private final String payment_method;
    private final String memo;
    private final Integer subscribe_active;
    private Integer alarm_active;

    public Subscription(Integer id, String name, String category, long amount,
                        String payment_cycle, String billing_day, String startPayment_day,
                        String payment_method, String memo, Integer subscribe_active, Integer alarm_active) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.amount = amount;
        this.payment_cycle = payment_cycle;
        this.billing_day = billing_day;
        this.startPayment_day = startPayment_day;
        this.payment_method = payment_method;
        this.memo = memo;
        this.subscribe_active = subscribe_active;
        this.alarm_active = alarm_active;
    }

    public Subscription(String name, String category, long amount, String payment_cycle,
                        String startPayment_day, String payment_method, String memo,
                        Integer subscribe_active, Integer alarm_active) {
        this(null, name, category, amount, payment_cycle,
                firstBillingDateAfter(LocalDate.parse(startPayment_day), LocalDate.now(), payment_cycle).toString(),
                startPayment_day, payment_method, memo, subscribe_active, alarm_active);
    }

    public Integer getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public long getAmount() { return amount; }
    public String getPaymentCycle() { return payment_cycle; }
    public String getBillingDay() { return billing_day; }
    public String getStartPaymentDay() { return startPayment_day; }
    public String getPaymentMethod() { return payment_method; }
    public String getMemo() { return memo; }
    public Integer getSubscribeActive() { return subscribe_active; }
    public Integer getAlarmActive() { return alarm_active; }

    void setAlarmActive(boolean enabled) {
        alarm_active = enabled ? 1 : 0;
    }

    boolean hasSupportedCycle() {
        return "매월".equals(payment_cycle) || "매년".equals(payment_cycle);
    }

    static LocalDate firstBillingDateAfter(LocalDate start, LocalDate day, String cycle) {
        return firstBillingDateOnOrAfter(start, day.plusDays(1), cycle);
    }

    static LocalDate firstBillingDateOnOrAfter(LocalDate start, LocalDate earliest, String cycle) {
        if (!start.isBefore(earliest)) {
            return start;
        }

        if ("매년".equals(cycle)) {
            long years = earliest.getYear() - start.getYear();
            LocalDate date = start.plusYears(years);
            return date.isBefore(earliest) ? start.plusYears(years + 1) : date;
        }

        long months = ChronoUnit.MONTHS.between(YearMonth.from(start), YearMonth.from(earliest));
        LocalDate date = start.plusMonths(months);
        return date.isBefore(earliest) ? start.plusMonths(months + 1) : date;
    }
}
