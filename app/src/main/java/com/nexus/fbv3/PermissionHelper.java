package com.nexus.fbv3;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;

public class PermissionHelper {
    public static final int REQ_ALL_PERMS = 601;

    public static List<String> getMissingPermissions(Context c) {
        List<String> need = new ArrayList<>();
        if (c == null) return need;
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                need.add(Manifest.permission.POST_NOTIFICATIONS);
            }
            if (ContextCompat.checkSelfPermission(c, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                need.add(Manifest.permission.READ_MEDIA_IMAGES);
            }
            if (ContextCompat.checkSelfPermission(c, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) {
                need.add(Manifest.permission.READ_MEDIA_VIDEO);
            }
        } else {
            if (ContextCompat.checkSelfPermission(c, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                need.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            }
            if (Build.VERSION.SDK_INT <= 29 && ContextCompat.checkSelfPermission(c, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                need.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
        }
        return need;
    }

    public static boolean requestIfMissing(Activity act) {
        if (act == null || act.isFinishing()) return true;
        List<String> need = getMissingPermissions(act);
        if (need.isEmpty()) return true;
        try {
            ActivityCompat.requestPermissions(act, need.toArray(new String[0]), REQ_ALL_PERMS);
        } catch (Throwable ignored) {}
        return false;
    }

    public static void requestNotificationPermission(Activity act) {
        if (act == null || act.isFinishing() || Build.VERSION.SDK_INT < 33) return;
        if (ContextCompat.checkSelfPermission(act, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            try {
                ActivityCompat.requestPermissions(act, new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_ALL_PERMS);
            } catch (Throwable ignored) {}
        }
    }

    public static String summary(Context c) {
        List<String> miss = getMissingPermissions(c);
        if (miss.isEmpty()) return "✅ All Permissions Granted (Notifications + Storage/Media)";
        return "⚠️ Missing " + miss.size() + " permission(s) — Tap to Grant Now";
    }
}
