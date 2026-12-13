package com.example.subly;

import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class SubscriptionBillingDateTest {
    @Test
    public void manualRegistrationOnlySchedulesFuturePayments() {
        LocalDate today = LocalDate.now();
        LocalDate firstOfMonth = today.withDayOfMonth(1);
        assertEquals(firstOfMonth.plusMonths(1), manualBillingDay(firstOfMonth.minusMonths(3), "매월"));
        assertEquals(today.plusMonths(1), manualBillingDay(today, "매월"));
        assertEquals(today.plusYears(1), manualBillingDay(today, "매년"));
        assertEquals(today.plusDays(1), manualBillingDay(today.plusDays(1), "매월"));
    }

    private LocalDate manualBillingDay(LocalDate start, String cycle) {
        Subscription item = new Subscription("구독", "기타", 1000, cycle,
                start.toString(), "", "", 1, 1);
        return LocalDate.parse(item.getBillingDay());
    }

    @Test
    public void monthlyScheduleClampsFebruaryAndReturnsToTheOriginalDay() {
        LocalDate start = LocalDate.of(2026, 1, 31);

        assertEquals(LocalDate.of(2026, 2, 28), Subscription.firstBillingDateOnOrAfter(
                start, LocalDate.of(2026, 2, 28), "매월"
        ));
        assertEquals(LocalDate.of(2026, 3, 31), Subscription.firstBillingDateOnOrAfter(
                start, LocalDate.of(2026, 3, 1), "매월"
        ));
    }

    @Test
    public void yearlyScheduleKeepsTheLeapDayAnchor() {
        LocalDate start = LocalDate.of(2024, 2, 29);

        assertEquals(LocalDate.of(2025, 2, 28), Subscription.firstBillingDateOnOrAfter(
                start, LocalDate.of(2025, 2, 1), "매년"
        ));
        assertEquals(LocalDate.of(2028, 2, 29), Subscription.firstBillingDateOnOrAfter(
                start, LocalDate.of(2028, 2, 28), "매년"
        ));
    }

    @Test
    public void futureStartIsTheFirstPaymentAndTodayIsEligible() {
        LocalDate start = LocalDate.of(2026, 12, 31);

        assertEquals(start, Subscription.firstBillingDateOnOrAfter(
                start, LocalDate.of(2026, 12, 7), "매월"
        ));
        assertEquals(start, Subscription.firstBillingDateOnOrAfter(start, start, "매년"));
    }
}
