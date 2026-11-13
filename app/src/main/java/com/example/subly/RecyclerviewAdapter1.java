package com.example.subly;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

public class RecyclerviewAdapter1 extends RecyclerView.Adapter<RecyclerviewAdapter1.ViewHolder>{
    private final Context context;
    private final List<Subscription> mData = new ArrayList<>();
    private ItemClickListener mClickListener;
    public RecyclerviewAdapter1(Context context, List<Subscription> data){
        this.context = context;
        this.mData.addAll(data);
        sortByDday();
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
        holder.upcoming.setText(calculateNextBillingDate(item));
        holder.amount.setText(String.valueOf(item.getAmount())+"원");
        holder.dday.setText(String.valueOf(calculateDday(item)));
        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && mClickListener != null) {
                mClickListener.onItemClick(v, mData.get(pos));
            }
        });
    }

    @Override
    public int getItemCount() {
        return mData.size();
    }
    void setmClickListener(ItemClickListener itemClickListener){
        mClickListener = itemClickListener;
    }
    public interface ItemClickListener {
        void onItemClick(View view, Subscription item);
    }

    private void sortByDday() {

        Collections.sort(mData, (item1, item2) -> {
            Calendar date1 = getNextBillingCalendar(item1);
            Calendar date2 = getNextBillingCalendar(item2);
            if (date1 == null && date2 == null) return 0;
            if (date1 == null) return 1;
            if (date2 == null) return -1;
            return Long.compare(date1.getTimeInMillis(), date2.getTimeInMillis());
        });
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
                int position = getBindingAdapterPosition();
                if (mClickListener != null && position != RecyclerView.NO_POSITION) {
                    mClickListener.onItemClick(v,mData.get(position));
                }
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

    public void updateData(List<Subscription> newData){
        mData.clear();
        mData.addAll(newData);
        sortByDday();
        notifyDataSetChanged();
    }

    public String calculateNextBillingDate(Subscription item) {
        Calendar target = getNextBillingCalendar(item);
        int year = target.get(Calendar.YEAR);
        int month = target.get(Calendar.MONTH) + 1;
        int day = target.get(Calendar.DAY_OF_MONTH);
        return year + "년 " + month + "월 " + day + "일";
    }

    private Calendar createPaymentDate(int year, int month, int billingDay) {
        Calendar date = Calendar.getInstance();
        date.clear();
        date.set(year, month - 1, 1);
        int maxDay = date.getActualMaximum(Calendar.DAY_OF_MONTH );
        int validDay = Math.min(billingDay, maxDay);
        date.set(Calendar.DAY_OF_MONTH, validDay);
        return date;
    }
    public String calculateDday(Subscription item) {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        String nextDate = calculateNextBillingDate(item);
        Calendar target = getNextBillingCalendar(item);
        long diffMillis = target.getTimeInMillis() - today.getTimeInMillis();
        long diffDays = diffMillis / (24 * 60 * 60 * 1000);
        if (diffDays == 0) {
            return "D-Day";
        }
        return "D-" + diffDays;
    }
    private Calendar getNextBillingCalendar(Subscription item) {
        Calendar today = Calendar.getInstance();

        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        int year = today.get(Calendar.YEAR);
        int month = today.get(Calendar.MONTH) + 1;
        int billingDay = Integer.parseInt(item.getBillingDay());

        Calendar target= null;
        if ("매월".equals(item.getPaymentCycle())) {
            target = createPaymentDate(year, month, billingDay);
            if (target.before(today)) {
                Calendar nextMonth = (Calendar) today.clone();
                nextMonth.add(Calendar.MONTH, 1);
                target = createPaymentDate(nextMonth.get(Calendar.YEAR), nextMonth.get(Calendar.MONTH) + 1, billingDay);
            }
        }
        else if ("매년".equals(item.getPaymentCycle())) {
            int billingMonth = Integer.parseInt(item.getBillingMonth());
            target = createPaymentDate( year, billingMonth, billingDay);
            if (target.before(today)) {
                target = createPaymentDate(year + 1, billingMonth, billingDay);
            }
        }
        return target;
    }


}

