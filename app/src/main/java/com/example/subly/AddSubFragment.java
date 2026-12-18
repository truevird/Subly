package com.example.subly;

import android.app.DatePickerDialog;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class AddSubFragment extends Fragment {

    private LocalDate startDay;

    public AddSubFragment() {
        super(R.layout.addsub_fragment);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RadioGroup cycleGroup = view.findViewById(R.id.cycleGroup);
        cycleGroup.setOnCheckedChangeListener((group, checkedId) -> showStartDay(view));
        view.findViewById(R.id.datepick).setOnClickListener(v -> showDatePicker(view));
        view.findViewById(R.id.AddSub_Button).setOnClickListener(v -> addSubscription(view));
    }

    private void addSubscription(View root) {
        Subscription subscription = readSubscription(root);
        if (subscription == null) {
            return;
        }

        boolean saved = saveSubscription(subscription);
        Toast.makeText(requireContext(), saved ? "생성 성공" : "생성 실패", Toast.LENGTH_SHORT).show();
        if (saved) {
            resetForm(root);
        }
    }

    @Nullable
    private Subscription readSubscription(View root) {
        EditText nameEdit = root.findViewById(R.id.AddSub_subscribeName);
        EditText amountEdit = root.findViewById(R.id.AddSub_subscribeAmount);
        TextView payStartDayText = root.findViewById(R.id.AddSub_subscribePaymentStartDay);

        String name = nameEdit.getText().toString().trim();
        String amountStr = amountEdit.getText().toString().trim();
        long amount;
        try {
            amount = Long.parseLong(amountStr);
        } catch (NumberFormatException e) {
            amount = -1;
        }

        TextView firstErrorView = null;
        if (name.isEmpty()) {
            nameEdit.setError("서비스 이름을 입력하세요");
            firstErrorView = nameEdit;
        }
        if (amount < 0) {
            amountEdit.setError(amountStr.isEmpty() ? "결제 금액을 입력하세요" : getString(R.string.pending_invalid_amount));
            if (firstErrorView == null) firstErrorView = amountEdit;
        }
        if (startDay == null) {
            payStartDayText.setError("결제 시작일을 선택하세요");
            Toast.makeText(requireContext(), "결제 시작일을 선택하세요", Toast.LENGTH_SHORT).show();
            if (firstErrorView == null) firstErrorView = payStartDayText;
        }
        if (firstErrorView != null) {
            firstErrorView.requestFocus();
            return null;
        }

        ChipGroup catGroup = root.findViewById(R.id.catGroup);
        Chip category = catGroup.findViewById(catGroup.getCheckedChipId());
        RadioGroup cycleGroup = root.findViewById(R.id.cycleGroup);
        RadioButton cycle = cycleGroup.findViewById(cycleGroup.getCheckedRadioButtonId());
        EditText paymentMethod = root.findViewById(R.id.AddSub_subscribePaymentMethod);
        EditText memo = root.findViewById(R.id.AddSub_subscribeMemo);
        CompoundButton subscribeActive = root.findViewById(R.id.AddSub_subscribeActive);
        CompoundButton alarmActive = root.findViewById(R.id.AddSub_subscribeAlarmActivate);

        return new Subscription(name, category.getText().toString(), amount, cycle.getText().toString(),
                startDay.toString(), paymentMethod.getText().toString(), memo.getText().toString(),
                subscribeActive.isChecked() ? 1 : 0, alarmActive.isChecked() ? 1 : 0);
    }

    private boolean saveSubscription(Subscription subscription) {
        DBHelper dbHelper = new DBHelper(requireContext());
        try {
            return dbHelper.insertManualSubscription(subscription);
        } catch (SQLiteException e) {
            Log.e("AddSubFragment", "구독과 결제 이력 저장 실패", e);
            return false;
        } finally {
            dbHelper.close();
        }
    }

    private void showDatePicker(View root) {
        LocalDate today = LocalDate.now();
        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            startDay = LocalDate.of(year, month + 1, dayOfMonth);
            showStartDay(root);
        }, today.getYear(), today.getMonthValue() - 1, today.getDayOfMonth());
        datePickerDialog.show();
    }

    private void showStartDay(View root) {
        if (startDay == null) return;

        RadioGroup cycleGroup = root.findViewById(R.id.cycleGroup);
        boolean yearly = cycleGroup.getCheckedRadioButtonId() == R.id.cycleYear;
        TextView dateText = root.findViewById(R.id.AddSub_subscribePaymentStartDay);
        TextView payHint = root.findViewById(R.id.payHint);

        dateText.setText(startDay.format(DateTimeFormatter.ofPattern("yyyy년 M월 d일 (E)", Locale.KOREAN)));
        dateText.setError(null);
        payHint.setText(yearly
                ? getString(R.string.add_year, startDay.getMonthValue(), startDay.getDayOfMonth())
                : getString(R.string.add_month, startDay.getDayOfMonth()));
    }

    private void resetForm(View root) {
        ((EditText) root.findViewById(R.id.AddSub_subscribeName)).setText("");
        ((EditText) root.findViewById(R.id.AddSub_subscribeAmount)).setText("");
        ((EditText) root.findViewById(R.id.AddSub_subscribePaymentMethod)).setText("");
        ((EditText) root.findViewById(R.id.AddSub_subscribeMemo)).setText("");

        startDay = null;
        TextView dateText = root.findViewById(R.id.AddSub_subscribePaymentStartDay);
        dateText.setText("");
        dateText.setError(null);
        ((TextView) root.findViewById(R.id.payHint)).setText(R.string.add_start_sub);

        ChipGroup catGroup = root.findViewById(R.id.catGroup);
        catGroup.check(catGroup.getChildAt(0).getId());
        ((RadioGroup) root.findViewById(R.id.cycleGroup)).check(R.id.cycleMonth);
        ((CompoundButton) root.findViewById(R.id.AddSub_subscribeActive)).setChecked(true);
        ((CompoundButton) root.findViewById(R.id.AddSub_subscribeAlarmActivate)).setChecked(true);
    }
}
