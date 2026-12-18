package com.nexus.fbv3;

import android.content.Context;
import android.graphics.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ViaToolsRegistry {

    public static class ToolDef {
        public final String id, label, category;
        public final int iconRes, tintColor;
        public ToolDef(String id, String label, String cat, int iconRes, String hex) {
            this.id = id; this.label = label; this.category = cat;
            this.iconRes = iconRes; this.tintColor = Color.parseColor(hex);
        }
    }

    private static List<ToolDef> ALL_DEFS = null;
    private static Map<String, ToolDef> BY_ID = null;

    public static synchronized List<ToolDef> allDefs() {
        if (ALL_DEFS != null) return ALL_DEFS;
        List<ToolDef> L = new ArrayList<>();
        // --- PAGE 1 PRIORITY: CORE + FACEBOOK DAILY ESSENTIALS (20 tools) ---
        L.add(new ToolDef("reload",       "Reload",      "Core",     R.drawable.ic_via_refresh,   "#38BDF8"));
        L.add(new ToolDef("desktop",      "Desktop",     "Core",     R.drawable.ic_via_desktop,   "#00E5A3"));
        L.add(new ToolDef("cookies",      "Cookies",     "Facebook", R.drawable.ic_via_cookie,    "#F6C95E"));
        L.add(new ToolDef("otp2fa",       "2FA OTP",     "Facebook", R.drawable.ic_via_shield,    "#C084FC"));
        L.add(new ToolDef("new_tab",      "New Tab",     "Core",     R.drawable.ic_via_plus,      "#34D399"));
        L.add(new ToolDef("bookmarks",    "Bookmarks",   "Core",     R.drawable.ic_via_bookmark,  "#F472B6"));
        L.add(new ToolDef("fb_mobile",    "FB Mobile",   "Facebook", R.drawable.ic_fbv3_logo,     "#38BDF8"));
        L.add(new ToolDef("fb_web",       "FB Web PC",   "Facebook", R.drawable.ic_via_desktop,   "#60A5FA"));
        L.add(new ToolDef("fb_biz",       "Biz Suite",   "Facebook", R.drawable.ic_studio,        "#C084FC"));
        L.add(new ToolDef("fb_reels",     "FB Reels",    "Facebook", R.drawable.ic_via_video,     "#F472B6"));
        L.add(new ToolDef("fb_page",      "New Page",    "Facebook", R.drawable.ic_via_plus,      "#F6C95E"));
        L.add(new ToolDef("bulk_video",   "Bulk Video",  "Facebook", R.drawable.ic_via_video,     "#34D399"));
        L.add(new ToolDef("reels_mp4",    "Reels MP4",   "Facebook", R.drawable.ic_via_download,  "#FB7185"));
        L.add(new ToolDef("scripts",      "Scripts",     "Pro",      R.drawable.ic_via_script,    "#00E5A3"));
        L.add(new ToolDef("shield",       "Shield",      "Privacy",  R.drawable.ic_via_shield,    "#38BDF8"));
        L.add(new ToolDef("history",      "History",     "Core",     R.drawable.ic_via_history,   "#93C5FD"));
        L.add(new ToolDef("downloads",    "Downloads",   "Core",     R.drawable.ic_via_download,  "#34D399"));
        L.add(new ToolDef("night",        "Night",       "Display",  R.drawable.ic_via_night,     "#FDE047"));
        L.add(new ToolDef("home",         "Home",        "Core",     R.drawable.ic_via_home,      "#CBD5E1"));
        L.add(new ToolDef("stop_id",      "Stop ID",     "Core",     R.drawable.ic_via_stop,      "#FB7185"));

        // --- PAGE 2: FACEBOOK GROWTH & ACCOUNT POWER TOOLS (20 tools) ---
        L.add(new ToolDef("warmup",       "Warm-Up",     "Facebook", R.drawable.ic_via_tools,     "#F6C95E"));
        L.add(new ToolDef("autofill",     "Autofill",    "Facebook", R.drawable.ic_profiles,      "#38BDF8"));
        L.add(new ToolDef("fb_groups",    "Groups",      "Facebook", R.drawable.ic_profiles,      "#60A5FA"));
        L.add(new ToolDef("fb_watch",     "FB Watch",    "Facebook", R.drawable.ic_via_video,     "#F472B6"));
        L.add(new ToolDef("fb_market",    "Market",      "Facebook", R.drawable.ic_slots,         "#34D399"));
        L.add(new ToolDef("fb_ads",       "Ads Mgr",     "Facebook", R.drawable.ic_studio,        "#F59E0B"));
        L.add(new ToolDef("fb_notifs",    "Notifs",      "Facebook", R.drawable.ic_via_bookmark,  "#FB7185"));
        L.add(new ToolDef("fb_inbox",     "Messages",    "Facebook", R.drawable.ic_via_share,     "#38BDF8"));
        L.add(new ToolDef("fb_settings",  "FB Set",      "Facebook", R.drawable.ic_settings,      "#CBD5E1"));
        L.add(new ToolDef("fb_english",   "English US",  "Facebook", R.drawable.ic_via_translate, "#00E5A3"));
        L.add(new ToolDef("fb_limited",   "Limited FB",  "Facebook", R.drawable.ic_via_shield,    "#34D399"));
        L.add(new ToolDef("fb_secure",    "Secure FB",   "Facebook", R.drawable.ic_lock,          "#38BDF8"));
        L.add(new ToolDef("fb_reg",       "FB Signup",   "Facebook", R.drawable.ic_via_plus,      "#10B981"));
        L.add(new ToolDef("pixelscan",    "PixelScan",   "Privacy",  R.drawable.ic_via_shield,    "#FB7185"));
        L.add(new ToolDef("whoer",        "Whoer IP",    "Privacy",  R.drawable.ic_cloud,         "#34D399"));
        L.add(new ToolDef("copy_post",    "Copy Text",   "Facebook", R.drawable.ic_via_share,     "#F6C95E"));
        L.add(new ToolDef("viral_hook",   "Viral Hook",  "Facebook", R.drawable.ic_studio,        "#FB923C"));
        L.add(new ToolDef("avatar_art",   "Avatar Art",  "Facebook", R.drawable.ic_studio,        "#F472B6"));
        L.add(new ToolDef("fb_cycle",     "m/web/lite",  "Facebook", R.drawable.ic_via_refresh,   "#60A5FA"));
        L.add(new ToolDef("motivation",   "Motivation",  "Pro",      R.drawable.ic_studio,        "#FACC15"));

        // --- PAGE 3: VIA DISPLAY, READING & MEDIA TOOLS (20 tools) ---
        L.add(new ToolDef("find",         "Find Page",   "Display",  R.drawable.ic_via_find,      "#38BDF8"));
        L.add(new ToolDef("trans_bn",     "Trans BN",    "Display",  R.drawable.ic_via_translate, "#00E5A3"));
        L.add(new ToolDef("trans_en",     "Trans EN",    "Display",  R.drawable.ic_via_translate, "#60A5FA"));
        L.add(new ToolDef("reader",       "Reader",      "Display",  R.drawable.ic_via_bookmark,  "#F6C95E"));
        L.add(new ToolDef("zoom",         "Zoom",        "Display",  R.drawable.ic_via_find,      "#93C5FD"));
        L.add(new ToolDef("dimmer",       "Dimmer",      "Display",  R.drawable.ic_via_night,     "#C084FC"));
        L.add(new ToolDef("fullscreen",   "Fullscreen",  "Display",  R.drawable.ic_via_desktop,   "#34D399"));
        L.add(new ToolDef("autoscroll",   "AutoScroll",  "Display",  R.drawable.ic_expand,        "#38BDF8"));
        L.add(new ToolDef("pinch_zoom",   "PinchZoom",   "Display",  R.drawable.ic_via_find,      "#FB923C"));
        L.add(new ToolDef("rotate",       "Rotate",      "Display",  R.drawable.ic_via_refresh,   "#F472B6"));
        L.add(new ToolDef("scroll_top",   "Top",         "Display",  R.drawable.ic_back,          "#CBD5E1"));
        L.add(new ToolDef("scroll_bot",   "Bottom",      "Display",  R.drawable.ic_expand,        "#CBD5E1"));
        L.add(new ToolDef("get_images",   "Get Images",  "Media",    R.drawable.ic_via_download,  "#34D399"));
        L.add(new ToolDef("vid_speed",    "Vid Speed",   "Media",    R.drawable.ic_via_video,     "#F6C95E"));
        L.add(new ToolDef("mute_media",   "Mute",        "Media",    R.drawable.ic_via_noimg,     "#FB7185"));
        L.add(new ToolDef("save_html",    "Save HTML",   "Media",    R.drawable.ic_via_download,  "#60A5FA"));
        L.add(new ToolDef("copy_url",     "Copy URL",    "Media",    R.drawable.ic_via_share,     "#38BDF8"));
        L.add(new ToolDef("copy_links",   "All Links",   "Media",    R.drawable.ic_via_share,     "#C084FC"));
        L.add(new ToolDef("dup_tab",      "Dup Tab",     "Core",     R.drawable.ic_slots,         "#34D399"));
        L.add(new ToolDef("forward",      "Forward",     "Core",     R.drawable.ic_via_refresh,   "#93C5FD"));

        // --- PAGE 4: PRIVACY, DEVTOOLS & SYSTEM CONTROL (12 tools) ---
        L.add(new ToolDef("no_img",       "No-Image",    "Privacy",  R.drawable.ic_via_noimg,     "#FB923C"));
        L.add(new ToolDef("no_hist",      "No-History",  "Privacy",  R.drawable.ic_via_history,   "#F472B6"));
        L.add(new ToolDef("ad_hider",     "Ad-Hider",    "Privacy",  R.drawable.ic_via_stop,      "#FB7185"));
        L.add(new ToolDef("copy_unlock",  "UnlockCopy",  "Privacy",  R.drawable.ic_lock,          "#34D399"));
        L.add(new ToolDef("strip_url",    "Clean URL",   "Privacy",  R.drawable.ic_via_shield,    "#38BDF8"));
        L.add(new ToolDef("clear_cache",  "Trim Cache",  "System",   R.drawable.ic_trash,         "#F6C95E"));
        L.add(new ToolDef("clear_site",   "Clear Site",  "System",   R.drawable.ic_trash,         "#FB7185"));
        L.add(new ToolDef("js_console",   "JS Console",  "Dev",      R.drawable.ic_json,          "#00E5A3"));
        L.add(new ToolDef("auto_ref",     "AutoRef",     "Pro",      R.drawable.ic_via_refresh,   "#C084FC"));
        L.add(new ToolDef("close_others", "CloseTabs",   "Core",     R.drawable.ic_via_stop,      "#FB7185"));
        L.add(new ToolDef("menu_setup",   "Edit Menu",   "System",   R.drawable.ic_settings,      "#FACC15"));
        L.add(new ToolDef("bug_report",   "Bug Log",     "System",   R.drawable.ic_via_bug,       "#FB7185"));

        ALL_DEFS = L;
        BY_ID = new HashMap<>();
        for (ToolDef td : L) BY_ID.put(td.id, td);
        return ALL_DEFS;
    }

    public static ToolDef byId(String id) { allDefs(); return BY_ID.get(id); }

    public static List<String> getOrderedIds(Context c, boolean includeHidden) {
        List<ToolDef> defs = allDefs();
        Set<String> hidden = getHiddenSet(c);
        List<String> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        String saved = ConfigStore.getViaToolsOrder(c);
        if (saved != null && !saved.trim().isEmpty()) {
            for (String tok : saved.split(",")) {
                String id = tok.trim();
                if (BY_ID.containsKey(id) && !seen.contains(id)) {
                    seen.add(id);
                    if (includeHidden || !hidden.contains(id)) out.add(id);
                }
            }
        }
        for (ToolDef td : defs) {
            if (!seen.contains(td.id)) {
                seen.add(td.id);
                if (includeHidden || !hidden.contains(td.id)) out.add(td.id);
            }
        }
        return out;
    }

    public static Set<String> getHiddenSet(Context c) {
        Set<String> s = new HashSet<>();
        String raw = ConfigStore.getViaHiddenTools(c);
        if (raw != null && !raw.trim().isEmpty()) {
            for (String tok : raw.split(",")) if (!tok.trim().isEmpty()) s.add(tok.trim());
        }
        return s;
    }

    public static void saveOrderedIds(Context c, List<String> ids) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(ids.get(i));
        }
        ConfigStore.setViaToolsOrder(c, sb.toString());
    }

    public static void saveHiddenSet(Context c, Set<String> set) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (String id : set) {
            if (i++ > 0) sb.append(",");
            sb.append(id);
        }
        ConfigStore.setViaHiddenTools(c, sb.toString());
    }
}
