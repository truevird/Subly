package com.example.subly;

import android.app.DatePickerDialog;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import java.util.Calendar;
import java.util.Locale;

public class AddSubFragment extends Fragment implements View.OnClickListener{

    String startDay = "";

    public AddSubFragment(){

    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.addsub_fragment,container,false);
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ((RadioGroup) view.findViewById(R.id.cycleGroup)).setOnCheckedChangeListener((group, checkedId) -> showStartDay());

        view.findViewById(R.id.AddSub_Button).setOnClickListener(this);
        view.findViewById(R.id.datepick).setOnClickListener(this);
    }

    @Override
    public void onClick(View view) {

        if(view.getId() == R.id.AddSub_Button){

            View root = requireView();
            EditText nameEdit = root.findViewById(R.id.AddSub_subscribeName);
            EditText amountEdit = root.findViewById(R.id.AddSub_subscribeAmount);
            TextView payStartDayText = root.findViewById(R.id.AddSub_subscribePaymentStartDay);

            String name = nameEdit.getText().toString().trim();
            String amountStr = amountEdit.getText().toString().trim();

            boolean hasError = false;
            EditText firstErrorView = null;

            if (name.isEmpty()) {
                nameEdit.setError("서비스 이름을 입력하세요");
                firstErrorView = nameEdit;
                hasError = true;
            }
            if (amountStr.isEmpty()) {
                amountEdit.setError("결제 금액을 입력하세요");
                if (firstErrorView == null) firstErrorView = amountEdit;
                hasError = true;
            }
            if (startDay.isEmpty()) {
                payStartDayText.setError("결제 시작일을 선택하세요");
                Toast.makeText(requireContext(), "결제 시작일을 선택하세요", Toast.LENGTH_SHORT).show();
                hasError = true;
            }

            if (hasError) {
                if (firstErrorView != null) firstErrorView.requestFocus();
                return;
            }

            long amount = Long.parseLong(amountStr);
            ChipGroup catGroup = root.findViewById(R.id.catGroup);
            String category = ((Chip) root.findViewById(catGroup.getCheckedChipId())).getText().toString();
            RadioGroup cycleGroup = root.findViewById(R.id.cycleGroup);
            String cycle = ((RadioButton) root.findViewById(cycleGroup.getCheckedRadioButtonId())).getText().toString();
            String payStartDay = startDay;
            String paymentMethod = ((EditText) root.findViewById(R.id.AddSub_subscribePaymentMethod)).getText().toString();
            String memo = ((EditText) root.findViewById(R.id.AddSub_subscribeMemo)).getText().toString();
            int subscribeActive = ((CompoundButton) root.findViewById(R.id.AddSub_subscribeActive)).isChecked() ? 1 : 0;
            int alarmActive = ((CompoundButton) root.findViewById(R.id.AddSub_subscribeAlarmActivate)).isChecked() ? 1 : 0;

            Subscription subscription = new Subscription(name, category, amount, cycle, payStartDay,
                    paymentMethod, memo, subscribeActive, alarmActive);

            boolean saved;
            try (DBHelper dbHelper = new DBHelper(requireContext())) {
                saved = dbHelper.insertManualSubscription(subscription);
            } catch (SQLiteException e) {
                Log.e("AddSubFragment", "구독과 결제 이력 저장 실패", e);
                saved = false;
            }

            if (saved) {
                Toast.makeText(requireContext().getApplicationContext(),"생성 성공", Toast.LENGTH_SHORT).show();
                resetForm();
            }else{
                Toast.makeText(requireContext().getApplicationContext(),"생성 실패", Toast.LENGTH_SHORT).show();
            }
        }


        if(view.getId()==R.id.datepick||view.getId()==R.id.AddSub_subscribePaymentStartDay){
            Calendar calendar = Calendar.getInstance();
            int cyear = calendar.get(Calendar.YEAR);
            int cmonth = calendar.get(Calendar.MONTH);
            int cdayOfMonth = calendar.get(Calendar.DAY_OF_MONTH);
            DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(), (view1, year, month, dayOfMonth) -> {
                startDay = String.format(Locale.KOREA, "%04d-%02d-%02d",year,month+1,dayOfMonth);
                showStartDay();
            },cyear,cmonth,cdayOfMonth);
            datePickerDialog.show();

        }

    }

    private void showStartDay() {
        if (startDay.isEmpty()) return;
        View root = requireView();
        LocalDate date = LocalDate.parse(startDay);
        boolean yearly = ((RadioGroup) root.findViewById(R.id.cycleGroup)).getCheckedRadioButtonId() == R.id.cycleYear;
        TextView dateText = root.findViewById(R.id.AddSub_subscribePaymentStartDay);
        dateText.setText(date.format(DateTimeFormatter.ofPattern("yyyy년 M월 d일 (E)", Locale.KOREAN)));
        dateText.setError(null);
        ((TextView) root.findViewById(R.id.payHint)).setText(yearly
                ? getString(R.string.add_year, date.getMonthValue(), date.getDayOfMonth())
                : getString(R.string.add_month, date.getDayOfMonth()));
    }


    private void resetForm() {
        View root = requireView();

        // EditText 초기화
        ((EditText) root.findViewById(R.id.AddSub_subscribeName)).setText("");
        ((EditText) root.findViewById(R.id.AddSub_subscribeAmount)).setText("");
        ((EditText) root.findViewById(R.id.AddSub_subscribePaymentMethod)).setText("");
        ((EditText) root.findViewById(R.id.AddSub_subscribeMemo)).setText("");

        // 결제 시작일 초기화
        startDay = "";

        TextView dateText = root.findViewById(R.id.AddSub_subscribePaymentStartDay);
        dateText.setText("");
        dateText.setError(null);

        ((TextView) root.findViewById(R.id.payHint)).setText(R.string.add_start_sub);

        // 카테고리 초기화
        ChipGroup catGroup = root.findViewById(R.id.catGroup);
        catGroup.check(catGroup.getChildAt(0).getId());

        // 결제 주기 초기화
        RadioGroup cycleGroup = root.findViewById(R.id.cycleGroup);
        cycleGroup.check(R.id.cycleMonth);

        // 구독 활성화 및 알림 초기화
        ((CompoundButton) root.findViewById(R.id.AddSub_subscribeActive))
                .setChecked(true);

        ((CompoundButton) root.findViewById(R.id.AddSub_subscribeAlarmActivate))
                .setChecked(true);
    }
}
