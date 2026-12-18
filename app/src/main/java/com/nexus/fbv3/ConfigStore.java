package com.nexus.fbv3;

// [AI-SAFE FILE]: Central configuration store for FB V3.
// [DO NOT TOUCH - CRASH ZONE]: Keep atomic tmp-file save and range clamps intact.

import android.content.Context;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;

public class ConfigStore {
    private static JSONObject MEM = null;
    private static long MEM_TS = 0L;

    private static synchronized File cfgFile(Context c) {
        return new File(ProfileDatabase.getDbRoot(c), "fbv3_config.json");
    }

    private static synchronized JSONObject load(Context c) {
        long now = System.currentTimeMillis();
        if (MEM != null && (now - MEM_TS) < 400L) return MEM;
        try {
            File f = cfgFile(c);
            if (!f.exists()) { MEM = new JSONObject(); MEM_TS = now; return MEM; }
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l;
            while ((l = br.readLine()) != null) sb.append(l);
            br.close();
            MEM = new JSONObject(sb.toString()); MEM_TS = now; return MEM;
        } catch (Exception e) { return new JSONObject(); }
    }

    private static synchronized void save(Context c, JSONObject o) {
        MEM = o; MEM_TS = System.currentTimeMillis();
        try {
            File f = cfgFile(c);
            File tmp = new File(f.getParentFile(), "fbv3_config.tmp");
            FileOutputStream fos = new FileOutputStream(tmp);
            fos.write(o.toString(2).getBytes("UTF-8")); fos.flush(); fos.close();
            tmp.renameTo(f);
        } catch (Exception ignored) {}
    }

    public static synchronized void resetFactoryDefaults(Context c) {
        try {
            JSONObject old = load(c);
            JSONObject fresh = new JSONObject();
            for (String keep : new String[]{"fb_db_url","fb_db_secret","sb_url","sb_anon_key","sb_table"}) {
                if (old.has(keep)) fresh.put(keep, old.optString(keep));
            }
            save(c, fresh);
        } catch (Exception ignored) {}
    }

    public static boolean getBool(Context c, String k, boolean d) { return load(c).optBoolean(k, d); }
    public static void setBool(Context c, String k, boolean v) { try { JSONObject o = load(c); o.put(k, v); save(c, o); } catch (Exception ignored) {} }
    public static int getInt(Context c, String k, int d) { return load(c).optInt(k, d); }
    public static void setInt(Context c, String k, int v) { try { JSONObject o = load(c); o.put(k, v); save(c, o); } catch (Exception ignored) {} }
    public static double getDouble(Context c, String k, double d) { return load(c).optDouble(k, d); }
    public static void setDouble(Context c, String k, double v) { try { JSONObject o = load(c); o.put(k, v); save(c, o); } catch (Exception ignored) {} }
    public static String getStr(Context c, String k, String d) { return load(c).optString(k, d); }
    public static void setStr(Context c, String k, String v) { try { JSONObject o = load(c); o.put(k, v == null ? "" : v); save(c, o); } catch (Exception ignored) {} }
    private static int clampEq(int v) { return Math.max(-50, Math.min(150, v)); }

    // UI Theme & Crisp Fonts
    public static int getThemeIndex(Context c) { return Math.abs(getInt(c, "theme_idx", 0)) % ThemeStudio.THEMES.length; }
    public static void setThemeIndex(Context c, int idx) { setInt(c, "theme_idx", Math.abs(idx) % ThemeStudio.THEMES.length); }
    public static int getFontIndex(Context c) { return Math.abs(getInt(c, "font_idx", 0)) % ThemeStudio.FONT_NAMES.length; }
    public static void setFontIndex(Context c, int idx) { setInt(c, "font_idx", Math.abs(idx) % ThemeStudio.FONT_NAMES.length); }
    public static String getCustomAccentHex(Context c) { return getStr(c, "custom_accent_hex", ""); }
    public static void setCustomAccentHex(Context c, String h) { setStr(c, "custom_accent_hex", h); }

