package bureau.android.ui;

import android.widget.ArrayAdapter;
import android.widget.Spinner;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import bureau.android.databinding.DialogFiltersBinding;
import bureau.android.model.Client;
import bureau.android.model.TranslationOrder.DeadlineState;
import bureau.android.model.TranslationOrder.Status;

class OrderFilters {
    private final DialogFiltersBinding form;
    private final Map<String, String> original;
    private final Map<String, Spinner> controls = new HashMap<>();
    private final Map<String, List<String>> values = new HashMap<>();

    OrderFilters(DialogFiltersBinding form, Map<String, String> original, List<Client> clients) {
        this.form = form;
        this.original = original;
        choices("archived", form.archived, "false", "Текущие", "true", "В архиве", "", "Все");
        List<String> options = new ArrayList<>();
        options.add("");
        options.add("Все клиенты");
        for (Client client : clients) {
            options.add(String.valueOf(client.id));
            options.add(client.toString());
        }
        choices("clientId", form.client, options.toArray(new String[0]));
        choices("status", form.status, enumChoices(Status.values()));
        choices("urgent", form.urgent, "", "Все", "true", "Срочные", "false", "Обычные");
        choices("deadlineState", form.deadlineState, enumChoices(DeadlineState.values()));
        form.tag.setText(original.get("tag"));
        choices("wordsOp", form.wordsOp, "EQ", "Равно", "NE", "Не равно", "GT", "Больше",
                "GTE", "Не меньше", "LT", "Меньше", "LTE", "Не больше");
        form.words.setText(original.get("words"));
        choices("sort", form.sort, "createdAt", "Дата создания", "deadline", "Срок",
                "price", "Стоимость", "wordCount", "Количество слов", "orderNumber", "Номер заказа");
        choices("direction", form.direction, "DESC", "По убыванию", "ASC", "По возрастанию");
    }

    private String[] enumChoices(Enum<?>[] options) {
        String[] result = new String[2 + options.length * 2];
        result[0] = "";
        result[1] = "Все";
        int index = 2;
        for (Enum<?> value : options) {
            result[index++] = value.name();
            result[index++] = value.toString();
        }
        return result;
    }

    private void choices(String key, Spinner spinner, String... pairs) {
        List<String> keys = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            keys.add(pairs[i]);
            labels.add(pairs[i + 1]);
        }
        controls.put(key, spinner);
        values.put(key, keys);
        spinner.setAdapter(new ArrayAdapter<>(spinner.getContext(),
                android.R.layout.simple_spinner_dropdown_item, labels));
        spinner.setSelection(Math.max(0, keys.indexOf(original.getOrDefault(key, ""))));
    }

    static Map<String, String> defaults() {
        Map<String, String> values = new HashMap<>();
        values.put("archived", "false");
        values.put("sort", "createdAt");
        values.put("direction", "DESC");
        return values;
    }

    Map<String, String> read() {
        Map<String, String> result = new HashMap<>();
        for (String key : controls.keySet()) {
            int index = controls.get(key).getSelectedItemPosition();
            String value = values.get(key).get(index);
            if (!value.isEmpty()) result.put(key, value);
        }
        String tag = form.tag.getText().toString().trim();
        if (!tag.isEmpty()) result.put("tag", tag);
        String words = form.words.getText().toString().trim();
        if (words.isEmpty()) {
            result.remove("wordsOp");
        } else {
            try {
                result.put("words", String.valueOf(Integer.parseInt(words)));
            } catch (NumberFormatException e) {
                form.words.setError("Укажите целое число от 0 до 2147483647.");
                return null;
            }
        }
        return result;
    }
}
