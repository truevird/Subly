package com.example.subly;

import android.app.Dialog;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;


public class HomeFragment extends Fragment {
    DBHelper dbHelper;
    RecyclerviewAdapter1 adapter1;
    RecyclerviewAdapter2 adapter2;
    TextView paid;
    TextView total_price;
    TextView more;
    TextView cd_text;
    TextView cd_type;
    TextView cd_price;
    TextView cd_cycle;
    TextView cd_day;
    TextView cd_nextpay;
    TextView cd_pay_method;
    TextView cd_memo;

    public HomeFragment(){

    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.home_fragment,container,false);
        dbHelper = new DBHelper(requireContext());

        final Dialog detailDialog = new Dialog(requireContext());
        detailDialog.setContentView(R.layout.custom_dialog);
        detailDialog.setTitle("상세 화면");
        cd_text = detailDialog.findViewById(R.id.cd_name);
        cd_type = detailDialog.findViewById(R.id.cd_type);
        cd_price = detailDialog.findViewById(R.id.cd_price);
        cd_cycle = detailDialog.findViewById(R.id.cd_cycle);
        cd_day = detailDialog.findViewById(R.id.cd_day);
        cd_nextpay = detailDialog.findViewById(R.id.cd_nextpay);
        cd_pay_method = detailDialog.findViewById(R.id.cd_paymethod);
        cd_memo = detailDialog.findViewById(R.id.cd_memo);

        detailDialog.findViewById(R.id.cd_delete).setOnClickListener(v1 -> detailDialog.dismiss());
        detailDialog.findViewById(R.id.cd_change).setOnClickListener(v1 -> detailDialog.dismiss());

        List<Subscription> data = dbHelper.getAllSubscriptions();

        adapter1 = new RecyclerviewAdapter1(requireContext(),data);
        RecyclerView recyclerView1 = view.findViewById(R.id.recyclerview1);
        recyclerView1.setLayoutManager(new GridLayoutManager(requireContext(),1));
        recyclerView1.setAdapter(adapter1);
        adapter1.setmClickListener((view1, item) -> {
            cd_text.setText(item.getName());
            cd_type.setText(item.getCategory());
            cd_price.setText(String.valueOf(item.getAmount())+"원");
            cd_cycle.setText(item.getPaymentCycle()+" ");
            cd_day.setText(item.getBillingDay()+"일");
            cd_nextpay.setText(calculateNextBillingDate(item));
            cd_pay_method.setText(item.getPaymentMethod());
            cd_memo.setText(item.getMemo());
            detailDialog.show();
        });
        adapter2 = new RecyclerviewAdapter2(requireContext(),data);
        RecyclerView recyclerView2 = view.findViewById(R.id.recyclerview2);
        recyclerView2.setLayoutManager(new GridLayoutManager(requireContext(),1));
        recyclerView2.setAdapter(adapter2);
        adapter2.setmClickListener((view1, item) -> {
            cd_text.setText(item.getName());
            cd_type.setText(item.getCategory());
            cd_price.setText(String.valueOf(item.getAmount())+"원");
            cd_cycle.setText(item.getPaymentCycle()+" ");
            cd_day.setText(item.getBillingDay()+"일");
            cd_nextpay.setText(calculateNextBillingDate(item));
            cd_pay_method.setText(item.getPaymentMethod());
            cd_memo.setText(item.getMemo());
            detailDialog.show();
        });
        View rv2 = view.findViewById(R.id.rv2);
        more = view.findViewById(R.id.viewmore);


        more.setOnClickListener(v -> {
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) rv2.getLayoutParams();
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            rv2.setLayoutParams(params);
            more.setVisibility(View.GONE);


        });
        paid = view.findViewById(R.id.paid);
        total_price = view.findViewById(R.id.total_price);

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        List<Subscription> data = dbHelper.getAllSubscriptions();
        adapter1.updateData(data);
        adapter2.updateData(data);
        if(data.size()<=3){
            more.setVisibility(View.GONE);
        }

        Calendar today = Calendar.getInstance();
        int currentDay = today.get(Calendar.DAY_OF_MONTH);
        int currentMonth = today.get(Calendar.MONTH) + 1;

        int year = today.get(Calendar.YEAR);
        Calendar month = Calendar.getInstance();
        int maxDay = month.getActualMaximum(Calendar.DAY_OF_MONTH);
        long totalAmount = 0;
        long paidAmount = 0;
        int paidCount = 0;

        for (Subscription item : data) {
            if (item.getSubscribeActive()==0) continue;
            int dueDay = 0;
            if ("매월".equalsIgnoreCase(item.getPaymentCycle())) {
                totalAmount += item.getAmount();
                dueDay = Math.min(Integer.parseInt(item.getBillingDay()), maxDay);
            }

            else if ("매년".equalsIgnoreCase(item.getPaymentCycle())) {
                totalAmount += item.getAmount() / 12;
                if (Integer.parseInt(item.getBillingMonth()) == currentMonth) {
                    dueDay = Math.min(Integer.parseInt(item.getBillingDay()), maxDay);
                }
            }
            if (dueDay > 0 && dueDay <= currentDay) {
                paidCount++;
                paidAmount += item.getAmount();
            }
        }

        paid.setText(String.valueOf(paidAmount)  );
        total_price.setText(String.valueOf(totalAmount));

    }
    public String calculateNextBillingDate(Subscription item) {
        Calendar target = getNextBillingCalendar(item);
        int year = target.get(Calendar.YEAR);
        int month = target.get(Calendar.MONTH) + 1;
        int day = target.get(Calendar.DAY_OF_MONTH);
        return year + "년 " + month + "월 " + day + "일";
    }
    private Calendar createPaymentDate(int year, int month, int billingDay) {
        Calendar date = Calendar.getInstance();
        date.clear();
        date.set(year, month - 1, 1);
        int maxDay = date.getActualMaximum(Calendar.DAY_OF_MONTH );
        int validDay = Math.min(billingDay, maxDay);
        date.set(Calendar.DAY_OF_MONTH, validDay);
        return date;
    }
    private Calendar getNextBillingCalendar(Subscription item) {
        Calendar today = Calendar.getInstance();

        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        int year = today.get(Calendar.YEAR);
        int month = today.get(Calendar.MONTH) + 1;
        int billingDay = Integer.parseInt(item.getBillingDay());

        Calendar target= null;
        if ("매월".equals(item.getPaymentCycle())) {
            target = createPaymentDate(year, month, billingDay);
            if (target.before(today)) {
                Calendar nextMonth = (Calendar) today.clone();
                nextMonth.add(Calendar.MONTH, 1);
                target = createPaymentDate(nextMonth.get(Calendar.YEAR), nextMonth.get(Calendar.MONTH) + 1, billingDay);
            }
        }
        else if ("매년".equals(item.getPaymentCycle())) {
            int billingMonth = Integer.parseInt(item.getBillingMonth());
            target = createPaymentDate( year, billingMonth, billingDay);
            if (target.before(today)) {
                target = createPaymentDate(year + 1, billingMonth, billingDay);
            }
        }
        return target;
    }
}
