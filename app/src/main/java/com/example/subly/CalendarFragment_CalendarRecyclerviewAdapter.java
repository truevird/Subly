package com.example.subly;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CalendarFragment_CalendarRecyclerviewAdapter extends RecyclerView.Adapter<CalendarFragment_CalendarRecyclerviewAdapter.ViewHolder> {
    private final List<LocalDate> mData = new ArrayList<>();
    private final Set<LocalDate> plannedDates = new HashSet<>();//결제예정일(도트에 사용)
    private final Set<LocalDate> historyDates = new HashSet<>();//결제기록(도트에 사용)
    private LocalDate selectedDate;//선택한 날짜(배경색 변경 및 현재날짜 반환)
    // 클릭 리스너
    private final View.OnClickListener clickListener;

    // 클릭 리스너 전달
    public CalendarFragment_CalendarRecyclerviewAdapter(View.OnClickListener listener) {
        clickListener = listener;
    }

    // 달력 날짜와 결제 표시 데이터를 한 번에 갱신
    public void setCalendarData(List<LocalDate> newDates, Set<LocalDate> planned, Set<LocalDate> history, LocalDate selected) {
        mData.clear();
        mData.addAll(newDates);

        plannedDates.clear();
        plannedDates.addAll(planned);
        historyDates.clear();
        historyDates.addAll(history);
        selectedDate = selected;
        notifyDataSetChanged();
    }

    // 선택된 날짜로 변경
    public void setSelectedDate(LocalDate date) {
        selectedDate = date;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.calendar_fragment_day_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LocalDate date = mData.get(position);

        // 달력의 앞뒤 빈 칸은 날짜와 클릭 기능을 표시하지 않음.
        if (date == null) {
            holder.dayNumber.setText("");
            holder.plannedDot.setVisibility(View.GONE);
            holder.historyDot.setVisibility(View.GONE);
            holder.dayNumber.setSelected(false);
            holder.dayNumber.setActivated(false);
            holder.calendarDayItem.setTag(null);
            holder.calendarDayItem.setOnClickListener(null);
            return;
        }

        // 날짜 표시
        holder.dayNumber.setText(String.valueOf(date.getDayOfMonth()));
        // 결제 예정 표시
        if (plannedDates.contains(date)) {
            holder.plannedDot.setVisibility(View.VISIBLE);
        } else {
            holder.plannedDot.setVisibility(View.GONE);
        }
        // 결제 기록 표시
        if (historyDates.contains(date)) {
            holder.historyDot.setVisibility(View.VISIBLE);
        } else {
            holder.historyDot.setVisibility(View.GONE);
        }
        // 선택 날짜 배경
        holder.dayNumber.setSelected(date.equals(selectedDate));
        holder.dayNumber.setActivated(date.equals(LocalDate.now()));
        // 날짜 클릭
        // 클릭한 날짜를 View에 저장
        holder.calendarDayItem.setTag(date);
        // 클릭 리스너 등록
        holder.calendarDayItem.setOnClickListener(clickListener);

        holder.plannedDot.setBackground(makeDot(ContextCompat.getColor(holder.itemView.getContext(), R.color.violet_strong)));
        holder.historyDot.setBackground(makeDot(ContextCompat.getColor(holder.itemView.getContext(), R.color.ink)));
    }
    // 원형 점의 배경을 만듦.
    private GradientDrawable makeDot(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        return drawable;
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
