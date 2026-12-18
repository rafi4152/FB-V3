package com.nexus.fbv3;

import android.content.Context;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.io.BufferedInputStream;


public class ScriptVaultEngine {
    private static File file(Context c) { return new File(ProfileDatabase.getDbRoot(c), "scripts_v3.json"); }

    public static synchronized JSONArray load(Context c) {
        File f = file(c);
        JSONArray a = ProfileDatabase.loadArray(f);
        if (a.length() == 0) {
            try {
                a.put(new JSONObject().put("id", "sc_clean").put("name", "Auto-Hide FB App Install Banners").put("auto", true).put("domain", "facebook.com")
                    .put("code", "document.querySelectorAll('a[href*=\"play.google.com\"],a[href*=\"fb://\"]').forEach(e=>e.style.display='none');"));
                a.put(new JSONObject().put("id", "sc_en").put("name", "Switch FB to English (en_US)").put("auto", false).put("domain", "facebook.com")
                    .put("code", "location.href='https://m.facebook.com/intl/save_locale/?loc=en_US';"));
                a.put(new JSONObject().put("id", "sc_page").put("name", "Create New Facebook Page").put("auto", false).put("domain", "facebook.com")
                    .put("code", "location.href='https://www.facebook.com/pages/creation/';"));
                a.put(new JSONObject().put("id", "sc_biz").put("name", "Open Meta Business Suite").put("auto", false).put("domain", "facebook.com")
                    .put("code", "location.href='https://business.facebook.com/';"));
                save(c, a);
            } catch (Exception ignored) {}
        }
        return a;
    }

    public static synchronized void save(Context c, JSONArray a) { ProfileDatabase.saveArray(file(c), a); }

    public static String buildPersistentJsForUrl(Context c, String url) {
        if (!ConfigStore.isAutoScriptsOn(c)) return "";
        String low = url == null ? "" : url.toLowerCase();
        JSONArray a = load(c);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length(); i++) {
            JSONObject s = a.optJSONObject(i);
            if (s == null || !s.optBoolean("auto", false)) continue;
            String dom = s.optString("domain", "*").trim().toLowerCase();
            if (!dom.isEmpty() && !"*".equals(dom) && !low.contains(dom)) continue;
            String code = s.optString("code", "").trim();
            if (code.startsWith("javascript:")) code = code.substring(11);
            if (!code.isEmpty()) sb.append("try{").append(code).append("}catch(_e){}\n");
        }
        return sb.toString();
    }

    public static int importJsOrZipExtension(Context c, Uri uri, String fallbackName) {
        int added = 0;
        try {
            InputStream is = c.getContentResolver().openInputStream(uri); if (is == null) return 0;
            BufferedInputStream bis = new BufferedInputStream(is);
            bis.mark(4);
            byte[] hdr = new byte[2]; int r = bis.read(hdr); bis.reset();
            JSONArray a = load(c);
            if (r == 2 && hdr[0] == 'P' && hdr[1] == 'K') {
                // ZIP Extension bundle -> extract all .js scripts as Auto-Persist browser scripts!
                ZipInputStream zis = new ZipInputStream(bis); ZipEntry ze; byte[] buf = new byte[8192];
                while ((ze = zis.getNextEntry()) != null) {
                    String nm = ze.getName();
                    if (!ze.isDirectory() && nm != null && nm.toLowerCase().endsWith(".js") && !nm.contains("__MACOSX")) {
                        StringBuilder sb = new StringBuilder(); int n;
                        while ((n = zis.read(buf)) > 0) sb.append(new String(buf, 0, n, "UTF-8"));
                        String code = sb.toString().trim();
                        if (!code.isEmpty()) {
                            String shortNm = nm.contains("/") ? nm.substring(nm.lastIndexOf('/') + 1) : nm;
                            a.put(new JSONObject().put("id", "zip_" + System.currentTimeMillis() + "_" + added).put("name", "[ZIP] " + shortNm).put("domain", "*").put("auto", true).put("code", code));
                            added++;
                        }
                    }
                    zis.closeEntry();
                }
                zis.close();
            } else {
                BufferedReader br = new BufferedReader(new InputStreamReader(bis, "UTF-8"));
                StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l).append("\n");
                br.close();
                String code = sb.toString().trim();
                if (!code.isEmpty()) {
                    a.put(new JSONObject().put("id", "ext_" + System.currentTimeMillis()).put("name", fallbackName).put("domain", "*").put("auto", true).put("code", code));
                    added = 1;
                }
            }
            if (added > 0) save(c, a);
        } catch (Exception ignored) {}
        return added;
    }

    public static boolean importJsFile(Context c, Uri uri, String fallbackName) { return importJsOrZipExtension(c, uri, fallbackName) > 0; }
}
