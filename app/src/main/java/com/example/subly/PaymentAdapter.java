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

/** 선택한 월의 결제 수단별 지출을 표시하는 어댑터 */
public class PaymentAdapter extends RecyclerView.Adapter<PaymentAdapter.PaymentViewHolder> {

    private final List<PaymentRow> paymentList = new ArrayList<>();

    public PaymentAdapter() {
    }

    //실제 결제 내역을 결제 수단별로 합산한다.
    public void setPaymentHistories(List<PaymentHistory> histories) {
        paymentList.clear();
        Map<String, PaymentRow> paymentMap = new LinkedHashMap<>();

        if (histories != null) {
            for (PaymentHistory history : histories) {
                if (history == null) continue;

                String method = normalize(history.getPaymentMethod());
                PaymentRow row = paymentMap.get(method);
                if (row == null) {
                    row = new PaymentRow(method);
                    paymentMap.put(method, row);
                }

                row.totalAmount += history.getPaidAmount();
                row.addSubscriptionName(history.getSubscriptionName());
            }
        }

        paymentList.addAll(paymentMap.values());
        sortRows();
        notifyDataSetChanged();
    }

    //이번 달 결제 예정 구독을 결제 수단별로 합산
    public void setSubscriptions(List<Subscription> subscriptions, List<PaymentHistory> histories) {
        paymentList.clear();
        Map<String, PaymentRow> paymentMap = new LinkedHashMap<>();

        if (histories != null) {
            for (PaymentHistory history : histories) {
                if (history == null) continue;

                String method = normalize(history.getPaymentMethod());
                PaymentRow row = paymentMap.get(method);
                if (row == null) {
                    row = new PaymentRow(method);
                    paymentMap.put(method, row);
                }

                row.totalAmount += history.getPaidAmount();
                row.addSubscriptionName(history.getSubscriptionName());
            }
        }

        if (subscriptions != null) {
            for (Subscription subscription : subscriptions) {
                if (subscription == null || !Integer.valueOf(1).equals(subscription.getSubscribeActive())) {
                    continue;
                }

                String method = normalize(subscription.getPaymentMethod());
                PaymentRow row = paymentMap.get(method);
                if (row == null) {
                    row = new PaymentRow(method);
                    paymentMap.put(method, row);
                }

                // 이번 달 분석이므로 연간 환산하지 않고 해당 월 결제 금액을 사용한다.
                row.totalAmount += subscription.getAmount();
                row.addSubscriptionName(subscription.getName());
            }
        }

        paymentList.addAll(paymentMap.values());
        sortRows();
        notifyDataSetChanged();
    }

    //가장 지출이 큰 결제 수단명 반환
    public String getTopPaymentMethod() {
        return paymentList.isEmpty() ? null : paymentList.get(0).paymentMethod;
    }

    private void sortRows() {
        paymentList.sort((a, b) -> Long.compare(b.totalAmount, a.totalAmount));
    }

    private String normalize(String value) {
        return value == null || value.trim().isEmpty() ? "미지정" : value.trim();
    }

    @NonNull
    @Override
    public PaymentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item3, parent, false);
        return new PaymentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PaymentViewHolder holder, int position) {
        PaymentRow item = paymentList.get(position);
        NumberFormat numberFormat = NumberFormat.getNumberInstance(Locale.KOREA);

        holder.payName.setText(item.paymentMethod);
        holder.payPrice.setText(numberFormat.format(item.totalAmount) + "원");
        holder.paySubs.setText(TextUtils.join(", ", item.subscriptionNames));
    }

    @Override
    public int getItemCount() {
        return paymentList.size();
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

    private static class PaymentRow {
        final String paymentMethod;
        final Set<String> subscriptionNames = new LinkedHashSet<>();
        long totalAmount;

        PaymentRow(String paymentMethod) {
            this.paymentMethod = paymentMethod;
        }

        void addSubscriptionName(String name) {
            if (name != null && !name.trim().isEmpty()) {
                subscriptionNames.add(name.trim());
            }
        }
    }
}
