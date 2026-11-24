
package com.example.subly;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.ViewHolder> {
    private final List<LocalDate> mData = new ArrayList<>();
    private final Set<LocalDate> plannedDates = new HashSet<>();
    private final Set<LocalDate> historyDates = new HashSet<>();
    private LocalDate selectedDate;
    private setmClickListener mClickListener;

    // 날짜 클릭 인터페이스
    public interface setmClickListener {
        void onDateClick(LocalDate date);
    }

    public CalendarAdapter(setmClickListener listener) {
        mClickListener = listener;
    }

    // 달력 데이터 갱신
    public void setCalendarData(
            List<LocalDate> dates,
            Set<LocalDate> planned,
            Set<LocalDate> history,
            LocalDate selected) {

        mData.clear();
        mData.addAll(dates);
        plannedDates.clear();
        plannedDates.addAll(planned);
        historyDates.clear();
        historyDates.addAll(history);
        selectedDate = selected;
        notifyDataSetChanged();
    }

    // 선택 날짜 변경
    public void setSelectedDate(LocalDate date) {
        selectedDate = date;
        notifyDataSetChanged();
    }


    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item5, parent, false);
        return new ViewHolder(view);
    }


    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LocalDate date = mData.get(position);
        // 빈 날짜
        if (date == null) {
            holder.dayNumber.setText("");
            holder.plannedDot.setVisibility(View.GONE);
            holder.historyDot.setVisibility(View.GONE);
            holder.calendarDayItem.setBackground(makeBackground(false));
            holder.calendarDayItem.setOnClickListener(null);
            return;
        }

        // 날짜 표시
        holder.dayNumber.setText(String.valueOf(date.getDayOfMonth()));
        // 결제 예정 표시
        holder.plannedDot.setVisibility(plannedDates.contains(date) ? View.VISIBLE : View.GONE);
        // 결제 기록 표시
        holder.historyDot.setVisibility(historyDates.contains(date) ? View.VISIBLE : View.GONE);
        // 선택 날짜 배경
        holder.calendarDayItem.setBackground(makeBackground(date.equals(selectedDate)));
        // 날짜 클릭
        holder.calendarDayItem.setOnClickListener(v -> {
            if (mClickListener != null) {
                mClickListener.onDateClick(date);
            }
        });
        holder.plannedDot.setBackground(makeDot(Color.parseColor("#2F80ED")));
        holder.historyDot.setBackground(makeDot(Color.parseColor("#20A56B")));

    }
    private GradientDrawable makeDot(int color) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        return drawable;
    }


    // 선택 날짜 배경 생성
    private GradientDrawable makeBackground(boolean selected) {
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(16f);
        if (selected) {
            background.setColor(Color.parseColor("#EAF1FA"));
        } else {
            background.setColor(Color.TRANSPARENT);
        }
        return background;
    }


    @Override
    public int getItemCount() {
        return mData.size();
    }


    // ViewHolder
    public class ViewHolder extends RecyclerView.ViewHolder {
        LinearLayout calendarDayItem;
        TextView dayNumber;
        View plannedDot;
        View historyDot;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            calendarDayItem = itemView.findViewById(R.id.item5);
            dayNumber = itemView.findViewById(R.id.dayNumber);
            plannedDot = itemView.findViewById(R.id.plannedDot);
            historyDot = itemView.findViewById(R.id.historyDot);
        }
    }
}
