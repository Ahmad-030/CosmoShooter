package com.gramanop.cosmoshooter;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class GameActivity extends AppCompatActivity implements GameView.GameListener {

    private GameView gameView;
    private PrefsManager prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs    = new PrefsManager(this);
        gameView = new GameView(this);
        gameView.setGameListener(this);
        setContentView(gameView);
        gameView.post(() -> gameView.startGame());
    }

    @Override
    public void onGameOver(int score) {
        prefs.saveScore(score);
        prefs.addHistory(score);
        Intent i = new Intent(this, GameOverActivity.class);
        i.putExtra("score",     score);
        i.putExtra("highScore", prefs.getHighScore());
        startActivity(i);
        finish();
    }

    @Override protected void onPause()   { super.onPause();   gameView.stopGame(); }
    @Override protected void onDestroy() { super.onDestroy(); gameView.stopGame(); }
}
