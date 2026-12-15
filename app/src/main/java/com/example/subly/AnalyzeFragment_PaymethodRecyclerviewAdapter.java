package com.example.subly;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AnalyzeFragment_PaymethodRecyclerviewAdapter extends RecyclerView.Adapter<AnalyzeFragment_PaymethodRecyclerviewAdapter.PaymentViewHolder> {

    private final List<String> paymentMethods = new ArrayList<>();
    private final List<Long> paymentAmounts = new ArrayList<>();
    private final List<String> subscriptionNames = new ArrayList<>();
    private static final int MAX_ITEMS = 4;
    NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);

    // 과거 달의 실제 결제 이력을 결제 수단별로 집계
    public void setPaymentHistories(List<PaymentHistory> histories) {
        setData(null, histories);
    }

    // 이번 달 결제 이력과 결제 예정 구독을 결제 수단별로 집계
    public void setSubscriptions(List<Subscription> subscriptions, List<PaymentHistory> histories) {
        setData(subscriptions, histories);
    }

    // 결제 이력과 예정 구독을 같은 방식으로 합산
    private void setData(List<Subscription> subscriptions, List<PaymentHistory> histories) {
        Map<String, Long> amountMap = new LinkedHashMap<>();
        Map<String, Set<String>> nameMap = new LinkedHashMap<>();

        if (histories != null) {//기록 합산
            for (PaymentHistory history : histories) {
                if (history == null) continue;

                String method = history.getPaymentMethod();
                if (method.equals("")) continue;
                amountMap.put(method, amountMap.getOrDefault(method, 0L) + history.getPaidAmount());
                String name = history.getSubscriptionName();
                if (name != null && !name.trim().isEmpty())nameMap.computeIfAbsent(method, key -> new LinkedHashSet<>()).add(name.trim());
            }
        }

        if (subscriptions != null) {//결제 예정 합산
            for (Subscription item : subscriptions) {
                if (!MainActivity.isActiveSubscription(item)) continue;

                String method = item.getPaymentMethod();
                if (method.equals("")) continue;
                amountMap.put(method, amountMap.getOrDefault(method, 0L) + item.getAmount());
                String name = item.getName();
                if (name != null && !name.trim().isEmpty()) nameMap.computeIfAbsent(method, key -> new LinkedHashSet<>()).add(name.trim());
            }
        }

        paymentMethods.clear();
        paymentAmounts.clear();
        subscriptionNames.clear();

        List<String> sortedMethods = new ArrayList<>(amountMap.keySet());
        sortedMethods.sort((first, second) -> Long.compare(amountMap.get(second), amountMap.get(first)));

        int count = Math.min(MAX_ITEMS, sortedMethods.size());
        for (int i = 0; i < count; i++) {
            String method = sortedMethods.get(i);
            paymentMethods.add(method);
            paymentAmounts.add(amountMap.get(method));
            Set<String> names = nameMap.get(method);
            subscriptionNames.add(names == null ? "" : TextUtils.join(", ", names));
        }


        notifyDataSetChanged();
    }

    // 가장 지출이 큰 결제 수단명을 반환
    public String getTopPaymentMethod() {
        if(paymentMethods.isEmpty()) return null;
        else return paymentMethods.get(0);
    }

    @NonNull
    @Override
    public PaymentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.analyze_fragment_paymethod_item, parent, false);
        return new PaymentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PaymentViewHolder holder, int position) {
        holder.payName.setText(paymentMethods.get(position));
        holder.payPrice.setText(nf.format(paymentAmounts.get(position)) + "원");
        holder.paySubs.setText(subscriptionNames.get(position));
    }

    @Override
    public int getItemCount() {
        return paymentMethods.size();
    }

    static class PaymentViewHolder extends RecyclerView.ViewHolder {
        final TextView payName;
        final TextView payPrice;
        final TextView paySubs;

        PaymentViewHolder(@NonNull View itemView) {
            super(itemView);
            payName = itemView.findViewById(R.id.pay_name);
            payPrice = itemView.findViewById(R.id.pay_price);
            paySubs = itemView.findViewById(R.id.pay_subs);
        }
    }
}