    // Security Templates: REAL (default PixelScan Green) | BALANCED | STRICT
    public static String getDefaultSecurityMode(Context c) { return getStr(c, "sec_default_mode", "GOLOGIN_SMART"); }
    public static void setDefaultSecurityMode(Context c, String m) { setStr(c, "sec_default_mode", m); }
    public static boolean isBlockRealSimIp(Context c) { return getBool(c, "guard_block_sim_ip", false); }
    public static void setBlockRealSimIp(Context c, boolean on) { setBool(c, "guard_block_sim_ip", on); }
    public static boolean isUseGlobalProxy(Context c) { return getBool(c, "proxy_use_global", false); }
    public static void setUseGlobalProxy(Context c, boolean on) { setBool(c, "proxy_use_global", on); }
    public static String getGlobalProxy(Context c) { return getStr(c, "proxy_global_str", ""); }
    public static void setGlobalProxy(Context c, String p) { setStr(c, "proxy_global_str", p); }

    // Auto Background Live FB UID Checker (Every 5s / 15s / 30s — 100% ON/OFF!)
    public static boolean isAutoLiveCheckerOn(Context c) { return getBool(c, "auto_uid_check_on", true); }
    public static void setAutoLiveCheckerOn(Context c, boolean on) { setBool(c, "auto_uid_check_on", on); }
    public static int getAutoLiveCheckSec(Context c) { return Math.max(5, Math.min(120, getInt(c, "auto_uid_check_sec", 5))); }
    public static void setAutoLiveCheckSec(Context c, int s) { setInt(c, "auto_uid_check_sec", Math.max(5, Math.min(120, s))); }

    // Core & Via Browser Switches (All ON/OFF!)
    public static String getDefaultStartUrl(Context c) { return getStr(c, "default_start_url", "https://m.facebook.com/"); }
    public static void setDefaultStartUrl(Context c, String u) { setStr(c, "default_start_url", (u == null || u.trim().isEmpty()) ? "https://m.facebook.com/" : u.trim()); }
    public static boolean isDesktopDefault(Context c) { return getBool(c, "desktop_default", false); }
    public static void setDesktopDefault(Context c, boolean on) { setBool(c, "desktop_default", on); }
    public static boolean isMediaLoadOn(Context c) { return getBool(c, "media_load_on", true); }
    public static void setMediaLoadOn(Context c, boolean on) { setBool(c, "media_load_on", on); }
    public static boolean isAdBlockOn(Context c) { return getBool(c, "adblock_on", true); }
    public static void setAdBlockOn(Context c, boolean on) { setBool(c, "adblock_on", on); }
    public static boolean isNightModeOn(Context c) { return getBool(c, "night_mode_on", false); }
    public static void setNightModeOn(Context c, boolean on) { setBool(c, "night_mode_on", on); }
    public static boolean isJsOn(Context c) { return getBool(c, "js_on", true); }
    public static void setJsOn(Context c, boolean on) { setBool(c, "js_on", on); }
    public static boolean isNoHistoryOn(Context c) { return getBool(c, "no_history_on", false); }
    public static void setNoHistoryOn(Context c, boolean on) { setBool(c, "no_history_on", on); }
    public static boolean isFullscreenOn(Context c) { return getBool(c, "fullscreen_on", false); }
    public static void setFullscreenOn(Context c, boolean on) { setBool(c, "fullscreen_on", on); }
    public static boolean isAutoScriptsOn(Context c) { return getBool(c, "auto_scripts_on", true); }
    public static void setAutoScriptsOn(Context c, boolean on) { setBool(c, "auto_scripts_on", on); }
    public static boolean isCacheLimiterOn(Context c) { return getBool(c, "cache_limiter_on", true); }
    public static void setCacheLimiterOn(Context c, boolean on) { setBool(c, "cache_limiter_on", on); }
    public static boolean isRibbonDefaultOpen(Context c) { return getBool(c, "ribbon_default_open", false); }
    public static void setRibbonDefaultOpen(Context c, boolean on) { setBool(c, "ribbon_default_open", on); }
    public static int getSearchEngineIdx(Context c) { return Math.abs(getInt(c, "search_engine_idx", 0)) % 5; }
    public static void setSearchEngineIdx(Context c, int idx) { setInt(c, "search_engine_idx", Math.abs(idx) % 5); }

