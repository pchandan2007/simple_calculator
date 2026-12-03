package com.example.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.model.HistoryItem;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Local SharedPreferences-backed persistence for calculation history.
 */
public class HistoryRepository {

    private static final String PREF_NAME = "calcpro_history_prefs";
    private static final String KEY_HISTORY_JSON = "history_items_json";
    private static final int MAX_HISTORY_SIZE = 100;

    private final SharedPreferences prefs;

    public HistoryRepository(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public synchronized List<HistoryItem> getHistory() {
        List<HistoryItem> items = new ArrayList<>();
        String json = prefs.getString(KEY_HISTORY_JSON, "[]");
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                items.add(new HistoryItem(
                        obj.optString("id", UUID.randomUUID().toString()),
                        obj.optString("expression", ""),
                        obj.optString("result", ""),
                        obj.optLong("timestamp", System.currentTimeMillis())
                ));
            }
        } catch (JSONException ignored) {
            // Return empty list if stored JSON was corrupted
        }
        return items;
    }

    public synchronized void addEntry(String expression, String result) {
        if (expression == null || expression.trim().isEmpty()
                || result == null || result.trim().isEmpty()) {
            return;
        }
        List<HistoryItem> items = getHistory();
        // Avoid duplicating the exact same top entry consecutively
        if (!items.isEmpty()) {
            HistoryItem latest = items.get(0);
            if (latest.getExpression().equals(expression) && latest.getResult().equals(result)) {
                return;
            }
        }
        HistoryItem newItem = new HistoryItem(
                UUID.randomUUID().toString(),
                expression,
                result,
                System.currentTimeMillis()
        );
        items.add(0, newItem);
        if (items.size() > MAX_HISTORY_SIZE) {
            items = items.subList(0, MAX_HISTORY_SIZE);
        }
        saveHistory(items);
    }

    public synchronized void deleteEntry(String id) {
        List<HistoryItem> items = getHistory();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId().equals(id)) {
                items.remove(i);
                break;
            }
        }
        saveHistory(items);
    }

    public synchronized void clearHistory() {
        prefs.edit().remove(KEY_HISTORY_JSON).apply();
    }

    private void saveHistory(List<HistoryItem> items) {
        JSONArray array = new JSONArray();
        for (HistoryItem item : items) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", item.getId());
                obj.put("expression", item.getExpression());
                obj.put("result", item.getResult());
                obj.put("timestamp", item.getTimestamp());
                array.put(obj);
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString(KEY_HISTORY_JSON, array.toString()).apply();
    }
}
