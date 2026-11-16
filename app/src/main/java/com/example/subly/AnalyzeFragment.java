package com.example.subly;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import static com.example.subly.MainActivity.formatAmount;

public class AnalyzeFragment extends Fragment {

    YearMonth selectedMonth = YearMonth.now();
    DBHelper dbHelper;
    TextView monthAmount;//1달 지출액
    TextView yearAmount;// 1년 지출 예상액
    TextView dayAmount; //하루 지출 예상액
    TextView topSubscription; //가장 많이 나가는 구독
    TextView topPaymentMethod;// 가장 많이 나간 결제수단
    TextView monthLabel; // n월달 구독료 라벨
    TextView diff; // 지난달보다 n 원 더/덜 소비

    PaymentAdapter paymentAdapter;//결제수단 리사이클러 뷰
    SubscriptionRankAdapter rankAdapter;//구독 목록 리사이클러뷰

    public AnalyzeFragment() {
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.analyze_fragment, container, false);

        dbHelper = new DBHelper(requireContext());

        monthAmount = view.findViewById(R.id.total);
        yearAmount = view.findViewById(R.id.year);
        topSubscription = view.findViewById(R.id.top);
        dayAmount = view.findViewById(R.id.day);
        topPaymentMethod = view.findViewById(R.id.pay);
        diff = view.findViewById(R.id.diff);
        monthLabel = view.findViewById(R.id.month_label);

        paymentAdapter = new PaymentAdapter();
        rankAdapter = new SubscriptionRankAdapter();

        RecyclerView paymentList = view.findViewById(R.id.pay_list);
        RecyclerView subscriptionList = view.findViewById(R.id.rank_list);

        paymentAdapter = new PaymentAdapter();
        rankAdapter = new SubscriptionRankAdapter();

        paymentList.setNestedScrollingEnabled(false);
        subscriptionList.setNestedScrollingEnabled(false);

        paymentList.setAdapter(paymentAdapter);
        subscriptionList.setAdapter(rankAdapter);

        setupMonthSelector(view);
        updateAnalysis(view);