    // Optional Fun & Equalizer Sliders (-50..+150, OFF by default for ultra-clean UI!)
    public static int getZoomEq(Context c) { return clampEq(getInt(c, "eq_zoom", 50)); }
    public static void setZoomEq(Context c, int v) { setInt(c, "eq_zoom", clampEq(v)); }
    public static int getZoomPct(Context c) { return Math.max(65, Math.min(155, 65 + Math.round(((getZoomEq(c) + 50) / 200f) * 90f))); }

    public static int getFontScaleEq(Context c) { return clampEq(getInt(c, "eq_font_scale", 50)); }
    public static void setFontScaleEq(Context c, int v) { setInt(c, "eq_font_scale", clampEq(v)); }
    public static float getFontScaleFactor(Context c) { return (88f + ((getFontScaleEq(c) + 50) / 200f) * 28f) / 100f; }

    public static int getRadiusEq(Context c) { return clampEq(getInt(c, "eq_radius", 50)); }
    public static void setRadiusEq(Context c, int v) { setInt(c, "eq_radius", clampEq(v)); }
    public static int getCardRadiusDp(Context c) { return Math.max(10, Math.min(26, 10 + Math.round(((getRadiusEq(c) + 50) / 200f) * 16f))); }

    public static int getRimLightMode(Context c) { return Math.max(0, Math.min(4, getInt(c, "rim_light_mode", 1))); } // 0=OFF,1=Sky,2=Mint,3=Gold,4=Rainbow
    public static void setRimLightMode(Context c, int m) { setInt(c, "rim_light_mode", Math.max(0, Math.min(4, m))); }
    public static boolean isCatOrbOn(Context c) { return getBool(c, "cat_orb_on", true); }
    public static void setCatOrbOn(Context c, boolean on) { setBool(c, "cat_orb_on", on); }
    public static boolean isMotiBannerOn(Context c) { return getBool(c, "moti_banner_on", true); }
    public static boolean isHdBackdropOn(Context c) { return getBool(c, "hd_backdrop_on", true); }
    public static void setHdBackdropOn(Context c, boolean on) { setBool(c, "hd_backdrop_on", on); }
    public static boolean isMultiColorCardsOn(Context c) { return getBool(c, "multi_color_cards_on", true); }
    public static void setMultiColorCardsOn(Context c, boolean on) { setBool(c, "multi_color_cards_on", on); }
    public static int getMotiIntervalMins(Context c) { return Math.max(2, Math.min(60, getInt(c, "moti_interval_mins", 10))); }
    public static void setMotiIntervalMins(Context c, int m) { setInt(c, "moti_interval_mins", Math.max(2, Math.min(60, m))); }
    public static boolean isMotiNoRepeatOn(Context c) { return getBool(c, "moti_no_repeat", true); }
    public static void setMotiNoRepeatOn(Context c, boolean on) { setBool(c, "moti_no_repeat", on); }
    public static boolean isReduceAnimOn(Context c) { return getBool(c, "reduce_anim_on", true); }
    public static void setReduceAnimOn(Context c, boolean on) { setBool(c, "reduce_anim_on", on); }
    public static boolean isNewTabBlank(Context c) { return getBool(c, "new_tab_blank", true); }
    public static void setNewTabBlank(Context c, boolean on) { setBool(c, "new_tab_blank", on); }

