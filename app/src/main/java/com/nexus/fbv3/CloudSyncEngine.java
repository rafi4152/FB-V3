package com.nexus.fbv3;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class CloudSyncEngine {
    private static JSONObject buildPayload(Context c) throws Exception {
        JSONObject p = new JSONObject();
        p.put("updated_at", ProfileDatabase.bdTime());
        p.put("profiles", ProfileDatabase.loadProfiles(c));
        p.put("scripts", ScriptVaultEngine.load(c));
        JSONArray fa = new JSONArray(); for (String f : ProfileDatabase.loadFolders(c)) fa.put(f);
        p.put("folders", fa);
        return p;
    }

    private static int applyPayload(Context c, JSONObject d) {
        if (d == null) return 0;
        JSONArray pr = d.optJSONArray("profiles"); if (pr != null && pr.length() > 0) ProfileDatabase.saveProfiles(c, pr);
        JSONArray sc = d.optJSONArray("scripts"); if (sc != null && sc.length() > 0) ScriptVaultEngine.save(c, sc);
        JSONArray fl = d.optJSONArray("folders");
        if (fl != null && fl.length() > 0) {
            java.util.List<String> list = new java.util.ArrayList<>();
            for (int i = 0; i < fl.length(); i++) list.add(fl.optString(i));
            ProfileDatabase.saveFolders(c, list);
        }
        return pr != null ? pr.length() : 0;
    }

    private static String fbUrl(String base, String sec) {
        String u = base.trim(); while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        if (!u.endsWith(".json")) u += "/fbv3_vault.json";
        if (sec != null && !sec.isEmpty()) u += (u.contains("?") ? "&auth=" : "?auth=") + sec;
        return u;
    }

    public static String firebaseBackup(Context c) {
        String base = ConfigStore.getFbDbUrl(c);
        if (base.isEmpty() || !base.startsWith("http")) return "আগে Firebase DB URL সেট করো!";
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(fbUrl(base, ConfigStore.getFbDbSecret(c))).openConnection();
            conn.setRequestMethod("PUT"); conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setConnectTimeout(10000); conn.setReadTimeout(12000); conn.setDoOutput(true);
            OutputStream os = conn.getOutputStream(); os.write(buildPayload(c).toString().getBytes("UTF-8")); os.flush(); os.close();
            int code = conn.getResponseCode();
            return (code >= 200 && code < 300) ? ("✅ Firebase Backup সফল (" + ProfileDatabase.loadProfiles(c).length() + " প্রোফাইল)") : ("❌ HTTP " + code);
        } catch (Exception e) { return "❌ Firebase Err: " + e.getMessage(); }
    }

    public static String firebaseRestore(Context c) {
        String base = ConfigStore.getFbDbUrl(c);
        if (base.isEmpty() || !base.startsWith("http")) return "আগে Firebase DB URL সেট করো!";
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(fbUrl(base, ConfigStore.getFbDbSecret(c))).openConnection();
            conn.setRequestMethod("GET"); conn.setConnectTimeout(10000); conn.setReadTimeout(12000);
            if (conn.getResponseCode() != 200) return "❌ HTTP " + conn.getResponseCode();
            int n = applyPayload(c, new JSONObject(read(conn.getInputStream())));
            return "✅ Firebase থেকে " + n + " প্রোফাইল রিস্টোর হয়েছে!";
        } catch (Exception e) { return "❌ Restore Err: " + e.getMessage(); }
    }

    public static String supabaseBackup(Context c) {
        String u = ConfigStore.getSupabaseUrl(c), k = ConfigStore.getSupabaseKey(c), tbl = ConfigStore.getSupabaseTable(c);
        if (u.isEmpty() || k.isEmpty()) return "আগে Supabase URL ও Key সেট করো!";
        try {
            String base = u.endsWith("/") ? u.substring(0, u.length() - 1) : u;
            JSONObject row = new JSONObject().put("id", "main_vault").put("data", buildPayload(c));
            HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/" + tbl).openConnection();
            conn.setRequestMethod("POST"); conn.setRequestProperty("apikey", k); conn.setRequestProperty("Authorization", "Bearer " + k);
            conn.setRequestProperty("Content-Type", "application/json"); conn.setRequestProperty("Prefer", "resolution=merge-duplicates");
            conn.setConnectTimeout(10000); conn.setReadTimeout(12000); conn.setDoOutput(true);
            OutputStream os = conn.getOutputStream(); os.write(row.toString().getBytes("UTF-8")); os.flush(); os.close();
            int code = conn.getResponseCode();
            return (code >= 200 && code < 300) ? ("✅ Supabase Backup সফল (" + ProfileDatabase.loadProfiles(c).length() + " প্রোফাইল)") : ("❌ Supabase HTTP " + code);
        } catch (Exception e) { return "❌ Supabase Err: " + e.getMessage(); }
    }

    public static String supabaseRestore(Context c) {
        String u = ConfigStore.getSupabaseUrl(c), k = ConfigStore.getSupabaseKey(c), tbl = ConfigStore.getSupabaseTable(c);
        if (u.isEmpty() || k.isEmpty()) return "আগে Supabase URL ও Key সেট করো!";
        try {
            String base = u.endsWith("/") ? u.substring(0, u.length() - 1) : u;
            HttpURLConnection conn = (HttpURLConnection) new URL(base + "/rest/v1/" + tbl + "?id=eq.main_vault&select=data").openConnection();
            conn.setRequestMethod("GET"); conn.setRequestProperty("apikey", k); conn.setRequestProperty("Authorization", "Bearer " + k);
            conn.setConnectTimeout(10000); conn.setReadTimeout(12000);
            if (conn.getResponseCode() != 200) return "❌ Supabase HTTP " + conn.getResponseCode();
            JSONArray arr = new JSONArray(read(conn.getInputStream()));
            if (arr.length() == 0) return "⚠️ Supabase-এ ব্যাকআপ পাওয়া যায়নি!";
            int n = applyPayload(c, arr.getJSONObject(0).optJSONObject("data"));
            return "✅ Supabase থেকে " + n + " প্রোফাইল রিস্টোর হয়েছে!";
        } catch (Exception e) { return "❌ Restore Err: " + e.getMessage(); }
    }

    private static String read(InputStream is) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
        StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l);
        br.close(); return sb.toString();
    }
}
