package com.example.subly;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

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
        TextView dday;
        ImageView alarm1;
        public ViewHolder(View itemView){
            super(itemView);
            dday = itemView.findViewById(R.id.rv1_dday);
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

}
