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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AnalyzeFragment_SubscriptionRankRecyclerviewAdapter extends RecyclerView.Adapter<AnalyzeFragment_SubscriptionRankRecyclerviewAdapter.RankViewHolder> {

    private static final int MAX_ITEMS = 4;

    private final List<String> subscriptionNames = new ArrayList<>();
    private final List<Long> subscriptionAmounts = new ArrayList<>();
    private long totalAmount;
    NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);

    // 과거 달은 실제 결제 이력으로 집계, 프래그먼트에서 호출됨
    public void setPaymentHistories(List<PaymentHistory> histories) {
        setData(null, histories);
    }

    // 이번 달은 실제 결제 이력과 결제 예정 구독 합산, 프래그먼트에서 호출됨
    public void setSubscriptions(List<Subscription> subscriptions, List<PaymentHistory> histories) {
        setData(subscriptions, histories);
    }

    // 구독별 금액을 합산하고 구독내역 저장
    private void setData(List<Subscription> subscriptions, List<PaymentHistory> histories) {
        Map<Integer, Long> amountMap = new LinkedHashMap<>();
        Map<Integer, String> nameMap = new LinkedHashMap<>();
        totalAmount = 0;

        if (histories != null) {
            for (PaymentHistory item : histories) {
                if (item == null) continue;

                int id = item.getSubscriptionId();
                long amount = item.getPaidAmount();
                amountMap.put(id, amountMap.getOrDefault(id, 0L) + amount);
                nameMap.put(id, item.getSubscriptionName());
                totalAmount += amount;
            }
        }

        if (subscriptions != null) {
            for (Subscription item : subscriptions) {
                if (!MainActivity.isActiveSubscription(item) || item.getId() == null) continue;

                int id = item.getId();
                long amount = item.getAmount();
                amountMap.put(id, amountMap.getOrDefault(id, 0L) + amount);
                nameMap.put(id, item.getName());
                totalAmount += amount;
            }
        }

        subscriptionNames.clear();
        subscriptionAmounts.clear();

        List<Integer> sortedIds = new ArrayList<>(amountMap.keySet());
        sortedIds.sort((first, second) -> Long.compare(amountMap.get(second), amountMap.get(first)));

        int count = Math.min(MAX_ITEMS, sortedIds.size());//상위 4개만 출력
        for (int i = 0; i < count; i++) {
            int id = sortedIds.get(i);
            subscriptionNames.add(nameMap.get(id));
            subscriptionAmounts.add(amountMap.get(id));
        }

        notifyDataSetChanged();
    }

    // 가장 많이 지출한 구독 이름 반환
    public String getTopSubscriptionName() {
        if(subscriptionNames.isEmpty()) return  null;
        else return subscriptionNames.get(0);
    }

    @NonNull
    @Override
    public RankViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.analyze_fragment_subscriptionrank_item, parent, false);
        return new RankViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RankViewHolder holder, int position) {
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
