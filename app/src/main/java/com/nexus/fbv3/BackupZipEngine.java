package com.nexus.fbv3;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class BackupZipEngine {
    public static File exportFullSessionZip(Context c) throws Exception {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FB_V3/Backups");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, "FB_V3_FullSession_" + System.currentTimeMillis() + ".zip");
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(out));
        zipDir(ProfileDatabase.getDbRoot(c), "files/fbv3_db", zos);
        File appRoot = c.getFilesDir().getParentFile();
        if (appRoot != null && appRoot.listFiles() != null) {
            for (File k : appRoot.listFiles()) {
                if (k.isDirectory() && k.getName().startsWith("app_webview_prof_")) zipDir(k, k.getName(), zos);
            }
        }
        zos.flush(); zos.close();
        return out;
    }

    // Export ONLY Selected Profiles + Their Own Physical Cookie/Session Folders!
    public static File exportSelectedProfilesZip(Context c, List<JSONObject> selected) throws Exception {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FB_V3/Backups");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, "FB_V3_Selected_" + selected.size() + "Profs_" + System.currentTimeMillis() + ".zip");
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(out));
        JSONArray arr = new JSONArray();
        File appRoot = c.getFilesDir().getParentFile();
        for (JSONObject p : selected) {
            arr.put(p);
            if (appRoot != null) {
                File pDir = new File(appRoot, "app_webview_" + ProfileDatabase.safeSuffix(p.optString("id")));
                if (pDir.exists() && pDir.isDirectory()) zipDir(pDir, pDir.getName(), zos);
            }
        }
        zos.putNextEntry(new ZipEntry("selected_profiles.json"));
        zos.write(arr.toString(2).getBytes("UTF-8"));
        zos.closeEntry();
        zos.flush(); zos.close();
        return out;
    }

    private static void zipDir(File dir, String pfx, ZipOutputStream zos) throws Exception {
        File[] files = dir.listFiles(); if (files == null) return;
        byte[] buf = new byte[16384];
        for (File f : files) {
            String nm = f.getName();
            if (nm.endsWith(".tmp") || nm.equals("Cache") || nm.equals("Code Cache") || nm.equals("GPUCache") || nm.equals("Service Worker") || nm.contains("lock")) continue;
            String en = pfx + "/" + nm;
            if (f.isDirectory()) zipDir(f, en, zos);
            else {
                try {
                    zos.putNextEntry(new ZipEntry(en));
                    FileInputStream fis = new FileInputStream(f); int n;
                    while ((n = fis.read(buf)) > 0) zos.write(buf, 0, n);
                    fis.close(); zos.closeEntry();
                } catch (Exception ignored) {}
            }
        }
    }

    public static int restoreZip(Context c, Uri uri) throws Exception {
        File appRoot = c.getFilesDir().getParentFile(); if (appRoot == null) return 0;
        InputStream is = c.getContentResolver().openInputStream(uri); if (is == null) return 0;
        ZipInputStream zis = new ZipInputStream(new BufferedInputStream(is));
        ZipEntry ze; int cnt = 0; byte[] buf = new byte[16384];
        String canon = appRoot.getCanonicalPath();
        while ((ze = zis.getNextEntry()) != null) {
            String nm = ze.getName(); if (nm == null || nm.contains("..")) continue;
            if ("selected_profiles.json".equals(nm)) {
                // Smart-merge selected profiles without wiping existing ones!
                StringBuilder sb = new StringBuilder();
                int n; while ((n = zis.read(buf)) > 0) sb.append(new String(buf, 0, n, "UTF-8"));
                JSONArray incoming = new JSONArray(sb.toString());
                JSONArray cur = ProfileDatabase.loadProfiles(c);
                Set<String> existing = new HashSet<>();
                for (int i = 0; i < cur.length(); i++) existing.add(cur.optJSONObject(i).optString("id"));
                for (int i = 0; i < incoming.length(); i++) {
                    JSONObject item = incoming.optJSONObject(i);
                    if (item != null && !existing.contains(item.optString("id"))) { cur.put(item); cnt++; }
                }
                ProfileDatabase.saveProfiles(c, cur);
                zis.closeEntry(); continue;
            }
            File out = (nm.startsWith("files/") || nm.startsWith("app_webview_prof_")) ? new File(appRoot, nm) : new File(ProfileDatabase.getDbRoot(c), nm);
            if (!out.getCanonicalPath().startsWith(canon)) continue;
            if (ze.isDirectory()) out.mkdirs();
            else {
                File p = out.getParentFile(); if (p != null && !p.exists()) p.mkdirs();
                FileOutputStream fos = new FileOutputStream(out); int n;
                while ((n = zis.read(buf)) > 0) fos.write(buf, 0, n);
                fos.flush(); fos.close(); cnt++;
            }
            zis.closeEntry();
        }
        zis.close(); return cnt;
    }

    public static long computeWebViewCacheMb(Context c) {
        long bytes = 0;
        File appRoot = c.getFilesDir().getParentFile();
        if (appRoot != null && appRoot.listFiles() != null) {
            for (File k : appRoot.listFiles()) if (k.isDirectory() && k.getName().startsWith("app_webview_")) bytes += dirSize(k);
        }
        return bytes / (1024L * 1024L);
    }

    public static void trimCachesIfNeeded(Context c) {
        if (!ConfigStore.isCacheLimiterOn(c)) return;
        File appRoot = c.getFilesDir().getParentFile();
        if (appRoot == null || appRoot.listFiles() == null) return;
        {
            for (File k : appRoot.listFiles()) {
                if (k.isDirectory() && k.getName().startsWith("app_webview_")) {
                    deleteDir(new File(k, "Default/Cache"));
                    deleteDir(new File(k, "Default/Code Cache"));
                    deleteDir(new File(k, "Default/GPUCache"));
                }
            }
        }
    }

    private static long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (!f.isDirectory()) return f.length();
        long s = 0; File[] ch = f.listFiles(); if (ch != null) for (File x : ch) s += dirSize(x);
        return s;
    }
    private static void deleteDir(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) { File[] ch = f.listFiles(); if (ch != null) for (File x : ch) deleteDir(x); }
        f.delete();
    }
}
