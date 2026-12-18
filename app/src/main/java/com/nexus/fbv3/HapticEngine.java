package com.nexus.fbv3;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.HapticFeedbackConstants;
import android.view.View;

public class HapticEngine {
    public static void tap(Context c, View v) {
        if (c == null) return;
        if (v != null) SpringFxEngine.bounceTap(c, v);
        SpringFxEngine.playUiClick(c);
        if (!ConfigStore.isHapticOn(c)) return;
        try {
            if (v != null) v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
            Vibrator vib = Build.VERSION.SDK_INT >= 31
                ? ((VibratorManager) c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)).getDefaultVibrator()
                : (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                AudioAttributes aa = new AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).setUsage(AudioAttributes.USAGE_ALARM).build();
                vib.vibrate(VibrationEffect.createOneShot(32, 210), aa);
            }
        } catch (Throwable ignored) {}
    }

    public static void strongWarn(Context c, View v) {
        if (c == null || !ConfigStore.isHapticOn(c)) return;
        try {
            Vibrator vib = Build.VERSION.SDK_INT >= 31
                ? ((VibratorManager) c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)).getDefaultVibrator()
                : (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                AudioAttributes aa = new AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).setUsage(AudioAttributes.USAGE_ALARM).build();
                vib.vibrate(VibrationEffect.createWaveform(new long[]{0, 60, 45, 90}, -1), aa);
            }
        } catch (Throwable ignored) {}
    }
}
