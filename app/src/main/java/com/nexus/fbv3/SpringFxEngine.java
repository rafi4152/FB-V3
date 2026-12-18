package com.nexus.fbv3;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.View;

public class SpringFxEngine {
    private static long lastSoundMs = 0L;

    // Snappy Telegram-style spring bounce (100% bypasses OS "Animations OFF"!)
    public static void bounceTap(final Context ctx, final View v) {
        if (v == null || ctx == null || !ConfigStore.isForceAnimOn(ctx)) return;
        final long start = SystemClock.uptimeMillis();
        final long dur = 240L;
        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback() {
            @Override public void doFrame(long frameTimeNanos) {
                float t = Math.min(1f, (SystemClock.uptimeMillis() - start) / (float) dur);
                float s;
                if (t < 0.30f) s = 1f - 0.12f * (t / 0.30f);
                else if (t < 0.68f) s = 0.88f + 0.17f * ((t - 0.30f) / 0.38f);
                else s = 1.05f - 0.05f * ((t - 0.68f) / 0.32f);
                v.setScaleX(s); v.setScaleY(s);
                if (t < 1f) Choreographer.getInstance().postFrameCallback(this);
                else { v.setScaleX(1f); v.setScaleY(1f); }
            }
        });
    }

    // Crisp Telegram-style overshoot pop-in entrance (bypass OS Animations OFF!)
    public static void springEnter(final Context ctx, final View v) {
        if (v == null || ctx == null || !ConfigStore.isForceAnimOn(ctx)) return;
        final float d = ctx.getResources().getDisplayMetrics().density;
        final long start = SystemClock.uptimeMillis();
        final long dur = 290L;
        v.setAlpha(0f); v.setTranslationY(32f * d); v.setScaleX(0.95f); v.setScaleY(0.95f);
        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback() {
            @Override public void doFrame(long frameTimeNanos) {
                float t = Math.min(1f, (SystemClock.uptimeMillis() - start) / (float) dur);
                float ease = 1f - (float) Math.pow(1f - t, 3);
                float overshoot = (t < 0.78f) ? (0.95f + 0.065f * (t / 0.78f)) : (1.015f - 0.015f * ((t - 0.78f) / 0.22f));
                v.setAlpha(ease); v.setTranslationY((1f - ease) * 32f * d);
                v.setScaleX(overshoot); v.setScaleY(overshoot);
                if (t < 1f) Choreographer.getInstance().postFrameCallback(this);
                else { v.setAlpha(1f); v.setTranslationY(0f); v.setScaleX(1f); v.setScaleY(1f); }
            }
        });
    }

    // Gentle battery-safe pulse on prominent ● LIVE profile badges!
    public static void attachLivePulse(final Context ctx, final View v) {
        if (v == null || ctx == null || !ConfigStore.isForceAnimOn(ctx)) return;
        if ("live_pulsing".equals(v.getTag())) return;
        v.setTag("live_pulsing");
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable tick = new Runnable() {
            @Override public void run() {
                if (!"live_pulsing".equals(v.getTag()) || !v.isAttachedToWindow()) {
                    v.setTag(null); v.setScaleX(1f); v.setScaleY(1f); v.setAlpha(1f);
                    return;
                }
                if (v.getWindowVisibility() == View.VISIBLE && v.getVisibility() == View.VISIBLE) {
                    double wave = Math.sin(SystemClock.uptimeMillis() * 0.0045);
                    float sc = 1.0f + (float) (wave * 0.055);
                    float al = 0.88f + (float) (wave * 0.12);
                    v.setScaleX(sc); v.setScaleY(sc); v.setAlpha(al);
                    h.postDelayed(this, 65L);
                } else {
                    h.postDelayed(this, 450L);
                }
            }
        };
        h.post(tick);
    }

    public static void stopLivePulse(View v) {
        if (v == null) return;
        v.setTag(null); v.setScaleX(1f); v.setScaleY(1f); v.setAlpha(1f);
    }

    public static void playUiClick(final Context c) {
        if (c == null || !ConfigStore.isSoundOn(c)) return;
        playToneAsync(680.0, 940.0, 42, 3400.0);
    }

    public static void playSoftMeow(final Context c) {
        if (c == null || !ConfigStore.isSoundOn(c)) return;
        playToneAsync(540.0, 960.0, 240, 4800.0);
    }

    private static void playToneAsync(final double f0, final double f1, final int durMs, final double amp) {
        long now = System.currentTimeMillis();
        if (now - lastSoundMs < 90L) return;
        lastSoundMs = now;
        new Thread(() -> {
            AudioTrack tr = null;
            try {
                int sr = 22050, n = (sr * durMs) / 1000;
                short[] pcm = new short[n];
                double phase = 0.0;
                for (int i = 0; i < n; i++) {
                    double t = i / (double) n;
                    double freq = (durMs > 100)
                        ? (t < 0.3 ? (f0 + (t / 0.3) * (f1 - f0)) : (f1 - ((t - 0.3) / 0.7) * (f1 - f0 * 0.85)))
                        : (f0 + t * (f1 - f0));
                    double env = (t < 0.15) ? (t / 0.15) : Math.pow(1.0 - t, 0.9);
                    phase += (2.0 * Math.PI * freq) / sr;
                    pcm[i] = (short) ((0.75 * Math.sin(phase) + 0.25 * Math.sin(phase * 2.0)) * env * amp);
                }
                tr = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(n * 2).setTransferMode(AudioTrack.MODE_STATIC).build();
                tr.write(pcm, 0, n); tr.play();
                Thread.sleep(durMs + 50);
            } catch (Throwable ignored) {}
            finally { if (tr != null) { try { tr.stop(); tr.release(); } catch (Throwable ignored) {} } }
        }).start();
    }
}
