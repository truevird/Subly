package com.example.subly;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.ImageButton;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this, SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    1002
            );
        }
        AlarmScheduler.addSchedule(this);

        if (savedInstanceState == null) replaceFragment(new HomeFragment(), "home");

        findViewById(R.id.homeBtn).setOnClickListener(v -> replaceFragment(new HomeFragment(), "home"));
        findViewById(R.id.calendarBtn).setOnClickListener(v -> replaceFragment(new CalendarFragment(), "calendar"));
        findViewById(R.id.analyzeBtn).setOnClickListener(v -> replaceFragment(new AnalyzeFragment(), "analyze"));
        findViewById(R.id.addSubBtn).setOnClickListener(v -> replaceFragment(new AddSubFragment(), "addsub"));
        findViewById(R.id.settingBtn).setOnClickListener(v -> replaceFragment(new SettingFragment(), "setting"));

    }

    // 화면을 교체하는 기능은 현재 Activity의 FragmentManager를 사용
    public void replaceFragment(Fragment fragment, String tag) {
        FragmentManager manager = getSupportFragmentManager();
        FragmentTransaction transaction = manager.beginTransaction();
        transaction.replace(R.id.frame_container, fragment, tag);
        transaction.commitAllowingStateLoss();
    }

    // 구독 결제 주기를 기준으로 1년 예상 금액을 계산
    public static long getYearlyAmount(Subscription item) {
        if (item == null) return 0;
        long amount = item.getAmount();
        String cycle = item.getPaymentCycle();

        if ("매월".equals(cycle)) return amount * 12;
        else if ("매년".equals(cycle)) return amount;
        return 0;
    }


    // 현재 날짜를 기준으로 D-Day를 계산
    public static String getDday(LocalDate date) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), date);

        if (days == 0) return "D-Day";
        else if(days > 0) return "D-" + days;
        else return "D+" + Math.abs(days);
    }

    // 활성 구독 여부를 null 안전하게 확인
    public static boolean isActiveSubscription(Subscription item) {
        return item != null && Integer.valueOf(1).equals(item.getSubscribeActive());
    }

    // 구독의 다음 결제일이 선택한 달에 포함되는지 확인
    public static boolean isBillingInMonth(Subscription item, YearMonth month) {
        if (item == null || item.getBillingDay() == null || month == null) return false;
        return YearMonth.from(LocalDate.parse(item.getBillingDay())).equals(month);
    }

    // 월 이동 버튼의 활성화 상태와 색상을 함께 변경
    public static void setMonthNextButtonEnabled(ImageButton button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1.0f : 0.45f);
        button.setImageTintList(ColorStateList.valueOf(enabled ? Color.DKGRAY : Color.LTGRAY));
    }

}
