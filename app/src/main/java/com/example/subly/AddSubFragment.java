package com.example.subly;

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

        view.findViewById(R.id.AddSub_Button).setOnClickListener(this);
    }

    @Override
    public void onClick(View view) {

        Subscription subscription;

        if(view.getId() == R.id.AddSub_Button){

            View root = requireView();
            dbHelper = new DBHelper(requireContext());

            String name = ((EditText) root.findViewById(R.id.AddSub_subscribeName)).getText().toString();
            long amount = Integer.valueOf(((EditText) root.findViewById(R.id.AddSub_subscribeAmount)).getText().toString());
            String category = ((Spinner) root.findViewById(R.id.spinner_subscribeCategory)).getSelectedItem().toString();
            String cycle = ((Spinner) root.findViewById(R.id.spinner_subscribePayCycle)).getSelectedItem().toString();
            String payStartDay = ((EditText) root.findViewById(R.id.AddSub_subscribePaymentStartDay)).getText().toString();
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
    }
}
