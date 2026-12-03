package com.example;

import android.os.Bundle;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.data.HistoryRepository;
import com.example.data.SettingsManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

/**
 * Settings screen allowing the user to switch between Dark Mode (default),
 * Light Mode, and System theme, configure angle unit (DEG/RAD), toggle haptics,
 * configure scientific panel default visibility, and clear saved history.
 */
public class SettingsActivity extends AppCompatActivity {

    private SettingsManager settingsManager;
    private HistoryRepository historyRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        settingsManager = new SettingsManager(this);
        settingsManager.applySavedTheme();

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);

        applyWindowInsets();

        historyRepository = new HistoryRepository(this);

        findViewById(R.id.btn_back_settings).setOnClickListener(v -> finish());

        setupThemeSelector();
        setupAngleSelector();
        setupSwitches();
        setupClearHistoryRow();
    }

    private void applyWindowInsets() {
        View root = findViewById(R.id.settings_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top + 4, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void setupThemeSelector() {
        RadioGroup rgTheme = findViewById(R.id.rg_theme_mode);
        int currentTheme = settingsManager.getThemeMode();
        if (currentTheme == SettingsManager.THEME_LIGHT) {
            rgTheme.check(R.id.rb_theme_light);
        } else if (currentTheme == SettingsManager.THEME_SYSTEM) {
            rgTheme.check(R.id.rb_theme_system);
        } else {
            rgTheme.check(R.id.rb_theme_dark);
        }

        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            int newMode;
            if (checkedId == R.id.rb_theme_light) {
                newMode = SettingsManager.THEME_LIGHT;
            } else if (checkedId == R.id.rb_theme_system) {
                newMode = SettingsManager.THEME_SYSTEM;
            } else {
                newMode = SettingsManager.THEME_DARK;
            }
            if (newMode != settingsManager.getThemeMode()) {
                settingsManager.setThemeMode(newMode);
                recreate();
            }
        });
    }

    private void setupAngleSelector() {
        RadioGroup rgAngle = findViewById(R.id.rg_angle_unit);
        rgAngle.check(settingsManager.isDegreeMode() ? R.id.rb_degrees : R.id.rb_radians);
        rgAngle.setOnCheckedChangeListener((group, checkedId) ->
                settingsManager.setDegreeMode(checkedId == R.id.rb_degrees));
    }

    private void setupSwitches() {
        MaterialSwitch switchHaptics = findViewById(R.id.switch_haptics);
        switchHaptics.setChecked(settingsManager.isHapticEnabled());
        switchHaptics.setOnCheckedChangeListener((buttonView, isChecked) ->
                settingsManager.setHapticEnabled(isChecked));

        MaterialSwitch switchScientific = findViewById(R.id.switch_scientific_default);
        switchScientific.setChecked(settingsManager.isScientificExpanded());
        switchScientific.setOnCheckedChangeListener((buttonView, isChecked) ->
                settingsManager.setScientificExpanded(isChecked));
    }

    private void setupClearHistoryRow() {
        findViewById(R.id.row_clear_history).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.confirm_clear_title)
                        .setMessage(R.string.confirm_clear_message)
                        .setNegativeButton(R.string.action_cancel, null)
                        .setPositiveButton(R.string.action_clear, (dialog, which) -> {
                            historyRepository.clearHistory();
                            Toast.makeText(this, R.string.history_cleared, Toast.LENGTH_SHORT).show();
                        })
                        .show());
    }
}
