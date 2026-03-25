package com.gramanop.cosmoshooter;

import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private PrefsManager prefs;
    private LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);
        prefs     = new PrefsManager(this);
        container = findViewById(R.id.historyContainer);
        refresh();

        ((Button) findViewById(R.id.btnDeleteHistory)).setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Delete History")
                .setMessage("Clear all score history?")
                .setPositiveButton("Delete", (d, w) -> { prefs.clearHistory(); refresh(); })
                .setNegativeButton("Cancel", null)
                .show());

        ((Button) findViewById(R.id.btnBack)).setOnClickListener(v -> finish());
    }

    private void refresh() {
        container.removeAllViews();
        List<String> history = prefs.getHistory();
        if (history.isEmpty()) {
            container.addView(makeRow("No scores yet. Play a game!"));
            return;
        }
        for (int i = 0; i < history.size(); i++) {
            container.addView(makeRow("Game " + (i + 1) + ":   " + history.get(i) + " kills"));
        }
    }

    private TextView makeRow(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(17f);
        tv.setBackgroundColor(0x1500E5FF);
        tv.setPadding(24, 20, 24, 20);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 2);
        tv.setLayoutParams(lp);
        return tv;
    }
}
