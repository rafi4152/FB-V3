package com.nexus.fbv3;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.HttpAuthHandler;
import android.webkit.JsPromptResult;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.webkit.ProxyConfig;
import androidx.webkit.ProxyController;
import androidx.webkit.WebViewFeature;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class BrowserActivity extends AppCompatActivity {

    public static final String ACTION_STOP_SLOT = "com.nexus.fbv3.ACTION_STOP_SLOT";
    private static final int REQ_FILE_CHOOSER = 707, REQ_FOLDER_VIDEOS = 708;
    private static String sBoundSuffix = null;

    private FrameLayout browserRootFrame, webViewHost;
    private LinearLayout topBar, bookmarkRibbon, ribbonRow, startBookmarksGrid;
    private ScrollView viaStartPage;
    private View dimmerOverlay, rimLightOverlayBrowser;
    private EditText etUrl, etStartSearch;
    private TextView btnTabCount, tvStartProfile;
    private ImageButton btnExpandRibbon, btnBrDesk;
    private ProgressBar progressBar;
    private TalkingCatOrbView floatingCatOrb;

    private JSONObject profile = new JSONObject();
    private String profileId = "def", profileName = "Profile", profileFolder = "FB Pages";
    private int profileSerial = 1;
    private boolean desktopMode = false, nightMode = false, ribbonOpen = false, suspendedAlerted = false;
    private String currentUrl = "about:blank", currentTitle = "New Tab";
    private int autoRefreshSec = 0;
    private long lastHomeTapMs = 0L, lastBackTapMs = 0L;

    private ValueCallback<Uri[]> fileUploadCallback = null;
    private final List<Uri> queuedFolderVideos = new ArrayList<>();

    private static int sTabSeq = 1;
    private static class Tab {
        final String tabId;
        String parentTabId;
        String title, url; WebView wv; int savedScrollY = 0; boolean loaded = false, isStartPage = false;
        Tab(String t, String u, WebView w, boolean startPg, String parentId) {
            tabId = "T" + (sTabSeq++) + "_" + System.nanoTime();
            parentTabId = parentId; title = t; url = u; wv = w; isStartPage = startPg;
        }
    }
    private final List<Tab> tabs = new ArrayList<>();
    private int activeTabIdx = -1;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable autoRefreshTask = new Runnable() {
        @Override public void run() {
            if (autoRefreshSec > 0) {
                WebView w = activeWebView(); if (w != null) w.reload();
                handler.postDelayed(this, autoRefreshSec * 1000L);
            }
        }
    };

    private final Runnable workingMotiWatcher = new Runnable() {
        @Override public void run() {
            if (ConfigStore.isMotiBannerOn(BrowserActivity.this) && !isFinishing()) {
                MotivationStudioEngine.showWorkingPopup(BrowserActivity.this, browserRootFrame, false);
            }
            handler.postDelayed(this, ConfigStore.getMotiIntervalMins(BrowserActivity.this) * 60000L);
        }
    };

    private final Runnable inBrowserUidSentinel = new Runnable() {
        @Override public void run() {
            if (ConfigStore.isInBrowserLiveCheckOn(BrowserActivity.this) && !isFinishing()) {
                try {
                    String ck = CookieManager.getInstance().getCookie("https://www.facebook.com/");
                    if (ck == null || !ck.contains("c_user=")) ck = CookieManager.getInstance().getCookie("https://m.facebook.com/");
                    if (ck != null && ck.contains("c_user=")) {
                        CredentialParser.Parsed ps = CredentialParser.parseLine(ck);
                        if (!ps.uid.isEmpty() && !ps.uid.equals(profile.optString("fb_uid"))) {
                            profile.put("fb_uid", ps.uid); profile.put("fb_cookie", ck);
                            ProfileDatabase.updateProfile(BrowserActivity.this, profileId, new JSONObject().put("fb_uid", ps.uid).put("fb_cookie", ck));
                        }
                    }
                } catch (Throwable ignored) {}

                final String uid = profile.optString("fb_uid", "").trim();
                if (uid.matches("^\\d{5,25}$")) {
                    new Thread(() -> {
                        String st = FbLiveChecker.checkUidLive(uid);
                        if ("SUSPENDED".equals(st)) {
                            try { profile.put("fb_status", "SUSPENDED"); ProfileDatabase.updateProfile(getApplicationContext(), profileId, new JSONObject().put("fb_status", "SUSPENDED")); } catch (Exception ignored) {}
                            handler.post(() -> {
                                if (!suspendedAlerted) {
                                    suspendedAlerted = true;
                                    HapticEngine.strongWarn(BrowserActivity.this, topBar);
                                    topBar.setBackgroundColor(Color.parseColor("#7F1D1D"));
                                    Toast.makeText(BrowserActivity.this, "🚨 ALERT: UID " + uid + " SUSPENDED!", Toast.LENGTH_LONG).show();
                                }
                            });
                        } else if ("LIVE".equals(st) && !"LIVE".equals(profile.optString("fb_status"))) {
                            try { profile.put("fb_status", "LIVE"); ProfileDatabase.updateProfile(getApplicationContext(), profileId, new JSONObject().put("fb_status", "LIVE")); } catch (Exception ignored) {}
                        }
                    }).start();
                }
            }
            handler.postDelayed(this, ConfigStore.getAutoLiveCheckSec(BrowserActivity.this) * 1000L);
        }
    };

    private final BroadcastReceiver stopReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent in) {
            if (in == null) return;
            if (in.getBooleanExtra("stop_all", false) || profileId.equals(in.getStringExtra("pid")) || getSlotNumber() == in.getIntExtra("slot", -1)) {
                shutdownSlotCompletely();
            }
        }
    };

    protected int getSlotNumber() { return 0; }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private void copyClean(String lbl, String val) {
        String clean = MediaDownloadBypassEngine.cleanCopiedText(val);
        if (clean.isEmpty()) return;
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(lbl, clean));
        Toast.makeText(this, "📋 " + lbl + " কপি হয়েছে (Clean Text ✓)", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            if (getIntent() != null && getIntent().hasExtra("profile_json")) {
                JSONObject passed = new JSONObject(getIntent().getStringExtra("profile_json"));
                String id = passed.optString("id", "def");
                JSONObject fresh = ProfileDatabase.getProfileById(getApplicationContext(), id);
                profile = (fresh != null) ? fresh : passed;
                profileId = profile.optString("id", id);
                profileSerial = profile.optInt("serial", 1);
                profileName = profile.optString("name", "Profile " + profileSerial);
                profileFolder = profile.optString("folder", "FB Pages");
                desktopMode = profile.optBoolean("desktop_mode", ConfigStore.isDesktopDefault(this));
            }
        } catch (Exception ignored) {}

        if (Build.VERSION.SDK_INT >= 28 && sBoundSuffix == null) {
            String suf = ProfileDatabase.safeSuffix(profileId);
            try { WebView.setDataDirectorySuffix(suf); sBoundSuffix = suf; } catch (Throwable ignored) {}
        }

        super.onCreate(savedInstanceState);
        RefreshRateHelper.forceMaxHz(this);
        updateRecentsIdentityLabel();
        setContentView(R.layout.activity_browser);

        browserRootFrame = findViewById(R.id.browserRootFrame);
        webViewHost = findViewById(R.id.webViewHost);
        viaStartPage = findViewById(R.id.viaStartPage);
        startBookmarksGrid = findViewById(R.id.startBookmarksGrid);
        tvStartProfile = findViewById(R.id.tvStartProfile);
        etStartSearch = findViewById(R.id.etStartSearch);
        topBar = findViewById(R.id.brTopBar);
        bookmarkRibbon = findViewById(R.id.bookmarkRibbon);
        ribbonRow = findViewById(R.id.ribbonRow);
        dimmerOverlay = findViewById(R.id.dimmerOverlay);
        rimLightOverlayBrowser = findViewById(R.id.rimLightOverlayBrowser);
        etUrl = findViewById(R.id.etBrUrl);
        btnExpandRibbon = findViewById(R.id.btnBrExpandRibbon);
        btnBrDesk = findViewById(R.id.btnBrDesk);
        btnTabCount = findViewById(R.id.btnBrTabCount);
        progressBar = findViewById(R.id.brProgress);
        floatingCatOrb = findViewById(R.id.floatingCatOrb);

        IntentFilter flt = new IntentFilter(ACTION_STOP_SLOT);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(stopReceiver, flt, RECEIVER_NOT_EXPORTED);
        else registerReceiver(stopReceiver, flt);

        applyPerSlotProxy();
        applyChromeTheme();
        applyFullscreen();
        setupCatOrb();
        rebuildBookmarksUi();
        updateDesktopIconState();

        ribbonOpen = ConfigStore.isRibbonDefaultOpen(this);
        bookmarkRibbon.setVisibility(ribbonOpen ? View.VISIBLE : View.GONE);
        btnExpandRibbon.setRotation(ribbonOpen ? 180f : 0f);

        // DOUBLE-TAP PROTECTED TOP HOME + 2-STEP PROTECTED TOP STOP!
        findViewById(R.id.btnBrHome).setOnClickListener(v -> {
            HapticEngine.tap(this, v);
            if (!ConfigStore.isDoubleTapExitOn(this)) { minimizeHome(); return; }
            long now = System.currentTimeMillis();
            if (now - lastHomeTapMs < 1500L) minimizeHome();
            else { lastHomeTapMs = now; Toast.makeText(this, "🏠 আবার চাপলে হোমে যাবে (Double-Tap Guard)", Toast.LENGTH_SHORT).show(); }
        });
        findViewById(R.id.btnBrStop).setOnClickListener(v -> {
            HapticEngine.strongWarn(this, v);
            if (!ConfigStore.isDoubleTapExitOn(this)) { stopAndReturn(); return; }
            new AlertDialog.Builder(this)
                .setTitle("Stop Profile " + profileSerial + " • " + profileFolder + "?")
                .setMessage("সব ওপেন ট্যাব ও কুকি সেভ করে প্রোফাইলটি বন্ধ করা হবে।")
                .setPositiveButton("Stop Profile", (d, w) -> stopAndReturn())
                .setNegativeButton("Keep Working", null).show();
        });

        btnExpandRibbon.setOnClickListener(v -> { HapticEngine.tap(this, v); toggleBookmarkRibbon(); });
        btnBrDesk.setOnClickListener(v -> { HapticEngine.tap(this, v); toggleDesktopMode(); });
        btnTabCount.setOnClickListener(v -> { HapticEngine.tap(this, v); showViaTabSwitcher(); });
        findViewById(R.id.btnBrMenu).setOnClickListener(v -> { HapticEngine.tap(this, v); showVia3PageSwipeMenu(); });

        etUrl.setOnEditorActionListener((v, actId, ev) -> {
            if (actId == EditorInfo.IME_ACTION_GO || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                navigateSmart(etUrl.getText().toString().trim()); return true;
            }
            return false;
        });

        etStartSearch.setOnEditorActionListener((v, actId, ev) -> {
            if (actId == EditorInfo.IME_ACTION_SEARCH || actId == EditorInfo.IME_ACTION_GO || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                String q = etStartSearch.getText().toString().trim();
                if (!q.isEmpty()) { etStartSearch.setText(""); navigateSmart(q); }
                return true;
            }
            return false;
        });

        nightMode = ConfigStore.isNightModeOn(this);

        // RESTORE FROZEN TABS & EXACT MODE FROM DISK!
        JSONArray frozen = ConfigStore.isFreezeTabsOn(this) ? profile.optJSONArray("open_tabs") : null;
        if (frozen != null && frozen.length() > 0) {
            for (int i = 0; i < Math.min(8, frozen.length()); i++) {
                JSONObject ft = frozen.optJSONObject(i); if (ft == null) continue;
                String fu = ft.optString("url", "");
                boolean blank = fu.isEmpty() || "about:blank".equals(fu);
                Tab nt = new Tab(ft.optString("title", blank ? "Start Page" : "Facebook"), blank ? "about:blank" : fu, createWebView(), blank, null);
                nt.savedScrollY = ft.optInt("scrollY", 0);
                tabs.add(nt);
            }
            if (!tabs.isEmpty()) {
                int act = Math.max(0, Math.min(tabs.size() - 1, profile.optInt("active_tab_idx", 0)));
                switchTab(act);
            }
        }
        if (tabs.isEmpty()) {
            String startUrl = profile.optString("start_url", ConfigStore.getDefaultStartUrl(this));
            if (ConfigStore.isNewTabBlank(this) && (startUrl.isEmpty() || "about:blank".equals(startUrl))) openNewBlankTab();
            else openNewTab("Facebook", normalizeFbDesktopUrl(startUrl));
        }

        handler.postDelayed(inBrowserUidSentinel, 5000L);
        handler.postDelayed(workingMotiWatcher, ConfigStore.getMotiIntervalMins(this) * 60000L);
    }

    // SETS CLEAN RECENTS / APP-SWITCHER TITLE: "7 • FB Pages" (NO "FB V3", NO "#", NO CODE!)
    private void updateRecentsIdentityLabel() {
        try {
            String cleanLabel = profileSerial + " • " + (profileFolder == null || profileFolder.isEmpty() ? "FB" : profileFolder);
            setTitle(cleanLabel);
            if (Build.VERSION.SDK_INT >= 28) {
                setTaskDescription(new ActivityManager.TaskDescription(cleanLabel, R.drawable.ic_fbv3_logo, ThemeStudio.active(this).bgBar));
            } else {
                setTaskDescription(new ActivityManager.TaskDescription(cleanLabel));
            }
        } catch (Throwable ignored) {}
    }

    private String normalizeFbDesktopUrl(String url) {
        if (url == null) return "";
        String u = url.trim();
        if (desktopMode) {
            if (u.startsWith("https://m.facebook.com")) return u.replaceFirst("^https://m\\.facebook\\.com", "https://web.facebook.com");
            if (u.startsWith("https://mbasic.facebook.com")) return u.replaceFirst("^https://mbasic\\.facebook\\.com", "https://web.facebook.com");
            if (u.startsWith("https://m.youtube.com")) return u.replaceFirst("^https://m\\.youtube\\.com", "https://www.youtube.com");
            if (u.startsWith("https://mobile.x.com")) return u.replaceFirst("^https://mobile\\.x\\.com", "https://x.com");
            if (u.startsWith("https://mobile.twitter.com")) return u.replaceFirst("^https://mobile\\.twitter\\.com", "https://x.com");
        } else {
            if (u.startsWith("https://web.facebook.com")) return u.replaceFirst("^https://web\\.facebook\\.com", "https://m.facebook.com");
        }
        return u;
    }

    private void updateDesktopIconState() {
        btnBrDesk.setColorFilter(desktopMode ? Color.parseColor("#00E5A3") : Color.parseColor("#94A3B8"));
    }

    private void applyPerSlotProxy() {
        try {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) return;
            String raw = "";
            if (ConfigStore.isUseGlobalProxy(this) && !ConfigStore.getGlobalProxy(this).isEmpty()) raw = ConfigStore.getGlobalProxy(this).trim();
            else if (!"None".equalsIgnoreCase(profile.optString("proxy_type", "None")) && !profile.optString("fb_proxy", "").trim().isEmpty()) {
                String pt = profile.optString("proxy_type", "HTTP").toLowerCase();
                String ph = profile.optString("fb_proxy", "").trim();
                raw = ph.contains("://") ? ph : ((pt.equals("socks5") ? "socks5://" : "http://") + ph);
            }
            if (!raw.isEmpty()) ProxyController.getInstance().setProxyOverride(new ProxyConfig.Builder().addProxyRule(raw).build(), Runnable::run, () -> {});
            else ProxyController.getInstance().clearProxyOverride(Runnable::run, () -> {});
        } catch (Throwable ignored) {}
    }

    private void toggleBookmarkRibbon() {
        ribbonOpen = !ribbonOpen;
        bookmarkRibbon.setVisibility(ribbonOpen ? View.VISIBLE : View.GONE);
        btnExpandRibbon.setRotation(ribbonOpen ? 180f : 0f);
    }

    private void rebuildBookmarksUi() {
        ribbonRow.removeAllViews();
        startBookmarksGrid.removeAllViews();
        ThemeStudio.Spec th = ThemeStudio.active(this); Typeface tf = ThemeStudio.font(this); float d = getResources().getDisplayMetrics().density;
        tvStartProfile.setText(profileSerial + " • " + profileFolder + " (" + (desktopMode ? "Desktop" : "Mobile") + ")");
        tvStartProfile.setTextColor(th.txtMain); tvStartProfile.setTypeface(tf, Typeface.BOLD);

        String[] engNames = {"Google", "DuckDuckGo", "Brave", "Bing", "Yandex"};
        etStartSearch.setHint("Search " + engNames[ConfigStore.getSearchEngineIdx(this) % engNames.length] + " or enter URL...");

        JSONArray bms = BookmarkManager.load(this);
        for (int i = 0; i < bms.length(); i++) {
            JSONObject o = bms.optJSONObject(i); if (o == null) continue;
            final String title = o.optString("title", "Site"), url = o.optString("url", "https://m.facebook.com/");
            int col = Color.parseColor("#1877F2");
            try { col = Color.parseColor(o.optString("color", "#1877F2")); } catch (Exception ignored) {}

            AppCompatButton rb = new AppCompatButton(this); rb.setText(title); rb.setAllCaps(false); rb.setTextSize(11f); rb.setTypeface(tf, Typeface.BOLD);
            rb.setTextColor(Color.WHITE); rb.setMinHeight(0); rb.setMinWidth(0); rb.setIncludeFontPadding(false);
            rb.setPadding(dp(11), dp(6), dp(11), dp(6));
            rb.setBackground(ThemeStudio.pill(Color.argb(65, Color.red(col), Color.green(col), Color.blue(col)), col, d));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(31));
            rlp.setMargins(0, 0, dp(6), 0); rb.setLayoutParams(rlp);
            rb.setOnClickListener(v -> { HapticEngine.tap(this, v); navigateSmart(url); if (ribbonOpen) toggleBookmarkRibbon(); });
            ribbonRow.addView(rb);
        }

        for (int i = 0; i < bms.length(); i += 2) {
            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, 0, 0, dp(9)); row.setLayoutParams(rlp);
            for (int c = 0; c < 2; c++) {
                int idx = i + c;
                if (idx >= bms.length()) { View sp = new View(this); sp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(1), 1f)); row.addView(sp); continue; }
                JSONObject o = bms.optJSONObject(idx); if (o == null) continue;
                final String title = o.optString("title", "Site"), url = o.optString("url");
                int col = Color.parseColor("#1877F2");
                try { col = Color.parseColor(o.optString("color", "#1877F2")); } catch (Exception ignored) {}

                LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(ThemeStudio.card(Color.argb(55, Color.red(col), Color.green(col), Color.blue(col)), th.cardBot, col, 15, d));
                card.setPadding(dp(12), dp(11), dp(12), dp(11));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (c == 0) clp.setMargins(0, 0, dp(8), 0);
                card.setLayoutParams(clp);
                TextView t1 = new TextView(this); t1.setText(title); t1.setTextColor(Color.WHITE); t1.setTextSize(12.8f); t1.setTypeface(tf, Typeface.BOLD); t1.setMaxLines(1);
                TextView t2 = new TextView(this); t2.setText(GlassSheetHelper.shortenUrl(url)); t2.setTextColor(Color.parseColor("#CBD5E1")); t2.setTextSize(10f); t2.setTypeface(tf); t2.setMaxLines(1);
                card.addView(t1); card.addView(t2);
                card.setOnClickListener(v -> { HapticEngine.tap(this, v); navigateSmart(url); });
                row.addView(card);
            }
            startBookmarksGrid.addView(row);
        }
    }

    // DYNAMIC CUSTOMIZABLE VIA SWIPE MENU (72 Direct Tools • User Cols 3-5 x Rows 3-6 • Exact Custom Order!)
    private void showVia3PageSwipeMenu() {
        int cols = ConfigStore.getViaGridCols(this);
        int rows = ConfigStore.getViaGridRows(this);
        int perPage = Math.max(9, cols * rows);
        List<String> ids = ViaToolsRegistry.getOrderedIds(this, false);
        List<ViaSwipeMenuSheet.Action> allActs = new ArrayList<>();
        for (String id : ids) {
            ViaToolsRegistry.ToolDef td = ViaToolsRegistry.byId(id);
            if (td == null) continue;
            String lbl = td.label;
            if ("desktop".equals(id)) lbl = desktopMode ? "Mobile" : "Desktop";
            else if ("night".equals(id)) lbl = nightMode ? "Day" : "Night";
            else if ("no_img".equals(id)) lbl = ConfigStore.isMediaLoadOn(this) ? "No-Img" : "Img ON";
            allActs.add(new ViaSwipeMenuSheet.Action(lbl, td.iconRes, td.tintColor, buildToolAction(id)));
        }
        int totalPages = Math.max(1, (allActs.size() + perPage - 1) / perPage);
        List<ViaSwipeMenuSheet.Page> pages = new ArrayList<>();
        for (int p = 0; p < totalPages; p++) {
            int st = p * perPage;
            int en = Math.min(allActs.size(), st + perPage);
            pages.add(new ViaSwipeMenuSheet.Page((p + 1) + "/" + totalPages + " (" + cols + "×" + rows + ")", allActs.subList(st, en)));
        }
        ViaSwipeMenuSheet.show(this, profileSerial + " • " + profileFolder, currentUrl, pages, cols);
    }

    private Runnable buildToolAction(final String id) {
        switch (id) {
            case "reload": return () -> { WebView w = activeWebView(); if (w != null) w.reload(); };
            case "forward": return () -> { WebView w = activeWebView(); if (w != null && w.canGoForward()) w.goForward(); else Toast.makeText(this, "No forward page", Toast.LENGTH_SHORT).show(); };
            case "desktop": return this::toggleDesktopMode;
            case "cookies": return () -> ViaCookieExplorerSheet.show(this, currentUrl, cookieExplorerCb);
            case "otp2fa": return () -> {
                String k = profile.optString("fb_2fa", "");
                if (k.isEmpty()) Toast.makeText(this, "No 2FA Key saved!", Toast.LENGTH_SHORT).show();
                else copyClean("2FA OTP", TotpEngine.generate(k));
            };
            case "new_tab": return this::openNewBlankTab;
            case "dup_tab": return () -> openNewTab(currentTitle, currentUrl.startsWith("http") ? currentUrl : "https://m.facebook.com/");
            case "close_others": return () -> {
                if (tabs.size() <= 1) return;
                Tab keep = tabs.get(activeTabIdx);
                for (int i = 0; i < tabs.size(); i++) if (i != activeTabIdx) { try { tabs.get(i).wv.destroy(); } catch (Throwable ignored) {} }
                tabs.clear(); tabs.add(keep); switchTab(0); freezeTabsState();
                Toast.makeText(this, "Closed other tabs ✓", Toast.LENGTH_SHORT).show();
            };
            case "bookmarks": return () -> BookmarkManager.showEditorSheet(this, this::rebuildBookmarksUi);
            case "fb_mobile": return () -> navigateSmart("https://m.facebook.com/");
            case "fb_web": return () -> navigateSmart("https://web.facebook.com/");
            case "fb_biz": return () -> navigateSmart("https://business.facebook.com/");
            case "fb_reels": return () -> navigateSmart("https://www.facebook.com/reel/");
            case "fb_page": return () -> navigateSmart("https://www.facebook.com/pages/creation/");
            case "fb_groups": return () -> navigateSmart("https://m.facebook.com/groups/");
            case "fb_watch": return () -> navigateSmart("https://www.facebook.com/watch/");
            case "fb_market": return () -> navigateSmart("https://www.facebook.com/marketplace/");
            case "fb_ads": return () -> navigateSmart("https://adsmanager.facebook.com/");
            case "fb_notifs": return () -> navigateSmart("https://m.facebook.com/notifications.php");
            case "fb_inbox": return () -> navigateSmart("https://m.facebook.com/messages/");
            case "fb_settings": return () -> navigateSmart("https://m.facebook.com/settings/");
            case "fb_english": return () -> navigateSmart("https://m.facebook.com/intl/save_locale/?loc=en_US");
            case "fb_limited": return () -> navigateSmart("https://limited.facebook.com/");
            case "fb_secure": return () -> navigateSmart("https://secure.facebook.com/");
            case "fb_reg": return () -> navigateSmart("https://m.facebook.com/reg/");
            case "pixelscan": return () -> navigateSmart("https://pixelscan.net/fingerprint");
            case "whoer": return () -> navigateSmart("https://whoer.net/");
            case "fb_cycle": return () -> {
                if (currentUrl.contains("m.facebook.com")) navigateSmart(currentUrl.replace("m.facebook.com", "mbasic.facebook.com"));
                else if (currentUrl.contains("mbasic.facebook.com")) navigateSmart(currentUrl.replace("mbasic.facebook.com", "web.facebook.com"));
                else navigateSmart("https://m.facebook.com/");
            };
            case "bulk_video": return this::pickVideoFolderForBulkUpload;
            case "reels_mp4": return () -> runJs(BrowserToolsSheet.JS_GRABBER);
            case "warmup": return () -> runJs(BrowserToolsSheet.JS_AUTOMATOR);
            case "autofill": return () -> {
                JSONObject p = MotivationStudioEngine.generatePersona(this);
                runJs("(function(p){const sv=(e,v)=>{try{e.focus();e.value=v;e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}));}catch(_){}};document.querySelectorAll('input,textarea').forEach(e=>{const n=((e.name||'')+' '+(e.placeholder||'')).toLowerCase();if(e.type==='password'||n.includes('pass'))sv(e,p.password);else if(n.includes('first'))sv(e,p.first_name);else if(n.includes('last')||n.includes('sur'))sv(e,p.last_name);else if(e.tagName==='TEXTAREA'||n.includes('bio'))sv(e,p.bio);});})(" + p.toString() + ");");
                Toast.makeText(this, "Persona Autofilled ✓", Toast.LENGTH_SHORT).show();
            };
            case "copy_post": return () -> runJs("prompt('__fbv3_ipc__:'+JSON.stringify({op:'copy',a:'Page Text',b:(document.body?document.body.innerText:'').trim().slice(0,900)}));");
            case "viral_hook": return () -> copyClean("Viral Hook", MotivationStudioEngine.viralHook(this));
            case "avatar_art": return () -> AvatarStudioDialog.show(this);
            case "scripts": return () -> ScriptVaultSheet.show(this, this::runJs, null);
            case "shield": return () -> ProfileEditorSheet.show(this, profile, true, 2, editorCb);
            case "history": return () -> toolsHost.openHistory();
            case "downloads": return () -> toolsHost.openDownloads();
            case "night": return () -> toolsHost.toggleNight();
            case "reader": return () -> runJs(BrowserToolsSheet.JS_READER);
            case "zoom": return () -> toolsHost.cycleZoom();
            case "dimmer": return () -> toolsHost.cycleDimmer();
            case "fullscreen": return () -> toolsHost.toggleFullscreen();
            case "autoscroll": return () -> runJs(BrowserToolsSheet.JS_AUTOSCROLL);
            case "pinch_zoom": return () -> runJs("let m=document.querySelector('meta[name=viewport]');if(!m){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m);}m.content='width=device-width,initial-scale=1,maximum-scale=5,user-scalable=yes';prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Pinch-Zoom Unlocked!'}));");
            case "rotate": return () -> {
                int cur = getRequestedOrientation();
                setRequestedOrientation(cur == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE ? ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED : ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
            };
            case "scroll_top": return () -> runJs("window.scrollTo({top:0,behavior:'smooth'});");
            case "scroll_bot": return () -> runJs("window.scrollTo({top:document.body.scrollHeight,behavior:'smooth'});");
            case "find": return () -> runJs(findScript());
            case "trans_bn": return () -> { try { navigateSmart("https://translate.google.com/translate?sl=auto&tl=bn&u=" + URLEncoder.encode(currentUrl, "UTF-8")); } catch (Exception ignored) {} };
            case "trans_en": return () -> { try { navigateSmart("https://translate.google.com/translate?sl=auto&tl=en&u=" + URLEncoder.encode(currentUrl, "UTF-8")); } catch (Exception ignored) {} };
            case "get_images": return () -> runJs(BrowserToolsSheet.JS_IMAGES);
            case "vid_speed": return () -> runJs("window.__vs=(window.__vs||1);const a=[0.5,1,1.5,2];window.__vs=a[(a.indexOf(window.__vs)+1)%a.length];document.querySelectorAll('video,audio').forEach(v=>v.playbackRate=window.__vs);prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Speed: '+window.__vs+'x'}));");
            case "mute_media": return () -> runJs("window.__vm=!window.__vm;document.querySelectorAll('video,audio').forEach(v=>v.muted=window.__vm);prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:window.__vm?'Muted':'Unmuted'}));");
            case "save_html": return () -> runJs("prompt('__fbv3_ipc__:'+JSON.stringify({op:'html',a:document.title||'page',b:(document.documentElement.outerHTML||'').slice(0,450000)}));");
            case "copy_url": return () -> copyClean("Clean URL", currentUrl);
            case "copy_links": return () -> runJs("const l=[...new Set([...document.querySelectorAll('a[href^=http]')].map(a=>a.href))].slice(0,80);prompt('__fbv3_ipc__:'+JSON.stringify({op:'copy',a:l.length+' Links',b:l.join('\\n')}));");
            case "no_img": return () -> {
                ConfigStore.setMediaLoadOn(this, !ConfigStore.isMediaLoadOn(this)); toolsHost.reload();
                Toast.makeText(this, "Images: " + (ConfigStore.isMediaLoadOn(this) ? "ON" : "OFF (Data Saver)"), Toast.LENGTH_SHORT).show();
            };
            case "no_hist": return () -> {
                ConfigStore.setNoHistoryOn(this, !ConfigStore.isNoHistoryOn(this));
                Toast.makeText(this, "No-History: " + (ConfigStore.isNoHistoryOn(this) ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
            };
            case "ad_hider": return () -> runJs(BrowserToolsSheet.JS_HIDER);
            case "copy_unlock": return () -> runJs("const s=document.createElement('style');s.textContent='*{user-select:text!important;-webkit-user-select:text!important;}';document.head.appendChild(s);prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Copy Unlocked ✓'}));");
            case "strip_url": return () -> toolsHost.cleanUrlReload();
            case "clear_cache": return () -> toolsHost.clearCacheNow();
            case "clear_site": return () -> runJs("try{localStorage.clear();sessionStorage.clear();prompt('__fbv3_ipc__:'+JSON.stringify({op:'toast',a:'Site Storage Cleared'}));}catch(e){}");
            case "js_console": return () -> runJs(BrowserToolsSheet.JS_CONSOLE);
            case "auto_ref": return () -> { int cur = autoRefreshSec; toolsHost.setAutoRefresh(cur == 0 ? 15 : (cur == 15 ? 30 : (cur == 30 ? 60 : 0))); };
            case "motivation": return () -> MotivationStudioEngine.showWorkingPopup(this, browserRootFrame, true);
            case "menu_setup": return () -> ViaMenuCustomizerSheet.show(this, null);
            case "bug_report": return () -> BugReportEngine.showBugCenter(this);
            case "home": return this::minimizeHome;
            case "stop_id": return () -> findViewById(R.id.btnBrStop).performClick();
            default: return () -> BrowserToolsSheet.showMaster(toolsHost);
        }
    }

    private void pickVideoFolderForBulkUpload() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), REQ_FOLDER_VIDEOS);
            Toast.makeText(this, "📁 ভিডিও ফোল্ডার সিলেক্ট করো — এরপর Meta Business Suite-এ Upload চাপো!", Toast.LENGTH_LONG).show();
        } catch (Exception e) { Toast.makeText(this, "Folder Picker Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
    }

    private void showViaTabSwitcher() {
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        items.add(new GlassSheetHelper.Item("+ New Blank Start Tab", "Search Engine & Global Bookmarks", "NEW", this::openNewBlankTab));
        for (int i = 0; i < tabs.size(); i++) {
            final int idx = i; Tab t = tabs.get(i);
            items.add(new GlassSheetHelper.Item(t.title, t.isStartPage ? "Start Page • Bookmarks" : GlassSheetHelper.shortenUrl(t.url), i == activeTabIdx ? "ACTIVE" : "OPEN", () -> switchTab(idx)));
        }
        if (tabs.size() > 1) {
            items.add(new GlassSheetHelper.Item("✕ Close Active Tab (2-Step Guard)", "Keep other open tabs", "CLOSE", () -> {
                new AlertDialog.Builder(this).setTitle("Close Tab?").setMessage("বর্তমান ট্যাবটি ক্লোজ করতে চাও?")
                    .setPositiveButton("Close", (d, w) -> closeTab(activeTabIdx)).setNegativeButton("Cancel", null).show();
            }));
        }
        GlassSheetHelper.showList(this, "Tabs (" + tabs.size() + ") • " + profileSerial + " " + profileFolder, "Frozen tab state auto-saved", items);
    }

    private final ViaCookieExplorerSheet.Callback cookieExplorerCb = new ViaCookieExplorerSheet.Callback() {
        @Override public void onOpenVault() { ProfileEditorSheet.show(BrowserActivity.this, profile, true, 3, editorCb); }
        @Override public void onReload() { WebView w = activeWebView(); if (w != null) w.reload(); }
    };

    private final ProfileEditorSheet.Callback editorCb = new ProfileEditorSheet.Callback() {
        @Override public void onSaved(JSONObject u) {
            profile = u; profileName = u.optString("name", profileName); profileFolder = u.optString("folder", profileFolder);
            updateRecentsIdentityLabel(); applyPerSlotProxy();
            for (Tab t : tabs) applyUaToSettings(t.wv.getSettings());
            Toast.makeText(BrowserActivity.this, "✅ Profile & Stealth Updated ✓", Toast.LENGTH_SHORT).show();
        }
        @Override public void onManualInjectCookies(String raw, JSONObject u) { profile = u; manualInjectCookies(raw); }
        @Override public void onExportLiveCookies() { exportLiveCookies(); }
        @Override public void onClearCookies() {
            CookieManager cm = CookieManager.getInstance();
            cm.removeAllCookies(v -> { cm.flush(); Toast.makeText(BrowserActivity.this, "Cookies Cleared!", Toast.LENGTH_SHORT).show(); WebView w = activeWebView(); if (w != null) w.reload(); });
        }
    };

    private void manualInjectCookies(String raw) {
        try {
            CookieManager cm = CookieManager.getInstance(); cm.setAcceptCookie(true);
            String s = raw.trim(); int count = 0; String cUser = "";
            if (s.startsWith("[")) {
                JSONArray arr = new JSONArray(s);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject c = arr.optJSONObject(i); if (c == null) continue;
                    String nm = c.optString("name").trim(), vl = c.optString("value").trim();
                    if (nm.isEmpty() || vl.isEmpty()) continue;
                    if ("c_user".equals(nm)) cUser = vl;
                    String dom = c.optString("domain", ".facebook.com");
                    cm.setCookie("https://" + dom.replaceFirst("^\\.", "") + "/", nm + "=" + vl + "; Domain=" + dom + "; Path=/; Secure");
                    count++;
                }
            } else {
                for (String part : s.split("[;\\r\\n]+")) {
                    int eq = part.indexOf('='); if (eq <= 0) continue;
                    String k = part.substring(0, eq).trim(), v = part.substring(eq + 1).trim();
                    if (k.isEmpty() || v.isEmpty()) continue;
                    if ("c_user".equals(k)) cUser = v;
                    cm.setCookie("https://facebook.com/", k + "=" + v + "; Domain=.facebook.com; Path=/; Secure");
                    cm.setCookie("https://web.facebook.com/", k + "=" + v + "; Domain=.facebook.com; Path=/; Secure");
                    cm.setCookie("https://m.facebook.com/", k + "=" + v + "; Domain=.facebook.com; Path=/; Secure");
                    count++;
                }
            }
            cm.flush();
            if (!cUser.isEmpty()) { profile.put("fb_uid", cUser); ProfileDatabase.updateProfile(this, profileId, new JSONObject().put("fb_uid", cUser)); }
            Toast.makeText(this, "🍪 Injected " + count + " cookies! Loading...", Toast.LENGTH_SHORT).show();
            navigateSmart(desktopMode ? "https://web.facebook.com/" : "https://m.facebook.com/");
        } catch (Exception e) { Toast.makeText(this, "Inject Err: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }

    private void exportLiveCookies() {
        CookieManager cm = CookieManager.getInstance(); cm.flush();
        String ck = cm.getCookie("https://www.facebook.com/");
        if (ck == null || ck.trim().isEmpty()) ck = cm.getCookie("https://m.facebook.com/");
        if (ck == null || ck.trim().isEmpty()) ck = cm.getCookie(currentUrl);
        if (ck != null && !ck.trim().isEmpty()) {
            try {
                profile.put("fb_cookie", ck);
                CredentialParser.Parsed ps = CredentialParser.parseLine(ck);
                if (!ps.uid.isEmpty()) { profile.put("fb_uid", ps.uid); profile.put("fb_status", "LIVE"); }
                ProfileDatabase.updateProfile(this, profileId, profile);
                copyClean("Live FB Cookies", ck);
            } catch (Exception ignored) {}
        } else Toast.makeText(this, "আগে ফেসবুকে লগইন করো!", Toast.LENGTH_LONG).show();
    }

    private WebView createWebView() {
        final WebView wv = new WebView(this);
        wv.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        wv.setLayerType(View.LAYER_TYPE_HARDWARE, null);

        WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(ConfigStore.isJsOn(this));
        ws.setDomStorageEnabled(true); ws.setDatabaseEnabled(true);
        ws.setAllowFileAccess(true); ws.setAllowContentAccess(true);
        ws.setLoadsImagesAutomatically(ConfigStore.isMediaLoadOn(this));
        ws.setSupportZoom(true); ws.setBuiltInZoomControls(true); ws.setDisplayZoomControls(false);
        ws.setUseWideViewPort(true); ws.setLoadWithOverviewMode(true);
        ws.setTextZoom(ConfigStore.getZoomPct(this));
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        ws.setMediaPlaybackRequiresUserGesture(false);
        applyUaToSettings(ws);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true); cm.setAcceptThirdPartyCookies(wv, true);

        // ZERO window.FBV3 GLOBAL JS BRIDGE! (Prevents Automated Behavior red flag on PixelScan & Facebook!)
        // LONG-PRESS CONTEXT MENU ON IMAGES / VIDEOS / LINKS!
        wv.setOnLongClickListener(v -> {
            WebView.HitTestResult res = wv.getHitTestResult();
            if (res == null || res.getExtra() == null) return false;
            int tp = res.getType();
            final String extra = res.getExtra();
            if (!extra.startsWith("http")) return false;
            if (tp == WebView.HitTestResult.IMAGE_TYPE || tp == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
                showLongPressMediaSheet(extra, false); return true;
            } else if (tp == WebView.HitTestResult.SRC_ANCHOR_TYPE) {
                boolean vid = extra.toLowerCase().contains(".mp4") || extra.contains("/reel/") || extra.contains("/videos/");
                showLongPressMediaSheet(extra, vid); return true;
            }
            return false;
        });

        wv.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                if (req == null || req.getUrl() == null) return false;
                String u = req.getUrl().toString();
                if (desktopMode && (u.startsWith("https://m.facebook.com") || u.startsWith("https://mbasic.facebook.com") || u.startsWith("https://m.youtube.com") || u.startsWith("https://mobile.x.com"))) {
                    view.loadUrl(normalizeFbDesktopUrl(u));
                    return true;
                }
                return false;
            }

            @Override public void onPageStarted(WebView view, String url, Bitmap favicon) {
                currentUrl = url;
                if (view == activeWebView()) etUrl.setText(url);
                for (Tab t : tabs) if (t.wv == view) { t.url = url; t.isStartPage = false; }
                String secJs = SecurityTemplateEngine.buildInjectionJs(BrowserActivity.this, profile, desktopMode);
                if (!secJs.isEmpty()) view.evaluateJavascript(secJs, null);
            }

            @Override public void onPageFinished(WebView view, String url) {
                progressBar.setVisibility(View.INVISIBLE);
                CookieManager.getInstance().flush();
                if (view == activeWebView()) {
                    currentUrl = url;
                    HistoryEngine.record(BrowserActivity.this, profileId, profileName, url, view.getTitle());
                    freezeTabsState();
                    for (Tab tb : tabs) if (tb.wv == view && tb.savedScrollY > 0) { final int sy = tb.savedScrollY; tb.savedScrollY = 0; view.postDelayed(() -> view.scrollTo(0, sy), 350L); }
                    if (desktopMode && url != null && !url.contains("pixelscan.net") && !url.contains("browserscan.net") && !url.contains("whoer.net")) {
                        view.evaluateJavascript("(function(){let m=document.querySelector('meta[name=viewport]');if(!m){m=document.createElement('meta');m.name='viewport';(document.head||document.documentElement).appendChild(m);}m.content='width=1280';})();", null);
                    }
                    if (nightMode) applyNightCss(view, true);
                    String persistJs = ScriptVaultEngine.buildPersistentJsForUrl(BrowserActivity.this, url);
                    if (!persistJs.isEmpty()) view.evaluateJavascript(persistJs, null);
                    String deepJs = ConfigStore.getDeepGlobalJs(BrowserActivity.this).trim();
                    if (!deepJs.isEmpty()) view.evaluateJavascript(deepJs, null);
                    if (url != null && url.toLowerCase().contains("/checkpoint/")) {
                        try { profile.put("fb_status", "SUSPENDED"); ProfileDatabase.updateProfile(BrowserActivity.this, profileId, new JSONObject().put("fb_status", "SUSPENDED")); } catch (Exception ignored) {}
                        topBar.setBackgroundColor(Color.parseColor("#7F1D1D"));
                        Toast.makeText(BrowserActivity.this, "🚨 Checkpoint Detected!", Toast.LENGTH_LONG).show();
                    }
                }
            }

            @Override public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler, String host, String realm) {
                String pu = profile.optString("proxy_user", "").trim(), pp = profile.optString("proxy_pass", "").trim();
                if (!pu.isEmpty()) handler.proceed(pu, pp); else super.onReceivedHttpAuthRequest(view, handler, host, realm);
            }
        });

        wv.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int p) {
                if (view == activeWebView()) { progressBar.setProgress(p); progressBar.setVisibility(p >= 100 ? View.INVISIBLE : View.VISIBLE); }
            }
            @Override public void onReceivedTitle(WebView view, String title) {
                String t = (title == null || title.trim().isEmpty()) ? "Facebook" : title.trim();
                currentTitle = t; for (Tab tb : tabs) if (tb.wv == view) tb.title = t;
            }
            // Internal Zero-Leak IPC Handler (__fbv3_ipc__:) — invisible to PixelScan & Facebook!
            @Override public boolean onJsPrompt(WebView view, String url, String msg, String defVal, JsPromptResult res) {
                if (msg != null && msg.startsWith("__fbv3_ipc__:")) {
                    res.confirm("ok");
                    try {
                        JSONObject j = new JSONObject(msg.substring("__fbv3_ipc__:".length()));
                        String op = j.optString("op");
                        if ("toast".equals(op)) Toast.makeText(BrowserActivity.this, j.optString("a"), Toast.LENGTH_SHORT).show();
                        else if ("copy".equals(op)) copyClean(j.optString("a", "Text"), j.optString("b", ""));
                        else if ("dl".equals(op)) MediaDownloadBypassEngine.downloadWithCleanHash(BrowserActivity.this, j.optString("a"), currentTitle, j.optString("b", "").contains("video"));
                        else if ("html".equals(op)) saveHtmlOffline(j.optString("a", "page"), j.optString("b", ""));
                    } catch (Exception ignored) {}
                    return true;
                }
                return super.onJsPrompt(view, url, msg, defVal, res);
            }
            @Override public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (!queuedFolderVideos.isEmpty()) {
                    Uri[] bulk = queuedFolderVideos.toArray(new Uri[0]);
                    queuedFolderVideos.clear(); cb.onReceiveValue(bulk);
                    Toast.makeText(BrowserActivity.this, "🎬 Auto-loaded " + bulk.length + " folder videos!", Toast.LENGTH_LONG).show();
                    return true;
                }
                if (fileUploadCallback != null) fileUploadCallback.onReceiveValue(null);
                fileUploadCallback = cb;
                Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                in.addCategory(Intent.CATEGORY_OPENABLE); in.setType("*/*");
                String[] mimes = params != null ? params.getAcceptTypes() : null;
                if (mimes != null && mimes.length > 0 && mimes[0] != null && mimes[0].contains("/")) in.putExtra(Intent.EXTRA_MIME_TYPES, mimes);
                in.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                try { startActivityForResult(Intent.createChooser(in, "Select Photo(s) / Video(s)"), REQ_FILE_CHOOSER); return true; }
                catch (Exception e) { fileUploadCallback = null; return false; }
            }
        });

        wv.setDownloadListener((url, ua, cd, mime, len) -> {
            boolean isVid = (mime != null && mime.contains("video")) || (url != null && url.toLowerCase().contains(".mp4"));
            boolean isImg = (mime != null && mime.contains("image")) || (url != null && url.toLowerCase().matches(".*\\.(jpg|jpeg|png|webp).*"));
            if (isVid || isImg) MediaDownloadBypassEngine.downloadWithCleanHash(this, url, currentTitle, isVid);
            else startDownload(url, mime);
        });
        return wv;
    }

    private void showLongPressMediaSheet(final String url, final boolean isVideo) {
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        items.add(new GlassSheetHelper.Item(
            isVideo ? "Download Video (Instant Clean MD5 Hash)" : "Download Image (Clean MD5 + Strip EXIF)",
            "Saves to Download/FB_V3/" + (isVideo ? "Videos/" : "Images/") + " ready for FB re-upload!",
            "CLEAN DL", () -> { PermissionHelper.requestIfMissing(this); MediaDownloadBypassEngine.downloadWithCleanHash(this, url, currentTitle, isVideo); }
        ));
        items.add(new GlassSheetHelper.Item("Open in New Tab", GlassSheetHelper.shortenUrl(url), "TAB", () -> openNewTab("Media", url)));
        items.add(new GlassSheetHelper.Item("Copy Clean Link (No Tracking)", "Strips fbclid, utm_* & hidden watermarks", "COPY", () -> copyClean("Clean Link", url)));
        GlassSheetHelper.showList(this, isVideo ? "Video / Link Actions" : "Image Actions", url, items);
    }

    private void saveHtmlOffline(String title, String html) {
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FB_V3/Pages");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, title.replaceAll("[^a-zA-Z0-9_-]", "_") + "_" + System.currentTimeMillis() + ".html");
            FileOutputStream fos = new FileOutputStream(out); fos.write(html.getBytes("UTF-8")); fos.close();
            Toast.makeText(this, "✅ Saved: Download/FB_V3/Pages/" + out.getName(), Toast.LENGTH_LONG).show();
        } catch (Exception e) { Toast.makeText(this, "Save Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
    }

    private void applyUaToSettings(WebSettings ws) {
        String sysUa = WebSettings.getDefaultUserAgent(this);
        SecurityTemplateEngine.applyToWebSettings(ws, profile, desktopMode, sysUa);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
    }

    private void applyNightCss(WebView wv, boolean on) {
        if (wv == null) return;
        wv.evaluateJavascript(on
            ? "(function(){let s=document.getElementById('_f3n');if(!s){s=document.createElement('style');s.id='_f3n';s.textContent='html{filter:invert(90%) hue-rotate(180deg)!important;background:#111!important;}img,video,picture,svg,canvas{filter:invert(100%) hue-rotate(180deg)!important;}';document.head.appendChild(s);}})();"
            : "(function(){let s=document.getElementById('_f3n');if(s)s.remove();})();", null);
    }

    private final BrowserToolsSheet.Host toolsHost = new BrowserToolsSheet.Host() {
        @Override public Context ctx() { return BrowserActivity.this; }
        @Override public String url() { return currentUrl; }
        @Override public String title() { return currentTitle; }
        @Override public String profileName() { return profileSerial + " • " + profileFolder; }
        @Override public JSONObject profile() { return profile; }
        @Override public boolean isDesktop() { return desktopMode; }
        @Override public boolean isNight() { return nightMode; }
        @Override public int autoRefreshSec() { return autoRefreshSec; }
        @Override public void toggleDesktop() { toggleDesktopMode(); }
        @Override public void toggleNight() { nightMode = !nightMode; ConfigStore.setNightModeOn(BrowserActivity.this, nightMode); applyNightCss(activeWebView(), nightMode); }
        @Override public void runJs(String js) { BrowserActivity.this.runJs(js); }
        @Override public void navigate(String u) { navigateSmart(u); }
        @Override public void reload() { WebView w = activeWebView(); if (w != null) { w.getSettings().setLoadsImagesAutomatically(ConfigStore.isMediaLoadOn(BrowserActivity.this)); w.reload(); } }
        @Override public void openCookies() { ViaCookieExplorerSheet.show(BrowserActivity.this, currentUrl, cookieExplorerCb); }
        @Override public void openShield() { ProfileEditorSheet.show(BrowserActivity.this, profile, true, 2, editorCb); }
        @Override public void openScripts() { ScriptVaultSheet.show(BrowserActivity.this, BrowserActivity.this::runJs, null); }
        @Override public void openHistory() {
            JSONArray h = HistoryEngine.loadForProfile(BrowserActivity.this, profileId);
            List<GlassSheetHelper.Item> items = new ArrayList<>();
            for (int i = 0; i < Math.min(25, h.length()); i++) {
                JSONObject o = h.optJSONObject(i); if (o == null) continue;
                final String u = o.optString("url");
                items.add(new GlassSheetHelper.Item(o.optString("title"), u, "GO", () -> navigateSmart(u)));
            }
            if (items.isEmpty()) { Toast.makeText(BrowserActivity.this, "No history yet", Toast.LENGTH_SHORT).show(); return; }
            items.add(new GlassSheetHelper.Item("Clear This Profile History", "", "CLEAR", () -> HistoryEngine.clearForProfile(BrowserActivity.this, profileId)));
            GlassSheetHelper.showList(BrowserActivity.this, profileSerial + " • History", "", items);
        }
        @Override public void setAutoRefresh(int sec) { handler.removeCallbacks(autoRefreshTask); autoRefreshSec = sec; if (sec > 0) handler.postDelayed(autoRefreshTask, sec * 1000L); Toast.makeText(BrowserActivity.this, "Auto-Refresh: " + (sec == 0 ? "OFF" : sec + "s"), Toast.LENGTH_SHORT).show(); }
        @Override public void cycleZoom() {
            int[] eqs = {0, 50, 100, 140}; int cur = ConfigStore.getZoomEq(BrowserActivity.this), nxt = eqs[0];
            for (int v : eqs) if (v > cur) { nxt = v; break; }
            ConfigStore.setZoomEq(BrowserActivity.this, nxt);
            WebView w = activeWebView(); if (w != null) w.getSettings().setTextZoom(ConfigStore.getZoomPct(BrowserActivity.this));
            Toast.makeText(BrowserActivity.this, "Zoom: " + ConfigStore.getZoomPct(BrowserActivity.this) + "%", Toast.LENGTH_SHORT).show();
        }
        @Override public void cycleDimmer() { float a = ConfigStore.getDimmerAlpha(BrowserActivity.this) + 0.18f; if (a > 0.65f) a = 0f; ConfigStore.setDimmerAlpha(BrowserActivity.this, a); dimmerOverlay.setAlpha(a); }
        @Override public void toggleFullscreen() { ConfigStore.setFullscreenOn(BrowserActivity.this, !ConfigStore.isFullscreenOn(BrowserActivity.this)); applyFullscreen(); }
        @Override public void setOrientation(int mode) { setRequestedOrientation(mode); }
        @Override public void copy(String lbl, String txt) { copyClean(lbl, txt); }
        @Override public void cleanUrlReload() { navigateSmart(MediaDownloadBypassEngine.cleanCopiedText(currentUrl)); }
        @Override public void openDownloads() { try { startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)); } catch (Exception ignored) {} }
        @Override public void clearCacheNow() { WebView w = activeWebView(); if (w != null) w.clearCache(true); Toast.makeText(BrowserActivity.this, "✅ Cache Cleared (Cookies Safe!)", Toast.LENGTH_SHORT).show(); }
    };

    private String findScript() {
        return "(function(){const o=document.getElementById('_f3f');if(o){o.remove();return;}const b=document.createElement('div');b.id='_f3f';b.style.cssText='position:fixed;top:8px;left:10px;right:10px;z-index:2147483647;display:flex;gap:6px;background:#0D1322;border:1.5px solid #38BDF8;border-radius:12px;padding:8px;';b.innerHTML='<input id=\"_f3q\" placeholder=\"Find...\" style=\"flex:1;background:#182032;color:#fff;border:0;border-radius:8px;padding:7px;\"><button id=\"_f3n\" style=\"background:#38BDF8;color:#04131C;border:0;border-radius:8px;padding:7px 12px;font-weight:700;\">Next</button><button id=\"_f3x\" style=\"background:#F43F5E;color:#fff;border:0;border-radius:8px;padding:7px 10px;\">X</button>';document.body.appendChild(b);const i=document.getElementById('_f3q');i.focus();document.getElementById('_f3n').onclick=()=>{if(i.value)window.find(i.value,false,false,true);};document.getElementById('_f3x').onclick=()=>b.remove();})();";
    }

    private void runJs(String js) { WebView w = activeWebView(); if (w != null && js != null) w.evaluateJavascript(js, null); }

    private void freezeTabsState() {
        if (!ConfigStore.isFreezeTabsOn(this)) return;
        try {
            JSONArray arr = new JSONArray();
            for (Tab t : tabs) {
                int sy = (t.wv != null && !t.isStartPage) ? t.wv.getScrollY() : t.savedScrollY;
                arr.put(new JSONObject().put("title", t.title).put("url", t.isStartPage ? "about:blank" : t.url).put("scrollY", sy));
            }
            profile.put("open_tabs", arr); profile.put("active_tab_idx", Math.max(0, activeTabIdx)); profile.put("desktop_mode", desktopMode);
            ProfileDatabase.updateProfile(this, profileId, new JSONObject().put("open_tabs", arr).put("active_tab_idx", Math.max(0, activeTabIdx)).put("desktop_mode", desktopMode));
        } catch (Exception ignored) {}
    }

    private void toggleDesktopMode() {
        desktopMode = !desktopMode;
        updateDesktopIconState(); rebuildBookmarksUi(); freezeTabsState();
        for (Tab t : tabs) applyUaToSettings(t.wv.getSettings());
        if (activeTabIdx >= 0 && activeTabIdx < tabs.size() && !tabs.get(activeTabIdx).isStartPage) {
            String target = normalizeFbDesktopUrl(currentUrl);
            if (!target.equals(currentUrl)) activeWebView().loadUrl(target);
            else activeWebView().reload();
        }
        Toast.makeText(this, desktopMode ? "🖥️ PC Desktop Mode ON (Sec-CH-UA + 1280px ✓)" : "📱 Mobile Mode ON (Cookies Safe ✓)", Toast.LENGTH_SHORT).show();
    }

    private WebView activeWebView() { return (activeTabIdx >= 0 && activeTabIdx < tabs.size()) ? tabs.get(activeTabIdx).wv : null; }
    private String activeTabId() { return (activeTabIdx >= 0 && activeTabIdx < tabs.size()) ? tabs.get(activeTabIdx).tabId : null; }
    private void openNewBlankTab() { Tab t = new Tab("Start Page", "about:blank", createWebView(), true, activeTabId()); tabs.add(t); switchTab(tabs.size() - 1); freezeTabsState(); }
    private void openNewTab(String title, String url) { Tab t = new Tab(title, url, createWebView(), false, activeTabId()); t.loaded = true; tabs.add(t); switchTab(tabs.size() - 1); t.wv.loadUrl(url); freezeTabsState(); }

    private void switchTab(int idx) {
        if (idx < 0 || idx >= tabs.size()) return;
        activeTabIdx = idx; Tab cur = tabs.get(idx);
        webViewHost.removeAllViews(); webViewHost.addView(cur.wv);
        if (cur.isStartPage) { viaStartPage.setVisibility(View.VISIBLE); etUrl.setText(""); currentUrl = "about:blank"; currentTitle = "Start Page"; }
        else {
            viaStartPage.setVisibility(View.GONE); etUrl.setText(cur.url); currentUrl = cur.url; currentTitle = cur.title;
            if (!cur.loaded && cur.url.startsWith("http")) { cur.loaded = true; cur.wv.loadUrl(normalizeFbDesktopUrl(cur.url)); }
        }
        btnTabCount.setText(String.valueOf(tabs.size()));
    }

    private void closeTab(int idx) {
        if (tabs.size() <= 1) return;
        Tab rem = tabs.remove(idx); try { rem.wv.destroy(); } catch (Throwable ignored) {}
        switchTab(Math.max(0, Math.min(idx, tabs.size() - 1))); freezeTabsState();
    }

    private void navigateSmart(String in) {
        if (in == null || in.isEmpty()) return;
        if (activeTabIdx < 0 || activeTabIdx >= tabs.size()) openNewBlankTab();
        Tab cur = tabs.get(activeTabIdx);
        String url;
        if (in.startsWith("http://") || in.startsWith("https://")) url = in;
        else if (in.contains(".") && !in.contains(" ")) url = "https://" + in;
        else {
            String q = in; try { q = URLEncoder.encode(in, "UTF-8"); } catch (Exception ignored) {}
            String[] eng = {"https://www.google.com/search?q=", "https://duckduckgo.com/?q=", "https://search.brave.com/search?q=", "https://www.bing.com/search?q=", "https://yandex.com/search/?text="};
            url = eng[ConfigStore.getSearchEngineIdx(this) % eng.length] + q;
        }
        url = normalizeFbDesktopUrl(url);
        cur.isStartPage = false; cur.loaded = true; cur.url = url;
        viaStartPage.setVisibility(View.GONE); etUrl.setText(url); currentUrl = url;
        cur.wv.loadUrl(url);
    }

    private void startDownload(String url, String mime) {
        if (url == null || !url.startsWith("http")) return;
        try {
            String fn = URLUtil.guessFileName(url, null, mime);
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (dm != null) {
                DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
                r.setTitle(fn); r.addRequestHeader("Referer", "https://www.facebook.com/");
                r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "FB_V3/Files/" + fn.replaceAll("[^a-zA-Z0-9._-]", "_"));
                dm.enqueue(r); Toast.makeText(this, "📥 Downloading to Download/FB_V3/Files/", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable e) { Toast.makeText(this, "DL Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
    }

    private void applyChromeTheme() {
        ThemeStudio.Spec th = ThemeStudio.active(this);
        topBar.setBackgroundColor(th.bgBar);
        viaStartPage.setBackgroundColor(th.bgMain);
        dimmerOverlay.setAlpha(ConfigStore.getDimmerAlpha(this));
        ThemeStudio.applyRimOverlay(this, rimLightOverlayBrowser);
    }

    private void applyFullscreen() {
        if (ConfigStore.isFullscreenOn(this)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
    }

    private void setupCatOrb() {
        floatingCatOrb.setVisibility(ConfigStore.isCatOrbOn(this) ? View.VISIBLE : View.GONE);
        browserRootFrame.post(() -> {
            int pw = browserRootFrame.getWidth(), ph = browserRootFrame.getHeight();
            floatingCatOrb.setX(Math.max(0, Math.min(pw - floatingCatOrb.getWidth(), ConfigStore.getOrbX(this) * (pw - floatingCatOrb.getWidth()))));
            floatingCatOrb.setY(Math.max(dp(48), Math.min(ph - floatingCatOrb.getHeight() - dp(12), ConfigStore.getOrbY(this) * (ph - floatingCatOrb.getHeight()))));
        });
        floatingCatOrb.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy, ux, uy; boolean mv;
            @Override public boolean onTouch(View v, MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: dx = v.getX() - ev.getRawX(); dy = v.getY() - ev.getRawY(); ux = ev.getRawX(); uy = ev.getRawY(); mv = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.hypot(ev.getRawX() - ux, ev.getRawY() - uy) > 10) mv = true;
                        v.setX(Math.max(0, Math.min(browserRootFrame.getWidth() - v.getWidth(), ev.getRawX() + dx)));
                        v.setY(Math.max(dp(48), Math.min(browserRootFrame.getHeight() - v.getHeight() - dp(10), ev.getRawY() + dy)));
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!mv) { floatingCatOrb.triggerReact(); showVia3PageSwipeMenu(); }
                        else ConfigStore.saveOrbPos(BrowserActivity.this, v.getX() / Math.max(1, browserRootFrame.getWidth() - v.getWidth()), v.getY() / Math.max(1, browserRootFrame.getHeight() - v.getHeight()));
                        return true;
                }
                return false;
            }
        });
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_FOLDER_VIDEOS && res == RESULT_OK && data != null && data.getData() != null) {
            queuedFolderVideos.clear();
            try {
                Uri tree = data.getData();
                Uri kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
                Cursor cur = getContentResolver().query(kids, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null);
                if (cur != null) {
                    while (cur.moveToNext()) {
                        String docId = cur.getString(0), mime = cur.getString(1);
                        if (mime != null && (mime.startsWith("video/") || mime.startsWith("image/"))) queuedFolderVideos.add(DocumentsContract.buildDocumentUriUsingTree(tree, docId));
                    }
                    cur.close();
                }
                Toast.makeText(this, "🎬 " + queuedFolderVideos.size() + " videos queued from folder! Tap Upload now.", Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(this, "Folder read err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
            return;
        }
        if (req == REQ_FILE_CHOOSER && fileUploadCallback != null) {
            Uri[] out = null;
            if (res == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    ClipData cd = data.getClipData(); out = new Uri[cd.getItemCount()];
                    for (int i = 0; i < cd.getItemCount(); i++) out[i] = cd.getItemAt(i).getUri();
                } else if (data.getData() != null) out = new Uri[]{ data.getData() };
            }
            fileUploadCallback.onReceiveValue(out); fileUploadCallback = null;
        }
    }

    @Override protected void onPause() {
        super.onPause(); freezeTabsState();
        handler.removeCallbacks(inBrowserUidSentinel);
        WebView w = activeWebView(); if (w != null) w.onPause();
        try { CookieManager.getInstance().flush(); } catch (Throwable ignored) {}
    }
    @Override protected void onResume() {
        super.onResume();
        WebView w = activeWebView(); if (w != null) w.onResume();
        handler.removeCallbacks(inBrowserUidSentinel); handler.postDelayed(inBrowserUidSentinel, 5000L);
    }

    private void minimizeHome() {
        freezeTabsState(); CookieManager.getInstance().flush();
        ConfigStore.setLastReturnedPid(this, profileId);
        Intent in = new Intent(this, MainActivity.class); in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT); startActivity(in);
    }

    private void stopAndReturn() {
        freezeTabsState(); CookieManager.getInstance().flush();
        SlotManager.stop(this, profileId); ConfigStore.setLastReturnedPid(this, profileId);
        Intent in = new Intent(this, MainActivity.class); in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT); startActivity(in);
        shutdownSlotCompletely();
    }

    private void shutdownSlotCompletely() {
        handler.removeCallbacks(autoRefreshTask); handler.removeCallbacks(inBrowserUidSentinel); handler.removeCallbacks(workingMotiWatcher);
        try { CookieManager.getInstance().flush(); } catch (Throwable ignored) {}
        if (ConfigStore.isCacheLimiterOn(this)) { WebView w = activeWebView(); if (w != null) try { w.clearCache(true); } catch (Throwable ignored) {} }
        for (Tab t : tabs) { try { t.wv.destroy(); } catch (Throwable ignored) {} }
        tabs.clear(); finishAndRemoveTask();
        handler.postDelayed(() -> android.os.Process.killProcess(android.os.Process.myPid()), 220L);
    }

    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); }

    // SMART PARENT-CHILD BACK: Page Back -> Close Tab & Jump Directly to Parent Tab -> Last Tab Double-Tap Guard!
    @Override public void onBackPressed() {
        WebView w = activeWebView();
        if (activeTabIdx >= 0 && activeTabIdx < tabs.size() && !tabs.get(activeTabIdx).isStartPage && w != null && w.canGoBack()) {
            w.goBack(); return;
        }
        if (tabs.size() > 1 && activeTabIdx >= 0 && activeTabIdx < tabs.size()) {
            Tab closing = tabs.remove(activeTabIdx);
            String parentId = closing.parentTabId;
            try { closing.wv.destroy(); } catch (Throwable ignored) {}
            int targetIdx = -1;
            if (parentId != null) {
                for (int i = 0; i < tabs.size(); i++) {
                    if (parentId.equals(tabs.get(i).tabId)) { targetIdx = i; break; }
                }
            }
            if (targetIdx < 0) targetIdx = Math.max(0, Math.min(activeTabIdx - 1, tabs.size() - 1));
            switchTab(targetIdx);
            freezeTabsState();
            Toast.makeText(this, "↩️ Tab closed (" + tabs.size() + " left)", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!ConfigStore.isDoubleTapExitOn(this)) { minimizeHome(); return; }
        long now = System.currentTimeMillis();
        if (now - lastBackTapMs < 1500L) minimizeHome();
        else { lastBackTapMs = now; Toast.makeText(this, "শেষ ট্যাব! আবার Back চাপলে হোমে যাবে", Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(autoRefreshTask); handler.removeCallbacks(inBrowserUidSentinel); handler.removeCallbacks(workingMotiWatcher);
        try { unregisterReceiver(stopReceiver); } catch (Throwable ignored) {}
        super.onDestroy();
    }
}
