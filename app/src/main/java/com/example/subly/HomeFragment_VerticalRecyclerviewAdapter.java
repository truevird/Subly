package com.example.subly;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment_VerticalRecyclerviewAdapter extends RecyclerView.Adapter<HomeFragment_VerticalRecyclerviewAdapter.ViewHolder> {

    private final List<Subscription> mdata = new ArrayList<>();
    private ItemClickListener clickListener;
    private AlarmToggleListener alarmToggleListener;
    NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);

    public HomeFragment_VerticalRecyclerviewAdapter(List<Subscription> subscriptions) {
        updateData(subscriptions);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.home_fragment_vertical_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Subscription item = mdata.get(position);
        holder.name.setText(item.getName());
        holder.avatar.setText(item.getName().substring(0, 1).toUpperCase(Locale.KOREA));
        holder.cycle.setText(item.getPaymentCycle() + " " + LocalDate.parse(item.getStartPaymentDay()).getDayOfMonth() + "일");
        holder.amount.setText(nf.format(item.getAmount()) + "원");
        bindAlarmButton(holder.alarm, item);
    }

    @Override
    public int getItemCount() {
        return mdata.size();
    }

    public void setmClickListener(ItemClickListener listener) {
        clickListener = listener;
    }
    public interface ItemClickListener {
        void onItemClick(View view, Subscription item);
    }

    public void setAlarmToggleListener(AlarmToggleListener listener) {
        alarmToggleListener = listener;
    }

    public interface AlarmToggleListener {
        boolean onAlarmToggle(int id, boolean enabled);
    }

    private void bindAlarmButton(ImageButton button, Subscription item) {
        boolean enabled = Integer.valueOf(1).equals(item.getAlarmActive());
        button.setSelected(enabled);
        int description = enabled ? R.string.subscription_alarm_on : R.string.subscription_alarm_off;
        button.setContentDescription(button.getContext().getString(description, item.getName()));
    }

    public void updateData(List<Subscription> subscriptions) {
        mdata.clear();
        if (subscriptions != null) mdata.addAll(subscriptions);
        notifyDataSetChanged();
    }


    class ViewHolder extends RecyclerView.ViewHolder {
        TextView name;
        TextView cycle;
        TextView amount;
        TextView avatar;
        ImageButton alarm;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.name2);
            cycle = itemView.findViewById(R.id.payday);
            avatar = itemView.findViewById(R.id.avatar2);
            amount = itemView.findViewById(R.id.amount2);
            alarm = itemView.findViewById(R.id.alarm2);

            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (clickListener != null && position != RecyclerView.NO_POSITION) {
                    clickListener.onItemClick(v, mdata.get(position));
                }
            });
            alarm.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION || alarmToggleListener == null) {
                    return;
                }

                Subscription item = mdata.get(position);
                Integer id = item.getId();
                boolean enabled = !Integer.valueOf(1).equals(item.getAlarmActive());
                if (id != null && alarmToggleListener.onAlarmToggle(id, enabled)) {
                    item.setAlarmActive(enabled);
                    bindAlarmButton(alarm, item);
                }
            });
        }
    }
}
