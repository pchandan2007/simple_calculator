package com.example.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Manages calculator user preferences including Theme Mode (dark default),
 * trigonometric angle unit (DEG/RAD), haptic feedback, and scientific panel visibility.
 */
public class SettingsManager {

    private static final String PREF_NAME = "calcpro_settings_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_DEGREE_MODE = "degree_mode";
    private static final String KEY_HAPTIC_ENABLED = "haptic_enabled";
    private static final String KEY_SCIENTIFIC_EXPANDED = "scientific_expanded";

    public static final int THEME_DARK = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_SYSTEM = 2;

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public int getThemeMode() {
        // Dark theme is active by default per design requirements
        return prefs.getInt(KEY_THEME_MODE, THEME_DARK);
    }

    public void setThemeMode(int themeMode) {
        prefs.edit().putInt(KEY_THEME_MODE, themeMode).apply();
        applyTheme(themeMode);
    }

    public void applySavedTheme() {
        applyTheme(getThemeMode());
    }

    public static void applyTheme(int themeMode) {
        switch (themeMode) {
            case THEME_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case THEME_SYSTEM:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
            case THEME_DARK:
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
        }
    }

    public boolean isDegreeMode() {
        return prefs.getBoolean(KEY_DEGREE_MODE, true);
    }

    public void setDegreeMode(boolean degreeMode) {
        prefs.edit().putBoolean(KEY_DEGREE_MODE, degreeMode).apply();
    }

    public boolean isHapticEnabled() {
        return prefs.getBoolean(KEY_HAPTIC_ENABLED, true);
    }

    public void setHapticEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_HAPTIC_ENABLED, enabled).apply();
    }

    public boolean isScientificExpanded() {
        return prefs.getBoolean(KEY_SCIENTIFIC_EXPANDED, true);
    }

    public void setScientificExpanded(boolean expanded) {
        prefs.edit().putBoolean(KEY_SCIENTIFIC_EXPANDED, expanded).apply();
    }
}
