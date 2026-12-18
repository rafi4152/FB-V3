package com.nexus.fbv3;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.TimeZone;

public class ProfileDatabase {
    public static File getDbRoot(Context c) {
        File d = new File(c.getFilesDir(), "fbv3_db");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static String safeSuffix(String profileId) {
        String safe = (profileId == null || profileId.trim().isEmpty()) ? "def" : profileId.replaceAll("[^a-zA-Z0-9_]", "_");
        return "prof_" + (safe.length() > 36 ? safe.substring(0, 36) : safe);
    }

    public static String bdTime() {
        SimpleDateFormat s = new SimpleDateFormat("hh:mm a, dd MMM", Locale.US);
        s.setTimeZone(TimeZone.getTimeZone("Asia/Dhaka"));
        return s.format(new Date());
    }

    public static synchronized JSONArray loadArray(File f) {
        try {
            if (!f.exists()) return new JSONArray();
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l);
            br.close(); return new JSONArray(sb.toString());
        } catch (Exception e) { return new JSONArray(); }
    }

    public static synchronized void saveArray(File f, JSONArray a) {
        try {
            File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
            FileOutputStream fos = new FileOutputStream(tmp);
            fos.write(a.toString(2).getBytes("UTF-8")); fos.flush(); fos.close();
            tmp.renameTo(f);
        } catch (Exception ignored) {}
    }

    public static synchronized JSONArray loadProfiles(Context c) { return loadArray(new File(getDbRoot(c), "profiles.json")); }
    public static synchronized void saveProfiles(Context c, JSONArray a) { saveArray(new File(getDbRoot(c), "profiles.json"), a); }
    public static synchronized JSONArray loadTrash(Context c) { return loadArray(new File(getDbRoot(c), "trash.json")); }
    public static synchronized void saveTrash(Context c, JSONArray a) { saveArray(new File(getDbRoot(c), "trash.json"), a); }

    public static synchronized List<String> loadFolders(Context c) {
        List<String> out = new ArrayList<>();
        JSONArray a = loadArray(new File(getDbRoot(c), "folders.json"));
        if (a.length() == 0) {
            out.add("All"); out.add("FB Pages"); out.add("FB Reels"); out.add("Warmup");
            saveFolders(c, out); return out;
        }
        for (int i = 0; i < a.length(); i++) { String s = a.optString(i, "").trim(); if (!s.isEmpty() && !out.contains(s)) out.add(s); }
        if (!out.contains("All")) out.add(0, "All");
        return out;
    }

    public static synchronized void saveFolders(Context c, List<String> list) {
        JSONArray a = new JSONArray(); for (String s : list) if (s != null && !s.trim().isEmpty()) a.put(s.trim());
        saveArray(new File(getDbRoot(c), "folders.json"), a);
    }

