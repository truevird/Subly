package com.example.subly;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Calendar;
import java.util.Locale;

public class AddSubFragment extends Fragment implements View.OnClickListener{

    Subscription subscription;
    DBHelper dbHelper;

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

        Spinner category_spinner = view.findViewById(R.id.spinner_subscribeCategory);

        // Fragment는 Context가 아니므로 requireContext로 Fragment를 불러온 Activity의 Context를 가져와야 함.
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.subscribe_category,
                android.R.layout.simple_spinner_item
        );

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        category_spinner.setAdapter(adapter);

        Spinner cycle_spinner = view.findViewById(R.id.spinner_subscribePayCycle);

        adapter = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.subscribe_cycle,
                android.R.layout.simple_spinner_item
        );

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        cycle_spinner.setAdapter(adapter);
        EditText dateText = view.findViewById(R.id.AddSub_subscribePaymentStartDay);
        dateText.setFocusable(false);
        dateText.setClickable(true);
        dateText.setOnClickListener(this);

        view.findViewById(R.id.AddSub_Button).setOnClickListener(this);
        view.findViewById(R.id.datepick).setOnClickListener(this);
    }

    @Override
    public void onClick(View view) {

        Subscription subscription;

        if(view.getId() == R.id.AddSub_Button){

            View root = requireView();
            EditText nameEdit = root.findViewById(R.id.AddSub_subscribeName);
            EditText amountEdit = root.findViewById(R.id.AddSub_subscribeAmount);
            EditText payStartDayEdit = root.findViewById(R.id.AddSub_subscribePaymentStartDay);

            String name = nameEdit.getText().toString().trim();
            String amountStr = amountEdit.getText().toString().trim();
            String payStartDay = payStartDayEdit.getText().toString().trim();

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
            if (payStartDay.isEmpty()) {
                payStartDayEdit.setError("결제 시작일을 선택하세요");
                if (firstErrorView == null) firstErrorView = payStartDayEdit;
                hasError = true;
            }

            if (hasError) {
                firstErrorView.requestFocus();
                return;
            }

            dbHelper = new DBHelper(requireContext());

            long amount = Long.parseLong(amountStr);
            String category = ((Spinner) root.findViewById(R.id.spinner_subscribeCategory)).getSelectedItem().toString();
            String cycle = ((Spinner) root.findViewById(R.id.spinner_subscribePayCycle)).getSelectedItem().toString();
            String paymentMethod = ((EditText) root.findViewById(R.id.AddSub_subscribePaymentMethod)).getText().toString();
            String memo = ((EditText) root.findViewById(R.id.AddSub_subscribeMemo)).getText().toString();
            int subscribeActive = ((CheckBox) root.findViewById(R.id.AddSub_subscribeActive)).isChecked() ? 1 : 0;
            int alarmActive = ((CheckBox) root.findViewById(R.id.AddSub_subscribeAlarmActivate)).isChecked() ? 1 : 0;

            subscription = new Subscription(name, category, amount, cycle, payStartDay, paymentMethod, memo, subscribeActive, alarmActive);

            if(dbHelper.insertSubscription(subscription)){
                Toast.makeText(requireContext().getApplicationContext(),"생성 성공", Toast.LENGTH_SHORT).show();
            }else{
                Toast.makeText(requireContext().getApplicationContext(),"생성 실패", Toast.LENGTH_SHORT).show();
            }
        }


        if(view.getId()==R.id.datepick||view.getId()==R.id.AddSub_subscribePaymentStartDay){
            Calendar calendar = Calendar.getInstance();
            EditText dateText = requireView().findViewById(R.id.AddSub_subscribePaymentStartDay);
            int cyear = calendar.get(Calendar.YEAR);
            int cmonth = calendar.get(Calendar.MONTH);
            int cdayOfMonth = calendar.get(Calendar.DAY_OF_MONTH);
            DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(), (view1, year, month, dayOfMonth) -> {
                dateText.setText(String.format(Locale.KOREA, "%04d-%02d-%02d",year,month+1,dayOfMonth));
                dateText.setError(null);
            },cyear,cmonth,cdayOfMonth);
            datePickerDialog.show();

        }

    }
}