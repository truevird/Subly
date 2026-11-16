
package com.example.subly;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SubscriptionRankAdapter
        extends RecyclerView.Adapter<SubscriptionRankAdapter.RankViewHolder> {

    private static final int MAX_ITEMS = 4;

    private final List<Integer> subscriptionIds = new ArrayList<>();
    private final List<String> subscriptionNames = new ArrayList<>();
    private final List<Long> subscriptionAmounts = new ArrayList<>();

    // 전체 지출 합계
    private long totalAmount = 0;

    public SubscriptionRankAdapter() {
    }

    // 과거 월: 실제 결제 내역으로 집계
    public void setPaymentHistories(List<PaymentHistory> data) {

        Map<Integer, Long> amountMap = new LinkedHashMap<>();
        Map<Integer, String> nameMap = new LinkedHashMap<>();

        totalAmount = 0;

        for (PaymentHistory item : data) {

            if (item == null) continue;

            int id = item.getSubscriptionId();
            long amount = item.getPaidAmount();

            amountMap.put(id, amountMap.getOrDefault(id, 0L) + amount);

            nameMap.put(id, item.getSubscriptionName());

            totalAmount += amount;
        }

        updateLists(amountMap, nameMap);
    }

    // 이번 달: 결제 예정 구독으로 집계
    public void setSubscriptions(List<Subscription> data, List<PaymentHistory> pdata) {

        Map<Integer, Long> amountMap = new LinkedHashMap<>();
        Map<Integer, String> nameMap = new LinkedHashMap<>();

        totalAmount = 0;

        for (PaymentHistory item : pdata) {

            if (item == null) continue;

            int id = item.getSubscriptionId();
            long amount = item.getPaidAmount();

            amountMap.put(id, amountMap.getOrDefault(id, 0L) + amount);

            nameMap.put(id, item.getSubscriptionName());

            totalAmount += amount;
        }

        for (Subscription item : data) {

            if (item == null ||
                    !Integer.valueOf(1).equals(item.getSubscribeActive())) {
                continue;
            }

            if (item.getId() == null) continue;

            int id = item.getId();
            long amount = item.getAmount();

            amountMap.put(id, amountMap.getOrDefault(id, 0L) + amount);

            nameMap.put(id, item.getName());

            totalAmount += amount;
        }

        updateLists(amountMap, nameMap);
    }

    // 금액 내림차순 정렬 및 상위 4개 저장
    private void updateLists(
            Map<Integer, Long> amountMap,
            Map<Integer, String> nameMap) {

        subscriptionIds.clear();
        subscriptionNames.clear();
        subscriptionAmounts.clear();

        List<Integer> sortedIds = new ArrayList<>(amountMap.keySet());

        sortedIds.sort(Comparator.comparingLong((Integer id) -> amountMap.get(id)).reversed());

        int count = Math.min(MAX_ITEMS, sortedIds.size());

        for (int i = 0; i < count; i++) {

            int id = sortedIds.get(i);

            subscriptionIds.add(id);
            subscriptionNames.add(nameMap.get(id));
            subscriptionAmounts.add(amountMap.get(id));
        }

        notifyDataSetChanged();
    }

    // 가장 많이 지출하는 구독
    public String getTopSubscriptionName() {
        return subscriptionNames.isEmpty() ? null : subscriptionNames.get(0);
    }

    @NonNull
    @Override
    public RankViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item4, parent, false);
        return new RankViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RankViewHolder holder, int position) {

        NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);
        long amount = subscriptionAmounts.get(position);
        double ratio = totalAmount > 0 ? amount / (double) totalAmount : 0;

        // 텍스트 표시용 비율
        int percent = (int) Math.round(ratio * 100);

        // ProgressBar 표시용 비율
        int progress = ratio > 0 ? Math.max(1, (int) Math.round(ratio * 1000)) : 0;

        holder.rankName.setText(subscriptionNames.get(position));
        holder.rankPercent.setText(percent + "%");
        holder.rankPrice.setText(nf.format(amount) + "원");

        holder.rankBar.setMax(1000);
        holder.rankBar.setProgress(progress);
    }

    @Override
    public int getItemCount() {
        return subscriptionNames.size();
    }

    static class RankViewHolder extends RecyclerView.ViewHolder {

        TextView rankName;
        TextView rankPercent;
        TextView rankPrice;
        ProgressBar rankBar;

        RankViewHolder(@NonNull View itemView) {
            super(itemView);

            rankName = itemView.findViewById(R.id.rank_name);
            rankPercent = itemView.findViewById(R.id.rank_pct);
            rankPrice = itemView.findViewById(R.id.rank_price);
            rankBar = itemView.findViewById(R.id.rank_bar);
        }
    }
}
