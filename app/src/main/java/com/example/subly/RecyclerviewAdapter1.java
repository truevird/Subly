package com.example.subly;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class RecyclerviewAdapter1 extends RecyclerView.Adapter<RecyclerviewAdapter1.ViewHolder>{
    private final Context context;
    private final List<Subscription> mData = new ArrayList<>();
    private ItemClickListener mClickListener;
    NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);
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
        holder.amount.setText(nf.format(item.getAmount())+"원");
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
            LocalDate date1 = LocalDate.parse(item1.getBillingDay());
            LocalDate date2 = LocalDate.parse(item2.getBillingDay());

            return date1.compareTo(date2);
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

        LocalDate date = LocalDate.parse(item.getBillingDay());

        return date.getYear() + "년 " + date.getMonthValue() + "월 " + date.getDayOfMonth() + "일";
    }
    public String calculateDday(Subscription item) {

        LocalDate date = LocalDate.parse(item.getBillingDay());
        LocalDate today = LocalDate.now();

        long diffDays = ChronoUnit.DAYS.between(today, date);

        if (diffDays == 0) {
            return "D-Day";
        }

        return "D-" + diffDays;
    }
    public Subscription getFirstItem() {

        if (mData.isEmpty()) {
            return null;
        }

        return mData.get(0);
    }



}

