
package com.example.subly;

import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CalendarScheduleAdapter extends RecyclerView.Adapter<CalendarScheduleAdapter.ViewHolder> {

    private final List<CalendarSchedule> mData = new ArrayList<>();
    private final NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);
    private setmClickListener mClickListener;
    private static final int TYPE_NORMAL = 0;
    private static final int TYPE_EMPTY = 1;
    // 항목 클릭 인터페이스
    public interface setmClickListener {
        void onScheduleClick(CalendarSchedule item);
    }


    public void setmClickListener(setmClickListener listener) {
        mClickListener = listener;
    }

    // 데이터 갱신
    public void setData(List<CalendarSchedule> list) {
        mData.clear();
        if (list != null) {
            mData.addAll(list);
        }
        notifyDataSetChanged();
    }


    @Override
    public int getItemViewType(int position) {
        if (mData.isEmpty()) {
            return TYPE_EMPTY;
        }
        return TYPE_NORMAL;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        // 결제 내역이 없는 경우
        if (viewType == TYPE_EMPTY) {
            TextView emptyView = new TextView(parent.getContext());
            RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(parent, 70));
            emptyView.setLayoutParams(params);
            emptyView.setGravity(Gravity.CENTER);
            emptyView.setText("선택한 날짜에 결제 내역이 없습니다.");
            emptyView.setTextColor(
                    Color.parseColor("#888888")
            );
            emptyView.setTextSize(14);
            return new ViewHolder(emptyView, true);
        }

        // 결제 내역이 있는 경우
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item6, parent, false);
        return new ViewHolder(view, false);
    }


    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        // 빈 내역
        if (getItemViewType(position) == TYPE_EMPTY) {
            return;
        }
        CalendarSchedule item = mData.get(position);
        // 구독 이름
        holder.name.setText(item.name);
        // 첫 글자
        if (item.name != null && !item.name.isEmpty()) {
            holder.avatar.setText(item.name.substring(0, 1).toUpperCase(Locale.KOREA));

        } else {
            holder.avatar.setText("?");
        }
        // 결제 금액
        holder.amount.setText(nf.format(item.amount) + "원");
        // 예정과 완료 구분
        if ("결제 예정".equals(item.type)) {
            holder.amount.setTextColor(Color.parseColor("#2F80ED"));
        } else {
            holder.amount.setTextColor(Color.parseColor("#20A56B"));
        }
        // 항목 클릭
        holder.itemView.setOnClickListener(v -> {
            if (mClickListener != null) {
                mClickListener.onScheduleClick(item);
            }
        });
    }


    @Override
    public int getItemCount() {
        if (mData.isEmpty()) {
            return 1;
        }
        return mData.size();
    }


    // dp 변환
    private int dpToPx(View view, int dp) {
        return (int) (dp * view.getResources().getDisplayMetrics().density);
    }


    // 결제 내역 데이터
    public static class CalendarSchedule {
        public String name;
        public long amount;
        public String type;
        public CalendarSchedule(
                String name,
                long amount,
                String type) {

            this.name = name;
            this.amount = amount;
            this.type = type;
        }
    }


    // ViewHolder
    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView avatar;
        TextView name;
        TextView amount;
        public ViewHolder(@NonNull View itemView, boolean isEmpty) {
            super(itemView);
            if (!isEmpty) {
                avatar = itemView.findViewById(R.id.avatar3);
                name = itemView.findViewById(R.id.name3);
                amount = itemView.findViewById(R.id.amount3);

            }
        }
    }
}
