package com.example.subly;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "subscription_alarm";
    private static final String PREF_NAME = "subly_settings";
    private static final String KEY_ALARM_DAYS = "alarm_days";

    public static void addSchedule(Context context) {
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime nextNoon = now.toLocalDate().atTime(12, 0).atZone(now.getZone());
        if (!nextNoon.isAfter(now)) {
            nextNoon = nextNoon.plusDays(1);
        }

        long triggerTime = nextNoon.toInstant().toEpochMilli();
        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        addSchedule(context);

        LocalDate today = LocalDate.now();
        List<Subscription> subList;
        try (DBHelper dbHelper = new DBHelper(context)) {
            dbHelper.updateExpiredSubscription(today.toString());
            subList = dbHelper.getAllSubscriptions();
        }

        Set<String> reminderDays = getReminderDays(context);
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
    }

    private Set<String> getReminderDays(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        Set<String> savedDays = preferences.getStringSet(KEY_ALARM_DAYS, null);
        return savedDays == null ? new HashSet<>(Arrays.asList("7", "1")) : savedDays;
    }

    private void showNotification(Context applicationContext, Subscription item, long remainingDays) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManager notificationManager = applicationContext.getSystemService(NotificationManager.class);
        if (notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            NotificationChannel notificationChannel = new NotificationChannel(
                    CHANNEL_ID, "구독 결제 알림", NotificationManager.IMPORTANCE_DEFAULT
            );
            notificationManager.createNotificationChannel(notificationChannel);
        }

        String message = "결제일까지 " + remainingDays + "일 남았어요.\n"
                + "결제 예정 금액: " + item.getAmount() + "원";
        Notification notification = new Notification.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(item.getName() + " 결제 예정")
                .setContentText(message)
                .setStyle(new Notification.BigTextStyle().bigText(message))
                .build();

        notificationManager.notify(CHANNEL_ID, item.getId(), notification);
    }
}
