package com.gramanop.cosmoshooter;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PrefsManager {

    private static final String PREFS_NAME  = "CosmoshooterPrefs";
    private static final String KEY_HIGH    = "high_score";
    private static final String KEY_HISTORY = "history";
    private static final int    MAX_HISTORY = 5;

    private final SharedPreferences prefs;

    public PrefsManager(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public int getHighScore() { return prefs.getInt(KEY_HIGH, 0); }

    public void saveScore(int score) {
        if (score > getHighScore()) prefs.edit().putInt(KEY_HIGH, score).apply();
    }

    public void resetHighScore() { prefs.edit().putInt(KEY_HIGH, 0).apply(); }

    public List<String> getHistory() {
        String raw = prefs.getString(KEY_HISTORY, "");
        if (raw.isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(raw.split(",")));
    }

    public void addHistory(int score) {
        List<String> h = getHistory();
        h.add(0, String.valueOf(score));
        if (h.size() > MAX_HISTORY) h = h.subList(0, MAX_HISTORY);
        prefs.edit().putString(KEY_HISTORY, String.join(",", h)).apply();
    }

    public void clearHistory() { prefs.edit().remove(KEY_HISTORY).apply(); }
}
