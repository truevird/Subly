package com.example.subly;

import android.app.DatePickerDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.function.Predicate;

final class SubscriptionEditDialog {
    private final Context context;
    private final Subscription original;
    private final EditText nameInput;
    private final EditText amountInput;
    private final Button startDateButton;
    private final EditText methodInput;
    private final EditText memoInput;
    private final Spinner categoryInput;
    private final RadioGroup cycleInput;
    private final CheckBox activeInput;
    private final CheckBox alarmInput;
    private DatePickerDialog startDatePicker;

    private SubscriptionEditDialog(View content, Subscription original) {
        context = content.getContext();
        this.original = original;
        nameInput = content.findViewById(R.id.edit_subscription_name);
        amountInput = content.findViewById(R.id.edit_subscription_amount);
        startDateButton = content.findViewById(R.id.edit_subscription_start);
        methodInput = content.findViewById(R.id.edit_subscription_method);
        memoInput = content.findViewById(R.id.edit_subscription_memo);
        categoryInput = content.findViewById(R.id.edit_subscription_category);
        cycleInput = content.findViewById(R.id.edit_subscription_cycle);
        activeInput = content.findViewById(R.id.edit_subscription_active);
        alarmInput = content.findViewById(R.id.edit_subscription_alarm);

        nameInput.setText(original.getName());
        amountInput.setText(Long.toString(original.getAmount()));
        startDateButton.setText(original.getStartPaymentDay());
        startDateButton.setOnClickListener(v -> showStartDatePicker());
        content.findViewById(R.id.edit_subscription_start_label).setOnClickListener(
                v -> startDateButton.performClick()
        );
        methodInput.setText(original.getPaymentMethod());
        memoInput.setText(original.getMemo());
        activeInput.setChecked(Integer.valueOf(1).equals(original.getSubscribeActive()));
        alarmInput.setChecked(Integer.valueOf(1).equals(original.getAlarmActive()));
        selectCategory(original.getCategory());
        selectCycle(original.getPaymentCycle());
    }

    static AlertDialog show(LayoutInflater inflater, Subscription original,
                            Predicate<Subscription> save, Runnable onCancel, Runnable onDismiss) {
        View content = inflater.inflate(R.layout.dialog_edit_subscription, null);
        SubscriptionEditDialog form = new SubscriptionEditDialog(content, original);
        AlertDialog dialog = new MaterialAlertDialogBuilder(content.getContext())
                .setTitle(R.string.edit_subscription_title)
                .setView(content)
                .setNegativeButton(R.string.pending_subscription_cancel, null)
                .setPositiveButton(R.string.edit_subscription_confirm, null)
                .setOnCancelListener(ignored -> onCancel.run())
                .show();

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> dialog.cancel());
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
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
        return dialog;
    }

    private void showStartDatePicker() {
        if (startDatePicker != null) {
            return;
        }

        LocalDate initialDate = readStartDate();
        if (initialDate == null) {
            initialDate = LocalDate.now();
        }

        startDatePicker = new DatePickerDialog(context, (picker, year, month, day) -> {
            // DatePicker의 월은 0부터 시작한다.
            startDateButton.setText(LocalDate.of(year, month + 1, day).toString());
            startDateButton.setError(null);
        }, initialDate.getYear(), initialDate.getMonthValue() - 1, initialDate.getDayOfMonth());
        startDatePicker.setOnDismissListener(ignored -> startDatePicker = null);
        startDatePicker.show();
    }

    @Nullable
    private LocalDate readStartDate() {
        try {
            LocalDate date = LocalDate.parse(startDateButton.getText().toString().trim());
            return date.getYear() >= 1 && date.getYear() <= 9999 ? date : null;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private void selectCategory(String currentCategory) {
        ArrayAdapter<String> categories =
                new ArrayAdapter<>(context, android.R.layout.simple_spinner_item);
        categories.addAll(context.getResources().getStringArray(R.array.subscribe_category));
        categories.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        // 리소스 배열에 없는 기존 카테고리도 그대로 표시한다.
        if (currentCategory != null && !currentCategory.isEmpty()
                && categories.getPosition(currentCategory) < 0) {
            categories.add(currentCategory);
        }
        categoryInput.setAdapter(categories);
        int position = categories.getPosition(currentCategory);
        categoryInput.setSelection(position >= 0 ? position : categories.getPosition("기타"));
    }

    private void selectCycle(String currentCycle) {
        for (String cycle : context.getResources().getStringArray(R.array.subscribe_cycle)) {
            RadioButton option = new RadioButton(context);
            option.setId(View.generateViewId());
            option.setText(cycle);
            cycleInput.addView(option);
            if (cycle.equals(currentCycle)) {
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

        LocalDate startDate = readStartDate();
        if (startDate == null) {
            startDateButton.setError(context.getString(R.string.edit_subscription_invalid_start));
            return null;
        }

        RadioButton cycle = cycleInput.findViewById(cycleInput.getCheckedRadioButtonId());
        if (cycle == null) {
            Toast.makeText(context, R.string.pending_choose_cycle, Toast.LENGTH_SHORT).show();
            return null;
        }

        return new Subscription(
                original.getId(), name, categoryInput.getSelectedItem().toString(), amount,
                cycle.getText().toString(), original.getBillingDay(), startDate.toString(),
                methodInput.getText().toString().trim(), memoInput.getText().toString(),
                activeInput.isChecked() ? 1 : 0, alarmInput.isChecked() ? 1 : 0
        );
    }
}