    public static JSONArray loadBookmarks(Context c) {
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(c.getAssets().open("fb_bookmarks.json"), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l);
            br.close(); JSONArray a = new JSONObject(sb.toString()).optJSONArray("sites");
            if (a != null) return a;
        } catch (Exception ignored) {}
        return new JSONArray();
    }

    public static JSONObject createProfile(Context c, int serial, String folder) {
        String id = "FB3_" + System.currentTimeMillis() + "_" + serial + "_" + new Random().nextInt(9999);
        JSONObject fp = SecurityTemplateEngine.buildIdentity(id, ConfigStore.getDefaultSecurityMode(c));
        JSONObject p = new JSONObject();
        try {
            p.put("id", id); p.put("serial", serial);
            p.put("name", "FB-V3 #" + serial);
            p.put("folder", (folder == null || folder.isEmpty() || "All".equals(folder)) ? "FB Pages" : folder);
            p.put("fb_uid", ""); p.put("fb_username", ""); p.put("fb_pass", ""); p.put("fb_2fa", "");
            p.put("fb_email", ""); p.put("fb_email_pass", ""); p.put("fb_email_note", ""); p.put("fb_cookie", "");
            p.put("open_tabs", new JSONArray()); p.put("active_tab_idx", 0);
            p.put("proxy_type", "None"); p.put("fb_proxy", ""); p.put("proxy_user", ""); p.put("proxy_pass", "");
            p.put("fb_status", "READY"); p.put("desktop_mode", ConfigStore.isDesktopDefault(c));
            p.put("start_url", ConfigStore.getDefaultStartUrl(c));
            p.put("sec_mode", fp.optString("sec_mode", SecurityTemplateEngine.MODE_REAL));
            p.put("fp_code", fp.optString("fp_code")); p.put("fp_seed", fp.optInt("fp_seed", 17));
            p.put("fp_model", fp.optString("fp_model", "SM-S928B")); p.put("fp_android", fp.optString("fp_android", "14"));
            p.put("fp_cpu", fp.optInt("fp_cpu", 8)); p.put("fp_ram", fp.optInt("fp_ram", 8));
            p.put("fp_webgl_vendor", fp.optString("fp_webgl_vendor")); p.put("fp_webgl_renderer", fp.optString("fp_webgl_renderer"));
            p.put("custom_ua", ""); p.put("note", ""); p.put("created_at", bdTime());
        } catch (Exception ignored) {}
        return p;
    }

    public static int nextSerial(JSONArray p, JSONArray t) {
        int max = 0;
        for (int i = 0; i < p.length(); i++) max = Math.max(max, p.optJSONObject(i).optInt("serial", 0));
        for (int i = 0; i < t.length(); i++) max = Math.max(max, t.optJSONObject(i).optInt("serial", 0));
        return max + 1;
    }

    public static synchronized JSONObject getProfileById(Context c, String id) {
        if (id == null || id.isEmpty()) return null;
        JSONArray a = loadProfiles(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) return o;
        }
        return null;
    }

    public static synchronized void updateProfile(Context c, String id, JSONObject fields) {
        if (id == null || id.isEmpty() || fields == null) return;
        try {
            JSONArray a = loadProfiles(c);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                if (id.equals(o.optString("id"))) {
                    Iterator<String> it = fields.keys();
                    while (it.hasNext()) { String k = it.next(); o.put(k, fields.get(k)); }
                    a.put(i, o); saveProfiles(c, a); return;
                }
            }
        } catch (Exception ignored) {}
    }

    public static synchronized int bulkImportText(Context c, String raw, String defaultFolder) {
        if (raw == null || raw.trim().isEmpty()) return 0;
        JSONArray profs = loadProfiles(c); JSONArray trash = loadTrash(c);
        int ser = nextSerial(profs, trash); int added = 0; String t = raw.trim();
        try {
            if (t.startsWith("[")) {
                JSONArray arr = new JSONArray(t);
                if (arr.length() > 0 && arr.optJSONObject(0) != null && arr.optJSONObject(0).has("name") && arr.optJSONObject(0).has("value")) {
                    JSONObject p = createProfile(c, ser++, defaultFolder);
                    CredentialParser.apply(p, CredentialParser.parseLine(t));
                    profs.put(p); added++;
                } else {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject item = arr.optJSONObject(i); if (item == null) continue;
                        JSONObject p = createProfile(c, ser++, defaultFolder);
                        for (String k : new String[]{"name","folder","fb_uid","fb_username","fb_pass","fb_2fa","fb_email","fb_email_pass","fb_email_note","fb_cookie","fb_proxy","proxy_type","proxy_user","proxy_pass","start_url","sec_mode","note"}) {
                            if (!item.optString(k).isEmpty()) p.put(k, item.optString(k));
                        }
                        profs.put(p); added++;
                    }
                }
            } else {
                for (String ln : t.split("\\r?\\n")) {
                    ln = ln.trim(); if (ln.isEmpty() || ln.startsWith("#")) continue;
                    CredentialParser.Parsed ps = CredentialParser.parseLine(ln);
                    if (ps.uid.isEmpty() && ps.cookie.isEmpty() && ps.name.isEmpty()) continue;
                    JSONObject p = createProfile(c, ser++, defaultFolder);
                    CredentialParser.apply(p, ps);
                    profs.put(p); added++;
                }
            }
            if (added > 0) saveProfiles(c, profs);
        } catch (Exception ignored) {}
        return added;
    }

    public static int importFromFileUri(Context c, Uri uri, String folder) {
        try {
            InputStream is = c.getContentResolver().openInputStream(uri); if (is == null) return 0;
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l).append("\n");
            br.close(); return bulkImportText(c, sb.toString(), folder);
        } catch (Exception e) { return 0; }
    }

    public static synchronized int bulkApply(Context c, Set<String> ids, JSONObject fields, String renamePrefix) {
        if (ids == null || ids.isEmpty()) return 0;
        JSONArray a = loadProfiles(c); int cnt = 0;
        try {
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i); if (o == null || !ids.contains(o.optString("id"))) continue;
                cnt++;
                if (fields != null) { Iterator<String> it = fields.keys(); while (it.hasNext()) { String k = it.next(); o.put(k, fields.get(k)); } }
                if (renamePrefix != null && !renamePrefix.trim().isEmpty()) o.put("name", renamePrefix.trim() + " #" + cnt);
                a.put(i, o);
            }
            if (cnt > 0) saveProfiles(c, a);
        } catch (Exception ignored) {}
        return cnt;
    }

    public static synchronized String organizeFolder(Context c, String folder, String mode) {
        JSONArray all = loadProfiles(c); JSONArray trash = loadTrash(c);
        List<JSONObject> scoped = new ArrayList<>(), rest = new ArrayList<>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject o = all.optJSONObject(i); if (o == null) continue;
            if ("All".equals(folder) || folder.equals(o.optString("folder"))) scoped.add(o); else rest.add(o);
        }
        int moved = 0;
        try {
            if ("SORT_LIVE".equals(mode)) Collections.sort(scoped, (a, b) -> rank(a.optString("fb_status")) - rank(b.optString("fb_status")));
            else if ("SORT_AZ".equals(mode)) Collections.sort(scoped, (a, b) -> a.optString("name", "").compareToIgnoreCase(b.optString("name", "")));
            else if ("SORT_RECENT".equals(mode)) Collections.sort(scoped, (a, b) -> Integer.compare(b.optInt("run_count", 0), a.optInt("run_count", 0)));
            else if ("TRASH_DEAD".equals(mode)) {
                List<JSONObject> alive = new ArrayList<>();
                for (JSONObject o : scoped) { if ("SUSPENDED".equals(o.optString("fb_status"))) { trash.put(o); moved++; } else alive.add(o); }
                scoped = alive; saveTrash(c, trash);
            }
            for (int i = 0; i < scoped.size(); i++) scoped.get(i).put("serial", i + 1);
        } catch (Exception ignored) {}
        JSONArray merged = new JSONArray();
        for (JSONObject o : rest) merged.put(o);
        for (JSONObject o : scoped) merged.put(o);
        saveProfiles(c, merged);
        return moved > 0 ? ("Moved " + moved + " suspended to Trash") : ("Organized " + scoped.size() + " profiles");
    }

    public static synchronized boolean moveProfileOrder(Context c, String folder, String pid, int delta) {
        if (pid == null || pid.isEmpty()) return false;
        JSONArray all = loadProfiles(c);
        List<JSONObject> scoped = new ArrayList<>(), rest = new ArrayList<>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject o = all.optJSONObject(i); if (o == null) continue;
            if ("All".equals(folder) || folder.equals(o.optString("folder"))) scoped.add(o); else rest.add(o);
        }
        int idx = -1;
        for (int i = 0; i < scoped.size(); i++) if (pid.equals(scoped.get(i).optString("id"))) { idx = i; break; }
        if (idx < 0) return false;
        int dst = (delta <= -99) ? 0 : Math.max(0, Math.min(scoped.size() - 1, idx + delta));
        if (dst == idx) return false;
        JSONObject item = scoped.remove(idx);
        scoped.add(dst, item);
        try { for (int i = 0; i < scoped.size(); i++) scoped.get(i).put("serial", i + 1); } catch (Exception ignored) {}
        JSONArray merged = new JSONArray();
        for (JSONObject o : rest) merged.put(o);
        for (JSONObject o : scoped) merged.put(o);
        saveProfiles(c, merged);
        return true;
    }

    private static int rank(String st) { return "LIVE".equals(st) ? 0 : ("SUSPENDED".equals(st) ? 2 : 1); }

    public static void deleteChromiumProfileDir(Context c, String pid) {
        try {
            File dataDir = c.getFilesDir().getParentFile();
            if (dataDir != null) deleteRec(new File(dataDir, "app_webview_" + safeSuffix(pid)));
        } catch (Throwable ignored) {}
    }
    private static void deleteRec(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) { File[] ch = f.listFiles(); if (ch != null) for (File x : ch) deleteRec(x); }
        f.delete();
    }

    public static String exportText(List<JSONObject> list, String fmt) {
        if ("JSON".equals(fmt)) {
            JSONArray a = new JSONArray(); for (JSONObject o : list) a.put(o);
            try { return a.toString(2); } catch (Exception e) { return a.toString(); }
        }
        StringBuilder sb = new StringBuilder();
        for (JSONObject o : list) {
            if ("COOKIE".equals(fmt)) { String ck = o.optString("fb_cookie"); if (!ck.isEmpty()) sb.append(ck).append("\n"); }
            else sb.append(o.optString("fb_uid")).append("|").append(o.optString("fb_pass")).append("|").append(o.optString("fb_2fa")).append("|").append(o.optString("fb_email")).append("|").append(o.optString("fb_email_pass")).append("|").append(o.optString("fb_cookie")).append("|").append(o.optString("fb_proxy")).append("\n");
        }
        return sb.toString().trim();
    }

    public static File exportCsvSheet(Context c, List<JSONObject> list) throws Exception {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FB_V3/Sheets");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, "FB_V3_Sheet_" + System.currentTimeMillis() + ".csv");
        StringBuilder sb = new StringBuilder("Name,Folder,Status,UID,Username,Pass,2FA,Email,EmailPass,EmailNote,Cookie,Proxy,Note\n");
        for (JSONObject o : list) {
            sb.append(q(o.optString("name"))).append(",").append(q(o.optString("folder"))).append(",").append(q(o.optString("fb_status"))).append(",")
              .append(q(o.optString("fb_uid"))).append(",").append(q(o.optString("fb_username"))).append(",").append(q(o.optString("fb_pass"))).append(",").append(q(o.optString("fb_2fa"))).append(",")
              .append(q(o.optString("fb_email"))).append(",").append(q(o.optString("fb_email_pass"))).append(",").append(q(o.optString("fb_email_note"))).append(",")
              .append(q(o.optString("fb_cookie"))).append(",").append(q(o.optString("fb_proxy"))).append(",").append(q(o.optString("note"))).append("\n");
        }
        FileOutputStream fos = new FileOutputStream(out); fos.write(sb.toString().getBytes("UTF-8")); fos.flush(); fos.close();
        return out;
    }
    private static String q(String s) { return s == null ? "\"\"" : "\"" + s.replace("\"", "\"\"").replace("\n", " ") + "\""; }
}
