package com.example.subly;

import static com.example.subly.MainActivity.getYearlyAmount;
import static com.example.subly.MainActivity.formatAmount;
import android.app.Dialog;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.icu.util.LocaleData;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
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
    Button addSub;
    ImageView arrow1;
    ImageView arrow2;
    ImageView arrow3;
    Dialog detailDialog;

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

        detailDialog = new Dialog(requireContext());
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
        arrow1 = view.findViewById(R.id.arrow1);
        arrow2 = view.findViewById(R.id.arrow2);
        arrow3 = view.findViewById(R.id.arrow3);

        List<Subscription> data = dbHelper.getAllSubscriptions();

        adapter1 = new RecyclerviewAdapter1(requireContext(),data);
        RecyclerView recyclerView1 = view.findViewById(R.id.recyclerview1);
        recyclerView1.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        recyclerView1.setAdapter(adapter1);
        adapter1.setmClickListener((view1, item) -> showDetailDialog(item));
        adapter2 = new RecyclerviewAdapter2(requireContext(),data);
        RecyclerView recyclerView2 = view.findViewById(R.id.recyclerview2);
        recyclerView2.setLayoutManager(new GridLayoutManager(requireContext(),1));
        recyclerView2.setAdapter(adapter2);
        adapter2.setmClickListener((view1, item) -> showDetailDialog(item));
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
        addSub = view.findViewById(R.id.add);
        addSub.setOnClickListener(v -> {
            replaceFragment(new AddSubFragment(), "addsub");
            RadioGroup nav = requireActivity().findViewById(R.id.nav);
            nav.check(R.id.addSubBtn);
        }

        );
        arrow1.setOnClickListener(v -> {
            replaceFragment(new AnalyzeFragment(),"analyze");
            RadioGroup nav = requireActivity().findViewById(R.id.nav);
            nav.check(R.id.analyzeBtn);
        });
        arrow2.setOnClickListener(v -> {
            replaceFragment(new AnalyzeFragment(),"analyze");
            RadioGroup nav = requireActivity().findViewById(R.id.nav);
            nav.check(R.id.analyzeBtn);
        });
        nearestSubscription = adapter1.getFirstItem();
        arrow3.setOnClickListener(v -> {
            if (nearestSubscription != null) {
                showDetailDialog(nearestSubscription);
            }
        });

        return view;
    }


    @Override
    public void onResume() {
        super.onResume();

        dbHelper.updateExpiredSubscription(LocalDate.now().toString());

        List<Subscription> data = dbHelper.getAllSubscriptions();
        adapter1.updateData(data);
        adapter2.updateData(data);
        nearestSubscription = adapter1.getFirstItem();

        if (nearestSubscription == null) {
            next.setVisibility(View.GONE);
            nextEmpty.setVisibility(View.VISIBLE);
        } else {
            next.setVisibility(View.VISIBLE);
            nextEmpty.setVisibility(View.GONE);
            nextDday.setText(adapter1.calculateDday(nearestSubscription));
            nextTitle.setText(nearestSubscription.getName() + " 결제 예정");
            LocalDate date = LocalDate.parse(nearestSubscription.getBillingDay());
            nextInfo.setText(date.getMonthValue() + "월 " + date.getDayOfMonth() + "일 · " + nf.format(nearestSubscription.getAmount()) + "원");
        }
        if(data.size()<=3){
            more.setText(" ");
        }

        long totalAmount = 0;
        long paidAmount = 0;
        int totalCount = 0;
        long yearTotal = 0;

        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate nextMonthStart = monthStart.plusMonths(1);


        // 해당 달에 이미 결제된 금액 합산
        List<PaymentHistory> histories = dbHelper.getPaymentHistories(monthStart.toString(), nextMonthStart.toString());

        for (PaymentHistory history : histories) {
            paidAmount += history.getPaidAmount();
            yearTotal +=history.getPaidAmount();
        }

        long remainingAmount = 0;

        // 해당 달에 결제 되지 않은 금액 합산
        for (Subscription item : data) {
            if (item.getSubscribeActive() != 1) continue;

            LocalDate nextDate = LocalDate.parse(item.getBillingDay());
            yearTotal += getYearlyAmount(item);
            totalCount++;

            if (!nextDate.isBefore(today) && nextDate.isBefore(nextMonthStart)) {
                remainingAmount += item.getAmount();
            }
        }


        totalAmount = paidAmount + remainingAmount;

        int percent;
        if(totalAmount == 0)
            percent = 0;
        else
            percent = (int) (paidAmount * 100 / totalAmount) ;

        paid.setText(nf.format(paidAmount));
        total_price.setText(nf.format(totalAmount));
        summary.setText("구독 "+totalCount+"개 · 연간 예상 "+nf.format(yearTotal));
        progress.setProgress(percent);

    }
    public String calculateNextBillingDate(Subscription item) {

        LocalDate date = LocalDate.parse(item.getBillingDay());

        return date.getYear() + "년 "  + date.getMonthValue() + "월 " + date.getDayOfMonth() + "일";
    }
    private void replaceFragment(Fragment fragment, String tag) {
        FragmentManager manager = requireActivity().getSupportFragmentManager();
        FragmentTransaction ft = manager.beginTransaction();
        ft.replace(R.id.frame_container,fragment,tag);
        ft.commitAllowingStateLoss();
    }
    private void showDetailDialog(Subscription item) {
        cd_text.setText(item.getName());
        cd_type.setText(item.getCategory());
        cd_price.setText(nf.format(item.getAmount()) + "원");
        cd_cycle.setText(item.getPaymentCycle() + " ");
        cd_day.setText(LocalDate.parse(item.getStartPaymentDay()).getDayOfMonth() + "일");
        cd_nextpay.setText(calculateNextBillingDate(item));
        cd_pay_method.setText(item.getPaymentMethod());
        cd_memo.setText(item.getMemo());

        detailDialog.findViewById(R.id.cd_delete).setOnClickListener(v1 -> {
            dbHelper.deletePaymentHistoryById(item.getId());
            dbHelper.deleteSubscriptionById(item.getId());

            onResume();

            detailDialog.dismiss();
        });

        detailDialog.findViewById(R.id.cd_close).setOnClickListener(v1 -> detailDialog.dismiss());
        detailDialog.findViewById(R.id.cd_change).setOnClickListener(v1 -> detailDialog.dismiss());

        detailDialog.show();
    }
}
