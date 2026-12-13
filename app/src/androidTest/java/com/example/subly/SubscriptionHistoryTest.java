package com.example.subly;

import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class SubscriptionHistoryTest {
    private DBHelper helper;

    @Before
    public void setUp() {
        helper = new DBHelper(InstrumentationRegistry.getInstrumentation().getTargetContext(), null);
        SQLiteDatabase db = helper.getWritableDatabase();
        assertEquals(":memory:", db.getPath());
        db.delete("PaymentHistory", null, null);
        db.delete("Subscription", null, null);
    }

    @After
    public void tearDown() {
        helper.close();
    }

    private Subscription monthly(LocalDate start) {
        return new Subscription("구독", "기타", 4900, "매월", start.toString(), "", "", 1, 1);
    }

    private void assertDates(String... dates) {
        List<PaymentHistory> history = helper.getPaymentHistories(null, null);
        assertEquals(dates.length, history.size());
        for (int i = 0; i < dates.length; i++) {
            assertEquals(dates[i], history.get(i).getPaidDate());
        }
    }

    @Test
    public void manualRegistrationRecordsEveryMonthOnce() {
        LocalDate first = LocalDate.now().withDayOfMonth(1);
        assertTrue(helper.insertManualSubscription(monthly(first.minusMonths(3))));
        helper.updateExpiredSubscription(LocalDate.now().toString());
        assertDates(first.toString(), first.minusMonths(1).toString(),
                first.minusMonths(2).toString(), first.minusMonths(3).toString());
        Subscription saved = helper.getAllSubscriptions().get(0);
        assertEquals(first.plusMonths(1).toString(), saved.getBillingDay());
        for (PaymentHistory payment : helper.getPaymentHistories(null, null)) {
            assertEquals(saved.getId().intValue(), payment.getSubscriptionId());
            assertEquals(4900, payment.getPaidAmount());
        }
    }

    @Test
    public void todayIsPaidAndTomorrowIsScheduled() {
        LocalDate today = LocalDate.now();
        assertTrue(helper.insertManualSubscription(monthly(today.plusDays(1))));
        assertDates();
        assertTrue(helper.insertManualSubscription(monthly(today)));
        assertDates(today.toString());
    }

    @Test
    public void catchUpPreservesExistingAmountsAndMonthEndAnchor() {
        long id = helper.insertSubscription(new Subscription(null, "구독", "기타", 4900, "매월",
                "2026-01-31", "2025-12-31", "", "", 1, 1));
        assertTrue(helper.insertPaymentHistory(id, "2026-02-28", 3500));
        helper.updateExpiredSubscription("2026-03-31");
        helper.updateExpiredSubscription("2026-03-31");
        assertDates("2026-03-31", "2026-02-28", "2026-01-31");
        assertEquals(3500, helper.getPaymentHistories(null, null).get(1).getPaidAmount());
        assertEquals("2026-04-30", helper.getAllSubscriptions().get(0).getBillingDay());
    }

    @Test
    public void legacyFebruaryDriftDoesNotChargeMarchTwice() {
        helper.insertSubscription(new Subscription(null, "구독", "기타", 4900, "매월",
                "2026-03-28", "2026-01-31", "", "", 1, 1));
        helper.updateExpiredSubscription("2026-03-31");
        assertDates("2026-03-31");
        assertEquals("2026-04-30", helper.getAllSubscriptions().get(0).getBillingDay());
    }

    @Test
    public void yearlyCatchUpRestoresLeapDayAndSkipsInactiveRows() {
        helper.insertSubscription(new Subscription(null, "구독", "기타", 4900, "매년",
                "2024-02-29", "2024-02-29", "", "", 1, 1));
        helper.insertSubscription(new Subscription(null, "중단", "기타", 2000, "매월",
                "2024-02-29", "2024-02-29", "", "", 0, 1));
        helper.updateExpiredSubscription("2028-02-29");
        assertDates("2028-02-29", "2027-02-28", "2026-02-28", "2025-02-28", "2024-02-29");
    }

    @Test
    public void failedPaymentRollsBackRegistrationAndCatchUp() {
        LocalDate first = LocalDate.now().withDayOfMonth(1);
        helper.getWritableDatabase().execSQL(
                "CREATE TRIGGER fail_payment BEFORE INSERT ON PaymentHistory "
                        + "WHEN NEW.paid_date = '" + first + "' BEGIN SELECT RAISE(ABORT, 'test'); END");
        String previous = first.minusMonths(1).toString();
        assertFalse(helper.insertManualSubscription(monthly(first.minusMonths(1))));
        assertTrue(helper.getAllSubscriptions().isEmpty());
        assertDates();

        helper.insertSubscription(new Subscription(null, "구독", "기타", 4900, "매월",
                previous, previous, "", "", 1, 1));
        helper.updateExpiredSubscription(first.toString());
        assertDates();
        assertEquals(previous, helper.getAllSubscriptions().get(0).getBillingDay());
    }

    @Test
    public void smsConfirmationRecordsOnlyTheConfirmedPayment() {
        LocalDate paid = LocalDate.now().minusMonths(3);
        helper.insertPendingSubscription("구독", 4900, paid, 1);
        long candidate = helper.getNextPendingSubscription().id;
        assertTrue(helper.confirmPendingSubscription(candidate, monthly(paid)));
        assertDates(paid.toString());
    }
}
