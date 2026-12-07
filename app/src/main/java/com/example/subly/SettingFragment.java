package com.example.subly;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class SettingFragment extends Fragment {
    private final ActivityResultLauncher<String> smsPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> updateSmsPermissionButton()
    );

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.setting_fragment,container,false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.enable_sms_detection).setOnClickListener(
                v -> smsPermission.launch(Manifest.permission.RECEIVE_SMS)
        );
    }

    @Override
    public void onResume() {
        super.onResume();
        updateSmsPermissionButton();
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
