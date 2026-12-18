package com.example.subly;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class SmsReceiver extends BroadcastReceiver {

    private static final String[] COMMON_SUBSCRIPTIONS = {
            "넷플릭스", "Netflix", "유튜브 프리미엄", "YouTube Premium", "Disney+", "디즈니+",
            "티빙", "TVING", "웨이브", "Wavve", "왓챠", "WATCHA",
            "스포티파이", "Spotify", "애플 뮤직", "Apple Music", "멜론", "Melon",
            "챗GPT", "ChatGPT", "클로드", "Claude",
            "쿠팡 와우", "와우 멤버십", "네이버플러스 멤버십", "네이버 플러스 멤버십"
    };
    private static final Executor EXECUTOR = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) {
            return;
        }

        Context appContext = context.getApplicationContext();
        long receivedAt = System.currentTimeMillis();
        PendingResult result = goAsync();
        EXECUTOR.execute(() -> {
            try {
                saveCandidate(appContext, intent, receivedAt);
            } catch (SQLiteException e) {
                Log.e("SmsReceiver", "구독 후보를 저장하지 못했습니다.", e);
            } finally {
                result.finish();
            }
        });
    }

    private static String getMessageBody(Intent intent) {
        SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (messages == null) {
            return "";
        }

        StringBuilder body = new StringBuilder();
        for (SmsMessage message : messages) {
            String part = message == null ? null : message.getMessageBody();
            if (part != null) {
                body.append(part);
            }
        }
        return body.toString();
    }

    private static void saveCandidate(Context context, Intent intent, long receivedAt) {
        String body = getMessageBody(intent);
        if (body.isEmpty()) {
            return;
        }

        LocalDate receivedDate = Instant.ofEpochMilli(receivedAt)
                .atZone(ZoneId.systemDefault()).toLocalDate();
        PaymentSmsParser.ParsedPayment payment =
                PaymentSmsParser.parse(body, COMMON_SUBSCRIPTIONS, receivedDate);
        if (payment == null) {
            return;
        }

        DBHelper dbHelper = new DBHelper(context);
        try {
            dbHelper.insertPendingSubscription(
                    payment.serviceName, payment.amount, payment.paidDate, receivedAt
            );
        } finally {
            dbHelper.close();
        }
    }
}
