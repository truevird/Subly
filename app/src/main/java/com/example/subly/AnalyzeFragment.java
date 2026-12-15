package com.example.subly;

import static com.example.subly.MainActivity.getYearlyAmount;
import static com.example.subly.MainActivity.isActiveSubscription;
import static com.example.subly.MainActivity.isBillingInMonth;
import static com.example.subly.MainActivity.setMonthNextButtonEnabled;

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
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AnalyzeFragment extends Fragment {

    YearMonth selectedMonth = YearMonth.now();
    DBHelper dbHelper;



    AnalyzeFragment_PaymethodRecyclerviewAdapter analyzeFragmentPaymethodRecyclerviewAdapter;//결제 수단 리사이클러뷰
    AnalyzeFragment_SubscriptionRankRecyclerviewAdapter rankAdapter;//구독 목록 리사이클러뷰
    NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.analyze_fragment, container, false);
        dbHelper = new DBHelper(requireContext());

        analyzeFragmentPaymethodRecyclerviewAdapter = new AnalyzeFragment_PaymethodRecyclerviewAdapter();
        rankAdapter = new AnalyzeFragment_SubscriptionRankRecyclerviewAdapter();

        RecyclerView paymentList = view.findViewById(R.id.pay_list);//결제 수단 리사이클러뷰
        RecyclerView subscriptionList = view.findViewById(R.id.rank_list);//구독목록 리사이클러뷰

        paymentList.setNestedScrollingEnabled(false);
        subscriptionList.setNestedScrollingEnabled(false);
        paymentList.setAdapter(analyzeFragmentPaymethodRecyclerviewAdapter); //결제 수단 리사이클러뷰
        subscriptionList.setAdapter(rankAdapter); // 구독순위 리사이클러븊

        setupMonthSelector(view);
        updateAnalysis(view);

        return view;
    }

    // 최근 6개월의 지출 금액 차트 갱신 함수
    private void updateMonthlyChart(View view, long currentTotal) {
        TextView diff = view.findViewById(R.id.diff);// "n월 구독료"텍스트
        TextView monthLabel = view.findViewById(R.id.month_label);//지난달보다 n월 더/덜
        View[] bars ={
                view.findViewById(R.id.bar1),
                view.findViewById(R.id.bar2),
                view.findViewById(R.id.bar3),
                view.findViewById(R.id.bar4),
                view.findViewById(R.id.bar5),
                view.findViewById(R.id.bar6)
        };//막대 그래프

        TextView[] labels = {
                view.findViewById(R.id.label1),
                view.findViewById(R.id.label2),
                view.findViewById(R.id.label3),
                view.findViewById(R.id.label4),
                view.findViewById(R.id.label5),
                view.findViewById(R.id.label6)
        };// 막대그래프 하단 월

        long[] amounts = new long[6];//해당 달 지출
        long maxAmount = 0; //가장 지출이 큰 달의 지출

        //6개월 지출 계산
        for (int i = 0; i < 6; i++) {
            YearMonth month = selectedMonth.minusMonths(5 - i);
            // 마지막 달은 따로
            if (i == 5) amounts[i] = currentTotal;
            else amounts[i] = getMonthTotal(month);
            maxAmount = Math.max(maxAmount, amounts[i]);
            labels[i].setText(month.getMonthValue() + "월");
        }

        int maxHeight = (int) (64 * getResources().getDisplayMetrics().density + 0.5f);
        //막대 높이 설정 6개월중 가장 높은 달을 최대 높이로 잡고 그에 비례하여 나머지 달 그래프 설정
        for (int i = 0; i < 6; i++) {
            int height = 0;
            if (maxAmount > 0 && amounts[i] > 0) {
                height = (int) Math.round(amounts[i] * 1.0 / maxAmount * maxHeight);
                height = Math.max(height, 2);
            }

            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) bars[i].getLayoutParams();
            params.height = height;
            params.weight = 0;
            bars[i].setLayoutParams(params);//동적으로 막대의 높이를 변경
        }

        //지난달과 이번달 비교
        long difference = currentTotal - amounts[4];
        if (difference > 0) {
            diff.setText("지난달보다 " + nf.format(difference) + "원 늘었어요");

        } else if (difference < 0) {
            diff.setText("지난달보다 " + nf.format(Math.abs(difference)) + "원 줄었어요");
        } else {
            diff.setText("지난달과 지출이 같아요");
        }

        if (selectedMonth.equals(YearMonth.now())) {
            monthLabel.setText("이번 달 구독료");
        } else {
            monthLabel.setText(selectedMonth.getMonthValue() + "월 구독료");
        }
    }

    // 선택한 달의 총 지출 금액을 반환
    private long getMonthTotal(YearMonth month) {
        long total = 0;
        //paymentHistory를 검색하기 위한 start end
        String startDate = month.atDay(1).toString();
        String endDate = month.plusMonths(1).atDay(1).toString();

        if (month.isBefore(YearMonth.now())) {//현재보다 과거면 history에서
            List<PaymentHistory> historyList = dbHelper.getPaymentHistories(startDate, endDate);

            for (PaymentHistory item : historyList) {
                total += item.getPaidAmount();
            }
        } else if (month.equals(YearMonth.now())) {//현재와 같은 달이면 subsciption에서
            List<Subscription> data = dbHelper.getAllSubscriptions();
            for (Subscription item : data) {
                if (!isActiveSubscription(item) || !isBillingInMonth(item, month)) continue;
                total += item.getAmount();//활성화 되어있고 이번달 결제예정이면 합산
            }
            List<PaymentHistory> historyList = dbHelper.getPaymentHistories(startDate, endDate);
            for (PaymentHistory item : historyList) {
                total += item.getPaidAmount();
            }
        }

        return total;
    }

    // 월 선택 버튼 설정
    private void setupMonthSelector(View view) {
        TextView monthText = view.findViewById(R.id.month);
        ImageButton prev = view.findViewById(R.id.prev);
        ImageButton next = view.findViewById(R.id.next);

        view.findViewById(R.id.month_box).setVisibility(View.VISIBLE);
        monthText.setText(selectedMonth.getYear() + "년 " + selectedMonth.getMonthValue() + "월");
        setMonthNextButtonEnabled(next, selectedMonth.isBefore(YearMonth.now()));

        prev.setOnClickListener(v -> {//이전 버튼 클릭
            selectedMonth = selectedMonth.minusMonths(1);
            monthText.setText(selectedMonth.getYear() + "년 " + selectedMonth.getMonthValue() + "월");
            setMonthNextButtonEnabled(next, selectedMonth.isBefore(YearMonth.now()));  // 이전/다음달 이동 버튼 갱신
            updateAnalysis(view);//해당 월에 맞게 분석화면 갱신
        });

        next.setOnClickListener(v -> {//다음 버튼 클릭
            if (selectedMonth.isBefore(YearMonth.now())) {
                selectedMonth = selectedMonth.plusMonths(1);
                monthText.setText(selectedMonth.getYear() + "년 " + selectedMonth.getMonthValue() + "월");
                setMonthNextButtonEnabled(next, selectedMonth.isBefore(YearMonth.now()));
                updateAnalysis(view);
            }
        });
    }


    // 선택한 월의 지출 통계 갱신
    private void updateAnalysis(View view) {
        TextView monthAmount = view.findViewById(R.id.total);// 1달 지출액
        TextView yearAmount = view.findViewById(R.id.year);// 1년 지출 예상액
        TextView dayAmount = view.findViewById(R.id.day);// 하루 지출 예상액
        TextView topSubscription = view.findViewById(R.id.top);// 가장 많이 나가는 구독
        TextView topPaymentMethod = view.findViewById(R.id.pay);// 가장 많이 나간 결제 수단

        String startDate = selectedMonth.atDay(1).toString();
        String endDate = selectedMonth.plusMonths(1).atDay(1).toString();
        boolean isCurrentMonth = selectedMonth.equals(YearMonth.now());

        Map<String, Long> categoryMap = new HashMap<>();
        List<Subscription> allSubscriptions = dbHelper.getAllSubscriptions();
        long totalYearAmount = 0;

        // 연간 예상 금액은 선택한 월과 관계없이 현재 활성 구독으로 계산
        for (Subscription item : allSubscriptions) {
            if (!isActiveSubscription(item)) continue;
            totalYearAmount += getYearlyAmount(item);
        }

        yearAmount.setText(nf.format(totalYearAmount));//1년 예상 구독료

        dayAmount.setText("하루에 " + nf.format(totalYearAmount / 365) + "원꼴이에요"); //하루 예상 지출액

        long monthTotal = 0;//한달 지출

        if (isCurrentMonth) {
            List<Subscription> dueSubscriptions = new ArrayList<>();

            // 이번 달 결제 예정인 활성 구독을 합산.
            for (Subscription item : allSubscriptions) {
                if (!isActiveSubscription(item) || !isBillingInMonth(item, selectedMonth)) continue;

                dueSubscriptions.add(item);
                long amount = item.getAmount();
                monthTotal += amount;
                categoryMap.put(item.getCategory(), categoryMap.getOrDefault(item.getCategory(), 0L) + amount); //해당 결제수단에 금액을 합산
            }

            // 이미 결제된 금액도 이번 달 지출에 포함.
            List<PaymentHistory> historyList = dbHelper.getPaymentHistories(startDate, endDate);
            for (PaymentHistory item : historyList) {
                long amount = item.getPaidAmount();
                monthTotal += amount;
                categoryMap.put(item.getCategory(), categoryMap.getOrDefault(item.getCategory(), 0L) + amount);
            }

            analyzeFragmentPaymethodRecyclerviewAdapter.setSubscriptions(dueSubscriptions, historyList);
            rankAdapter.setSubscriptions(dueSubscriptions, historyList);
        } else {
            // 과거 달은 실제 결제 내역만으로
            List<PaymentHistory> historyList = dbHelper.getPaymentHistories(startDate, endDate);
            for (PaymentHistory item : historyList) {
                long amount = item.getPaidAmount();
                monthTotal += amount;
                categoryMap.put(item.getCategory(), categoryMap.getOrDefault(item.getCategory(), 0L) + amount);
            }

            analyzeFragmentPaymethodRecyclerviewAdapter.setPaymentHistories(historyList);
            rankAdapter.setPaymentHistories(historyList);
        }

        monthAmount.setText(nf.format(monthTotal));
        updateMonthlyChart(view, monthTotal);

        String topMethod = analyzeFragmentPaymethodRecyclerviewAdapter.getTopPaymentMethod();
        topPaymentMethod.setText(topMethod == null ? "데이터 없음" : topMethod);

        String topName = rankAdapter.getTopSubscriptionName();
        topSubscription.setText(topName == null ? "데이터 없음" : topName);

        setCategoryDonut(view, categoryMap);
    }


    // 카테고리별 지출 비율을 도넛 그래프로 표시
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

        for (int i = 0; i < 4; i++) {
            donuts[i].setVisibility(View.GONE);
            ((View) names[i].getParent()).setVisibility(View.GONE);
        }//보이지 않게 초기화

        ArrayList<Map.Entry<String, Long>> entries = new ArrayList<>();
        long total = 0;

        for (Map.Entry<String, Long> entry : categoryMap.entrySet()) {//카테고리맵에서 각각의 엔트리를 저장 후 합산
            if (entry.getValue() <= 0) continue;
            entries.add(entry);
            total += entry.getValue();
        }

        if (total == 0 || entries.isEmpty()) {
            topCategory.setText("데이터 없음");
            centerPercent.setText("0%");
            centerName.setText("데이터 없음");
            view.findViewById(R.id.etc).setVisibility(View.GONE);
            return;
        }

        entries.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        //금액 큰순으로 정렬

        long[] amounts = new long[4];
        String[] categories = new String[4];
        int categoryCount = 0;
        ArrayList<Map.Entry<String, Long>> rest = new ArrayList<>();//기타용 저장배열


        for (Map.Entry<String, Long> entry : entries) {
            if (categoryCount < 3 && !"기타".equals(entry.getKey())) {
                categories[categoryCount] = entry.getKey();
                amounts[categoryCount] = entry.getValue();
                categoryCount++;
            } else {
                rest.add(entry);
            }
        }

        TextView etc = view.findViewById(R.id.etc);
        etc.setVisibility(View.GONE);

        // 네 번째 이후 카테고리는 기타로 합산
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
                    if (rest.size() > 2) text += " 외 " + (rest.size() - 2) + "개";
                    etc.setText(text);
                    etc.setVisibility(View.VISIBLE);
                }
            }
        }

        // 가장 많이 지출한 카테고리와 마지막 카테고리 인덱스 찾기
        int first = 0;
        int last = 3;
        // 가장 많이 지출한 카테고리 비율 표시
        int topPercent = (int) Math.round(amounts[first] * 100.0 / total);
        centerPercent.setText(topPercent + "%");
        centerName.setText(categories[first]);
        topCategory.setText(categories[first]);

        int currentProgress = 0;
        long currentAmount = 0;

        // 카테고리가 존재하는 인덱스만 도넛 그래프로 표시
        for (int i = 0; i < 4; i++) {
            if (categories[i] == null) continue;

            currentAmount += amounts[i];
            int endProgress = (i == last) ? 1000 : (int) Math.round(currentAmount * 1000.0 / total);
            int progress = endProgress - currentProgress;

            donuts[i].setMax(1000);
            donuts[i].setProgress(progress);
            donuts[i].setRotation(currentProgress * 360f / 1000f);
            donuts[i].setVisibility(View.VISIBLE);

            names[i].setText(categories[i]);
            percents[i].setText((int) Math.round(amounts[i] * 100.0 / total) + "%");
            prices[i].setText(nf.format(amounts[i]) + "원");
            ((View) names[i].getParent()).setVisibility(View.VISIBLE);
            currentProgress = endProgress;
        }
    }
    @Override
    public void onDestroyView() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroyView();
    }
}