    public static void setMotiBannerOn(Context c, boolean on) { setBool(c, "moti_banner_on", on); }
    public static boolean isHapticOn(Context c) { return getBool(c, "haptic_on", true); }
    public static void setHapticOn(Context c, boolean on) { setBool(c, "haptic_on", on); }
    public static float getDimmerAlpha(Context c) { return (float) getDouble(c, "dimmer_alpha", 0.0); }
    public static void setDimmerAlpha(Context c, float a) { setDouble(c, "dimmer_alpha", Math.max(0.0, Math.min(0.70, a))); }
    public static float getOrbX(Context c) { return (float) getDouble(c, "orb_x", 0.92); }
    public static float getOrbY(Context c) { return (float) getDouble(c, "orb_y", 0.45); }
    public static void saveOrbPos(Context c, float x, float y) { setDouble(c, "orb_x", Math.max(0, Math.min(1, x))); setDouble(c, "orb_y", Math.max(0.08, Math.min(0.86, y))); }

    // IP Log
    public static String getIpHistory(Context c) { return getStr(c, "ip_hist", "এখনো কোনো IP চেক হয়নি।\n"); }
    public static void appendIpHistory(Context c, String entry) {
        int n = getInt(c, "ip_cnt", 0) + 1; setInt(c, "ip_cnt", n);
        String nxt = "#" + n + " " + entry + "\n" + getIpHistory(c);
        if (nxt.length() > 2500) nxt = nxt.substring(0, 2500);
        setStr(c, "ip_hist", nxt);
    }
    public static int getIpCount(Context c) { return getInt(c, "ip_cnt", 0); }

    // Dual Cloud Sync
    public static String getFbDbUrl(Context c) { return getStr(c, "fb_db_url", ""); }
    public static void setFbDbUrl(Context c, String u) { setStr(c, "fb_db_url", u == null ? "" : u.trim()); }
    public static String getFbDbSecret(Context c) { return getStr(c, "fb_db_secret", ""); }
    public static void setFbDbSecret(Context c, String s) { setStr(c, "fb_db_secret", s == null ? "" : s.trim()); }
    public static String getSupabaseUrl(Context c) { return getStr(c, "sb_url", ""); }
    public static void setSupabaseUrl(Context c, String u) { setStr(c, "sb_url", u == null ? "" : u.trim()); }
    public static String getSupabaseKey(Context c) { return getStr(c, "sb_anon_key", ""); }
    public static void setSupabaseKey(Context c, String k) { setStr(c, "sb_anon_key", k == null ? "" : k.trim()); }
    public static String getSupabaseTable(Context c) { return getStr(c, "sb_table", "fbv3_vault"); }
    public static void setSupabaseTable(Context c, String t) { setStr(c, "sb_table", (t == null || t.trim().isEmpty()) ? "fbv3_vault" : t.trim()); }


    // Deep Hacker Terminal Overrides (Not in main settings — editable safely in Danger Zone!)
    public static String getCustomBgHex(Context c) { return getStr(c, "deep_bg_hex", ""); }
    public static void setCustomBgHex(Context c, String h) { setStr(c, "deep_bg_hex", h); }
    public static String getCustomCardHex(Context c) { return getStr(c, "deep_card_hex", ""); }
    public static void setCustomCardHex(Context c, String h) { setStr(c, "deep_card_hex", h); }
    public static String getCustomTextHex(Context c) { return getStr(c, "deep_txt_hex", ""); }
    public static void setCustomTextHex(Context c, String h) { setStr(c, "deep_txt_hex", h); }
    public static boolean isFreezeTabsOn(Context c) { return getBool(c, "deep_freeze_tabs", true); }
    public static void setFreezeTabsOn(Context c, boolean on) { setBool(c, "deep_freeze_tabs", on); }
    public static boolean isInBrowserLiveCheckOn(Context c) { return getBool(c, "deep_browser_uid_check", true); }
    public static void setInBrowserLiveCheckOn(Context c, boolean on) { setBool(c, "deep_browser_uid_check", on); }
    public static String getDeepGlobalJs(Context c) { return getStr(c, "deep_global_js", ""); }
    public static void setDeepGlobalJs(Context c, String js) { setStr(c, "deep_global_js", js); }
    public static int getMultiOpenDelayMs(Context c) { return Math.max(400, Math.min(5000, getInt(c, "deep_multi_open_ms", 900))); }
    public static void setMultiOpenDelayMs(Context c, int ms) { setInt(c, "deep_multi_open_ms", Math.max(400, Math.min(5000, ms))); }


