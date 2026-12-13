package com.example.subly;

import static com.example.subly.MainActivity.getYearlyAmount;
import static com.example.subly.MainActivity.getDday;
import static com.example.subly.MainActivity.isActiveSubscription;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.text.NumberFormat;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;


public class HomeFragment extends Fragment {
    DBHelper dbHelper;
    RecyclerviewAdapter1 adapter1;//dday기준 정렬된 구독목록 리사이클러뷰
    RecyclerviewAdapter2 adapter2;//구독 등록순으로 등록된 구독목록 리사이클러뷰
    TextView paid;//결제한 구독료
    TextView remain;//남은 구독료
    TextView total_price;//이번 달 구독료
    TextView more;//더보기 버튼
    TextView cd_avatar;//대화상자 내부 아이콘
    TextView cd_text;//대화상자 내부 구독명
    TextView cd_type;//대화상자 내부 구독 종류
    TextView cd_price;//대화상자 내부 가격
    TextView cd_cycle;//대화상자 내부 구독주기
    TextView cd_day;//대화상자 내부 결제일
    TextView cd_nextpay;//대화상자 내부 다음 결제일
    TextView cd_pay_method;//대화상자 내부 결제 수단
    TextView cd_memo;//대화상자 내부 메모
    TextView summary;//상단 요약
    ProgressBar progress;//결제한금액/총 결제금액 정도
    TextView nextDday;//가장 가까운 구독의 dday
    TextView nextTitle;//가장 가까운 구독의 구독명
    TextView nextInfo;//가장 가까운 구독의 날짜와 가격
    LinearLayout next;//가장 가까운 구독
    LinearLayout nextEmpty;//가까운 구독이 없을때
    Button addSub;//구독 추가 버튼
    ImageView arrow1;//노란색 상자의 화살표
    ImageView arrow2;//보라색 상자의 화살표
    ImageView arrow3;//검은색 상자의 화살표
    Dialog detailDialog;//커스텀 대화상자
    private Dialog pendingDialog;
    private LocalDate pendingPaidDate;
    private Dialog editDialog;

    Subscription nearestSubscription;//가장 결제일이 가까운 구독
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
        cd_avatar = detailDialog.findViewById(R.id.cd_avatar);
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

        adapter1 = new RecyclerviewAdapter1(data);
        RecyclerView recyclerView1 = view.findViewById(R.id.recyclerview1);
        recyclerView1.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        recyclerView1.setAdapter(adapter1);
        adapter1.setmClickListener((view1, item) -> showDetailDialog(item));
        adapter2 = new RecyclerviewAdapter2(data);
        RecyclerView recyclerView2 = view.findViewById(R.id.recyclerview2);
        recyclerView2.setLayoutManager(new GridLayoutManager(requireContext(),1));
        recyclerView2.setAdapter(adapter2);
        adapter2.setmClickListener((view1, item) -> showDetailDialog(item));
        adapter2.setAlarmToggleListener(this::saveSubscriptionAlarm);
        View rv2 = view.findViewById(R.id.rv2);
        more = view.findViewById(R.id.viewmore);


