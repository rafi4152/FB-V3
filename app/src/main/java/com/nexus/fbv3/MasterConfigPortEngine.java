package com.nexus.fbv3;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.widget.EditText;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class MasterConfigPortEngine {
    private static File undoFile(Context c) { return new File(ProfileDatabase.getDbRoot(c), "config_undo_v3.json"); }

    public static JSONObject buildAnnotatedJson(Context c) {
        JSONObject root = new JSONObject();
        try {
            JSONArray rules = new JSONArray();
            rules.put("THIS FILE CONTROLS ALL SETTINGS OF FB V3.5 PRO.");
            rules.put("MANDATORY AI RULE: ALWAYS KEEP _AI_EDITOR_INSTRUCTIONS, _DO_NOT_TOUCH_CRASH_ZONES, _SAFE_TO_EDIT_RANGES, and _KEEP_COMMENTS_FOR_NEXT_AI INTACT!");
            rules.put("ONLY edit values inside 'settings' using exact JSON types (boolean true/false, integer numbers, or #RRGGBB hex).");
            root.put("_AI_EDITOR_INSTRUCTIONS", rules);

            JSONObject cz = new JSONObject();
            cz.put("schema_version", "DO NOT EDIT! Must stay 3.");
            cz.put("app_package", "DO NOT EDIT! Must stay com.nexus.fbv3.");
            cz.put("sec_default_mode", "ONLY 'GOLOGIN_SMART', 'REAL_NATIVE', or 'STRICT_PC'.");
            cz.put("custom_accent_hex", "MUST be '' (auto) or '#RRGGBB'.");
            cz.put("default_start_url", "MUST start with https:// or http://.");
            root.put("_DO_NOT_TOUCH_CRASH_ZONES", cz);

            JSONObject sr = new JSONObject();
            sr.put("theme_idx", "int 0..19 (20 Chocolate, Plush, Telegram, GoLogin & Via themes)");
            sr.put("font_idx", "int 0..15 (16 Static Offline Fonts)");
            sr.put("sec_default_mode", "'GOLOGIN_SMART' | 'REAL_NATIVE' | 'STRICT_PC'");
            sr.put("auto_uid_check_on", "boolean");
            sr.put("auto_uid_check_sec", "int 5..120");
            sr.put("v34_force_anim", "boolean (forces 90FPS spring animations even when OS animations are OFF)");
            sr.put("v34_sound_on", "boolean (click & cat meow sound)");
            sr.put("v34_moti_dur_sec", "int 5..120 (default 30s)");
            sr.put("v34_moti_notif", "boolean (Android system notification)");
            sr.put("v34_dbl_exit", "boolean (double-tap back/home + 2-step delete guard)");
            sr.put("v34_hash_noise", "boolean (per-profile unique canvas/audio hash)");
            sr.put("v34_via_order", "'0,1,2' | '1,0,2' | '2,1,0'");
            sr.put("rim_light_mode", "int 0..4 (0=OFF, 1=Sky, 2=Mint, 3=Gold, 4=DJ Rainbow)");
            root.put("_SAFE_TO_EDIT_RANGES", sr);

            root.put("_KEEP_COMMENTS_FOR_NEXT_AI", "Preserve all _* keys verbatim so future AI edits remain 100% crash-safe.");
            root.put("schema_version", 3);
            root.put("app_package", "com.nexus.fbv3");

            JSONObject s = new JSONObject();
            s.put("theme_idx", ConfigStore.getThemeIndex(c));
            s.put("font_idx", ConfigStore.getFontIndex(c));
            s.put("custom_accent_hex", ConfigStore.getCustomAccentHex(c));
            s.put("sec_default_mode", ConfigStore.getDefaultSecurityMode(c));
            s.put("auto_uid_check_on", ConfigStore.isAutoLiveCheckerOn(c));
            s.put("auto_uid_check_sec", ConfigStore.getAutoLiveCheckSec(c));
            s.put("guard_block_sim_ip", ConfigStore.isBlockRealSimIp(c));
            s.put("proxy_use_global", ConfigStore.isUseGlobalProxy(c));
            s.put("proxy_global_str", ConfigStore.getGlobalProxy(c));
            s.put("default_start_url", ConfigStore.getDefaultStartUrl(c));
            s.put("desktop_default", ConfigStore.isDesktopDefault(c));
            s.put("media_load_on", ConfigStore.isMediaLoadOn(c));
            s.put("adblock_on", ConfigStore.isAdBlockOn(c));
            s.put("night_mode_on", ConfigStore.isNightModeOn(c));
            s.put("js_on", ConfigStore.isJsOn(c));
            s.put("no_history_on", ConfigStore.isNoHistoryOn(c));
            s.put("fullscreen_on", ConfigStore.isFullscreenOn(c));
            s.put("auto_scripts_on", ConfigStore.isAutoScriptsOn(c));
            s.put("cache_limiter_on", ConfigStore.isCacheLimiterOn(c));
            s.put("ribbon_default_open", ConfigStore.isRibbonDefaultOpen(c));
            s.put("search_engine_idx", ConfigStore.getSearchEngineIdx(c));
            s.put("eq_zoom", ConfigStore.getZoomEq(c));
            s.put("eq_font_scale", ConfigStore.getFontScaleEq(c));
            s.put("eq_radius", ConfigStore.getRadiusEq(c));
            s.put("rim_light_mode", ConfigStore.getRimLightMode(c));
            s.put("cat_orb_on", ConfigStore.isCatOrbOn(c));
            s.put("moti_banner_on", ConfigStore.isMotiBannerOn(c));
            s.put("moti_interval_mins", ConfigStore.getMotiIntervalMins(c));
            s.put("moti_no_repeat", ConfigStore.isMotiNoRepeatOn(c));
            s.put("v34_moti_dur_sec", ConfigStore.getMotiDurationSec(c));
            s.put("v34_moti_notif", ConfigStore.isMotiNotifOn(c));
            s.put("v34_force_anim", ConfigStore.isForceAnimOn(c));
            s.put("v34_sound_on", ConfigStore.isSoundOn(c));
            s.put("v34_dbl_exit", ConfigStore.isDoubleTapExitOn(c));
            s.put("v34_hash_noise", ConfigStore.isHashNoiseOn(c));
            s.put("v34_via_order", ConfigStore.getViaMenuOrder(c));
            s.put("v34_via_cols", ConfigStore.getViaGridCols(c));
            s.put("v34_via_rows", ConfigStore.getViaGridRows(c));
            s.put("v34_via_tools_order", ConfigStore.getViaToolsOrder(c));
            s.put("v34_via_hidden_tools", ConfigStore.getViaHiddenTools(c));
            s.put("hd_backdrop_on", ConfigStore.isHdBackdropOn(c));
            s.put("multi_color_cards_on", ConfigStore.isMultiColorCardsOn(c));
            s.put("new_tab_blank", ConfigStore.isNewTabBlank(c));
            s.put("haptic_on", ConfigStore.isHapticOn(c));
            s.put("dimmer_alpha", (double) ConfigStore.getDimmerAlpha(c));
            root.put("settings", s);
        } catch (Exception ignored) {}
        return root;
    }

    public static File exportToDownloads(Context c) throws Exception {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FB_V3/Config");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, "FB_V3_Master_Config.json");
        FileOutputStream fos = new FileOutputStream(out);
        fos.write(buildAnnotatedJson(c).toString(2).getBytes("UTF-8")); fos.flush(); fos.close();
        return out;
    }

    public static String importJson(Context c, String raw) {
        try {
            String noBlk = (raw == null ? "" : raw).replaceAll("/\\*[\\s\\S]*?\\*/", "");
            StringBuilder clean = new StringBuilder();
            for (String ln : noBlk.split("\\r?\\n")) { String t = ln.trim(); if (!t.startsWith("//") && !t.startsWith("#")) clean.append(ln).append("\n"); }
            JSONObject root = new JSONObject(clean.toString().trim());
            JSONObject s = root.has("settings") ? root.optJSONObject("settings") : root;
            if (s == null) return "❌ Invalid settings JSON";

            try { FileOutputStream fos = new FileOutputStream(undoFile(c)); fos.write(ConfigStore.dumpRawJson(c).getBytes("UTF-8")); fos.close(); } catch (Exception ignored) {}

            int ok = 0;
            if (s.has("theme_idx")) { ConfigStore.setThemeIndex(c, s.optInt("theme_idx", 0)); ok++; }
            if (s.has("font_idx")) { ConfigStore.setFontIndex(c, s.optInt("font_idx", 0)); ok++; }
            if (s.has("custom_accent_hex")) { String h = s.optString("custom_accent_hex", "").trim(); if (h.isEmpty() || h.matches("^#[0-9A-Fa-f]{6}$")) { ConfigStore.setCustomAccentHex(c, h); ok++; } }
            if (s.has("sec_default_mode")) { ConfigStore.setDefaultSecurityMode(c, SecurityTemplateEngine.normalizeMode(s.optString("sec_default_mode", "GOLOGIN_SMART"))); ok++; }
            if (s.has("auto_uid_check_on")) { ConfigStore.setAutoLiveCheckerOn(c, s.optBoolean("auto_uid_check_on", true)); ok++; }
            if (s.has("auto_uid_check_sec")) { ConfigStore.setAutoLiveCheckSec(c, s.optInt("auto_uid_check_sec", 5)); ok++; }
            if (s.has("guard_block_sim_ip")) { ConfigStore.setBlockRealSimIp(c, s.optBoolean("guard_block_sim_ip", false)); ok++; }
            if (s.has("proxy_use_global")) { ConfigStore.setUseGlobalProxy(c, s.optBoolean("proxy_use_global", false)); ok++; }
            if (s.has("proxy_global_str")) { ConfigStore.setGlobalProxy(c, s.optString("proxy_global_str", "")); ok++; }
            if (s.has("default_start_url")) { String u = s.optString("default_start_url", "").trim(); if (u.startsWith("http")) { ConfigStore.setDefaultStartUrl(c, u); ok++; } }
            if (s.has("desktop_default")) { ConfigStore.setDesktopDefault(c, s.optBoolean("desktop_default", false)); ok++; }
            if (s.has("media_load_on")) { ConfigStore.setMediaLoadOn(c, s.optBoolean("media_load_on", true)); ok++; }
            if (s.has("adblock_on")) { ConfigStore.setAdBlockOn(c, s.optBoolean("adblock_on", true)); ok++; }
            if (s.has("night_mode_on")) { ConfigStore.setNightModeOn(c, s.optBoolean("night_mode_on", false)); ok++; }
            if (s.has("js_on")) { ConfigStore.setJsOn(c, s.optBoolean("js_on", true)); ok++; }
            if (s.has("no_history_on")) { ConfigStore.setNoHistoryOn(c, s.optBoolean("no_history_on", false)); ok++; }
            if (s.has("fullscreen_on")) { ConfigStore.setFullscreenOn(c, s.optBoolean("fullscreen_on", false)); ok++; }
            if (s.has("auto_scripts_on")) { ConfigStore.setAutoScriptsOn(c, s.optBoolean("auto_scripts_on", true)); ok++; }
            if (s.has("cache_limiter_on")) { ConfigStore.setCacheLimiterOn(c, s.optBoolean("cache_limiter_on", true)); ok++; }
            if (s.has("ribbon_default_open")) { ConfigStore.setRibbonDefaultOpen(c, s.optBoolean("ribbon_default_open", false)); ok++; }
            if (s.has("search_engine_idx")) { ConfigStore.setSearchEngineIdx(c, s.optInt("search_engine_idx", 0)); ok++; }
            if (s.has("eq_zoom")) { ConfigStore.setZoomEq(c, s.optInt("eq_zoom", 50)); ok++; }
            if (s.has("eq_font_scale")) { ConfigStore.setFontScaleEq(c, s.optInt("eq_font_scale", 50)); ok++; }
            if (s.has("eq_radius")) { ConfigStore.setRadiusEq(c, s.optInt("eq_radius", 50)); ok++; }
            if (s.has("rim_light_mode")) { ConfigStore.setRimLightMode(c, s.optInt("rim_light_mode", 1)); ok++; }
            if (s.has("cat_orb_on")) { ConfigStore.setCatOrbOn(c, s.optBoolean("cat_orb_on", true)); ok++; }
            if (s.has("moti_banner_on")) { ConfigStore.setMotiBannerOn(c, s.optBoolean("moti_banner_on", true)); ok++; }
            if (s.has("moti_interval_mins")) { ConfigStore.setMotiIntervalMins(c, s.optInt("moti_interval_mins", 10)); ok++; }
            if (s.has("moti_no_repeat")) { ConfigStore.setMotiNoRepeatOn(c, s.optBoolean("moti_no_repeat", true)); ok++; }
            if (s.has("v34_moti_dur_sec")) { ConfigStore.setMotiDurationSec(c, s.optInt("v34_moti_dur_sec", 30)); ok++; }
            if (s.has("v34_moti_notif")) { ConfigStore.setMotiNotifOn(c, s.optBoolean("v34_moti_notif", true)); ok++; }
            if (s.has("v34_force_anim")) { ConfigStore.setForceAnimOn(c, s.optBoolean("v34_force_anim", true)); ok++; }
            if (s.has("v34_sound_on")) { ConfigStore.setSoundOn(c, s.optBoolean("v34_sound_on", true)); ok++; }
            if (s.has("v34_dbl_exit")) { ConfigStore.setDoubleTapExitOn(c, s.optBoolean("v34_dbl_exit", true)); ok++; }
            if (s.has("v34_hash_noise")) { ConfigStore.setHashNoiseOn(c, s.optBoolean("v34_hash_noise", true)); ok++; }
            if (s.has("v34_via_order")) { ConfigStore.setViaMenuOrder(c, s.optString("v34_via_order", "0,1,2")); ok++; }
            if (s.has("v34_via_cols")) { ConfigStore.setViaGridCols(c, s.optInt("v34_via_cols", 4)); ok++; }
            if (s.has("v34_via_rows")) { ConfigStore.setViaGridRows(c, s.optInt("v34_via_rows", 5)); ok++; }
            if (s.has("v34_via_tools_order")) { ConfigStore.setViaToolsOrder(c, s.optString("v34_via_tools_order", "")); ok++; }
            if (s.has("v34_via_hidden_tools")) { ConfigStore.setViaHiddenTools(c, s.optString("v34_via_hidden_tools", "")); ok++; }
            if (s.has("hd_backdrop_on")) { ConfigStore.setHdBackdropOn(c, s.optBoolean("hd_backdrop_on", true)); ok++; }
            if (s.has("multi_color_cards_on")) { ConfigStore.setMultiColorCardsOn(c, s.optBoolean("multi_color_cards_on", true)); ok++; }
            if (s.has("new_tab_blank")) { ConfigStore.setNewTabBlank(c, s.optBoolean("new_tab_blank", true)); ok++; }
            if (s.has("haptic_on")) { ConfigStore.setHapticOn(c, s.optBoolean("haptic_on", true)); ok++; }
            if (s.has("dimmer_alpha")) { ConfigStore.setDimmerAlpha(c, (float) s.optDouble("dimmer_alpha", 0.0)); ok++; }
            return "✅ Master Config ইমপোর্ট সফল (" + ok + " settings applied • Undo রেডি!)";
        } catch (Exception e) { return "❌ JSON এরর (অ্যাপ ক্র্যাশ করেনি!): " + e.getMessage(); }
    }

    public static String importUri(Context c, Uri uri) {
        try {
            InputStream is = c.getContentResolver().openInputStream(uri); if (is == null) return "❌ ফাইল পড়া যায়নি";
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l).append("\n");
            br.close(); return importJson(c, sb.toString());
        } catch (Exception e) { return "❌ " + e.getMessage(); }
    }

    public static String undo(Context c) {
        try {
            File f = undoFile(c); if (!f.exists()) return "⚠️ আগের কোনো Undo ব্যাকআপ নেই!";
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l).append("\n");
            br.close(); return ConfigStore.saveRawJson(c, sb.toString()) ? "↩️ আগের সেটিংসে ফেরত যাওয়া হয়েছে!" : "❌ Undo ব্যর্থ";
        } catch (Exception e) { return "❌ " + e.getMessage(); }
    }

    public static void showSheet(final Context ctx, final Runnable pickFile, final Runnable onRefresh) {
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        items.add(new GlassSheetHelper.Item("Export AI-Editable Master Config (.json)", "Download/FB_V3/Config/FB_V3_Master_Config.json", "EXPORT", () -> {
            try { File f = exportToDownloads(ctx); Toast.makeText(ctx, "✅ " + f.getName(), Toast.LENGTH_LONG).show(); }
            catch (Exception e) { Toast.makeText(ctx, "❌ " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
        }));
        items.add(new GlassSheetHelper.Item("Copy Master Config JSON for AI", "সরাসরি AI-তে পেস্ট করে ১ ধাক্কায় সব সেটিং এডিট করো", "COPY", () -> {
            try { ((ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("FB V3 Config", buildAnnotatedJson(ctx).toString(2))); Toast.makeText(ctx, "📋 কপি হয়েছে ✓", Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
        }));
        if (pickFile != null) items.add(new GlassSheetHelper.Item("Import Edited .json File", "ফোন থেকে এডিট করা Master Config ফাইল লোড করো", "FILE", pickFile));
        items.add(new GlassSheetHelper.Item("Paste Edited JSON Directly", "AI-র এডিট করা JSON সরাসরি পেস্ট করে অ্যাপ্লাই করো", "PASTE", () -> {
            final EditText et = new EditText(ctx); et.setHint("Paste Master Config JSON..."); et.setMinLines(6);
            new AlertDialog.Builder(ctx).setTitle("Paste Master Config").setView(et).setPositiveButton("Apply", (d, w) -> {
                Toast.makeText(ctx, importJson(ctx, et.getText().toString()), Toast.LENGTH_LONG).show();
                if (onRefresh != null) onRefresh.run();
            }).setNegativeButton("Cancel", null).show();
        }));
        items.add(new GlassSheetHelper.Item("Undo Last Config Import", "AI এডিটে ভুল হলে ১ ক্লিকে আগের সেটিংসে ফেরো", "UNDO", () -> {
            Toast.makeText(ctx, undo(ctx), Toast.LENGTH_LONG).show();
            if (onRefresh != null) onRefresh.run();
        }));
        items.add(new GlassSheetHelper.Item("Reset Factory Defaults", "প্রোফাইল ও ক্লাউড রেখে সব সেটিং ডিফল্ট করো", "RESET", () -> {
            ConfigStore.resetFactoryDefaults(ctx);
            Toast.makeText(ctx, "↺ Factory Defaults Restored ✓", Toast.LENGTH_SHORT).show();
            if (onRefresh != null) onRefresh.run();
        }));
        GlassSheetHelper.showList(ctx, "Master Config JSON (AI-Safe)", "সব সেটিং ১ ফাইলে • Auto-Sanitizer • Undo + Reset", items);
    }
}
