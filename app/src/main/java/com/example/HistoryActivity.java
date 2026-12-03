package com.example;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.adapter.HistoryAdapter;
import com.example.data.HistoryRepository;
import com.example.data.SettingsManager;
import com.example.model.HistoryItem;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/**
 * Displays saved calculation history with options to reuse an equation,
 * copy a result to clipboard, delete single entries, or clear all history.
 */
public class HistoryActivity extends AppCompatActivity implements HistoryAdapter.OnHistoryActionListener {

    public static final String EXTRA_EXPRESSION = "extra_expression";
    public static final String EXTRA_RESULT = "extra_result";

    private HistoryRepository historyRepository;
    private HistoryAdapter adapter;
    private RecyclerView rvHistory;
    private View layoutEmptyState;
    private TextView tvHint;
    private ImageButton btnClearHistory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        new SettingsManager(this).applySavedTheme();
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_history);

        applyWindowInsets();

        historyRepository = new HistoryRepository(this);
        rvHistory = findViewById(R.id.rv_history);
        layoutEmptyState = findViewById(R.id.layout_empty_state);
        tvHint = findViewById(R.id.tv_history_hint);
        btnClearHistory = findViewById(R.id.btn_clear_history);

        findViewById(R.id.btn_back_history).setOnClickListener(v -> finish());
        btnClearHistory.setOnClickListener(v -> confirmClearAll());

        adapter = new HistoryAdapter(this);
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(adapter);

        refreshHistory();
    }

    private void applyWindowInsets() {
        View root = findViewById(R.id.history_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top + 4, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void refreshHistory() {
        List<HistoryItem> items = historyRepository.getHistory();
        adapter.submitList(items);
        boolean isEmpty = items.isEmpty();
        layoutEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvHistory.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        tvHint.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        btnClearHistory.setVisibility(isEmpty ? View.INVISIBLE : View.VISIBLE);
    }

    private void confirmClearAll() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirm_clear_title)
                .setMessage(R.string.confirm_clear_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_clear, (dialog, which) -> {
                    historyRepository.clearHistory();
                    refreshHistory();
                    Toast.makeText(this, R.string.history_cleared, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    public void onItemSelected(HistoryItem item) {
        Intent resultIntent = new Intent();
        resultIntent.putExtra(EXTRA_EXPRESSION, item.getExpression());
        resultIntent.putExtra(EXTRA_RESULT, item.getResult());
        setResult(RESULT_OK, resultIntent);
        finish();
    }

    @Override
    public void onCopyResult(HistoryItem item) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            ClipData clip = ClipData.newPlainText("CalcPro Result", item.getResult());
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDeleteItem(HistoryItem item) {
        historyRepository.deleteEntry(item.getId());
        refreshHistory();
    }
}
