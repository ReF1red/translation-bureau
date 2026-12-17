package bureau.android.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import bureau.android.R;
import bureau.android.databinding.ActivityCsvBinding;
import bureau.android.model.OrderCsv;
import bureau.android.util.CsvFiles;
import okhttp3.ResponseBody;

public class CsvActivity extends BureauActivity {
    private ActivityCsvBinding binding;
    private final ExecutorService files = Executors.newSingleThreadExecutor();
    private final ActivityResultLauncher<String[]> open = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::preview);
    private final ActivityResultLauncher<String> create = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("text/csv"), this::export);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing()) return;
        binding = ActivityCsvBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.importPanel.setVisibility(canEdit() ? View.VISIBLE : View.GONE);
        binding.exportCsv.setOnClickListener(v -> create.launch("orders.csv"));
        binding.pick.setOnClickListener(v -> open.launch(new String[]{"text/*", "application/vnd.ms-excel",
                "application/octet-stream", "application/csv"}));
    }

    private void export(Uri uri) {
        if (uri == null) return;
        Bundle saved = getIntent().getBundleExtra("filters");
        Map<String, String> filters = new HashMap<>();
        if (saved != null) {
            for (String key : saved.keySet()) filters.put(key, saved.getString(key));
        }
        request(api.exportOrders(filters), body -> saveFile(uri, body));
    }

    private void saveFile(Uri uri, ResponseBody body) {
        busy(true);
        files.execute(() -> {
            try (body; OutputStream output = getContentResolver().openOutputStream(uri, "wt")) {
                if (output == null) throw new IOException();
                CsvFiles.copy(body.byteStream(), output);
            } catch (IOException | RuntimeException e) {
                finishFile("Не удалось сохранить CSV. Проверьте место сохранения.");
                return;
            }
            finishFile("Файл CSV сохранён.");
        });
    }

    private void preview(Uri uri) {
        if (uri == null || !canEdit()) return;
        OrderCsv.Mode mode = binding.upsert.isChecked() ? OrderCsv.Mode.UPSERT : OrderCsv.Mode.CREATE_ONLY;
        busy(true);
        files.execute(() -> {
            try (InputStream input = getContentResolver().openInputStream(uri)) {
                if (input == null) throw new IOException();
                var part = CsvFiles.upload(input);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        request(api.previewCsv(part, mode), result -> showPreview(result, mode));
                    }
                });
            } catch (IllegalArgumentException e) {
                finishFile(e.getMessage());
            } catch (IOException | SecurityException e) {
                finishFile("Не удалось прочитать файл.");
            }
        });
    }

    private void showPreview(OrderCsv.Preview preview, OrderCsv.Mode mode) {
        String summary = getString(R.string.csv_summary, preview.validRows, preview.invalidRows);
        if (!preview.canApply()) {
            StringBuilder errors = new StringBuilder(summary);
            for (OrderCsv.RowError row : preview.errors) {
                errors.append("\n").append(getString(R.string.csv_row, row.row, row.message));
            }
            binding.message.setText(errors);
            return;
        }
        if (mode == OrderCsv.Mode.UPSERT) summary += "\n" + getString(R.string.csv_replace);
        new AlertDialog.Builder(this)
                .setTitle(R.string.csv_import)
                .setMessage(summary)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.csv_confirm, (d, which) ->
                        request(api.applyCsv(new OrderCsv.Apply(preview.previewId)), result ->
                                binding.message.setText(getString(R.string.csv_result,
                                        result.created, result.updated, result.unchanged))))
                .show();
    }

    private void finishFile(String message) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            busy(false);
            binding.message.setText(message);
        });
    }

    @Override
    protected void busy(boolean loading) {
        if (loading) binding.message.setText(null);
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.exportCsv.setEnabled(!loading);
        binding.pick.setEnabled(!loading);
        binding.createOnly.setEnabled(!loading);
        binding.upsert.setEnabled(!loading);
    }

    @Override
    protected void failed(int code, String message) {
        binding.message.setText(message);
    }

    @Override
    protected void onDestroy() {
        files.shutdown();
        super.onDestroy();
    }
}
