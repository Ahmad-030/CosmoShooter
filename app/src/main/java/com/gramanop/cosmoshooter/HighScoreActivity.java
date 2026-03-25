package com.gramanop.cosmoshooter;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class HighScoreActivity extends AppCompatActivity {

    private PrefsManager prefs;
    private TextView tvScore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_high_score);
        prefs   = new PrefsManager(this);
        tvScore = findViewById(R.id.tvHighScore);
        refresh();

        ((Button) findViewById(R.id.btnReset)).setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Reset High Score")
                .setMessage("Reset the high score to zero?")
                .setPositiveButton("Reset", (d, w) -> { prefs.resetHighScore(); refresh(); })
                .setNegativeButton("Cancel", null)
                .show());

        ((Button) findViewById(R.id.btnBack)).setOnClickListener(v -> finish());
    }

    private void refresh() { tvScore.setText(String.valueOf(prefs.getHighScore())); }
}
