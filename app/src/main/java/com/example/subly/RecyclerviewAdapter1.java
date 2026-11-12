package com.example.subly;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Calendar;
import java.util.List;

public class RecyclerviewAdapter1 extends RecyclerView.Adapter<RecyclerviewAdapter1.ViewHolder>{
    private final Context context;
    private final List<Subscription> mData;
    private ItemClickListener mClickListener;
    public RecyclerviewAdapter1(Context context, List<Subscription> data){
        this.context = context;
        this.mData = data;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater mInflator = LayoutInflater.from(context);
        View view = mInflator.inflate(R.layout.item1, parent,false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Subscription item = mData.get(position);
        holder.name.setText(item.getName());
        holder.upcoming.setText(calculateNextBillingDate(item.getBillingDay()));
        holder.amount.setText(String.valueOf(item.getAmount())+"원");
        holder.dday.setText(String.valueOf(calculateDday(item.getBillingDay())));


    }

    @Override
    public int getItemCount() {
        return mData.size();
    }
    void setmClickListener(ItemClickListener itemClickListener){
        mClickListener = itemClickListener;
    }
    public interface ItemClickListener {//어댑터 내부에서 할 수 없는 클릭만 처리
        void onItemClick(View view, int position);
    }
    public class ViewHolder extends RecyclerView.ViewHolder{
        TextView name;
        TextView upcoming;
        TextView amount;
        TextView dday;


        ImageView alarm1;
        public ViewHolder(View itemView){
            super(itemView);
            name = itemView.findViewById(R.id.name1);
            upcoming = itemView.findViewById(R.id.upcoming_pay);
            amount = itemView.findViewById(R.id.amount1);
            dday = itemView.findViewById(R.id.dday1);
            itemView.setOnClickListener(v -> {
                if(mClickListener != null)mClickListener.onItemClick(v,getAdapterPosition());
            });

            final boolean alarmtg [] = {true};
            alarm1 = itemView.findViewById(R.id.alarm1);
            alarm1.setOnClickListener(v -> {
                if(alarmtg[0]){
                    alarm1.setImageResource(android.R.drawable.arrow_down_float);
                    alarmtg[0] = false;
                }
                else{
                    alarm1.setImageResource(android.R.drawable.arrow_up_float);
                    alarmtg[0] = true;
                }
            });




        }
    }
    public String calculateNextBillingDate(String billingDayStr) {
        if (billingDayStr == null || billingDayStr.isEmpty()) return "";

        int billingDay = Integer.parseInt(billingDayStr);

        Calendar today = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.set(Calendar.DAY_OF_MONTH, billingDay);
        // 만약 오늘 날짜가 이번 달 결제일보다 이미 지났다면, 다음 달로 설정
        if (today.after(target)) {
            target.add(Calendar.MONTH, 1);
        }

        int year = target.get(Calendar.YEAR);
        int month = target.get(Calendar.MONTH) + 1;
        int day = target.get(Calendar.DAY_OF_MONTH);

        return year + "년 " + month + "월 " + day + "일";
    }
    public String calculateDday(String billingDayStr) {
        if (billingDayStr == null || billingDayStr.isEmpty()) return "D-?";

        int billingDay = Integer.parseInt(billingDayStr);

        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        Calendar target = Calendar.getInstance();
        target.set(Calendar.HOUR_OF_DAY, 0);
        target.set(Calendar.MINUTE, 0);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);

        target.set(Calendar.DAY_OF_MONTH, billingDay);

        // 이미 이번 달 결제일이 지났다면 다음 달로 설정
        if (today.after(target)) {
            target.add(Calendar.MONTH, 1);
        }

        // 밀리초 단위 차이를 구한 뒤 일(Day) 단위로 변환
        long diffMillis = target.getTimeInMillis() - today.getTimeInMillis();
        long diffDays = diffMillis / (24 * 60 * 60 * 1000);

        if (diffDays == 0) {
            return "D-Day";
        } else {
            return "D-" + diffDays;
        }
    }

}

