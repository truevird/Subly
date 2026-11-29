package com.example.subly;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import java.text.NumberFormat;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right,systemBars.bottom);
            return insets;
        });
        if (savedInstanceState == null) {
            replaceFragment(new HomeFragment(), "home");
        }
        findViewById(R.id.homeBtn).setOnClickListener(v -> replaceFragment(new HomeFragment(),"home"));
        findViewById(R.id.calendarBtn).setOnClickListener(v -> replaceFragment(new CalendarFragment(),"calendar"));
        findViewById(R.id.analyzeBtn).setOnClickListener(v -> replaceFragment(new AnalyzeFragment(),"analyze"));
        findViewById(R.id.addSubBtn).setOnClickListener(v -> replaceFragment(new AddSubFragment(),"addsub"));
        findViewById(R.id.settingBtn).setOnClickListener(v -> replaceFragment(new SettingFragment(),"setting"));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    1002
            );
        }
        AlarmScheduler.addSchedule(this);
    }

    private void replaceFragment(Fragment fragment, String tag) {
        FragmentManager manager = getSupportFragmentManager();
        FragmentTransaction ft = manager.beginTransaction();
        ft.replace(R.id.frame_container,fragment,tag);
        ft.commitAllowingStateLoss();
    }

    static public long getYearlyAmount(Subscription item) {

        long amount = item.getAmount();
        String cycle = item.getPaymentCycle();

        if ("매월".equals(cycle)) {
            return amount * 12;
        }
        else if ("매년".equals(cycle)) {
            return amount;
        }

        return 0;
    }
    static public String formatAmount(long amount) {
        return NumberFormat.getNumberInstance(Locale.KOREA).format(amount);
    }
}
