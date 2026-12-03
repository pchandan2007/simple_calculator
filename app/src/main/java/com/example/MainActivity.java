package com.example;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.data.HistoryRepository;
import com.example.data.SettingsManager;
import com.example.engine.CalculatorEngine;
import com.example.engine.CalculatorException;
import com.google.android.material.button.MaterialButton;

/**
 * Main calculator screen supporting standard & scientific operations,
 * live preview evaluation, clipboard copy, history navigation, and theme switching.
 */
public class MainActivity extends AppCompatActivity {

    private static final String STATE_EXPRESSION = "state_expression";
    private static final String STATE_RESULT = "state_result";
    private static final String STATE_JUST_EVALUATED = "state_just_evaluated";
    private static final String STATE_HAS_ERROR = "state_has_error";
    private static final String STATE_SCIENTIFIC_VISIBLE = "state_scientific_visible";

    private CalculatorEngine calculatorEngine;
    private HistoryRepository historyRepository;
    private SettingsManager settingsManager;

    private TextView tvExpression;
    private TextView tvResult;
    private TextView btnAngleMode;
    private TextView btnToggleScientific;
    private HorizontalScrollView hsvExpression;
    private LinearLayout scientificPanel;

    private StringBuilder expressionBuilder = new StringBuilder();
    private String lastResult = "0";
    private boolean justEvaluated = false;
    private boolean hasError = false;
    private boolean scientificVisible = true;
    private boolean degreeMode = true;
    private boolean hapticEnabled = true;
    private int appliedThemeMode = SettingsManager.THEME_DARK;

    private final ActivityResultLauncher<Intent> historyLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String selectedExpr = result.getData().getStringExtra(HistoryActivity.EXTRA_EXPRESSION);
                    String selectedRes = result.getData().getStringExtra(HistoryActivity.EXTRA_RESULT);
                    if (selectedExpr != null && !selectedExpr.isEmpty()) {
                        expressionBuilder = new StringBuilder(selectedExpr);
                        lastResult = selectedRes != null ? selectedRes : "0";
                        justEvaluated = true;
                        hasError = false;
                        renderDisplay(false);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        settingsManager = new SettingsManager(this);
        appliedThemeMode = settingsManager.getThemeMode();
        settingsManager.applySavedTheme();

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        calculatorEngine = new CalculatorEngine();
        historyRepository = new HistoryRepository(this);

        applyWindowInsets();
        bindViews();
        loadPreferences();

        if (savedInstanceState != null) {
            expressionBuilder = new StringBuilder(savedInstanceState.getString(STATE_EXPRESSION, ""));
            lastResult = savedInstanceState.getString(STATE_RESULT, "0");
            justEvaluated = savedInstanceState.getBoolean(STATE_JUST_EVALUATED, false);
            hasError = savedInstanceState.getBoolean(STATE_HAS_ERROR, false);
            scientificVisible = savedInstanceState.getBoolean(STATE_SCIENTIFIC_VISIBLE, scientificVisible);
        }

        setupListeners();
        updateScientificVisibility(false);
        updateAngleBadge();
        renderDisplay(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        int currentTheme = settingsManager.getThemeMode();
        if (currentTheme != appliedThemeMode) {
            appliedThemeMode = currentTheme;
            SettingsManager.applyTheme(currentTheme);
            recreate();
            return;
        }
        loadPreferences();
        updateAngleBadge();
        recomputeLivePreview();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_EXPRESSION, expressionBuilder.toString());
        outState.putString(STATE_RESULT, lastResult);
        outState.putBoolean(STATE_JUST_EVALUATED, justEvaluated);
        outState.putBoolean(STATE_HAS_ERROR, hasError);
        outState.putBoolean(STATE_SCIENTIFIC_VISIBLE, scientificVisible);
    }

