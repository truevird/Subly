package com.example.subly;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RecyclerviewAdapter2 extends RecyclerView.Adapter<RecyclerviewAdapter2.ViewHolder>{
    private final Context context;
    private final List<Subscription> mData = new ArrayList<>();
    private ItemClickListener mClickListener;
    public RecyclerviewAdapter2(Context context, List<Subscription> data){
        this.context = context;
        this.mData.addAll(data);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater mInflator = LayoutInflater.from(context);
        View view = mInflator.inflate(R.layout.item2, parent,false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Subscription item = mData.get(position);
        holder.name.setText(item.getName());
        holder.cycle.setText(String.valueOf("-"+item.getPaymentCycle()+" ")
                +String.valueOf(LocalDate.parse(item.getStartPaymentDay()).getDayOfMonth())+"일");
        holder.cycle2.setText(String.valueOf(item.getBillingDay()));
        holder.amount.setText(String.valueOf(item.getAmount())+"원");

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
    public class ViewHolder extends RecyclerView.ViewHolder{
        TextView name;
        TextView cycle;
        TextView cycle2;
        TextView amount;
        ImageView alarm2;
        public ViewHolder(View itemView){
            super(itemView);
            name = itemView.findViewById(R.id.name2);
            cycle = itemView.findViewById(R.id.payday);
            cycle2 = itemView.findViewById(R.id.payday2);
            amount = itemView.findViewById(R.id.amount2);
            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (mClickListener != null && position != RecyclerView.NO_POSITION) {
                    mClickListener.onItemClick(v, mData.get(position));
                }
            });
            final boolean alarmtg [] = {true};
            alarm2 = itemView.findViewById(R.id.alarm2);
            alarm2.setOnClickListener(v -> {
                if(alarmtg[0]){
                    alarm2.setImageResource(android.R.drawable.arrow_down_float);
                    alarmtg[0] = false;
                }
                else{
                    alarm2.setImageResource(android.R.drawable.arrow_up_float);
                    alarmtg[0] = true;
                }
            });
        }
    }
    public void updateData(List<Subscription> newData){
        mData.clear();
        mData.addAll(newData);
        notifyDataSetChanged();
    }

}
