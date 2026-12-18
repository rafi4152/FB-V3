package com.nexus.fbv3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

public class TalkingCatOrbView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler tickHandler = new Handler(Looper.getMainLooper());
    private boolean running = false;
    private int mood = 0;
    private long excitedUntil = 0L;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            if (getVisibility() == VISIBLE && getWindowVisibility() == VISIBLE) {
                invalidate();
                long delay = (SystemClock.uptimeMillis() < excitedUntil) ? 16L : 120L;
                tickHandler.postDelayed(this, delay);
            } else {
                running = false;
            }
        }
    };

    public TalkingCatOrbView(Context c) { super(c); init(); }
    public TalkingCatOrbView(Context c, AttributeSet a) { super(c, a); init(); }
    private void init() { st.setStyle(Paint.Style.STROKE); st.setStrokeCap(Paint.Cap.ROUND); }

    public void triggerReact() {
        mood = (mood + 1) % 4;
        excitedUntil = SystemClock.uptimeMillis() + 650L;
        SpringFxEngine.bounceTap(getContext(), this);
        SpringFxEngine.playSoftMeow(getContext());
        startTick();
        invalidate();
    }

    private void startTick() {
        if (!running && getVisibility() == VISIBLE && getWindowVisibility() == VISIBLE) {
            running = true;
            tickHandler.removeCallbacks(tick);
            tickHandler.post(tick);
        }
    }

    private void stopTick() {
        running = false;
        tickHandler.removeCallbacks(tick);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); startTick(); }
    @Override protected void onDetachedFromWindow() { stopTick(); super.onDetachedFromWindow(); }
    @Override protected void onWindowVisibilityChanged(int vis) {
        super.onWindowVisibilityChanged(vis);
        if (vis == VISIBLE) startTick(); else stopTick();
    }
    @Override public void setVisibility(int v) {
        super.setVisibility(v);
        if (v == VISIBLE) startTick(); else stopTick();
    }

    @Override protected void onDraw(Canvas cv) {
        long now = SystemClock.uptimeMillis();
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float bob = (float) Math.sin(now * 0.004) * (h * 0.032f);
        float cx = w * 0.5f, cy = h * 0.52f + bob, r = Math.min(w, h) * 0.41f;
        boolean excited = now < excitedUntil;
        boolean blink = ((now % 3400L) > 3230L) && !excited;

        p.setColor(Color.argb(55, 14, 28, 56));
        cv.drawCircle(cx, cy, r * 1.08f, p);
        st.setColor(excited ? Color.parseColor("#F6C95E") : Color.argb(195, 56, 189, 248));
        st.setStrokeWidth(r * 0.085f);
        cv.drawCircle(cx, cy, r * 1.06f, st);

        float earWiggle = excited ? (float) Math.sin(now * 0.04) * r * 0.1f : (float) Math.sin(now * 0.002) * r * 0.03f;
        p.setColor(Color.argb(230, 248, 224, 198));
        Path e1 = new Path(); e1.moveTo(cx - r * 0.62f, cy - r * 0.16f); e1.lineTo(cx - r * 0.56f + earWiggle, cy - r * 0.86f); e1.lineTo(cx - r * 0.14f, cy - r * 0.48f); e1.close(); cv.drawPath(e1, p);
        Path e2 = new Path(); e2.moveTo(cx + r * 0.62f, cy - r * 0.16f); e2.lineTo(cx + r * 0.56f - earWiggle, cy - r * 0.86f); e2.lineTo(cx + r * 0.14f, cy - r * 0.48f); e2.close(); cv.drawPath(e2, p);

        p.setColor(Color.argb(200, 244, 114, 182));
        Path i1 = new Path(); i1.moveTo(cx - r * 0.50f, cy - r * 0.28f); i1.lineTo(cx - r * 0.50f + earWiggle * 0.7f, cy - r * 0.68f); i1.lineTo(cx - r * 0.24f, cy - r * 0.44f); i1.close(); cv.drawPath(i1, p);
        Path i2 = new Path(); i2.moveTo(cx + r * 0.50f, cy - r * 0.28f); i2.lineTo(cx + r * 0.50f - earWiggle * 0.7f, cy - r * 0.68f); i2.lineTo(cx + r * 0.24f, cy - r * 0.44f); i2.close(); cv.drawPath(i2, p);

        p.setColor(Color.argb(235, 255, 241, 224));
        cv.drawOval(new RectF(cx - r * 0.70f, cy - r * 0.52f, cx + r * 0.70f, cy + r * 0.62f), p);

        p.setColor(Color.argb(115, 251, 113, 133));
        cv.drawCircle(cx - r * 0.42f, cy + r * 0.16f, r * 0.13f, p);
        cv.drawCircle(cx + r * 0.42f, cy + r * 0.16f, r * 0.13f, p);

        st.setColor(Color.parseColor("#0F172A")); st.setStrokeWidth(r * 0.08f);
        if (blink || mood == 1 || excited) {
            cv.drawArc(new RectF(cx - r * 0.40f, cy - r * 0.14f, cx - r * 0.14f, cy + r * 0.06f), 180, 180, false, st);
            cv.drawArc(new RectF(cx + r * 0.14f, cy - r * 0.14f, cx + r * 0.40f, cy + r * 0.06f), 180, 180, false, st);
        } else {
            p.setColor(Color.parseColor("#0F172A"));
            cv.drawCircle(cx - r * 0.27f, cy - r * 0.04f, r * 0.12f, p);
            if (mood == 2) cv.drawArc(new RectF(cx + r * 0.14f, cy - r * 0.12f, cx + r * 0.40f, cy + r * 0.06f), 180, 180, false, st);
            else cv.drawCircle(cx + r * 0.27f, cy - r * 0.04f, r * 0.12f, p);
            p.setColor(Color.WHITE);
            cv.drawCircle(cx - r * 0.30f, cy - r * 0.08f, r * 0.045f, p);
            if (mood != 2) cv.drawCircle(cx + r * 0.24f, cy - r * 0.08f, r * 0.045f, p);
        }

        p.setColor(Color.parseColor("#F472B6"));
        cv.drawCircle(cx, cy + r * 0.12f, r * 0.07f, p);
        st.setStrokeWidth(r * 0.06f);
        cv.drawArc(new RectF(cx - r * 0.18f, cy + r * 0.14f, cx, cy + r * 0.28f), 0, 180, false, st);
        cv.drawArc(new RectF(cx, cy + r * 0.14f, cx + r * 0.18f, cy + r * 0.28f), 0, 180, false, st);
    }
}
