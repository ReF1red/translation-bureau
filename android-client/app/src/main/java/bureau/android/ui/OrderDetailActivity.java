package bureau.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import bureau.android.R;
import bureau.android.databinding.ActivityOrderDetailBinding;
import bureau.android.databinding.DialogNoteBinding;
import bureau.android.databinding.ItemNoteBinding;
import bureau.android.model.OrderNote;
import bureau.android.model.TranslationOrder;
import bureau.android.util.OrderText;

public class OrderDetailActivity extends BureauActivity {
    private ActivityOrderDetailBinding binding;
    private TranslationOrder order;
    private AlertDialog editor;
    private boolean noteRequest;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing()) return;
        binding = ActivityOrderDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.retry.setOnClickListener(v -> load());
        binding.edit.setOnClickListener(v -> startActivity(new Intent(this, OrderEditActivity.class)
                .putExtra("id", order.id)));
        binding.archive.setOnClickListener(v -> changeArchive());
        binding.addNote.setOnClickListener(v -> editNote(null));
        binding.delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage("Удалить заказ " + order.orderNumber + " навсегда? Восстановить его не получится.")
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.remove, (dialog, which) ->
                        request(api.deleteOrder(order.id, order.version), ignored -> {
                            notice("Заказ удалён.");
                            finish();
                        }))
                .show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing() && !loading() && editor == null) load();
    }

    private void load() {
        noteRequest = false;
        binding.retry.setVisibility(View.GONE);
        binding.content.setVisibility(View.GONE);
        request(api.order(getIntent().getStringExtra("id")), this::showOrder);
    }

    private void showOrder(TranslationOrder data) {
        order = data;
        binding.toolbar.setTitle(order.orderNumber);
        binding.title.setText(order.title);
        binding.status.setText(order.archived ? getString(R.string.archived_status, order.status) : order.status.toString());
        binding.urgent.setText(order.urgent ? R.string.urgent : R.string.normal);
        binding.clientName.setText(order.clientName);
        binding.languages.setText(getString(R.string.language_pair, order.sourceLanguage, order.targetLanguage));
        binding.description.setText(order.description == null || order.description.isEmpty() ? "—" : order.description);
        binding.total.setText(getString(R.string.order_total, order.wordCount, OrderText.price(order.price)));
        binding.deadline.setText(getString(R.string.deadline_status, OrderText.date(order.deadline), order.deadlineState));
        binding.tags.setText(order.tags.isEmpty() ? "—" : String.join(", ", order.tags));
        binding.created.setText(OrderText.time(order.createdAt));
        binding.edit.setVisibility(canEdit() && order.editable() ? View.VISIBLE : View.GONE);
        binding.archive.setVisibility(canEdit() ? View.VISIBLE : View.GONE);
        binding.archive.setText(order.archived ? R.string.restore : R.string.archive);
        binding.delete.setVisibility(admin() && order.archived ? View.VISIBLE : View.GONE);
        binding.content.setVisibility(View.VISIBLE);
        binding.notes.removeAllViews();
        binding.addNote.setVisibility(canEdit() && !order.archived ? View.VISIBLE : View.GONE);
        loadNotes();
    }

    private void loadNotes() {
        noteRequest = true;
        binding.emptyNotes.setVisibility(View.GONE);
        request(api.notes(order.id), this::showNotes);
    }

    private void showNotes(List<OrderNote> notes) {
        noteRequest = false;
        binding.notes.removeAllViews();
        binding.emptyNotes.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
        for (OrderNote note : notes) {
            ItemNoteBinding row = ItemNoteBinding.inflate(getLayoutInflater(), binding.notes, true);
            row.author.setText(getString(R.string.note_author, note.authorName, OrderText.localTime(note.createdAt)));
            row.body.setText(note.body);
            row.pinned.setVisibility(note.pinned ? View.VISIBLE : View.GONE);
            boolean changed = Duration.between(Instant.parse(note.createdAt), Instant.parse(note.updatedAt)).getSeconds() > 0;
            row.edited.setVisibility(changed ? View.VISIBLE : View.GONE);
            if (changed) row.edited.setText(getString(R.string.note_edited, OrderText.localTime(note.updatedAt)));
            row.buttons.setVisibility(canEdit() && !order.archived ? View.VISIBLE : View.GONE);
            row.editNote.setOnClickListener(v -> editNote(note));
            row.removeNote.setOnClickListener(v -> deleteNote(note));
        }
    }

    private void editNote(OrderNote note) {
        if (loading() || !canEdit() || order.archived) return;
        DialogNoteBinding form = DialogNoteBinding.inflate(getLayoutInflater());
        if (note != null) {
            form.body.setText(note.body);
            form.pinned.setChecked(note.pinned);
        }
        editor = new AlertDialog.Builder(this)
                .setTitle(note == null ? R.string.add_note : R.string.edit_note)
                .setView(form.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .show();
        editor.setOnDismissListener(d -> editor = null);
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String body = form.body.getText().toString().trim();
            if (body.isEmpty()) {
                form.body.setError("Введите текст заметки.");
                return;
            }
            OrderNote.Input input = new OrderNote.Input(body, form.pinned.isChecked());
            noteRequest = true;
            request(note == null ? api.createNote(order.id, input) : api.updateNote(order.id, note.id, input),
                    saved -> {
                        editor.dismiss();
                        loadNotes();
                    });
        });
    }

    private void deleteNote(OrderNote note) {
        if (loading() || !canEdit() || order.archived) return;
        new AlertDialog.Builder(this)
                .setMessage(R.string.remove_note)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_note, (d, which) -> {
                    noteRequest = true;
                    request(api.deleteNote(order.id, note.id), ignored -> loadNotes());
                })
                .show();
    }

    private void changeArchive() {
        noteRequest = false;
        var call = order.archived ? api.restoreOrder(order.id, order.version)
                : api.archiveOrder(order.id, order.version);
        request(call, ignored -> {
            notice(order.archived ? "Заказ восстановлен." : "Заказ перемещён в архив.");
            load();
        });
    }

    @Override
    protected void busy(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.edit.setEnabled(!loading);
        binding.archive.setEnabled(!loading);
        binding.delete.setEnabled(!loading);
        binding.addNote.setEnabled(!loading);
        if (editor != null) {
            editor.setCancelable(!loading);
            editor.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!loading);
            editor.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(!loading);
        }
    }

    @Override
    protected void failed(int code, String message) {
        notice(message);
        if (noteRequest) {
            noteRequest = false;
            if (code == 409 || code == 404) {
                if (editor != null) editor.dismiss();
                load();
            } else if (editor == null) {
                binding.retry.setVisibility(View.VISIBLE);
            }
            return;
        }
        binding.retry.setVisibility(View.VISIBLE);
        if (code == 409) load();
        if (code == 404) finish();
    }
}
