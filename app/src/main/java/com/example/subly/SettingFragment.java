package com.example.subly;

import android.Manifest;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationManagerCompat;
import androidx.fragment.app.Fragment;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class SettingFragment extends Fragment {

    private static final int REQUEST_PERMISSION = 1001;

    // SharedPreferences 설정
    private static final String PREF_NAME = "subly_settings";
    private static final String KEY_ALARM_DAYS = "alarm_days";

    private TextView permissionStatusText;
    private TextView versionText;
    private TextView alarmDaysText;

    private final ActivityResultLauncher<String> smsPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> updateSmsPermissionButton()
    );

    public SettingFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.setting_fragment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        permissionStatusText = view.findViewById(R.id.permissionStatusText);
        versionText = view.findViewById(R.id.versionText);
        alarmDaysText = view.findViewById(R.id.alarmDaysText);

        // 현재 버전 표시
        versionText.setText("현재 버전: 1.0");

        updatePermissionStatus();
        updateAlarmDaysText();

        // 필요 권한 확인 및 설정
        view.findViewById(R.id.btnPermission).setOnClickListener(v -> checkPermission());
        // DB 초기화
        view.findViewById(R.id.btnResetDatabase).setOnClickListener(v -> confirmDatabaseReset());
        // 알람 주기 설정
        view.findViewById(R.id.btnAlarmDays).setOnClickListener(v -> showAlarmDaysDialog());
        view.findViewById(R.id.enable_sms_detection).setOnClickListener(v -> smsPermission.launch(Manifest.permission.RECEIVE_SMS));
    }

    @Override
    public void onResume() {
        super.onResume();
        updatePermissionStatus();
        updateAlarmDaysText();
        updateSmsPermissionButton();
    }


    // 필요 권한 확인
    private void checkPermission() {

        // Android 13 이상 알림 권한
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (requireContext().checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_PERMISSION);
                return;
            }
        }

        // 앱 자체 알림 허용 여부 확인
        if (!NotificationManagerCompat.from(requireContext()).areNotificationsEnabled()) {
            //알림권한 설정화면으로 이동
            Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
            startActivity(intent);
            return;
        }

        // Android 12 이상 정확한 알람 권한
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) requireContext().getSystemService(Context.ALARM_SERVICE);
            if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + requireContext().getPackageName()));
                startActivity(intent);
                return;
            }
        }
        Toast.makeText(requireContext(), "필요한 권한이 모두 허용되어 있습니다.", Toast.LENGTH_SHORT).show();
    }


    // 권한 상태 표시
    private void updatePermissionStatus() {

        if (permissionStatusText == null || !isAdded()) return;

        boolean notificationGranted;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationGranted = requireContext().checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        } else {
            notificationGranted = NotificationManagerCompat.from(requireContext()).areNotificationsEnabled();
        }

        boolean exactAlarmGranted = true;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) requireContext().getSystemService(Context.ALARM_SERVICE);
            exactAlarmGranted = alarmManager != null && alarmManager.canScheduleExactAlarms();
        }
        permissionStatusText.setText("알림 권한: " + (notificationGranted ? "허용" : "미허용") + "\n정확한 알람 권한: " + (exactAlarmGranted ? "허용" : "미허용"));
    }

    // 알림 권한 요청 결과
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_PERMISSION) {

            updatePermissionStatus();

            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 알림 권한 허용 후 나머지 권한 확인
                checkPermission();

            } else {
                Toast.makeText(requireContext(), "알림 권한이 허용되지 않았습니다.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // DB 초기화 확인
    private void confirmDatabaseReset() {
        new AlertDialog.Builder(requireContext()).setTitle("DB 초기화").setMessage("저장된 모든 구독 정보와 결제 기록을 삭제하시겠습니까?").setNegativeButton("취소", null).setPositiveButton("초기화", (dialog, which) -> resetDatabase()).show();
    }

    // DB 데이터 전체 삭제
    private void resetDatabase() {

        DBHelper dbHelper = new DBHelper(requireContext());
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.beginTransaction();

            try {
                // 결제 기록 먼저 삭제
                db.delete("PaymentHistory", null, null);
                // 구독 정보 삭제
                db.delete("Subscription", null, null);
                // 자동 증가 ID 초기화
                db.execSQL("DELETE FROM sqlite_sequence WHERE name IN ('Subscription', 'PaymentHistory')");
                db.setTransactionSuccessful();

            } finally {
                db.endTransaction();
            }
            Toast.makeText(requireContext(), "DB 초기화가 완료되었습니다.", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(requireContext(), "DB 초기화에 실패했습니다.", Toast.LENGTH_SHORT).show();

        } finally {
            dbHelper.close();
        }
    }

    // 알람 주기 설정 다이얼로그
    private void showAlarmDaysDialog() {
        String[] labels = {"7일 전", "3일 전", "1일 전"};
        String[] values = {"7", "3", "1"};

        Set<String> savedDays = getAlarmDays();
        boolean[] checked = new boolean[values.length];

        for (int i = 0; i < values.length; i++) {
            checked[i] = savedDays.contains(values[i]);
        }
        Set<String> selectedDays = new HashSet<>(savedDays);

        new AlertDialog.Builder(requireContext()).setTitle("알람 주기 설정")
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                    if (isChecked)selectedDays.add(values[which]);
                    else selectedDays.remove(values[which]);
                })
                .setNegativeButton("취소", null)
                .setPositiveButton("저장", (dialog, which) -> {
                    // SharedPreferences에 저장
                    requireContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putStringSet(KEY_ALARM_DAYS, new HashSet<>(selectedDays)).apply();
                    updateAlarmDaysText();
                    Toast.makeText(requireContext(), "알람 주기를 저장했습니다.", Toast.LENGTH_SHORT).show();
                }).show();
    }

    // 저장된 알람 주기 가져오기
    private Set<String> getAlarmDays() {
        Set<String> defaultDays = new HashSet<>(Arrays.asList("7", "1"));
        Set<String> savedDays = requireContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getStringSet(KEY_ALARM_DAYS, defaultDays);
        return savedDays == null ? defaultDays : new HashSet<>(savedDays);
    }

    // 현재 알람 주기 표시
    private void updateAlarmDaysText() {

        if (alarmDaysText == null || !isAdded()) return;

        Set<String> days = getAlarmDays();
        StringBuilder result = new StringBuilder("알림 시점: ");

        if (days.contains("7")) result.append("7일 전, ");
        if (days.contains("3")) result.append("3일 전, ");
        if (days.contains("1")) result.append("1일 전, ");

        if (result.toString().equals("알림 시점: ")) {
            result.append("설정 안 함");
        } else {
            result.setLength(result.length() - 2);
        }

        alarmDaysText.setText(result.toString());
    }

    private void updateSmsPermissionButton() {
        View view = getView();
        if (view == null) {
            return;
        }
        boolean granted = requireContext().checkSelfPermission(Manifest.permission.RECEIVE_SMS)
                == PackageManager.PERMISSION_GRANTED;
        Button button = view.findViewById(R.id.enable_sms_detection);
        button.setText(granted ? R.string.sms_detection_enabled : R.string.sms_detection_enable);
        button.setEnabled(!granted);
    }

}