    private void applyWindowInsets() {
        View root = findViewById(R.id.main_root);
        final int basePaddingLeft = root.getPaddingLeft();
        final int basePaddingRight = root.getPaddingRight();
        final int basePaddingBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    basePaddingLeft + systemBars.left,
                    systemBars.top + 8,
                    basePaddingRight + systemBars.right,
                    basePaddingBottom + systemBars.bottom
            );
            return insets;
        });
    }

    private void bindViews() {
        tvExpression = findViewById(R.id.tv_expression);
        tvResult = findViewById(R.id.tv_result);
        btnAngleMode = findViewById(R.id.btn_angle_mode);
        btnToggleScientific = findViewById(R.id.btn_toggle_scientific);
        hsvExpression = findViewById(R.id.hsv_expression);
        scientificPanel = findViewById(R.id.scientific_panel);
    }

    private void loadPreferences() {
        degreeMode = settingsManager.isDegreeMode();
        hapticEnabled = settingsManager.isHapticEnabled();
        scientificVisible = settingsManager.isScientificExpanded();
    }

    private void setupListeners() {
        // Top navigation & utility actions
        ImageButton btnHistory = findViewById(R.id.btn_history);
        ImageButton btnSettings = findViewById(R.id.btn_settings);
        View btnCopy = findViewById(R.id.btn_copy_result);

        btnHistory.setOnClickListener(v -> {
            performHaptic(v);
            historyLauncher.launch(new Intent(this, HistoryActivity.class));
        });

        btnSettings.setOnClickListener(v -> {
            performHaptic(v);
            startActivity(new Intent(this, SettingsActivity.class));
        });

        btnCopy.setOnClickListener(v -> {
            performHaptic(v);
            copyResultToClipboard();
        });

        btnAngleMode.setOnClickListener(v -> {
            performHaptic(v);
            degreeMode = !degreeMode;
            settingsManager.setDegreeMode(degreeMode);
            updateAngleBadge();
            recomputeLivePreview();
        });

        btnToggleScientific.setOnClickListener(v -> {
            performHaptic(v);
            scientificVisible = !scientificVisible;
            settingsManager.setScientificExpanded(scientificVisible);
            updateScientificVisibility(true);
        });

        // Number buttons (0-9)
        int[] numberIds = {
                R.id.btn_0, R.id.btn_1, R.id.btn_2, R.id.btn_3, R.id.btn_4,
                R.id.btn_5, R.id.btn_6, R.id.btn_7, R.id.btn_8, R.id.btn_9
        };
        for (int i = 0; i < numberIds.length; i++) {
            final String digit = String.valueOf(i);
            MaterialButton button = findViewById(numberIds[i]);
            button.setOnClickListener(v -> {
                performHaptic(v);
                appendDigit(digit);
            });
        }

        // Decimal point
        findViewById(R.id.btn_dot).setOnClickListener(v -> {
            performHaptic(v);
            appendDecimalPoint();
        });

        // Basic Binary Operators
        findViewById(R.id.btn_add).setOnClickListener(v -> {
            performHaptic(v);
            appendBinaryOperator("+");
        });
        findViewById(R.id.btn_subtract).setOnClickListener(v -> {
            performHaptic(v);
            appendSubtractOperator();
        });
        findViewById(R.id.btn_multiply).setOnClickListener(v -> {
            performHaptic(v);
            appendBinaryOperator("×");
        });
        findViewById(R.id.btn_divide).setOnClickListener(v -> {
            performHaptic(v);
            appendBinaryOperator("÷");
        });

        // Percentage & Sign Toggle
        findViewById(R.id.btn_percent).setOnClickListener(v -> {
            performHaptic(v);
            appendPercent();
        });
        findViewById(R.id.btn_plus_minus).setOnClickListener(v -> {
            performHaptic(v);
            toggleSign();
        });

        // Clear & Backspace
        findViewById(R.id.btn_ac).setOnClickListener(v -> {
            performHaptic(v);
            clearAll();
        });
        findViewById(R.id.btn_del).setOnClickListener(v -> {
            performHaptic(v);
            deleteLastToken();
        });

        // Equals
        findViewById(R.id.btn_equals).setOnClickListener(v -> {
            performHaptic(v);
            evaluateFinal();
        });

        // Scientific operations
        findViewById(R.id.btn_sin).setOnClickListener(v -> {
            performHaptic(v);
            appendFunction("sin(");
        });
        findViewById(R.id.btn_cos).setOnClickListener(v -> {
            performHaptic(v);
            appendFunction("cos(");
        });
        findViewById(R.id.btn_tan).setOnClickListener(v -> {
            performHaptic(v);
            appendFunction("tan(");
        });
        findViewById(R.id.btn_log).setOnClickListener(v -> {
            performHaptic(v);
            appendFunction("log(");
        });
        findViewById(R.id.btn_sqrt).setOnClickListener(v -> {
            performHaptic(v);
            appendSquareRoot();
        });
        findViewById(R.id.btn_square).setOnClickListener(v -> {
            performHaptic(v);
            appendSquare();
        });
        findViewById(R.id.btn_power).setOnClickListener(v -> {
            performHaptic(v);
            appendBinaryOperator("^");
        });
        findViewById(R.id.btn_reciprocal).setOnClickListener(v -> {
            performHaptic(v);
            applyReciprocal();
        });
        findViewById(R.id.btn_open_paren).setOnClickListener(v -> {
            performHaptic(v);
            appendOpenParen();
        });
        findViewById(R.id.btn_close_paren).setOnClickListener(v -> {
            performHaptic(v);
            appendCloseParen();
        });
    }

    // -------------------------------------------------------------------------
    // Input Handling Methods
    // -------------------------------------------------------------------------

    private void appendDigit(String digit) {
        if (hasError || justEvaluated) {
            expressionBuilder = new StringBuilder();
            hasError = false;
            justEvaluated = false;
        }
        String current = expressionBuilder.toString();
        // Replace standalone leading "0" unless adding after decimal or operator
        if (current.equals("0") && !digit.equals("0")) {
            expressionBuilder = new StringBuilder(digit);
        } else if (current.equals("0") && digit.equals("0")) {
            return;
        } else {
            expressionBuilder.append(digit);
        }
        recomputeLivePreview();
    }

    private void appendDecimalPoint() {
        if (hasError || justEvaluated) {
            expressionBuilder = new StringBuilder("0.");
            hasError = false;
            justEvaluated = false;
            recomputeLivePreview();
            return;
        }
        String expr = expressionBuilder.toString();
        if (expr.isEmpty()) {
            expressionBuilder.append("0.");
            recomputeLivePreview();
            return;
        }
        // Check if current trailing number already contains a decimal point
        int idx = expr.length() - 1;
        while (idx >= 0 && (Character.isDigit(expr.charAt(idx)) || expr.charAt(idx) == '.')) {
            if (expr.charAt(idx) == '.') {
                return;
            }
            idx--;
        }
        char lastChar = expr.charAt(expr.length() - 1);
        if (!Character.isDigit(lastChar)) {
            expressionBuilder.append("0.");
        } else {
            expressionBuilder.append(".");
        }
        recomputeLivePreview();
    }

    private void appendBinaryOperator(String operator) {
        if (hasError) {
            return;
        }
        if (justEvaluated) {
            expressionBuilder = new StringBuilder(lastResult);
            justEvaluated = false;
        }
        String expr = expressionBuilder.toString();
        if (expr.isEmpty()) {
            return;
        }
        char last = expr.charAt(expr.length() - 1);
        if (isBinaryOperatorChar(last)) {
            expressionBuilder.setCharAt(expr.length() - 1, operator.charAt(0));
        } else if (last != '(') {
            expressionBuilder.append(operator);
        }
        recomputeLivePreview();
    }

    private void appendSubtractOperator() {
        if (hasError) {
            expressionBuilder = new StringBuilder();
            hasError = false;
        }
        if (justEvaluated) {
            expressionBuilder = new StringBuilder(lastResult);
            justEvaluated = false;
        }
        String expr = expressionBuilder.toString();
        if (expr.isEmpty() || expr.endsWith("(") || expr.endsWith("^")) {
            expressionBuilder.append("−");
        } else {
            char last = expr.charAt(expr.length() - 1);
            if (last == '+' || last == '−') {
                expressionBuilder.setCharAt(expr.length() - 1, '−');
            } else {
                expressionBuilder.append("−");
            }
        }
        recomputeLivePreview();
    }

    private void appendPercent() {
        if (hasError) {
            return;
        }
        if (justEvaluated) {
            expressionBuilder = new StringBuilder(lastResult);
            justEvaluated = false;
        }
        if (expressionBuilder.length() == 0) {
            return;
        }
        char last = expressionBuilder.charAt(expressionBuilder.length() - 1);
        if (Character.isDigit(last) || last == ')' || last == '²') {
            expressionBuilder.append("%");
            recomputeLivePreview();
        }
    }

    private void toggleSign() {
        if (hasError) {
            expressionBuilder = new StringBuilder();
            hasError = false;
        }
        if (justEvaluated) {
            expressionBuilder = new StringBuilder(lastResult);
            justEvaluated = false;
        }
        String updated = calculatorEngine.toggleSign(expressionBuilder.toString());
        expressionBuilder = new StringBuilder(updated);
        recomputeLivePreview();
    }

    private void appendFunction(String funcToken) {
        if (hasError || justEvaluated) {
            expressionBuilder = new StringBuilder();
            hasError = false;
            justEvaluated = false;
        }
        expressionBuilder.append(funcToken);
        recomputeLivePreview();
    }

    private void appendSquareRoot() {
        if (hasError || justEvaluated) {
            expressionBuilder = new StringBuilder();
            hasError = false;
            justEvaluated = false;
        }
        expressionBuilder.append("√");
        recomputeLivePreview();
    }

    private void appendSquare() {
        if (hasError) {
            return;
        }
        if (justEvaluated) {
            expressionBuilder = new StringBuilder(wrapForPostfix(lastResult));
            justEvaluated = false;
        }
        if (expressionBuilder.length() == 0) {
            return;
        }
        char last = expressionBuilder.charAt(expressionBuilder.length() - 1);
        if (Character.isDigit(last) || last == ')' || last == '%') {
            expressionBuilder.append("²");
            recomputeLivePreview();
        }
    }

    private void applyReciprocal() {
        if (hasError) {
            return;
        }
        if (justEvaluated) {
            expressionBuilder = new StringBuilder("1÷(" + lastResult + ")");
            justEvaluated = false;
            recomputeLivePreview();
            return;
        }
        String expr = expressionBuilder.toString();
        if (expr.isEmpty()) {
            expressionBuilder.append("1÷(");
            recomputeLivePreview();
            return;
        }
        char last = expr.charAt(expr.length() - 1);
        if (Character.isDigit(last) || last == '.') {
            int idx = expr.length() - 1;
            while (idx >= 0 && (Character.isDigit(expr.charAt(idx)) || expr.charAt(idx) == '.')) {
                idx--;
            }
            String num = expr.substring(idx + 1);
            String prefix = expr.substring(0, idx + 1);
            expressionBuilder = new StringBuilder(prefix + "1÷(" + num + ")");
        } else {
            expressionBuilder.append("1÷(");
        }
        recomputeLivePreview();
    }

    private void appendOpenParen() {
        if (hasError || justEvaluated) {
            expressionBuilder = new StringBuilder();
            hasError = false;
            justEvaluated = false;
        }
        expressionBuilder.append("(");
        recomputeLivePreview();
    }

    private void appendCloseParen() {
        if (hasError || justEvaluated) {
            return;
        }
        String expr = expressionBuilder.toString();
        int openCount = 0;
        int closeCount = 0;
        for (int i = 0; i < expr.length(); i++) {
            if (expr.charAt(i) == '(') openCount++;
            else if (expr.charAt(i) == ')') closeCount++;
        }
        if (openCount > closeCount && !expr.endsWith("(")) {
            expressionBuilder.append(")");
            recomputeLivePreview();
        }
    }

    private void clearAll() {
        expressionBuilder = new StringBuilder();
        lastResult = getString(R.string.default_result);
        justEvaluated = false;
        hasError = false;
        renderDisplay(false);
    }

    private void deleteLastToken() {
        if (hasError) {
            clearAll();
            return;
        }
        if (justEvaluated) {
            justEvaluated = false;
        }
        String expr = expressionBuilder.toString();
        if (expr.isEmpty()) {
            return;
        }
        String[] functionSuffixes = {"sin(", "cos(", "tan(", "log("};
        for (String suffix : functionSuffixes) {
            if (expr.endsWith(suffix)) {
                expressionBuilder.delete(expr.length() - suffix.length(), expr.length());
                recomputeLivePreview();
                return;
            }
        }
        expressionBuilder.deleteCharAt(expr.length() - 1);
        recomputeLivePreview();
    }

    // -------------------------------------------------------------------------
    // Evaluation & Display Rendering
    // -------------------------------------------------------------------------

    private void recomputeLivePreview() {
        String expr = expressionBuilder.toString();
        if (expr.isEmpty()) {
            lastResult = getString(R.string.default_result);
            hasError = false;
            renderDisplay(false);
            return;
        }
        try {
            lastResult = calculatorEngine.evaluate(expr, degreeMode);
            hasError = false;
        } catch (CalculatorException e) {
            // While typing incomplete expressions (e.g., "25 + "), keep expression clean without flashing errors
            if (e.getErrorType() == CalculatorException.ErrorType.DIVIDE_BY_ZERO
                    || e.getErrorType() == CalculatorException.ErrorType.DOMAIN_ERROR) {
                lastResult = mapErrorMessage(e);
                hasError = true;
            } else {
                lastResult = "";
                hasError = false;
            }
        }
        renderDisplay(false);
    }

    private void evaluateFinal() {
        String expr = expressionBuilder.toString().trim();
        if (expr.isEmpty()) {
            return;
        }
        try {
            String evaluated = calculatorEngine.evaluate(expr, degreeMode);
            historyRepository.addEntry(expr, evaluated);
            lastResult = evaluated;
            justEvaluated = true;
            hasError = false;
            renderDisplay(true);
        } catch (CalculatorException e) {
            lastResult = mapErrorMessage(e);
            hasError = true;
            justEvaluated = false;
            renderDisplay(true);
        }
    }

    private String mapErrorMessage(CalculatorException e) {
        switch (e.getErrorType()) {
            case DIVIDE_BY_ZERO:
                return getString(R.string.error_divide_by_zero);
            case DOMAIN_ERROR:
                return getString(R.string.error_domain);
            case SYNTAX_ERROR:
            default:
                return getString(R.string.error_invalid_expression);
        }
    }

    private void renderDisplay(boolean animateResult) {
        tvExpression.setText(expressionBuilder.toString());
        hsvExpression.post(() -> hsvExpression.fullScroll(HorizontalScrollView.FOCUS_RIGHT));

        if (hasError) {
            tvResult.setText(lastResult);
            tvResult.setTextColor(ContextCompat.getColor(this, R.color.calc_text_error));
        } else if (justEvaluated || expressionBuilder.length() == 0) {
            tvResult.setText(lastResult.isEmpty() ? getString(R.string.default_result) : lastResult);
            tvResult.setTextColor(ContextCompat.getColor(this,
                    justEvaluated ? R.color.calc_accent : R.color.calc_text_primary));
        } else {
            tvResult.setText(lastResult);
            tvResult.setTextColor(ContextCompat.getColor(this, R.color.calc_text_secondary));
        }

        if (animateResult) {
            tvResult.setScaleX(0.95f);
            tvResult.setScaleY(0.95f);
            tvResult.setAlpha(0.75f);
            tvResult.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(150)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    private void copyResultToClipboard() {
        String textToCopy = tvResult.getText() != null ? tvResult.getText().toString().trim() : "";
        if (textToCopy.isEmpty() || hasError) {
            Toast.makeText(this, R.string.nothing_to_copy, Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            ClipData clip = ClipData.newPlainText("CalcPro Result", textToCopy);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show();
        }
    }

    private void updateAngleBadge() {
        btnAngleMode.setText(degreeMode ? R.string.mode_deg : R.string.mode_rad);
    }

    private void updateScientificVisibility(boolean animate) {
        btnToggleScientific.setText(scientificVisible ? R.string.label_scientific : R.string.label_basic);
        if (!animate) {
            scientificPanel.setVisibility(scientificVisible ? View.VISIBLE : View.GONE);
            return;
        }
        if (scientificVisible) {
            scientificPanel.setAlpha(0f);
            scientificPanel.setVisibility(View.VISIBLE);
            scientificPanel.animate().alpha(1f).setDuration(180).start();
        } else {
            scientificPanel.animate().alpha(0f).setDuration(140).withEndAction(() -> {
                scientificPanel.setVisibility(View.GONE);
                scientificPanel.setAlpha(1f);
            }).start();
        }
    }

    private void performHaptic(View view) {
        if (hapticEnabled && view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        }
    }

    private boolean isBinaryOperatorChar(char c) {
        return c == '+' || c == '−' || c == '-' || c == '×' || c == '÷' || c == '^';
    }

    private String wrapForPostfix(String value) {
        if (value.startsWith("-")) {
            return "(" + value + ")";
        }
        return value;
    }
}
