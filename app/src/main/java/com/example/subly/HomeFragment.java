package com.example.subly;

import static com.example.subly.MainActivity.getYearlyAmount;
import static com.example.subly.MainActivity.formatAmount;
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
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;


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
    TextView summary;
    ProgressBar progress;
    TextView nextDday;
    TextView nextTitle;
    TextView nextInfo;
    LinearLayout next;
    LinearLayout nextEmpty;

    Subscription nearestSubscription;



    NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);

    public HomeFragment(){

    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.home_fragment,container,false);
        dbHelper = new DBHelper(requireContext());
        summary = view.findViewById(R.id.summary);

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
        nextDday = view.findViewById(R.id.next_dday);
        nextTitle = view.findViewById(R.id.next_name);
        nextInfo = view.findViewById(R.id.next_info);
        next = view.findViewById(R.id.next);
        nextEmpty = view.findViewById(R.id.next_empty);

        List<Subscription> data = dbHelper.getAllSubscriptions();

        adapter1 = new RecyclerviewAdapter1(requireContext(),data);
        RecyclerView recyclerView1 = view.findViewById(R.id.recyclerview1);
        recyclerView1.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        recyclerView1.setAdapter(adapter1);
        adapter1.setmClickListener((view1, item) -> {
            cd_text.setText(item.getName());
            cd_type.setText(item.getCategory());

            cd_price.setText(nf.format(item.getAmount())+"원");
            cd_cycle.setText(item.getPaymentCycle()+" ");
            cd_day.setText(LocalDate.parse(item.getStartPaymentDay()).getDayOfMonth()+"일");
            cd_nextpay.setText(calculateNextBillingDate(item));
            cd_pay_method.setText(item.getPaymentMethod());
            cd_memo.setText(item.getMemo());

            detailDialog.findViewById(R.id.cd_delete).setOnClickListener(v1 -> {
                dbHelper.deletePaymentHistoryById(item.getId());
                dbHelper.deleteSubscriptionById(item.getId());

                adapter1.updateData(dbHelper.getAllSubscriptions());
                adapter2.updateData(dbHelper.getAllSubscriptions());

                detailDialog.dismiss();
            });
            detailDialog.findViewById(R.id.cd_change).setOnClickListener(v1 -> detailDialog.dismiss());

            detailDialog.show();
        });
        adapter2 = new RecyclerviewAdapter2(requireContext(),data);
        RecyclerView recyclerView2 = view.findViewById(R.id.recyclerview2);
        recyclerView2.setLayoutManager(new GridLayoutManager(requireContext(),1));
        recyclerView2.setAdapter(adapter2);
        adapter2.setmClickListener((view1, item) -> {
            cd_text.setText(item.getName());
            cd_type.setText(item.getCategory());
            cd_price.setText(nf.format(item.getAmount())+"원");
            cd_cycle.setText(item.getPaymentCycle()+" ");
            cd_day.setText(LocalDate.parse(item.getStartPaymentDay()).getDayOfMonth()+"일");
            cd_nextpay.setText(calculateNextBillingDate(item));
            cd_pay_method.setText(item.getPaymentMethod());
            cd_memo.setText(item.getMemo());

            detailDialog.findViewById(R.id.cd_delete).setOnClickListener(v1 -> {
                dbHelper.deletePaymentHistoryById(item.getId());
                dbHelper.deleteSubscriptionById(item.getId());

                adapter1.updateData(dbHelper.getAllSubscriptions());
                adapter2.updateData(dbHelper.getAllSubscriptions());

                detailDialog.dismiss();
            });
            detailDialog.findViewById(R.id.cd_change).setOnClickListener(v1 -> detailDialog.dismiss());

            detailDialog.show();
        });
        View rv2 = view.findViewById(R.id.rv2);
        more = view.findViewById(R.id.viewmore);


        more.setOnClickListener(v -> {
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) rv2.getLayoutParams();
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            rv2.setLayoutParams(params);
            more.setText("");


        });
        paid = view.findViewById(R.id.paid);
        total_price = view.findViewById(R.id.total_price);
        progress = view.findViewById(R.id.progress);


        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        List<Subscription> data = dbHelper.getAllSubscriptions();
        adapter1.updateData(data);
        adapter2.updateData(data);
        Subscription nearest = adapter1.getFirstItem();

        if (nearest == null) {
            next.setVisibility(View.GONE);
            nextEmpty.setVisibility(View.VISIBLE);
        } else {
            next.setVisibility(View.VISIBLE);
            nextEmpty.setVisibility(View.GONE);
            nextDday.setText(adapter1.calculateDday(nearest));
            nextTitle.setText(nearest.getName() + " 결제 예정");
            LocalDate date = LocalDate.parse(nearest.getBillingDay());
            nextInfo.setText(date.getMonthValue() + "월 " + date.getDayOfMonth() + "일 · " + nf.format(nearest.getAmount()) + "원");
        }
        if(data.size()<=3){
            more.setText(" ");
        }

        LocalDate today = LocalDate.now();

        long totalAmount = 0;
        long paidAmount = 0;
        int totalCount = 0;
        long yearTotal = 0;

        for (Subscription item : data) {
            if (item.getSubscribeActive()==0) continue;

            LocalDate dueday = LocalDate.parse(item.getBillingDay());

            if(item.getPaymentCycle().equals("매월")){
                if(dueday.getMonth()==today.getMonth()){
                    totalAmount += item.getAmount();
                    totalCount++;
                }
            }
            else if(item.getPaymentCycle().equals("매년")) {
                if (dueday.getYear()== today.getYear()&&dueday.getMonth()==today.getMonth()){
                    totalAmount += item.getAmount();
                    totalCount++;
                };
            }



            yearTotal += getYearlyAmount(item);

            if(today.isAfter(dueday)){
                paidAmount += item.getAmount();

            }
        }

        paid.setText(nf.format(paidAmount));
        total_price.setText(nf.format(totalAmount));
        summary.setText("구독 "+totalCount+"개 · 연간 예상 "+nf.format(yearTotal));
        progress.setProgress((int)(((double) paidAmount/totalAmount)*100));

    }
    public String calculateNextBillingDate(Subscription item) {

        LocalDate date = LocalDate.parse(item.getBillingDay());

        return date.getYear() + "년 "  + date.getMonthValue() + "월 " + date.getDayOfMonth() + "일";
    }
}
