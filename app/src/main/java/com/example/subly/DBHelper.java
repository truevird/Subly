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

    public DBHelper(Context context){
        this(context, DATABASE_NAME);
    }

    DBHelper(Context context, String databaseName) {
        super(context, databaseName, null, DATABASE_VERSION);
    }


    @Override
    public void onCreate(SQLiteDatabase sqLiteDatabase) {

        sqLiteDatabase.execSQL("create table Subscription " +
                "(id integer primary key autoincrement, Name text, Category text, amount integer, " +
                "payment_cycle text, billing_day text, startPayment_day text," +
                "payment_method text, memo text, subscribe_active integer, alarm_active integer);");

        sqLiteDatabase.execSQL("CREATE TABLE PaymentHistory (" +
                "    id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "    subscription_id INTEGER NOT NULL," +
                "    paid_date TEXT NOT NULL," +
                "    paid_amount INTEGER NOT NULL," +
                "    FOREIGN KEY (subscription_id)" +
                "        REFERENCES Subscription(id)" +
                "        ON DELETE RESTRICT" +
                ");");

        // 구독 정보 더미 데이터 추가
        sqLiteDatabase.execSQL("INSERT INTO Subscription (Name, Category, amount, payment_cycle, billing_day, startPayment_day, payment_method, memo, subscribe_active, alarm_active) " +
                "VALUES ('넷플릭스', 'OTT', 4900, '매월', '2026-11-15', '2026-01-15', '신용카드', '공유 계정', 1, 1);");


        sqLiteDatabase.execSQL("INSERT INTO Subscription (Name, Category, amount, payment_cycle, billing_day, startPayment_day, payment_method, memo, subscribe_active, alarm_active) " +
                "VALUES ('유튜브 프리미엄', 'OTT', 11900, '매월', '2026-11-25', '2026-01-25', '체크카드', '가족 공유', 1, 1);");


        sqLiteDatabase.execSQL("INSERT INTO Subscription (Name, Category, amount, payment_cycle, billing_day, startPayment_day, payment_method, memo, subscribe_active, alarm_active) " +
                "VALUES ('ChatGPT Plus', 'AI', 5800, '매월', '2026-11-10', '2026-02-10', '카카오페이', '업무용', 1, 1);");
        // 구독 결제 더미 데이터 추가

        sqLiteDatabase.execSQL(
                "INSERT INTO PaymentHistory " +
                        "(subscription_id, paid_date, paid_amount) " +
                        "VALUES (1, '2026-09-15', 4900);"
        );

        sqLiteDatabase.execSQL(
                "INSERT INTO PaymentHistory " +
                        "(subscription_id, paid_date, paid_amount) " +
                        "VALUES (1, '2026-10-15', 4900);"
        );

        sqLiteDatabase.execSQL(
                "INSERT INTO PaymentHistory " +
                        "(subscription_id, paid_date, paid_amount) " +
                        "VALUES (2, '2026-09-25', 11900);"
        );

        sqLiteDatabase.execSQL(
                "INSERT INTO PaymentHistory " +
                        "(subscription_id, paid_date, paid_amount) " +
                        "VALUES (2, '2026-10-25', 11900);"
        );

        sqLiteDatabase.execSQL(
                "INSERT INTO PaymentHistory " +
                        "(subscription_id, paid_date, paid_amount) " +
                        "VALUES (3, '2026-09-10', 5800);"
        );

        sqLiteDatabase.execSQL(
                "INSERT INTO PaymentHistory " +
                        "(subscription_id, paid_date, paid_amount) " +
                        "VALUES (3, '2026-10-10', 5800);"
        );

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
            // 임시 구독 정보 삭제
            if (!deletePendingSubscription(id)) {
                return false;
            }

            // 구독 정보 추가
            long subscriptionId = insertSubscription(subscription);

            if (subscriptionId == -1) {
                return false;
            }

            // 결제 이력 추가
            if (!insertPaymentHistory(subscriptionId,
                    subscription.getStartPaymentDay(),
                    subscription.getAmount())) {
                return false;
            }

            // 트랜잭션 성공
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
        try (Cursor cursor = getReadableDatabase().query("Subscription", null, selection, args,
                null, null, null)) {
            while (cursor.moveToNext()) {

                Integer id = getSafeInt(cursor, "id");
                String name = getSafeString(cursor, "Name");
                String category = getSafeString(cursor, "Category");
                long amount = getSafeLong(cursor, "amount");
                String payment_cycle = getSafeString(cursor, "payment_cycle");
                String billing_day = getSafeString(cursor, "billing_day");
                String startPayment_day = getSafeString(cursor, "startPayment_day");
                String payment_method = getSafeString(cursor, "payment_method");
                String memo = getSafeString(cursor, "memo");
                Integer subscribe_active = getSafeInt(cursor, "subscribe_active");
                Integer alarm_active = getSafeInt(cursor, "alarm_active");

                Subscription subscription = new Subscription(
                        id, name, category, amount, payment_cycle, billing_day,
                        startPayment_day, payment_method, memo,
                        subscribe_active, alarm_active
                );

                subList.add(subscription);
            }
        }
        return subList;
    }

    public List<PaymentHistory> getPaymentHistories(
            String startDate,
            String endDate) {

        List<PaymentHistory> list = new ArrayList<>();

        SQLiteDatabase db = this.getReadableDatabase();

        String sql =
                "SELECT h.id, h.subscription_id, " +
                        "s.Name AS subscription_name, " +
                        "s.Category AS category, " +
                        "s.payment_method AS payment_method, " +
                        "h.paid_date, h.paid_amount " +
                        "FROM PaymentHistory h " +
                        "LEFT JOIN Subscription s " +
                        "ON h.subscription_id = s.id ";

        String[] args = null;

        if (startDate != null && endDate != null) {

            sql += "WHERE h.paid_date >= ? AND h.paid_date < ? ";

            args = new String[]{startDate, endDate};
        }

        sql += "ORDER BY h.paid_date DESC";

        Cursor cursor = db.rawQuery(sql, args);

        try {
            while (cursor.moveToNext()) {

                PaymentHistory history = new PaymentHistory(
                        getSafeInt(cursor, "id"),
                        getSafeInt(cursor, "subscription_id"),
                        getSafeString(cursor, "subscription_name"),
                        getSafeString(cursor, "category"),
                        getSafeString(cursor, "payment_method"),
                        getSafeString(cursor, "paid_date"),
                        getSafeLong(cursor, "paid_amount")
                );

                list.add(history);
            }
        } finally {
            cursor.close();
        }

        return list;
    }


    // id를 통해서 해당되는 Subscription 열 DB에서 삭제
    public boolean deleteSubscriptionById(int id){
        SQLiteDatabase db = this.getWritableDatabase();

        int result = db.delete(
                "Subscription",
                "id = ?",
                new String[]{String.valueOf(id)}
        );

        if(result == 1)
            return true;
        else
            return false;
    }

    // subscription id를 통해서 해당되는 PaymentHistory 열 DB에서 삭제
    public boolean deletePaymentHistoryById(int id){
        SQLiteDatabase db = this.getWritableDatabase();

        int result = db.delete(
                "PaymentHistory",
                "subscription_id = ?",
                new String[]{String.valueOf(id)}
        );

        if(result >= 1)
            return true;
        else
            return false;
    }

    // 직접 등록한 구독은 시작일부터 오늘까지의 결제 이력을 함께 저장한다.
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

    // Subscription 객체를 DB에 삽입
    public long insertSubscription(Subscription subscription){

        SQLiteDatabase db = this.getWritableDatabase();
        SQLiteStatement stmt = null;

        try {

            String sql = "INSERT INTO Subscription (Name, Category, amount, payment_cycle, billing_day, startPayment_day, payment_method, memo, subscribe_active, alarm_active) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            stmt = db.compileStatement(sql);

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

        } finally {
            if (stmt != null) {
                stmt.close();
            }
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
                boolean scheduleChanged =
                        !Objects.equals(cursor.getString(0), subscription.getStartPaymentDay())
                                || !Objects.equals(cursor.getString(1), subscription.getPaymentCycle());
                boolean reactivated = cursor.getInt(3) != 1
                        && Integer.valueOf(1).equals(subscription.getSubscribeActive());
                if (scheduleChanged || (reactivated && isMissingOrOverdue(cursor.getString(2), today))) {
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

    // 첫 결제일을 기준으로 계산해 2월 말일을 지나도 원래 결제일로 돌아온다.
    private boolean recordPayments(long id, Subscription item, LocalDate first, LocalDate next) {
        Set<String> recorded = new HashSet<>();
        // 기존 구독의 이력은 날짜만 확인하고 당시 결제 금액은 그대로 둔다.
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

    // Subscription에 해당되는 PaymentHistory 추가
    public boolean insertPaymentHistory(long subscription_id, String paid_date, long paid_amount){

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues contentValues = new ContentValues();
        contentValues.put("subscription_id", subscription_id);
        contentValues.put("paid_date", paid_date);
        contentValues.put("paid_amount", paid_amount);

        long result = db.insert(
                "PaymentHistory",
                null,
                contentValues
        );

        if(result != -1)
            return true;
        else
            return false;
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