        return view;
    }

    private void updateMonthlyChart(View view, long currentTotal) {
        //지난 5개월 차트

        View[] bars = {
                view.findViewById(R.id.bar1),
                view.findViewById(R.id.bar2),
                view.findViewById(R.id.bar3),
                view.findViewById(R.id.bar4),
                view.findViewById(R.id.bar5),
                view.findViewById(R.id.bar6)
        };

        TextView[] labels = {
                view.findViewById(R.id.label1),
                view.findViewById(R.id.label2),
                view.findViewById(R.id.label3),
                view.findViewById(R.id.label4),
                view.findViewById(R.id.label5),
                view.findViewById(R.id.label6)
        };

        long[] amounts = new long[6];

        long maxAmount = 0;

        // 최근 6개월 지출 계산
        for (int i = 0; i < 6; i++) {
            YearMonth month = selectedMonth.minusMonths(5 - i);
            // 마지막 달은 이미 계산된 금액 사용
            if (i == 5) amounts[i] = currentTotal;
            else amounts[i] = getMonthTotal(month);
            maxAmount = Math.max(maxAmount, amounts[i]);
            labels[i].setText(month.getMonthValue() + "월");
        }


        int maxHeight = (int) (64 * getResources().getDisplayMetrics().density + 0.5f);
        // 막대 높이 설정
        for (int i = 0; i < 6; i++) {

            int height = 0;
            if (maxAmount > 0 && amounts[i] > 0) {
                height = (int) Math.round(amounts[i] * 1.0 / maxAmount * maxHeight);
                height = Math.max(height, 2);
            }

            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) bars[i].getLayoutParams();
            params.height = height;
            params.weight = 0;
            bars[i].setLayoutParams(params);
        }

        // 지난달과 지출 비교
        long previousTotal = amounts[4];
        long difference = currentTotal - previousTotal;
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);

        if (difference > 0) {
            diff.setText("지난달보다 " + nf.format(difference) + "원 늘었어요");
        } else if (difference < 0) {
            diff.setText("지난달보다 " + nf.format(Math.abs(difference)) + "원 줄었어요");
        } else {
            diff.setText("지난달과 지출이 같아요");
        }

        // 월별 제목 변경
        if (selectedMonth.equals(YearMonth.now())) {
            monthLabel.setText("이번 달 구독료");
        } else {
            monthLabel.setText(selectedMonth.getMonthValue() + "월 구독료"
            );
        }
    }

    private long getMonthTotal(YearMonth month) {//해당 달 총 지출 반환

        long total = 0;
        if (month.isBefore(YearMonth.now())) {
            String startDate = month.atDay(1).toString();
            String endDate = month.plusMonths(1).atDay(1).toString();
            List<PaymentHistory> historyList = dbHelper.getPaymentHistories(startDate, endDate);
            for (PaymentHistory item : historyList) {
                total += item.getPaidAmount();
            }

        } else if (month.equals(YearMonth.now())) {
            List<Subscription> data = dbHelper.getAllSubscriptions();
            for (Subscription item : data) {
                if (item.getSubscribeActive() == 0) continue;
                if (!isBillingInMonth(item, month)) continue;
                total += item.getAmount();
            }
        }
        return total;
    }

    private void setupMonthSelector(View view) {//우측 상단 월 선택 메서드
        TextView monthText = view.findViewById(R.id.month);
        ImageButton prev = view.findViewById(R.id.prev);
        ImageButton next = view.findViewById(R.id.next);

        view.findViewById(R.id.month_box).setVisibility(View.VISIBLE);
        monthText.setText(selectedMonth.getYear() + "년 " + selectedMonth.getMonthValue() + "월");
        //최초 selectedMonth는 오늘기준
        updateNextButton(next);

        prev.setOnClickListener(v -> {
            selectedMonth = selectedMonth.minusMonths(1);
            monthText.setText(selectedMonth.getYear() + "년 " + selectedMonth.getMonthValue() + "월");
            updateNextButton(next);
            updateAnalysis(view);
        });

        next.setOnClickListener(v -> {
            if (selectedMonth.isBefore(YearMonth.now())) {
                selectedMonth = selectedMonth.plusMonths(1);
                monthText.setText(selectedMonth.getYear() + "년 " + selectedMonth.getMonthValue() + "월");
                updateNextButton(next);
                updateAnalysis(view);
            }
        });
    }


    // 이번달이면 버튼 비활성화 및 회색처리
    private void updateNextButton(ImageButton next) {
        boolean canMoveNext = selectedMonth.isBefore(YearMonth.now());

        next.setEnabled(canMoveNext);
        next.setAlpha(canMoveNext ? 1.0f : 0.45f);
        next.setImageTintList(ColorStateList.valueOf(
                canMoveNext ? Color.DKGRAY : Color.LTGRAY
        ));
    }

    //선택 월에 따라 갱신
    private void updateAnalysis(View view) {
        String startDate = selectedMonth.atDay(1).toString();
        String endDate = selectedMonth.plusMonths(1).atDay(1).toString();
        boolean isCurrentMonth = selectedMonth.equals(YearMonth.now());

        Map<String, Long> categoryMap = new HashMap<>();

        // 연간 예상 구독료는 선택 월과 관계없이 현재 활성 구독 기준으로 계산
        List<Subscription> allSubscriptions = dbHelper.getAllSubscriptions();
        LocalDate monthStart = LocalDate.now().withDayOfMonth(1);
        LocalDate nextMonthStart = monthStart.plusMonths(1);
        List<PaymentHistory> histories = dbHelper.getPaymentHistories(monthStart.toString(), nextMonthStart.toString());
        long totalYearAmount = 0;

        for (PaymentHistory history : histories) {
            totalYearAmount +=history.getPaidAmount();
        }


        for (Subscription item : allSubscriptions) {
            if (item == null || !Integer.valueOf(1).equals(item.getSubscribeActive())) {
                continue;
            }
            totalYearAmount += getYearlyAmount(item);
        }

        yearAmount.setText(formatAmount(totalYearAmount));
        dayAmount.setText("하루에 " + formatAmount(totalYearAmount / 365) + "원꼴이에요");

        long monthTotal = 0;

        if (isCurrentMonth) {
            // 이번 달 실제 결제 이력 + 이번 달 결제 예정일이 있는 활성 구독을 사용
            List<Subscription> dueSubscriptions = new ArrayList<>();

            for (Subscription item : allSubscriptions) {
                if (item == null || item.getSubscribeActive()==0) {
                    continue;
                }
                if (!isBillingInMonth(item, selectedMonth)) {//이번달에 결제예정인 구독만 포함
                    continue;
                }

                dueSubscriptions.add(item);
                long amount = item.getAmount();
                monthTotal += amount;
                addAmount(categoryMap, item.getCategory(), amount);
            }
            List<PaymentHistory> historyList = dbHelper.getPaymentHistories(startDate, endDate);

            for (PaymentHistory item : historyList) {
                long amount = item.getPaidAmount();
                monthTotal += amount;
                addAmount(categoryMap, item.getCategory(), amount);

            }

            paymentAdapter.setSubscriptions(dueSubscriptions,historyList);
            rankAdapter.setSubscriptions(dueSubscriptions,historyList);
            monthLabel.setText("이번 달 결제 예정 금액");

        } else {
            // 과거 달: 실제 결제 내역으로 월 합계와 분류별 지출을 계산
            //해당 범위의 날짜들의 결제 내역 불러옴
            List<PaymentHistory> historyList = dbHelper.getPaymentHistories(startDate, endDate);

            for (PaymentHistory item : historyList) {
                long amount = item.getPaidAmount();
                monthTotal += amount;
                addAmount(categoryMap, item.getCategory(), amount);

            }

            paymentAdapter.setPaymentHistories(historyList);
            rankAdapter.setPaymentHistories(historyList);
            monthLabel.setText("실제 결제 금액");
        }

        monthAmount.setText(formatAmount(monthTotal));
        updateMonthlyChart(view, monthTotal);

        String topMethod = paymentAdapter.getTopPaymentMethod();
        topPaymentMethod.setText(topMethod == null ? "데이터 없음" : topMethod);

        String topName = rankAdapter.getTopSubscriptionName();
        topSubscription.setText(topName == null ? "데이터 없음" : topName);

        setCategoryDonut(view, categoryMap);

    }

    private void addAmount(Map<String, Long> map, String key, long amount) {
        String name = key == null || key.trim().isEmpty() ? "미지정" : key.trim();
        map.put(name, map.getOrDefault(name, 0L) + amount);
    }



    private long getYearlyAmount(Subscription item) {
        long amount = item.getAmount();
        String cycle = item.getPaymentCycle();
        if ("매월".equals(cycle)) {
            return amount * 12;
        } else if ("매년".equals(cycle)) {
            return amount;
        }
        return amount;
    }

    private boolean isBillingInMonth(Subscription item, YearMonth month) {
        LocalDate billingDate = LocalDate.parse(item.getBillingDay());
        return YearMonth.from(billingDate).equals(month);
    }

    private void setCategoryDonut(View view, Map<String, Long> categoryMap) {
        ProgressBar[] donuts = {
                view.findViewById(R.id.donut1),
                view.findViewById(R.id.donut2),
                view.findViewById(R.id.donut3),
                view.findViewById(R.id.donut4)
        };

        TextView[] names = {
                view.findViewById(R.id.cat1),
                view.findViewById(R.id.cat2),
                view.findViewById(R.id.cat3),
                view.findViewById(R.id.cat4)
        };

        TextView[] percents = {
                view.findViewById(R.id.pct1),
                view.findViewById(R.id.pct2),
                view.findViewById(R.id.pct3),
                view.findViewById(R.id.pct4)
        };

        TextView[] prices = {
                view.findViewById(R.id.price1),
                view.findViewById(R.id.price2),
                view.findViewById(R.id.price3),
                view.findViewById(R.id.price4)
        };

        TextView centerPercent = view.findViewById(R.id.percent);
        TextView centerName = view.findViewById(R.id.percent_name);
        TextView topCategory = view.findViewById(R.id.category);

        for (int i = 0; i < 4; i++) {//우선 보이지 않게 처리
            donuts[i].setVisibility(View.GONE);
            ((View) names[i].getParent()).setVisibility(View.GONE);
        }

        ArrayList<Map.Entry<String, Long>> entries = new ArrayList<>();
        long total = 0;

        for (Map.Entry<String, Long> entry : categoryMap.entrySet()) {
            if (entry.getValue() <= 0) continue;
            entries.add(entry);
            total += entry.getValue();
        }

        if (total == 0 || entries.isEmpty()) {
            topCategory.setText("데이터 없음");
            centerPercent.setText("0%");
            centerName.setText("데이터 없음");
            return;
        }

        entries.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));

        long[] amounts = new long[4];
        String[] categories = new String[4];
        ArrayList<Integer> slots = new ArrayList<>();
        ArrayList<Map.Entry<String, Long>> rest = new ArrayList<>();

        for (Map.Entry<String, Long> entry : entries) {
            if (slots.size() < 3 && !"기타".equals(entry.getKey())) {
                int i = slots.size();
                categories[i] = entry.getKey();
                amounts[i] = entry.getValue();
                slots.add(i);
            } else {
                rest.add(entry);
            }
        }

        TextView etc = view.findViewById(R.id.etc);
        etc.setVisibility(View.GONE);

        // 네 번째 카테고리부터는 기타로 합산한다.
        if (!rest.isEmpty()) {
            ArrayList<String> merged = new ArrayList<>();
            for (Map.Entry<String, Long> entry : rest) {
                amounts[3] += entry.getValue();
                if (!"기타".equals(entry.getKey())) {
                    merged.add(entry.getKey());
                }
            }

            if (rest.size() == 1 && merged.size() == 1) {
                categories[3] = merged.get(0);
            } else {
                categories[3] = "기타";
                if (!merged.isEmpty()) {
                    String text = String.join(" · ", merged.subList(0, Math.min(2, merged.size())));
                    if (rest.size() > 2) {
                        text += " 외 " + (rest.size() - 2) + "개";
                    }
                    etc.setText(text);
                    etc.setVisibility(View.VISIBLE);
                }
            }
            slots.add(3);
        }

        int first = slots.get(0);
        int topPercent = (int) Math.round(amounts[first] * 100.0 / total);
        centerPercent.setText(topPercent + "%");
        centerName.setText(categories[first]);
        topCategory.setText(categories[first]);

        int currentProgress = 0;
        long currentAmount = 0;
        int count = slots.size();

        for (int k = 0; k < count; k++) {
            int i = slots.get(k);
            currentAmount += amounts[i];

            int endProgress = (k == count - 1)
                    ? 1000
                    : (int) Math.round(currentAmount * 1000.0 / total);

            int progress = endProgress - currentProgress;

            donuts[i].setMax(1000);
            donuts[i].setProgress(progress);
            donuts[i].setRotation(currentProgress * 360f / 1000f);
            donuts[i].setVisibility(View.VISIBLE);

            names[i].setText(categories[i]);
            int percent = (int) Math.round(amounts[i] * 100.0 / total);
            percents[i].setText(percent + "%");
            prices[i].setText(formatAmount(amounts[i]) + "원");

            ((View) names[i].getParent()).setVisibility(View.VISIBLE);
            currentProgress = endProgress;//마지막 위치에 이어서 그려짐
        }
    }
}
