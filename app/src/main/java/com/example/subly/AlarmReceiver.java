package com.example.subly;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AlarmReceiver extends BroadcastReceiver {

    DBHelper dbHelper;
    String CHANNEL_ID = "subscription_alarm";
    // SharedPreferences 설정
    private static final String PREF_NAME = "subly_settings";
    private static final String KEY_ALARM_DAYS = "alarm_days";

    public void onReceive(Context context, Intent intent) {

        AlarmScheduler.addSchedule(context);
        dbHelper = new DBHelper(context);

        try {

            LocalDate today = LocalDate.now();

            dbHelper.updateExpiredSubscription(today.toString());

            List<Subscription> subList = dbHelper.getAllSubscriptions();

            // SharedPreferences에서 알람 주기 가져오기
            SharedPreferences preferences =
                    context.getSharedPreferences(
                            PREF_NAME,
                            Context.MODE_PRIVATE
                    );

            // 기본값은 7일 전, 1일 전
            Set<String> defaultDays = new HashSet<>(Arrays.asList("7", "1"));

            Set<String> savedDays = preferences.getStringSet(KEY_ALARM_DAYS, defaultDays);

            // 저장된 알람 주기 복사, 변경된게 없으면 기존 1일전, 7일전 고정
            Set<String> reminderDays = savedDays == null  ? defaultDays : new HashSet<>(savedDays);


            for (Subscription item : subList) {
                if (!Integer.valueOf(1).equals(item.getSubscribeActive())
                        || !Integer.valueOf(1).equals(item.getAlarmActive())) {
                    continue;
                }

                LocalDate billingDate = LocalDate.parse(item.getBillingDay());
                long remainingDays = ChronoUnit.DAYS.between(today, billingDate);

                if (reminderDays.contains(String.valueOf(remainingDays))) {
                    showNotification(context.getApplicationContext(), item, remainingDays);
                }
            }
        } finally {
            dbHelper.close();
        }
    }

    private void showNotification(Context applicationContext, Subscription item, long remainingDays) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && applicationContext.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManager notificationManager = (NotificationManager) applicationContext.getSystemService(applicationContext.NOTIFICATION_SERVICE);

        NotificationChannel notificationChannel = new NotificationChannel(
                CHANNEL_ID, "구독 결제 알림",notificationManager.IMPORTANCE_DEFAULT
        );

        String message =
                "결제일까지 " + remainingDays + "일 남았어요.\n"+
                "결제 예정 금액: " + item.getAmount() + "원";

        Notification notification =
                new Notification.Builder(applicationContext, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_bell)
                        .setContentTitle(item.getName() + " 결제 예정")
                        .setContentText(message)
                        .setStyle(new Notification.BigTextStyle().bigText(message))
                        .build();

        notificationManager.createNotificationChannel(notificationChannel);

        notificationManager.notify(CHANNEL_ID, item.getId(), notification);
    }
}
