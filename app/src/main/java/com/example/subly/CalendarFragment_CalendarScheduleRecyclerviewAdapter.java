package com.example.subly;

import static com.example.subly.MainActivity.isActiveSubscription;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CalendarFragment_CalendarScheduleRecyclerviewAdapter extends RecyclerView.Adapter<CalendarFragment_CalendarScheduleRecyclerviewAdapter.ViewHolder> {

    private static final int TYPE_NORMAL = 0;
    private static final int TYPE_EMPTY = 1;

    // 결제 예정 구독 목록
    private final List<Subscription> plannedData = new ArrayList<>();
    // 실제 결제 기록 목록
    private final List<PaymentHistory> historyData = new ArrayList<>();
    private View.OnClickListener clickListener;
    NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);

    // 클릭 리스너 설정
    public void setClickListener(View.OnClickListener listener) {
        clickListener = listener;
    }


    // 선택된 날짜의 결제 목록을 갱신
    // 전달받은 데이터에서 선택한 날짜에 해당하는 결제 내역만 추출
    public void setData(List<Subscription> subscriptions,
                        List<PaymentHistory> histories,
                        LocalDate selectedDate) {

        plannedData.clear();
        historyData.clear();

        // 선택 날짜의 결제 예정 구독 추출
        if (subscriptions != null && selectedDate != null) {
            for (Subscription item : subscriptions) {

                if (!isActiveSubscription(item)) {
                    continue;
                }

                try {
                    LocalDate billingDate = LocalDate.parse(item.getBillingDay());

                    if (billingDate.equals(selectedDate)) {
                        plannedData.add(item);
                    }
                } catch (Exception e) {
                    // 날짜 형식이 잘못된 구독은 제외
                }
            }
        }

        // 선택 날짜의 실제 결제 기록 추출
        if (histories != null && selectedDate != null) {
            for (PaymentHistory item : histories) {

                try {
                    LocalDate paidDate = LocalDate.parse(item.getPaidDate());

                    if (paidDate.equals(selectedDate)) {
                        historyData.add(item);
                    }
                } catch (Exception e) {
                    // 날짜 형식이 잘못된 결제 기록은 제외
                }
            }
        }

        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        if (plannedData.isEmpty() && historyData.isEmpty()) {
            return TYPE_EMPTY;
        }

        return TYPE_NORMAL;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_EMPTY) {
            TextView emptyView = new TextView(parent.getContext());
            int height = (int) (72 * parent.getResources().getDisplayMetrics().density + 0.5f);
            RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height);
            emptyView.setLayoutParams(params);
            emptyView.setGravity(Gravity.CENTER);
            emptyView.setBackgroundResource(R.drawable.card);
            emptyView.setText(R.string.cal_empty);
            emptyView.setTextColor(ContextCompat.getColor(parent.getContext(), R.color.slate));
            emptyView.setTextSize(14);
            return new ViewHolder(emptyView, true);
        }
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.calendar_fragment_schedule_item, parent, false);
        return new ViewHolder(view, false);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        if (getItemViewType(position) == TYPE_EMPTY) {
            return;
        }

        String name;
        long amount;
        Object item;

        // 결제 예정 구독
        if (position < plannedData.size()) {

            Subscription subscription = plannedData.get(position);

            name = subscription.getName();
            amount = subscription.getAmount();
            item = subscription;

            holder.status.setText(R.string.plan);
            holder.status.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.violet_deep));

        } else {

            // 실제 결제 기록
            int index = position - plannedData.size();

            PaymentHistory history = historyData.get(index);

            name = history.getSubscriptionName();
            amount = history.getPaidAmount();
            item = history;

            holder.status.setText(R.string.done);
            holder.status.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.slate));
        }

        // 구독 이름 표시
        holder.name.setText(name);

        // 구독 이름의 첫 글자 표시
        if (name != null && !name.isEmpty()) {
            holder.avatar.setText(name.substring(0, 1).toUpperCase(Locale.KOREA));
        } else {
            holder.avatar.setText("?");
        }

        // 금액 표시
        holder.amount.setText(nf.format(amount) + "원");

        // 실제 데이터 객체를 클릭한 View에 저장
        holder.itemView.setTag(item);

        // 항목 클릭
        holder.itemView.setOnClickListener(clickListener);
    }

    @Override
    public int getItemCount() {
        int count = plannedData.size() + historyData.size();
        return count == 0 ? 1 : count;
    }


    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView avatar;
        TextView name;
        TextView amount;
        TextView status;
        public ViewHolder(@NonNull View itemView, boolean isEmpty) {
            super(itemView);
            if (!isEmpty) {
                avatar = itemView.findViewById(R.id.avatar3);
                name = itemView.findViewById(R.id.name3);
                amount = itemView.findViewById(R.id.amount3);
                status = itemView.findViewById(R.id.status3);
            }
        }
    }
}
