package com.example.subly;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.time.ZonedDateTime;

public class AlarmScheduler {

    // 낮 12시 기준으로 DB 조회 및 갱신 , 알람 이벤트 추가 함수
    public static void addSchedule(Context context){

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);


        // 오늘 기준으로 낮 12시 설정
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime nextNoon = now.toLocalDate()
                .atTime(12, 0)
                .atZone(now.getZone());

        // 오늘 12시가 이미 되었거나 지났다면 내일로 변경
        if (!nextNoon.isAfter(now)) {
            nextNoon = nextNoon.plusDays(1);
        }

        long triggerTime = nextNoon.toInstant().toEpochMilli();

        // 예약 시간이 되면 AlarmReceiver 실행
        Intent intent = new Intent(context, AlarmReceiver.class);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !alarmManager.canScheduleExactAlarms()) {

            // 정확한 알람 권한이 없으면 지연될 수 있는 방식으로 예약
            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );

        } else {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );
        }
    }
}
