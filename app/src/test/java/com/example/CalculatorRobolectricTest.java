package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.ClipboardManager;
import android.content.Context;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.example.data.HistoryRepository;
import com.example.data.SettingsManager;
import com.example.model.HistoryItem;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

/**
 * Robolectric UI & integration tests for MainActivity, HistoryRepository, and SettingsManager.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {36})
public class CalculatorRobolectricTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        new HistoryRepository(context).clearHistory();
        new SettingsManager(context).setThemeMode(SettingsManager.THEME_DARK);
    }

    @Test
    public void testAppNameAndDefaultTheme() {
        assertEquals("CalcPro", context.getString(R.string.app_name));
        assertEquals(SettingsManager.THEME_DARK, new SettingsManager(context).getThemeMode());
    }

    @Test
    public void testMainActivityButtonCalculationAndHistory() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();

        // Tap 25 + 15 =
        activity.findViewById(R.id.btn_2).performClick();
        activity.findViewById(R.id.btn_5).performClick();
        activity.findViewById(R.id.btn_add).performClick();
        activity.findViewById(R.id.btn_1).performClick();
        activity.findViewById(R.id.btn_5).performClick();
        activity.findViewById(R.id.btn_equals).performClick();

        TextView tvResult = activity.findViewById(R.id.tv_result);
        assertEquals("40", tvResult.getText().toString());

        // Copy result to clipboard
        activity.findViewById(R.id.btn_copy_result).performClick();
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        assertTrue(clipboard.hasPrimaryClip());
        assertEquals("40", clipboard.getPrimaryClip().getItemAt(0).getText().toString());

        // Verify saved in HistoryRepository
        List<HistoryItem> history = new HistoryRepository(context).getHistory();
        assertFalse(history.isEmpty());
        assertEquals("25+15", history.get(0).getExpression());
        assertEquals("40", history.get(0).getResult());
    }

    @Test
    public void testMainActivityDivisionByZeroShowsErrorWithoutCrash() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();

        activity.findViewById(R.id.btn_1).performClick();
        activity.findViewById(R.id.btn_0).performClick();
        activity.findViewById(R.id.btn_divide).performClick();
        activity.findViewById(R.id.btn_0).performClick();
        activity.findViewById(R.id.btn_equals).performClick();

        TextView tvResult = activity.findViewById(R.id.tv_result);
        assertEquals(context.getString(R.string.error_divide_by_zero), tvResult.getText().toString());

        // AC resets cleanly
        activity.findViewById(R.id.btn_ac).performClick();
        assertEquals("0", tvResult.getText().toString());
    }

    @Test
    public void testMainActivityPercentAndSqrtFlows() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();

        // 200 × 10% = 20
        activity.findViewById(R.id.btn_2).performClick();
        activity.findViewById(R.id.btn_0).performClick();
        activity.findViewById(R.id.btn_0).performClick();
        activity.findViewById(R.id.btn_multiply).performClick();
        activity.findViewById(R.id.btn_1).performClick();
        activity.findViewById(R.id.btn_0).performClick();
        activity.findViewById(R.id.btn_percent).performClick();
        activity.findViewById(R.id.btn_equals).performClick();

        TextView tvResult = activity.findViewById(R.id.tv_result);
        assertEquals("20", tvResult.getText().toString());

        // √64 = 8
        activity.findViewById(R.id.btn_sqrt).performClick();
        activity.findViewById(R.id.btn_6).performClick();
        activity.findViewById(R.id.btn_4).performClick();
        activity.findViewById(R.id.btn_equals).performClick();
        assertEquals("8", tvResult.getText().toString());
    }
}
