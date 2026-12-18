package com.example.subly;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "subly.db";
    private static final int DATABASE_VERSION = 2;
    private static final String PENDING_SUBSCRIPTIONS = "PendingSubscription";

    public DBHelper(Context context) {
        this(context, DATABASE_NAME);
    }

    DBHelper(Context context, String databaseName) {
        super(context, databaseName, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase sqLiteDatabase) {
        sqLiteDatabase.execSQL("CREATE TABLE Subscription ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "Name TEXT, Category TEXT, amount INTEGER, "
                + "payment_cycle TEXT, billing_day TEXT, startPayment_day TEXT, "
                + "payment_method TEXT, memo TEXT, "
                + "subscribe_active INTEGER, alarm_active INTEGER)");

        sqLiteDatabase.execSQL("CREATE TABLE PaymentHistory ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "subscription_id INTEGER NOT NULL, "
                + "paid_date TEXT NOT NULL, "
                + "paid_amount INTEGER NOT NULL, "
                + "FOREIGN KEY (subscription_id) REFERENCES Subscription(id) ON DELETE RESTRICT)");

        createPendingSubscriptionTable(sqLiteDatabase);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            createPendingSubscriptionTable(db);
        }
    }

    private void createPendingSubscriptionTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + PENDING_SUBSCRIPTIONS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "service_name TEXT NOT NULL, "
                + "amount INTEGER NOT NULL CHECK (amount >= 0), "
                + "paid_date TEXT, "
                + "received_at INTEGER NOT NULL)");
    }

    public void insertPendingSubscription(
            String serviceName, long amount, LocalDate paidDate, long receivedAt
    ) {
        ContentValues values = new ContentValues();
        values.put("service_name", serviceName);
        values.put("amount", amount);
        values.put("paid_date", paidDate == null ? null : paidDate.toString());
        values.put("received_at", receivedAt);
        getWritableDatabase().insertOrThrow(PENDING_SUBSCRIPTIONS, null, values);
    }

    PendingSubscription getNextPendingSubscription() {
        String[] columns = {"id", "service_name", "amount", "paid_date"};
        try (Cursor cursor = getReadableDatabase().query(
                PENDING_SUBSCRIPTIONS, columns, null, null, null, null,
                "received_at ASC, id ASC", "1"
        )) {
            if (!cursor.moveToFirst()) {
                return null;
            }
            return new PendingSubscription(
                    cursor.getLong(0), cursor.getString(1), cursor.getLong(2), cursor.getString(3)
            );
        }
    }

    public boolean deletePendingSubscription(long id) {
        return getWritableDatabase().delete(
                PENDING_SUBSCRIPTIONS, "id = ?", new String[]{String.valueOf(id)}
        ) == 1;
    }

    public boolean confirmPendingSubscription(long id, Subscription subscription) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (!deletePendingSubscription(id)) {
                return false;
            }

            long subscriptionId = insertSubscription(subscription);
            if (subscriptionId == -1) {
                return false;
            }

            if (!insertPaymentHistory(subscriptionId, subscription.getStartPaymentDay(),
                    subscription.getAmount())) {
                return false;
            }

            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    public List<Subscription> getAllSubscriptions() {
        return querySubscriptions(null, null);
    }

    private List<Subscription> querySubscriptions(String selection, String[] args) {
        List<Subscription> subList = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                "Subscription", null, selection, args, null, null, null
        )) {
            while (cursor.moveToNext()) {
                subList.add(readSubscription(cursor));
            }
        }
        return subList;
    }

    private Subscription readSubscription(Cursor cursor) {
        return new Subscription(
                getSafeInt(cursor, "id"),
                getSafeString(cursor, "Name"),
                getSafeString(cursor, "Category"),
                getSafeLong(cursor, "amount"),
                getSafeString(cursor, "payment_cycle"),
                getSafeString(cursor, "billing_day"),
                getSafeString(cursor, "startPayment_day"),
                getSafeString(cursor, "payment_method"),
                getSafeString(cursor, "memo"),
                getSafeInt(cursor, "subscribe_active"),
                getSafeInt(cursor, "alarm_active")
        );
    }

    public List<PaymentHistory> getPaymentHistories(String startDate, String endDate) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT h.id, h.subscription_id, s.Name AS subscription_name, "
                + "s.Category AS category, s.payment_method AS payment_method, "
                + "h.paid_date, h.paid_amount "
                + "FROM PaymentHistory h "
                + "LEFT JOIN Subscription s ON h.subscription_id = s.id ";
        String[] args = null;
        if (startDate != null && endDate != null) {
            sql += "WHERE h.paid_date >= ? AND h.paid_date < ? ";
            args = new String[]{startDate, endDate};
        }
        sql += "ORDER BY h.paid_date DESC";

        List<PaymentHistory> list = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, args)) {
            while (cursor.moveToNext()) {
                list.add(readPaymentHistory(cursor));
            }
        }
        return list;
    }

    private PaymentHistory readPaymentHistory(Cursor cursor) {
        return new PaymentHistory(
                getSafeInt(cursor, "id"),
                getSafeInt(cursor, "subscription_id"),
                getSafeString(cursor, "subscription_name"),
                getSafeString(cursor, "category"),
                getSafeString(cursor, "payment_method"),
                getSafeString(cursor, "paid_date"),
                getSafeLong(cursor, "paid_amount")
        );
    }

    public boolean deleteSubscriptionById(int id) {
        return getWritableDatabase().delete(
                "Subscription", "id = ?", new String[]{String.valueOf(id)}
        ) == 1;
    }

    public boolean deletePaymentHistoryById(int id) {
        return getWritableDatabase().delete(
                "PaymentHistory", "subscription_id = ?", new String[]{String.valueOf(id)}
        ) > 0;
    }

    public boolean insertManualSubscription(Subscription subscription) {
        if (!subscription.hasSupportedCycle()) {
            return false;
        }
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            long id = insertSubscription(subscription);
            if (id == -1) {
                return false;
            }

            LocalDate start = LocalDate.parse(subscription.getStartPaymentDay());
            LocalDate next = LocalDate.parse(subscription.getBillingDay());
            if (!recordPayments(id, subscription, start, next)) {
                return false;
            }
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    public long insertSubscription(Subscription subscription) {
        SQLiteDatabase db = getWritableDatabase();
        String sql = "INSERT INTO Subscription (Name, Category, amount, payment_cycle, "
                + "billing_day, startPayment_day, payment_method, memo, subscribe_active, alarm_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (SQLiteStatement stmt = db.compileStatement(sql)) {
            stmt.bindString(1, subscription.getName());
            stmt.bindString(2, subscription.getCategory());
            stmt.bindLong(3, subscription.getAmount());
            stmt.bindString(4, subscription.getPaymentCycle());
            stmt.bindString(5, subscription.getBillingDay());
            stmt.bindString(6, subscription.getStartPaymentDay());
            stmt.bindString(7, subscription.getPaymentMethod());
            stmt.bindString(8, subscription.getMemo());
            stmt.bindLong(9, subscription.getSubscribeActive());
            stmt.bindLong(10, subscription.getAlarmActive());

            return stmt.executeInsert();
        }
    }

    public boolean updateSubscriptionAlarm(int id, boolean enabled) {
        ContentValues values = new ContentValues();
        values.put("alarm_active", enabled ? 1 : 0);
        return getWritableDatabase().update(
                "Subscription", values, "id = ?", new String[]{String.valueOf(id)}
        ) == 1;
    }

    public boolean updateSubscription(Subscription subscription) {
        String[] idArgs = {String.valueOf(subscription.getId())};
        ContentValues values = new ContentValues();
        values.put("Name", subscription.getName());
        values.put("Category", subscription.getCategory());
        values.put("amount", subscription.getAmount());
        values.put("payment_cycle", subscription.getPaymentCycle());
        values.put("startPayment_day", subscription.getStartPaymentDay());
        values.put("payment_method", subscription.getPaymentMethod());
        values.put("memo", subscription.getMemo());
        values.put("subscribe_active", subscription.getSubscribeActive());
        values.put("alarm_active", subscription.getAlarmActive());

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            String[] columns = {"startPayment_day", "payment_cycle", "billing_day", "subscribe_active"};
            try (Cursor cursor = db.query("Subscription", columns, "id = ?", idArgs,
                    null, null, null)) {
                if (!cursor.moveToFirst()) {
                    return false;
                }

                LocalDate today = LocalDate.now();
                if (shouldRecalculateBillingDay(cursor, subscription, today)) {
                    LocalDate start = LocalDate.parse(subscription.getStartPaymentDay());
                    LocalDate nextBilling = Subscription.firstBillingDateOnOrAfter(
                            start, today, subscription.getPaymentCycle()
                    );
                    values.put("billing_day", nextBilling.toString());
                }
            }

            boolean updated = db.update("Subscription", values, "id = ?", idArgs) == 1;
            if (updated) {
                db.setTransactionSuccessful();
            }
            return updated;
        } finally {
            db.endTransaction();
        }
    }

    private boolean shouldRecalculateBillingDay(Cursor cursor, Subscription subscription, LocalDate today) {
        boolean scheduleChanged =
                !Objects.equals(getSafeString(cursor, "startPayment_day"), subscription.getStartPaymentDay())
                        || !Objects.equals(getSafeString(cursor, "payment_cycle"), subscription.getPaymentCycle());
        boolean reactivated = getSafeInt(cursor, "subscribe_active") != 1
                && Integer.valueOf(1).equals(subscription.getSubscribeActive());

        return scheduleChanged
                || (reactivated && isMissingOrOverdue(getSafeString(cursor, "billing_day"), today));
    }

    private boolean isMissingOrOverdue(String billingDay, LocalDate today) {
        if (billingDay == null) {
            return true;
        }
        try {
            return LocalDate.parse(billingDay).isBefore(today);
        } catch (DateTimeParseException e) {
            return true;
        }
    }

    public void updateExpiredSubscription(String today) {
        LocalDate through = LocalDate.parse(today);
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            List<Subscription> due = querySubscriptions(
                    "subscribe_active = 1 AND billing_day <= ?", new String[]{today});
            for (Subscription item : due) {
                if (!item.hasSupportedCycle() || item.getStartPaymentDay() == null) {
                    continue;
                }
                LocalDate start;
                LocalDate billing;
                try {
                    start = LocalDate.parse(item.getStartPaymentDay());
                    billing = LocalDate.parse(item.getBillingDay());
                } catch (DateTimeParseException e) {
                    continue;
                }
                // 예전 갱신 방식으로 31일이 28일로 밀린 경우에도 같은 달을 두 번 기록하지 않는다.
                LocalDate firstDue = Subscription.firstBillingDateOnOrAfter(
                        start, billing, item.getPaymentCycle());
                LocalDate next = Subscription.firstBillingDateAfter(start, through, item.getPaymentCycle());
                if (!recordPayments(item.getId(), item, firstDue, next)) {
                    return;
                }

                ContentValues values = new ContentValues();
                values.put("billing_day", next.toString());
                if (db.update("Subscription", values, "id = ?",
                        new String[]{item.getId().toString()}) != 1) {
                    return;
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private boolean recordPayments(long id, Subscription item, LocalDate first, LocalDate next) {
        Set<String> recorded = new HashSet<>();
        if (item.getId() != null) {
            String[] args = {String.valueOf(id), first.toString(), next.toString()};
            try (Cursor cursor = getReadableDatabase().query("PaymentHistory", new String[]{"paid_date"},
                    "subscription_id = ? AND paid_date >= ? AND paid_date < ?", args, null, null, null)) {
                while (cursor.moveToNext()) {
                    recorded.add(cursor.getString(0));
                }
            }
        }

        LocalDate start = LocalDate.parse(item.getStartPaymentDay());
        for (LocalDate date = first; date.isBefore(next);
             date = Subscription.firstBillingDateAfter(start, date, item.getPaymentCycle())) {
            String paidDate = date.toString();
            if (!recorded.contains(paidDate) && !insertPaymentHistory(id, paidDate, item.getAmount())) {
                return false;
            }
        }
        return true;
    }

    public boolean insertPaymentHistory(long subscription_id, String paid_date, long paid_amount) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("subscription_id", subscription_id);
        contentValues.put("paid_date", paid_date);
        contentValues.put("paid_amount", paid_amount);

        return db.insert("PaymentHistory", null, contentValues) != -1;
    }

    private String getSafeString(Cursor cursor, String columnName) {
        int index = cursor.getColumnIndex(columnName);
        return (index != -1) ? cursor.getString(index) : "";
    }

    private int getSafeInt(Cursor cursor, String columnName) {
        int index = cursor.getColumnIndex(columnName);
        return (index != -1) ? cursor.getInt(index) : 0;
    }

    private long getSafeLong(Cursor cursor, String columnName) {
        int index = cursor.getColumnIndex(columnName);
        return (index != -1) ? cursor.getLong(index) : 0L;
    }
}
