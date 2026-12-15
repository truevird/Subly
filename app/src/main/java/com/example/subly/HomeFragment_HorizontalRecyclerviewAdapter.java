package com.example.subly;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment_HorizontalRecyclerviewAdapter extends RecyclerView.Adapter<HomeFragment_HorizontalRecyclerviewAdapter.ViewHolder> {

    private final List<Subscription> mdata = new ArrayList<>();
    private ItemClickListener clickListener;
    NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);
    public HomeFragment_HorizontalRecyclerviewAdapter(List<Subscription> subscriptions) {
        updateData(subscriptions);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.home_fragment_horizontal_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Subscription item = mdata.get(position);
        holder.avatar.setText(item.getName().substring(0, 1).toUpperCase(Locale.KOREA));
        holder.name.setText(item.getName());
        LocalDate billingday = LocalDate.parse(item.getBillingDay());
        holder.upcoming.setText(billingday.getYear() + "년 " + billingday.getMonthValue() + "월 " + billingday.getDayOfMonth() + "일");
        holder.amount.setText(nf.format(item.getAmount()) + "원");
        holder.dday.setText(MainActivity.getDday(LocalDate.parse(item.getBillingDay())));
    }

    @Override
    public int getItemCount() {
        return mdata.size();
    }

    public void setmClickListener(ItemClickListener listener) {
        clickListener = listener;
    }
    public interface ItemClickListener {//인터페이스로 자체 클릭리스너 구현하여 객체전달
        void onItemClick(View view, Subscription item);
    }

    // 결제 예정일이 빠른 순으로 정렬
    public void updateData(List<Subscription> subscriptions) {
        mdata.clear();
        if (subscriptions != null) {
            for (Subscription subscription : subscriptions) {
                if (MainActivity.isActiveSubscription(subscription)) {
                    mdata.add(subscription);
                }
            }
        }

        mdata.sort((item1, item2) -> LocalDate.parse(item1.getBillingDay()).compareTo(LocalDate.parse(item2.getBillingDay())));
        notifyDataSetChanged();
    }

    // 가장 가까운 결제 예정 구독을 반환
    public Subscription getFirstItem() {
        if(mdata.isEmpty()) return null;
        else return mdata.get(0);
    }


    class ViewHolder extends RecyclerView.ViewHolder {
        TextView name;
        TextView upcoming;
        TextView amount;
        TextView dday;
        ImageView alarm;
        TextView avatar;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.name1);
            avatar = itemView.findViewById(R.id.avatar1);
            upcoming = itemView.findViewById(R.id.upcoming_pay);
            amount = itemView.findViewById(R.id.amount1);
            dday = itemView.findViewById(R.id.dday1);
            alarm = itemView.findViewById(R.id.alarm1);

            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (clickListener != null && position != RecyclerView.NO_POSITION) {
                    clickListener.onItemClick(v, mdata.get(position));
                }
            });

            final boolean[] alarmState = {true};
            alarm.setOnClickListener(v -> {//알람버튼 클릭시 상태토글
                if (alarmState[0]) {
                    alarm.setImageResource(android.R.drawable.arrow_down_float);
                    alarmState[0] = false;
                } else {
                    alarm.setImageResource(android.R.drawable.arrow_up_float);
                    alarmState[0] = true;
                }
            });
        }
    }
}
