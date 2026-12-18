package com.nexus.fbv3;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.Environment;
import android.webkit.WebView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;

public class BugReportEngine {
    public static String buildFullReport(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== FB V3.2 PRO DIAGNOSTIC & BUG REPORT ===\n");
        sb.append("Time (BD): ").append(ProfileDatabase.bdTime()).append("\n");
        sb.append("Device: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append(" (Android ").append(Build.VERSION.RELEASE).append(" / SDK ").append(Build.VERSION.SDK_INT).append(")\n");
        try {
            PackageInfo wvPkg = WebView.getCurrentWebViewPackage();
            if (wvPkg != null) sb.append("System WebView: ").append(wvPkg.packageName).append(" v").append(wvPkg.versionName).append("\n");
        } catch (Throwable ignored) {}
        sb.append("Profiles: ").append(ProfileDatabase.loadProfiles(c).length()).append(" | Active Slots: ").append(SlotManager.count(c)).append("/10\n");
        sb.append("Cache Size: ").append(BackupZipEngine.computeWebViewCacheMb(c)).append(" MB | Theme: ").append(ThemeStudio.active(c).name).append("\n");
        sb.append("VPN Active: ").append(FbLiveChecker.isVpnActive(c)).append(" | Default Sec: ").append(ConfigStore.getDefaultSecurityMode(c)).append("\n\n");

        File cf = new File(ProfileDatabase.getDbRoot(c), "crash_log.txt");
        if (!cf.exists() || cf.length() == 0) {
            sb.append("--- CRASH LOG ---\n✅ No crashes recorded! App is clean.\n");
        } else {
            sb.append("--- RECENT CRASH LOG ---\n");
            try {
                BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(cf), "UTF-8"));
                StringBuilder cSb = new StringBuilder(); String l;
                while ((l = br.readLine()) != null) cSb.append(l).append("\n");
                br.close();
                String raw = cSb.toString();
                sb.append(raw.length() > 4000 ? raw.substring(raw.length() - 4000) : raw);
            } catch (Exception e) { sb.append("Read err: ").append(e.getMessage()); }
        }
        return sb.toString();
    }

    public static void showBugCenter(final Context ctx) {
        final String rep = buildFullReport(ctx);
        new AlertDialog.Builder(ctx)
            .setTitle("🐞 Bug & Crash Report Center")
            .setMessage(rep.length() > 2600 ? rep.substring(0, 2600) + "\n...(Copy/Save for full log)" : rep)
            .setPositiveButton("📋 Copy Report", (d, w) -> {
                ((ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("FB V3 Bug Report", rep));
                Toast.makeText(ctx, "📋 Full Bug Report Copied ✓", Toast.LENGTH_LONG).show();
            })
            .setNeutralButton("💾 Save .txt", (d, w) -> {
                try {
                    File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FB_V3/BugReports");
                    if (!dir.exists()) dir.mkdirs();
                    File out = new File(dir, "FBV3_BugReport_" + System.currentTimeMillis() + ".txt");
                    FileOutputStream fos = new FileOutputStream(out); fos.write(rep.getBytes("UTF-8")); fos.close();
                    Toast.makeText(ctx, "✅ Saved: Download/FB_V3_BugReports/" + out.getName(), Toast.LENGTH_LONG).show();
                } catch (Exception e) { Toast.makeText(ctx, "❌ " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
            })
            .setNegativeButton("🧹 Clear Logs", (d, w) -> {
                new File(ProfileDatabase.getDbRoot(ctx), "crash_log.txt").delete();
                Toast.makeText(ctx, "🧹 Crash logs cleared", Toast.LENGTH_SHORT).show();
            }).show();
    }
}
