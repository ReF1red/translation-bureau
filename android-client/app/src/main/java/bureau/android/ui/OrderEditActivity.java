package bureau.android.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import bureau.android.R;
import bureau.android.databinding.ActivityOrderEditBinding;
import bureau.android.model.Client;
import bureau.android.model.TranslationOrder;
import bureau.android.model.TranslationOrder.Status;
import bureau.android.util.OrderText;

public class OrderEditActivity extends BureauActivity {
    private ActivityOrderEditBinding binding;
    private String id;
    private TranslationOrder order;
    private final List<Client> choices = new ArrayList<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing() || !canEdit()) {
            finish();
            return;
        }
        binding = ActivityOrderEditBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        id = getIntent().getStringExtra("id");
        if (id != null) binding.toolbar.setTitle(R.string.edit_order);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.cancel.setOnClickListener(v -> finish());
        binding.save.setOnClickListener(v -> save());
        binding.dateField.setEndIconOnClickListener(v -> pickDate());
        binding.retry.setOnClickListener(v -> load(null));
        load(state);
    }

    private void load(Bundle state) {
        binding.retry.setVisibility(View.GONE);
        binding.content.setVisibility(View.GONE);
        if (id == null) {
            loadClients(state);
        } else {
            request(api.order(id), data -> {
                order = data;
                if (!order.editable()) {
                    notice("Заказ закрыт или находится в архиве.");
                    finish();
                    return;
                }
                loadClients(state);
            });
        }
    }

    private void loadClients(Bundle state) {
        request(api.clients(), clients -> {
            choices.clear();
            for (Client client : clients) {
                if (client.active || order != null && client.id == order.clientId) choices.add(client);
            }
            if (choices.isEmpty()) {
                notice("Нет активных клиентов. Обратитесь к администратору.");
                finish();
                return;
            }
            List<String> names = new ArrayList<>();
            names.add("Выберите клиента");
            for (Client client : choices) names.add(client.toString());
            binding.client.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, names));
            Status[] statuses = order == null ? new Status[]{Status.NEW} : order.status.allowed();
            binding.status.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, statuses));
            binding.status.setEnabled(order != null);
            binding.number.setEnabled(order == null);
            boolean restored = state != null && state.containsKey("client");
            if (restored && order != null && order.version != state.getLong("version")) {
                conflict();
                return;
            }
            if (order != null && !restored) fill();
            long selected = restored ? state.getLong("client") : order == null ? 0 : order.clientId;
            int position = 0;
            for (int i = 0; i < choices.size(); i++) {
                if (choices.get(i).id == selected) position = i + 1;
            }
            binding.client.setSelection(position);
            if (restored) binding.status.setSelection(state.getInt("status"));
            binding.content.setVisibility(View.VISIBLE);
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (binding != null && binding.content.getVisibility() == View.VISIBLE) {
            out.putLong("client", selectedClientId());
            out.putInt("status", binding.status.getSelectedItemPosition());
            if (order != null) out.putLong("version", order.version);
        }
    }

    private long selectedClientId() {
        int position = binding.client.getSelectedItemPosition();
        return position > 0 ? choices.get(position - 1).id : 0;
    }

    private void fill() {
        binding.number.setText(order.orderNumber);
        binding.title.setText(order.title);
        binding.description.setText(order.description);
        binding.source.setText(order.sourceLanguage);
        binding.target.setText(order.targetLanguage);
        binding.words.setText(String.valueOf(order.wordCount));
        binding.price.setText(order.price.toPlainString());
        binding.deadline.setText(OrderText.date(order.deadline));
        binding.urgent.setChecked(order.urgent);
        binding.tags.setText(String.join(" | ", order.tags));
    }

    private void pickDate() {
        LocalDate date;
        try {
            date = LocalDate.parse(text(binding.deadline), OrderText.DATE);
        } catch (DateTimeParseException e) {
            date = LocalDate.now();
        }
        new DatePickerDialog(this, (picker, year, month, day) ->
                binding.deadline.setText(LocalDate.of(year, month + 1, day).format(OrderText.DATE)),
                date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show();
    }

    private String text(EditText field) {
        return field.getText().toString().trim();
    }

    private void invalid(EditText field, String message) {
        field.requestFocus();
        field.setError(message);
    }

    private void save() {
        TranslationOrder.Input data = new TranslationOrder.Input();
        data.orderNumber = text(binding.number);
        data.title = text(binding.title);
        data.description = text(binding.description);
        data.sourceLanguage = text(binding.source);
        data.targetLanguage = text(binding.target);
        if (data.title.isEmpty()) {
            invalid(binding.title, "Введите название.");
            return;
        }
        data.clientId = selectedClientId();
        if (data.clientId == 0) {
            binding.client.performClick();
            return;
        }
        if (data.sourceLanguage.isEmpty()) {
            invalid(binding.source, "Укажите язык оригинала.");
            return;
        }
        if (data.targetLanguage.isEmpty() || data.targetLanguage.equalsIgnoreCase(data.sourceLanguage)) {
            invalid(binding.target, "Укажите другой язык перевода.");
            return;
        }
        try {
            data.wordCount = Integer.parseInt(text(binding.words));
            if (data.wordCount < 1) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            invalid(binding.words, "Введите целое число больше нуля.");
            return;
        }
        try {
            data.price = new BigDecimal(text(binding.price).replace(',', '.'));
            if (data.price.signum() < 0 || data.price.scale() > 2 || data.price.precision() - data.price.scale() > 10)
                throw new NumberFormatException();
        } catch (NumberFormatException e) {
            invalid(binding.price, "Укажите сумму от 0 до 9 999 999 999,99 с точностью до копеек.");
            return;
        }
        try {
            LocalDate deadline = LocalDate.parse(text(binding.deadline), OrderText.DATE);
            data.deadline = deadline.toString();
            if (deadline.isBefore(LocalDate.now()) && (order == null || !data.deadline.equals(order.deadline))) {
                invalid(binding.deadline, "Новый срок не может быть в прошлом.");
                return;
            }
        } catch (DateTimeParseException e) {
            invalid(binding.deadline, "Введите дату в формате дд.мм.гггг.");
            return;
        }
        try {
            data.tags = OrderText.tags(text(binding.tags));
        } catch (IllegalArgumentException e) {
            invalid(binding.tags, e.getMessage());
            return;
        }
        data.status = (Status) binding.status.getSelectedItem();
        data.urgent = binding.urgent.isChecked();
        if (order != null) data.version = order.version;
        request(order == null ? api.createOrder(data) : api.updateOrder(id, data), saved -> {
            notice("Заказ " + saved.orderNumber + " сохранён.");
            finish();
        });
    }

    private void conflict() {
        new AlertDialog.Builder(this)
                .setMessage("Заказ изменился. Загрузить актуальные данные? Введённые правки будут потеряны.")
                .setPositiveButton(R.string.reload, (d, which) -> load(null))
                .setNegativeButton(R.string.close_order, (d, which) -> finish())
                .setCancelable(false)
                .show();
    }

    @Override
    protected void busy(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.save.setEnabled(!loading);
    }

    @Override
    protected void failed(int code, String message) {
        if (code == 409 && order != null) {
            conflict();
        } else {
            notice(message);
            if (code == 404) finish();
            if (binding.content.getVisibility() != View.VISIBLE) binding.retry.setVisibility(View.VISIBLE);
        }
    }
}
