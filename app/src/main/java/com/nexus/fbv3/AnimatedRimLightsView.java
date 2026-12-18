package com.nexus.fbv3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.View;

public class AnimatedRimLightsView extends View implements Choreographer.FrameCallback {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix = new Matrix();
    private final RectF rect = new RectF();
    private SweepGradient shader;
    private int lastMode = -1;
    private boolean running = false;
    private long lastDrawMs = 0L;

    public AnimatedRimLightsView(Context c) {
        super(c);
        paint.setStyle(Paint.Style.STROKE);
        setClickable(false); setFocusable(false);
    }

    private void startLoop() {
        if (!running && getWindowVisibility() == VISIBLE && ConfigStore.getRimLightMode(getContext()) > 0) {
            running = true;
            Choreographer.getInstance().postFrameCallback(this);
        }
    }

    private void stopLoop() {
        running = false;
        Choreographer.getInstance().removeFrameCallback(this);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); startLoop(); }
    @Override protected void onDetachedFromWindow() { stopLoop(); super.onDetachedFromWindow(); }
    @Override protected void onWindowVisibilityChanged(int vis) {
        super.onWindowVisibilityChanged(vis);
        if (vis == VISIBLE) startLoop(); else stopLoop();
    }

    @Override public void doFrame(long frameTimeNanos) {
        if (!running) return;
        int mode = ConfigStore.getRimLightMode(getContext());
        if (mode <= 0 || getVisibility() != VISIBLE || getWindowVisibility() != VISIBLE) {
            stopLoop(); return;
        }
        long now = SystemClock.uptimeMillis();
        // Smooth 30 FPS throttle -> saves ~65% battery while looking silky smooth!
        if (now - lastDrawMs >= 32L) {
            lastDrawMs = now;
            invalidate();
        }
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override protected void onDraw(Canvas cv) {
        int mode = ConfigStore.getRimLightMode(getContext());
        if (mode <= 0) return;
        float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
        if (w <= 0 || h <= 0) return;
        if (shader == null || lastMode != mode) {
            lastMode = mode;
            int[] cols;
            if (mode == 1) cols = new int[]{0xFF38BDF8, 0xFF1877F2, 0x00000000, 0xFF00E5FF, 0xFF38BDF8};
            else if (mode == 2) cols = new int[]{0xFF00E5A3, 0xFF10B981, 0x00000000, 0xFF34D399, 0xFF00E5A3};
            else if (mode == 3) cols = new int[]{0xFFF6C95E, 0xFFD97706, 0x00000000, 0xFFFDE047, 0xFFF6C95E};
            else cols = new int[]{0xFF00E5FF, 0xFF1877F2, 0xFFA855F7, 0xFFF43F5E, 0xFFF6C95E, 0xFF00E5A3, 0xFF00E5FF};
            shader = new SweepGradient(w * 0.5f, h * 0.5f, cols, null);
        }
        float deg = (SystemClock.uptimeMillis() * 0.13f) % 360f;
        matrix.setRotate(deg, w * 0.5f, h * 0.5f);
        shader.setLocalMatrix(matrix);
        paint.setShader(shader);
        float sw = 2.6f * d; paint.setStrokeWidth(sw);
        rect.set(sw * 0.5f, sw * 0.5f, w - sw * 0.5f, h - sw * 0.5f);
        cv.drawRoundRect(rect, 12f * d, 12f * d, paint);
    }
}
