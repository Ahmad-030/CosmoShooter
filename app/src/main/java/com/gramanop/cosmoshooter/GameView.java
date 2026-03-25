package com.gramanop.cosmoshooter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class GameView extends View {

    // ── Tick ──────────────────────────────────────────────────────────────
    private static final int TICK_MS = 16;

    // ── Ship dimensions (dp) ──────────────────────────────────────────────
    private static final float SHIP_W_DP  = 44f;
    private static final float SHIP_H_DP  = 54f;

    // ── Bullet (dp) ───────────────────────────────────────────────────────
    private static final float BULLET_W_DP    = 6f;
    private static final float BULLET_H_DP    = 18f;
    private static final float BULLET_SPD_DP  = 14f;

    // ── Enemy (dp) ────────────────────────────────────────────────────────
    private static final float ENEMY_W_DP     = 48f;
    private static final float ENEMY_H_DP     = 38f;
    private static final float BASE_ENEMY_SPD = 3.5f;
    private static final float SPD_INC        = 0.4f;   // per 10 kills

    // ── Stars ─────────────────────────────────────────────────────────────
    private static final int STAR_COUNT = 60;

    // ── State ─────────────────────────────────────────────────────────────
    private float density;
    private float shipX, shipY, shipW, shipH;
    private float bulletW, bulletH, bulletSpd;
    private float enemyW, enemyH;

    private final List<float[]> bullets  = new ArrayList<>();   // {x, y}
    private final List<float[]> enemies  = new ArrayList<>();   // {x, y}
    private final List<float[]> stars    = new ArrayList<>();   // {x, y, r, alpha}
    private final List<float[]> explosions = new ArrayList<>(); // {x, y, radius, alpha}

    private int   score     = 0;
    private int   tickCount = 0;
    private boolean running = false;
    private float targetShipX;

    private final Random rng = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());

    // ── Paint ─────────────────────────────────────────────────────────────
    private final Paint bgPaint      = new Paint();
    private final Paint starPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shipPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint enginePaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bulletPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint enemyPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint enemyEyePaint= new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint explodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hudPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);

    // ── Callback ──────────────────────────────────────────────────────────
    public interface GameListener { void onGameOver(int score); }
    private GameListener listener;

    // ── Loop runnable ─────────────────────────────────────────────────────
    private final Runnable loop = new Runnable() {
        @Override public void run() {
            if (!running) return;
            tick();
            invalidate();
            handler.postDelayed(this, TICK_MS);
        }
    };

    // ── Constructors ──────────────────────────────────────────────────────
    public GameView(Context context) { super(context); init(); }
    public GameView(Context context, AttributeSet a) { super(context, a); init(); }

    private void init() {
        density    = getResources().getDisplayMetrics().density;
        shipW      = SHIP_W_DP   * density;
        shipH      = SHIP_H_DP   * density;
        bulletW    = BULLET_W_DP  * density;
        bulletH    = BULLET_H_DP  * density;
        bulletSpd  = BULLET_SPD_DP * density;
        enemyW     = ENEMY_W_DP  * density;
        enemyH     = ENEMY_H_DP  * density;

        bgPaint.setColor(0xFF020510);

        starPaint.setColor(Color.WHITE);

        shipPaint.setColor(0xFF00E5FF);
        shipPaint.setStyle(Paint.Style.FILL);

        enginePaint.setColor(0xFFFF6D00);
        enginePaint.setStyle(Paint.Style.FILL);

        bulletPaint.setColor(0xFFFFEB3B);
        bulletPaint.setStyle(Paint.Style.FILL);

        enemyPaint.setColor(0xFFE040FB);
        enemyPaint.setStyle(Paint.Style.FILL);

        enemyEyePaint.setColor(0xFFFF1744);
        enemyEyePaint.setStyle(Paint.Style.FILL);

        explodePaint.setStyle(Paint.Style.FILL);

        hudPaint.setColor(Color.WHITE);
        hudPaint.setTextSize(18 * density);
        hudPaint.setFakeBoldText(true);
        hudPaint.setAntiAlias(true);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        shipX    = (w - shipW) / 2f;
        shipY    = h - shipH - 28 * density;
        targetShipX = shipX;
        initStars(w, h);
    }

    private void initStars(int w, int h) {
        stars.clear();
        for (int i = 0; i < STAR_COUNT; i++) {
            float x = rng.nextFloat() * w;
            float y = rng.nextFloat() * h;
            float r = (0.5f + rng.nextFloat() * 1.5f) * density;
            float a = 80 + rng.nextFloat() * 175f;
            stars.add(new float[]{x, y, r, a});
        }
    }

    public void setGameListener(GameListener l) { this.listener = l; }

    // ── Start / Stop ──────────────────────────────────────────────────────
    public void startGame() {
        bullets.clear(); enemies.clear(); explosions.clear();
        score = 0; tickCount = 0; running = true;
        handler.post(loop);
    }

    public void stopGame() {
        running = false;
        handler.removeCallbacks(loop);
    }

    // ── Touch ─────────────────────────────────────────────────────────────
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!running) return true;
        int action = e.getActionMasked();

        // Move ship to finger X
        targetShipX = e.getX() - shipW / 2f;

        // Tap → shoot (ACTION_DOWN only to avoid bullet spam)
        if (action == MotionEvent.ACTION_DOWN) {
            spawnBullet();
        }
        return true;
    }

    private void spawnBullet() {
        float bx = shipX + shipW / 2f - bulletW / 2f;
        float by = shipY - bulletH;
        bullets.add(new float[]{bx, by});
    }

    // ── Game tick ─────────────────────────────────────────────────────────
    private void tick() {
        tickCount++;
        int w = getWidth(), h = getHeight();

        // Smooth ship movement
        float dx = targetShipX - shipX;
        shipX += dx * 0.18f;
        if (shipX < 0) shipX = 0;
        if (shipX + shipW > w) shipX = w - shipW;

        // Scroll stars slowly
        for (float[] s : stars) {
            s[1] += 1.2f * density;
            if (s[1] > h) { s[1] = 0; s[0] = rng.nextFloat() * w; }
        }

        // Move bullets up
        Iterator<float[]> bi = bullets.iterator();
        while (bi.hasNext()) {
            float[] b = bi.next();
            b[1] -= bulletSpd;
            if (b[1] + bulletH < 0) bi.remove();
        }

        // Spawn enemy
        float enemySpeed = (BASE_ENEMY_SPD + SPD_INC * (score / 10)) * density;
        int spawnEvery = Math.max(28, 80 - score / 2);
        if (tickCount % spawnEvery == 0) {
            float ex = rng.nextFloat() * (w - enemyW);
            enemies.add(new float[]{ex, -enemyH});
        }

        // Move enemies down + collision checks
        Iterator<float[]> ei = enemies.iterator();
        while (ei.hasNext()) {
            float[] enemy = ei.next();
            enemy[1] += enemySpeed;

            // Off screen → miss (no lives penalty in this version — collision = game over)
            if (enemy[1] > h) {
                ei.remove();
                continue;
            }

            // Bullet hit
            boolean hit = false;
            Iterator<float[]> bhi = bullets.iterator();
            while (bhi.hasNext()) {
                float[] b = bhi.next();
                if (rectsOverlap(b[0], b[1], bulletW, bulletH,
                        enemy[0], enemy[1], enemyW, enemyH)) {
                    bhi.remove();
                    hit = true;
                    break;
                }
            }
            if (hit) {
                score++;
                explosions.add(new float[]{enemy[0] + enemyW / 2f, enemy[1] + enemyH / 2f,
                        22 * density, 255f});
                ei.remove();
                continue;
            }

            // Ship collision → game over
            if (rectsOverlap(enemy[0], enemy[1], enemyW, enemyH,
                    shipX, shipY, shipW, shipH)) {
                running = false;
                handler.removeCallbacks(loop);
                if (listener != null) handler.post(() -> listener.onGameOver(score));
                return;
            }
        }

        // Fade explosions
        Iterator<float[]> xi = explosions.iterator();
        while (xi.hasNext()) {
            float[] ex = xi.next();
            ex[2] += 1.5f * density;
            ex[3] -= 18f;
            if (ex[3] <= 0) xi.remove();
        }
    }

    private boolean rectsOverlap(float ax, float ay, float aw, float ah,
                                  float bx, float by, float bw, float bh) {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by;
    }

    // ── Draw ──────────────────────────────────────────────────────────────
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();

        // Background
        canvas.drawRect(0, 0, w, h, bgPaint);

        // Stars
        for (float[] s : stars) {
            starPaint.setAlpha((int) s[3]);
            canvas.drawCircle(s[0], s[1], s[2], starPaint);
        }

        // Explosions
        for (float[] ex : explosions) {
            explodePaint.setColor(0xFFFF6D00);
            explodePaint.setAlpha((int) Math.max(0, ex[3]));
            canvas.drawCircle(ex[0], ex[1], ex[2], explodePaint);
            explodePaint.setColor(0xFFFFEB3B);
            explodePaint.setAlpha((int) Math.max(0, ex[3] * 0.6f));
            canvas.drawCircle(ex[0], ex[1], ex[2] * 0.5f, explodePaint);
        }

        // Bullets
        for (float[] b : bullets) {
            RectF br = new RectF(b[0], b[1], b[0] + bulletW, b[1] + bulletH);
            canvas.drawRoundRect(br, bulletW / 2f, bulletW / 2f, bulletPaint);
            // glow core
            Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setColor(0xFFFFFFFF);
            glow.setAlpha(180);
            canvas.drawRoundRect(new RectF(b[0] + bulletW * 0.2f, b[1] + bulletH * 0.1f,
                    b[0] + bulletW * 0.8f, b[1] + bulletH * 0.9f),
                    bulletW * 0.3f, bulletW * 0.3f, glow);
        }

        // Enemies — saucer shape
        for (float[] en : enemies) {
            drawEnemy(canvas, en[0], en[1]);
        }

        // Ship
        drawShip(canvas, shipX, shipY);

        // HUD
        canvas.drawText("Score: " + score, 20 * density, 36 * density, hudPaint);
    }

    private void drawShip(Canvas canvas, float x, float y) {
        // Engine glow (bottom)
        enginePaint.setAlpha(200);
        RectF eng = new RectF(x + shipW * 0.3f, y + shipH * 0.85f,
                x + shipW * 0.7f, y + shipH + 8 * density);
        canvas.drawRoundRect(eng, 4 * density, 4 * density, enginePaint);

        // Ship body — triangle-ish using Path
        Path body = new Path();
        body.moveTo(x + shipW / 2f, y);                          // nose
        body.lineTo(x + shipW,      y + shipH * 0.65f);           // right shoulder
        body.lineTo(x + shipW * 0.78f, y + shipH);               // right base
        body.lineTo(x + shipW * 0.22f, y + shipH);               // left base
        body.lineTo(x,               y + shipH * 0.65f);          // left shoulder
        body.close();
        canvas.drawPath(body, shipPaint);

        // Cockpit
        Paint cockpit = new Paint(Paint.ANTI_ALIAS_FLAG);
        cockpit.setColor(0xFF0288D1);
        canvas.drawCircle(x + shipW / 2f, y + shipH * 0.45f, shipW * 0.18f, cockpit);
        cockpit.setColor(0xFF80D8FF);
        cockpit.setAlpha(160);
        canvas.drawCircle(x + shipW / 2f - shipW * 0.04f, y + shipH * 0.4f,
                shipW * 0.08f, cockpit);

        // Wing accents
        Paint wing = new Paint(Paint.ANTI_ALIAS_FLAG);
        wing.setColor(0xFF00BCD4);
        wing.setStrokeWidth(2 * density);
        wing.setStyle(Paint.Style.STROKE);
        canvas.drawLine(x + shipW * 0.2f, y + shipH * 0.55f,
                x + shipW * 0.42f, y + shipH * 0.7f, wing);
        canvas.drawLine(x + shipW * 0.8f, y + shipH * 0.55f,
                x + shipW * 0.58f, y + shipH * 0.7f, wing);
    }

    private void drawEnemy(Canvas canvas, float x, float y) {
        // Saucer dome
        Paint dome = new Paint(Paint.ANTI_ALIAS_FLAG);
        dome.setColor(0xFFAA00FF);
        RectF domeRect = new RectF(x + enemyW * 0.2f, y,
                x + enemyW * 0.8f, y + enemyH * 0.55f);
        canvas.drawOval(domeRect, dome);

        // Saucer disc
        RectF disc = new RectF(x, y + enemyH * 0.38f, x + enemyW, y + enemyH);
        canvas.drawOval(disc, enemyPaint);

        // Disc highlight
        Paint hi = new Paint(Paint.ANTI_ALIAS_FLAG);
        hi.setColor(0xFFEA80FF);
        hi.setAlpha(120);
        RectF hiRect = new RectF(x + enemyW * 0.15f, y + enemyH * 0.42f,
                x + enemyW * 0.85f, y + enemyH * 0.65f);
        canvas.drawOval(hiRect, hi);

        // Eyes
        float eyeR = enemyW * 0.09f;
        canvas.drawCircle(x + enemyW * 0.35f, y + enemyH * 0.22f, eyeR, enemyEyePaint);
        canvas.drawCircle(x + enemyW * 0.65f, y + enemyH * 0.22f, eyeR, enemyEyePaint);
    }
}
