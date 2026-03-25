package com.gramanop.cosmoshooter;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class GameOverActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_over);

        int score     = getIntent().getIntExtra("score",     0);
        int highScore = getIntent().getIntExtra("highScore", 0);

        ((TextView) findViewById(R.id.tvFinalScore)).setText("Score: " + score);
        ((TextView) findViewById(R.id.tvHighScore)).setText("Best: "  + highScore);

        ((Button) findViewById(R.id.btnRetry)).setOnClickListener(v -> {
            startActivity(new Intent(this, GameActivity.class));
            finish();
        });
        ((Button) findViewById(R.id.btnMenu)).setOnClickListener(v -> {
            startActivity(new Intent(this, MenuActivity.class));
            finish();
        });
    }

    @Override
    public void onBackPressed() {
        startActivity(new Intent(this, MenuActivity.class));
        finish();
    }
}