        more.setOnClickListener(v -> {//더보기 버튼 클릭시 동적으로 변경후 버튼 숨기기
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) rv2.getLayoutParams();
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            rv2.setLayoutParams(params);
            more.setVisibility(view.GONE);


        });
        paid = view.findViewById(R.id.paid);
        remain = view.findViewById(R.id.remain_price);
        total_price = view.findViewById(R.id.total_price);
        progress = view.findViewById(R.id.progress);
        addSub = view.findViewById(R.id.add);
        addSub.setOnClickListener(v -> {
                    ((MainActivity) requireActivity()).replaceFragment(new AddSubFragment(), "addsub");
                    RadioGroup nav = requireActivity().findViewById(R.id.nav);
                    nav.check(R.id.addSubBtn);
                }

        );
        arrow1.setOnClickListener(v -> {//분석화면으로 이동
            ((MainActivity) requireActivity()).replaceFragment(new AnalyzeFragment(),"analyze");
            RadioGroup nav = requireActivity().findViewById(R.id.nav);
            nav.check(R.id.analyzeBtn);
        });
        arrow2.setOnClickListener(v -> {//분석화면으로 이동
            ((MainActivity) requireActivity()).replaceFragment(new AnalyzeFragment(),"analyze");
            RadioGroup nav = requireActivity().findViewById(R.id.nav);
            nav.check(R.id.analyzeBtn);
        });
        nearestSubscription = adapter1.getFirstItem();
        arrow3.setOnClickListener(v -> {//해당 구독의 세부대화상자 표시
            if (nearestSubscription != null) showDetailDialog(nearestSubscription);
        });

        return view;
    }


    @Override
    public void onResume() {
        super.onResume();

        dbHelper.updateExpiredSubscription(LocalDate.now().toString());
        refreshSubscriptions();
        showNextPendingSubscription();
    }

    private void refreshSubscriptions() {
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
            nextDday.setText(getDday(LocalDate.parse(nearestSubscription.getBillingDay())));
            nextTitle.setText(nearestSubscription.getName() + " 결제 예정");
            LocalDate date = LocalDate.parse(nearestSubscription.getBillingDay());
            nextInfo.setText(date.getMonthValue() + "월 " + date.getDayOfMonth() + "일 · " + nf.format(nearestSubscription.getAmount()) + "원");
        }
        View listContainer = requireView().findViewById(R.id.rv2);
        boolean canExpand = listContainer.getLayoutParams().height != ViewGroup.LayoutParams.WRAP_CONTENT;
        more.setVisibility(data.size() > 3 && canExpand ? View.VISIBLE : View.GONE);

        //총결제금액, 결제예정, 결제완료 텍스트및 프로그레스 바를 위한 계산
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
        }

        long remainingAmount = 0;

        // 해당 달에 결제 되지 않은 금액 합산
        for (Subscription item : data) {
            if (!isActiveSubscription(item)) continue;

            LocalDate nextDate = LocalDate.parse(item.getBillingDay());
            yearTotal += getYearlyAmount(item);
            totalCount++;

            if (!nextDate.isBefore(today) && nextDate.isBefore(nextMonthStart)) {
                remainingAmount += item.getAmount();
            }
        }


        totalAmount = paidAmount + remainingAmount;
        int percent;
        if(totalAmount == 0)percent = 0;
        else percent = (int) (paidAmount * 100 / totalAmount) ;

        paid.setText(nf.format(paidAmount));
        remain.setText(nf.format(remainingAmount));
        total_price.setText(nf.format(totalAmount));
        summary.setText("구독 "+totalCount+"개 · 연간 예상 "+nf.format(yearTotal));
        progress.setProgress(percent);

    }

    private void showNextPendingSubscription() {
        if ((pendingDialog != null && pendingDialog.isShowing())
                || (editDialog != null && editDialog.isShowing())
                || detailDialog.isShowing()) {
            return;
        }
        PendingSubscription candidate = dbHelper.getNextPendingSubscription();
        if (candidate == null) {
            return;
        }

        Dialog dialog = new Dialog(requireContext());
        View content = LayoutInflater.from(dialog.getContext()).inflate(R.layout.dialog_pending, null);
        dialog.setContentView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        EditText nameInput = content.findViewById(R.id.pending_service_name);
        EditText amountInput = content.findViewById(R.id.pending_amount);
        ChipGroup categoryInput = content.findViewById(R.id.pending_category);
        RadioGroup cycleInput = content.findViewById(R.id.pending_cycle);
        View summary = content.findViewById(R.id.pending_summary);
        View fields = content.findViewById(R.id.pending_fields);
        nameInput.setText(candidate.serviceName);
        amountInput.setText(Long.toString(candidate.amount));

        String name = candidate.serviceName == null ? "" : candidate.serviceName;
        ((TextView) content.findViewById(R.id.pending_avatar)).setText(name.isEmpty() ? "?" : name.substring(0, 1));
        ((TextView) content.findViewById(R.id.pending_name_text)).setText(name);
        ((TextView) content.findViewById(R.id.pending_amount_text)).setText(nf.format(candidate.amount) + "원");

        pendingPaidDate = parsePaidDate(candidate.paidDate);
        showPendingDate(content);
        cycleInput.setOnCheckedChangeListener((group, checkedId) -> showPendingDate(content));

        Runnable expand = () -> {
            summary.setVisibility(View.GONE);
            fields.setVisibility(View.VISIBLE);
        };
        content.findViewById(R.id.pending_fix).setOnClickListener(v -> {
            expand.run();
            nameInput.requestFocus();
        });
        if (name.isEmpty() || pendingPaidDate == null) {
            expand.run();
        }

        content.findViewById(R.id.pending_date_row).setOnClickListener(v -> {
            LocalDate initial = pendingPaidDate != null ? pendingPaidDate : LocalDate.now();
            DatePickerDialog picker = new DatePickerDialog(requireContext(), (view, year, month, day) -> {
                pendingPaidDate = LocalDate.of(year, month + 1, day);
                showPendingDate(content);
            }, initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth());
            picker.getDatePicker().setMaxDate(System.currentTimeMillis());
            picker.show();
        });

        content.findViewById(R.id.pending_close).setOnClickListener(v -> dialog.dismiss());
        content.findViewById(R.id.pending_skip).setOnClickListener(
                v -> finishPendingSubscription(candidate.id, null)
        );
        content.findViewById(R.id.pending_add).setOnClickListener(v -> {
            Subscription subscription = readPendingForm(nameInput, amountInput, categoryInput, cycleInput);
            if (subscription != null) {
                finishPendingSubscription(candidate.id, subscription);
            } else {
                expand.run();
            }
        });
        pendingDialog = dialog;
        dialog.show();
    }

    private void showPendingDate(View content) {
        TextView summaryDate = content.findViewById(R.id.pending_date_text);
        TextView dateInput = content.findViewById(R.id.pending_paid_date);
        TextView hint = content.findViewById(R.id.pending_hint);
        if (pendingPaidDate == null) {
            summaryDate.setText(R.string.pend_pick);
            dateInput.setText(null);
            hint.setText(R.string.pend_hint);
            return;
        }
        summaryDate.setText(getString(R.string.pend_paid,
                pendingPaidDate.format(DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN))));
        dateInput.setText(pendingPaidDate.format(DateTimeFormatter.ofPattern("yyyy년 M월 d일 (E)", Locale.KOREAN)));
        boolean yearly = ((RadioGroup) content.findViewById(R.id.pending_cycle)).getCheckedRadioButtonId() == R.id.pending_year;
        hint.setText(yearly
                ? getString(R.string.add_year, pendingPaidDate.getMonthValue(), pendingPaidDate.getDayOfMonth())
                : getString(R.string.add_month, pendingPaidDate.getDayOfMonth()));
    }

    @Nullable
    private static LocalDate parsePaidDate(@Nullable String text) {
        if (text == null) {
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(text.trim());
            return date.isAfter(LocalDate.now()) ? null : date;
        } catch (DateTimeException e) {
            return null;
        }
    }

    @Nullable
    private Subscription readPendingForm(
            EditText nameInput, EditText amountInput, ChipGroup categoryInput, RadioGroup cycleInput
    ) {
        String name = nameInput.getText().toString().trim();
        if (name.isEmpty()) {
            nameInput.setError(getString(R.string.pending_name_required));
            return null;
        }

        long amount;
        try {
            amount = Long.parseLong(amountInput.getText().toString().trim());
        } catch (NumberFormatException e) {
            amount = -1;
        }
        if (amount < 0) {
            amountInput.setError(getString(R.string.pending_invalid_amount));
            return null;
        }

        LocalDate today = LocalDate.now();
        LocalDate paidDate = pendingPaidDate;
        if (paidDate == null || paidDate.isAfter(today)) {
            Toast.makeText(requireContext(), R.string.pend_pick, Toast.LENGTH_SHORT).show();
            return null;
        }

        RadioButton selectedCycle = cycleInput.findViewById(cycleInput.getCheckedRadioButtonId());
        if (selectedCycle == null) {
            Toast.makeText(requireContext(), R.string.pending_choose_cycle, Toast.LENGTH_SHORT).show();
            return null;
        }

        Chip selectedCategory = categoryInput.findViewById(categoryInput.getCheckedChipId());
        String category = selectedCategory != null ? selectedCategory.getText().toString() : "기타";
        String cycle = selectedCycle.getText().toString();
        LocalDate earliest = paidDate.isBefore(today) ? today : paidDate.plusDays(1);
        LocalDate nextBilling = Subscription.firstBillingDateOnOrAfter(paidDate, earliest, cycle);
        return new Subscription(
                null, name, category, amount, cycle, nextBilling.toString(),
                paidDate.toString(), "", "", 1, 1
        );
    }

    private void finishPendingSubscription(long id, @Nullable Subscription subscription) {
        try {
            if (subscription == null) {
                dbHelper.deletePendingSubscription(id);
            } else {
                if (!dbHelper.confirmPendingSubscription(id, subscription)) {
                    Toast.makeText(requireContext(), R.string.pending_unavailable, Toast.LENGTH_SHORT).show();
                }
                refreshSubscriptions();
            }
        } catch (SQLiteException e) {
            Toast.makeText(requireContext(), R.string.pending_save_error, Toast.LENGTH_SHORT).show();
            return;
        }
        pendingDialog.dismiss();
        pendingDialog = null;
        showNextPendingSubscription();
    }

    @Override
    public void onDestroyView() {
        if (pendingDialog != null) {
            pendingDialog.dismiss();
            pendingDialog = null;
        }
        if (editDialog != null) {
            editDialog.dismiss();
            editDialog = null;
        }
        detailDialog.dismiss();
        dbHelper.close();
        super.onDestroyView();
    }

    private void showEditSubscriptionDialog(Subscription item) {
        detailDialog.dismiss();
        editDialog = SubscriptionEditDialog.show(
                getLayoutInflater(), item, this::saveEditedSubscription,
                () -> {
                    if (isResumed()) {
                        showDetailDialog(item);
                    }
                },
                () -> editDialog = null
        );
    }

    private boolean saveSubscriptionAlarm(int id, boolean enabled) {
        try {
            if (dbHelper.updateSubscriptionAlarm(id, enabled)) {
                return true;
            }
        } catch (SQLiteException e) {
            Log.e("HomeFragment", "Failed to save subscription alarm", e);
        }
        Toast.makeText(requireContext(), R.string.subscription_alarm_save_error, Toast.LENGTH_SHORT).show();
        return false;
    }

    private boolean saveEditedSubscription(Subscription updated) {
        try {
            if (!dbHelper.updateSubscription(updated)) {
                Toast.makeText(requireContext(), R.string.edit_subscription_missing, Toast.LENGTH_SHORT).show();
                return false;
            }
        } catch (SQLiteException e) {
            Toast.makeText(requireContext(), R.string.edit_subscription_save_error, Toast.LENGTH_SHORT).show();
            return false;
        }

        refreshSubscriptions();
        return true;
    }

    private void showDetailDialog(Subscription item) {//대화상자 보여주는 함수
        cd_avatar.setText(item.getName().substring(0, 1).toUpperCase(Locale.KOREA));
        cd_text.setText(item.getName());
        cd_type.setText(item.getCategory());
        cd_price.setText(nf.format(item.getAmount()) + "원");
        cd_cycle.setText(item.getPaymentCycle() + " ");
        cd_day.setText(LocalDate.parse(item.getStartPaymentDay()).getDayOfMonth() + "일");
        LocalDate billingday = LocalDate.parse(item.getBillingDay());
        cd_nextpay.setText(billingday.getYear() + "년 " + billingday.getMonthValue() + "월 " + billingday.getDayOfMonth() + "일");


        cd_pay_method.setText(item.getPaymentMethod());
        cd_memo.setText(item.getMemo());

        detailDialog.findViewById(R.id.cd_delete).setOnClickListener(v1 -> {
            dbHelper.deletePaymentHistoryById(item.getId());
            dbHelper.deleteSubscriptionById(item.getId());
            refreshSubscriptions();
            detailDialog.dismiss();
        });

        detailDialog.findViewById(R.id.cd_close).setOnClickListener(v1 -> detailDialog.dismiss());
        detailDialog.findViewById(R.id.cd_change).setOnClickListener(v1 -> showEditSubscriptionDialog(item));

        detailDialog.show();
    }
}