    // FB V3.4 New Controls (All ON/OFF + Customizable!)
    public static boolean isForceAnimOn(Context c) { return getBool(c, "v34_force_anim", true); }
    public static void setForceAnimOn(Context c, boolean on) { setBool(c, "v34_force_anim", on); }
    public static boolean isSoundOn(Context c) { return getBool(c, "v34_sound_on", true); }
    public static void setSoundOn(Context c, boolean on) { setBool(c, "v34_sound_on", on); }
    public static int getMotiDurationSec(Context c) { return Math.max(5, Math.min(120, getInt(c, "v34_moti_dur_sec", 30))); }
    public static void setMotiDurationSec(Context c, int s) { setInt(c, "v34_moti_dur_sec", Math.max(5, Math.min(120, s))); }
    public static boolean isMotiNotifOn(Context c) { return getBool(c, "v34_moti_notif", true); }
    public static void setMotiNotifOn(Context c, boolean on) { setBool(c, "v34_moti_notif", on); }
    public static boolean isDoubleTapExitOn(Context c) { return getBool(c, "v34_dbl_exit", true); }
    public static void setDoubleTapExitOn(Context c, boolean on) { setBool(c, "v34_dbl_exit", on); }
    public static boolean isHashNoiseOn(Context c) { return getBool(c, "v34_hash_noise", false); }
    public static void setHashNoiseOn(Context c, boolean on) { setBool(c, "v34_hash_noise", on); }
    public static String getViaMenuOrder(Context c) { return getStr(c, "v34_via_order", "0,1,2"); }
    // Customizable Via Swipe Menu Grid (Cols 3..5, Rows 3..6) & Exact Tool Order
    public static int getViaGridCols(Context c) { return Math.max(3, Math.min(5, getInt(c, "v34_via_cols", 4))); }
    public static void setViaGridCols(Context c, int n) { setInt(c, "v34_via_cols", Math.max(3, Math.min(5, n))); }
    public static int getViaGridRows(Context c) { return Math.max(3, Math.min(6, getInt(c, "v34_via_rows", 5))); }
    public static void setViaGridRows(Context c, int n) { setInt(c, "v34_via_rows", Math.max(3, Math.min(6, n))); }
    public static String getViaToolsOrder(Context c) { return getStr(c, "v34_via_tools_order", ""); }
    public static void setViaToolsOrder(Context c, String csv) { setStr(c, "v34_via_tools_order", csv); }
    public static String getViaHiddenTools(Context c) { return getStr(c, "v34_via_hidden_tools", ""); }
    public static void setViaHiddenTools(Context c, String csv) { setStr(c, "v34_via_hidden_tools", csv); }

    public static void setViaMenuOrder(Context c, String ord) { setStr(c, "v34_via_order", ord); }

    public static String dumpRawJson(Context c) { try { return load(c).toString(2); } catch (Exception e) { return "{}"; } }
    public static boolean saveRawJson(Context c, String raw) { try { save(c, new JSONObject(raw)); return true; } catch (Exception e) { return false; } }

    public static void setLastReturnedPid(Context c, String pid) { setStr(c, "last_ret_pid", pid); }
    public static String consumeLastReturnedPid(Context c) {
        String p = getStr(c, "last_ret_pid", "");
        if (!p.isEmpty()) setStr(c, "last_ret_pid", "");
        return p;
    }
}
