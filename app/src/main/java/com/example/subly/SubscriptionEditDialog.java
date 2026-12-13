package com.example.subly;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

final class SubscriptionEditDialog {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy년 M월 d일 (E)", Locale.KOREAN);

    private final Context context;
    private final Subscription original;
    private final EditText nameInput;
    private final EditText amountInput;
    private final TextView startDateText;
    private final TextView startHint;
    private final EditText methodInput;
    private final EditText memoInput;
    private final ChipGroup categoryInput;
    private final RadioGroup cycleInput;
    private final CompoundButton activeInput;
    private final CompoundButton alarmInput;
    @Nullable
    private LocalDate startDate;
    private DatePickerDialog startDatePicker;

    private SubscriptionEditDialog(View content, Subscription original) {
        context = content.getContext();
        this.original = original;
        nameInput = content.findViewById(R.id.edit_subscription_name);
        amountInput = content.findViewById(R.id.edit_subscription_amount);
        startDateText = content.findViewById(R.id.edit_subscription_start);
        startHint = content.findViewById(R.id.edit_hint);
        methodInput = content.findViewById(R.id.edit_subscription_method);
        memoInput = content.findViewById(R.id.edit_subscription_memo);
        categoryInput = content.findViewById(R.id.edit_subscription_category);
        cycleInput = content.findViewById(R.id.edit_subscription_cycle);
        activeInput = content.findViewById(R.id.edit_subscription_active);
        alarmInput = content.findViewById(R.id.edit_subscription_alarm);

        nameInput.setText(original.getName());
        amountInput.setText(Long.toString(original.getAmount()));
        startDate = parseStartDate(original.getStartPaymentDay());
        content.findViewById(R.id.edit_start_row).setOnClickListener(v -> showStartDatePicker());
        methodInput.setText(original.getPaymentMethod());
        memoInput.setText(original.getMemo());
        activeInput.setChecked(Integer.valueOf(1).equals(original.getSubscribeActive()));
        alarmInput.setChecked(Integer.valueOf(1).equals(original.getAlarmActive()));
        selectCategory(original.getCategory());
        selectCycle(original.getPaymentCycle());
        cycleInput.setOnCheckedChangeListener((group, checkedId) -> showStartDate());
        showStartDate();
    }

    static Dialog show(LayoutInflater inflater, Subscription original,
                       Predicate<Subscription> save, Runnable onCancel, Runnable onDismiss) {
        Dialog dialog = new Dialog(inflater.getContext());
        View content = LayoutInflater.from(dialog.getContext())
                .inflate(R.layout.dialog_edit_subscription, null);
        dialog.setContentView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        SubscriptionEditDialog form = new SubscriptionEditDialog(content, original);

        dialog.setOnCancelListener(ignored -> onCancel.run());
        content.findViewById(R.id.edit_close).setOnClickListener(v -> dialog.cancel());
        content.findViewById(R.id.edit_cancel).setOnClickListener(v -> dialog.cancel());
        content.findViewById(R.id.edit_save).setOnClickListener(v -> {
            Subscription edited = form.readSubscription();
            if (edited != null && save.test(edited)) {
                dialog.dismiss();
            }
        });
        dialog.setOnDismissListener(ignored -> {
            if (form.startDatePicker != null) {
                form.startDatePicker.dismiss();
            }
            onDismiss.run();
        });
        dialog.show();
        return dialog;
    }

    private void showStartDatePicker() {
        if (startDatePicker != null) {
            return;
        }

        LocalDate initialDate = startDate != null ? startDate : LocalDate.now();

        startDatePicker = new DatePickerDialog(context, (picker, year, month, day) -> {
            // DatePicker의 월은 0부터 시작한다.
            startDate = LocalDate.of(year, month + 1, day);
            startDateText.setError(null);
            showStartDate();
        }, initialDate.getYear(), initialDate.getMonthValue() - 1, initialDate.getDayOfMonth());
        startDatePicker.setOnDismissListener(ignored -> startDatePicker = null);
        startDatePicker.show();
    }

    private void showStartDate() {
        if (startDate == null) {
            startDateText.setText(null);
            startHint.setText(R.string.add_start_sub);
            return;
        }
        startDateText.setText(startDate.format(DATE_FORMAT));
        boolean yearly = cycleInput.getCheckedRadioButtonId() == R.id.edit_cycle_year;
        startHint.setText(yearly
                ? context.getString(R.string.add_year, startDate.getMonthValue(), startDate.getDayOfMonth())
                : context.getString(R.string.add_month, startDate.getDayOfMonth()));
    }

    @Nullable
    private static LocalDate parseStartDate(@Nullable String text) {
        if (text == null) {
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(text.trim());
            return date.getYear() >= 1 && date.getYear() <= 9999 ? date : null;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private void selectCategory(String currentCategory) {
        List<String> categories = new ArrayList<>(Arrays.asList(
                context.getResources().getStringArray(R.array.subscribe_category)));

        // 리소스 배열에 없는 기존 카테고리도 그대로 표시한다.
        if (currentCategory != null && !currentCategory.isEmpty()
                && !categories.contains(currentCategory)) {
            categories.add(currentCategory);
        }
        String selected = categories.contains(currentCategory) ? currentCategory : "기타";

        LayoutInflater inflater = LayoutInflater.from(context);
        for (String category : categories) {
            Chip chip = (Chip) inflater.inflate(R.layout.chip, categoryInput, false);
            chip.setText(category);
            categoryInput.addView(chip);
            if (category.equals(selected)) {
                chip.setChecked(true);
            }
        }
    }

    private void selectCycle(String currentCycle) {
        for (int i = 0; i < cycleInput.getChildCount(); i++) {
            RadioButton option = (RadioButton) cycleInput.getChildAt(i);
            if (option.getText().toString().equals(currentCycle)) {
                cycleInput.check(option.getId());
            }
        }
    }

    @Nullable
    private Subscription readSubscription() {
        String name = nameInput.getText().toString().trim();
        if (name.isEmpty()) {
            nameInput.setError(context.getString(R.string.pending_name_required));
            return null;
        }

        long amount;
        try {
            amount = Long.parseLong(amountInput.getText().toString().trim());
        } catch (NumberFormatException e) {
            amount = -1;
        }
        if (amount < 0) {
            amountInput.setError(context.getString(R.string.pending_invalid_amount));
            return null;
        }

        if (startDate == null) {
            startDateText.setError(context.getString(R.string.add_start_hint));
            Toast.makeText(context, R.string.add_start_hint, Toast.LENGTH_SHORT).show();
            return null;
        }

        RadioButton cycle = cycleInput.findViewById(cycleInput.getCheckedRadioButtonId());
        if (cycle == null) {
            Toast.makeText(context, R.string.pending_choose_cycle, Toast.LENGTH_SHORT).show();
            return null;
        }

        Chip category = categoryInput.findViewById(categoryInput.getCheckedChipId());

        return new Subscription(
                original.getId(), name, category != null ? category.getText().toString() : "기타",
                amount, cycle.getText().toString(), original.getBillingDay(), startDate.toString(),
                methodInput.getText().toString().trim(), memoInput.getText().toString(),
                activeInput.isChecked() ? 1 : 0, alarmInput.isChecked() ? 1 : 0
        );
    }
}
