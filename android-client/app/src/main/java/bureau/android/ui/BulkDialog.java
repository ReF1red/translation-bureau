package bureau.android.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.Map;
import java.util.function.Consumer;

import bureau.android.R;
import bureau.android.databinding.DialogBulkBinding;
import bureau.android.model.Bulk;
import bureau.android.model.TranslationOrder.Status;

final class BulkDialog {
    private BulkDialog() {}

    static void show(Context context, Map<String, String> selected, Consumer<Bulk.Input> apply) {
        DialogBulkBinding form = DialogBulkBinding.inflate(LayoutInflater.from(context));
        form.numbers.setText(String.join(", ", selected.values()));
        form.action.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item,
                Bulk.Action.values()));
        form.status.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item,
                new Status[]{Status.IN_PROGRESS, Status.COMPLETED, Status.CANCELLED}));
        form.action.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Bulk.Action action = (Bulk.Action) parent.getItemAtPosition(position);
                form.status.setVisibility(action == Bulk.Action.CHANGE_STATUS ? View.VISIBLE : View.GONE);
                form.tagField.setVisibility(action.needsTag() ? View.VISIBLE : View.GONE);
            }

            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(context.getString(R.string.bulk_title, selected.size()))
                .setView(form.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm_bulk, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Bulk.Input input = new Bulk.Input();
            input.ids = new ArrayList<>(selected.keySet());
            input.action = (Bulk.Action) form.action.getSelectedItem();
            if (input.action == Bulk.Action.CHANGE_STATUS) input.status = (Status) form.status.getSelectedItem();
            if (input.action.needsTag()) {
                input.tag = form.tag.getText().toString().trim();
                if (input.tag.isEmpty() || input.tag.contains("|")) {
                    form.tag.setError("Введите один тег без символа |.");
                    return;
                }
            }
            dialog.dismiss();
            apply.accept(input);
        });
    }

    static void report(Context context, Map<String, String> selected, Bulk.Result result) {
        StringBuilder text = new StringBuilder(context.getString(R.string.bulk_result,
                result.succeeded.size(), result.errors.size()));
        result.errors.forEach((id, message) -> text.append("\n")
                .append(selected.getOrDefault(id, id)).append(" — ").append(message));
        new AlertDialog.Builder(context).setMessage(text).setPositiveButton(android.R.string.ok, null).show();
    }
}
