package com.nexus.fbv3;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import androidx.appcompat.widget.AppCompatButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_ZIP = 901, REQ_MASTER_CFG = 902, REQ_CSV_IMPORT = 903, REQ_JS_IMPORT = 904;

    private FrameLayout rootMainFrame;
    private LinearLayout rootMain, topBar, folderStrip, studioContainer, cloudContainer, settingsContainer;
    private View viewProfiles, viewStudio, viewCloud, viewSettings, bulkBar, rimLightOverlayMain;
    private LinearLayout[] navTabs; private TextView[] navTexts; private ImageView[] navIcons;
    private TextView tvTitle, tvSub, tvTotal, tvRunning, tvLive, tvBanned, tvBulkCount;
    private SwipeRefreshLayout swipe;
    private RecyclerView rv; private LinearLayoutManager lm;
    private ProfileAdapter adapter; private Parcelable savedRvState = null;

    private JSONArray profiles = new JSONArray(), trash = new JSONArray();
    private List<String> folders = new ArrayList<>();
    private final Set<String> selectedIds = new HashSet<>();
    private String currentFolder = "All", searchQuery = "", statusFilter = "ALL";
    private boolean selectMode = false;
    private int activeTab = 0, displayHz = 60, autoCheckCursor = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable motiPopupWatcher = new Runnable() {
        @Override public void run() {
            if (ConfigStore.isMotiBannerOn(MainActivity.this)) {
                MotivationStudioEngine.showWorkingPopup(MainActivity.this, rootMainFrame, false);
            }
            handler.postDelayed(this, ConfigStore.getMotiIntervalMins(MainActivity.this) * 60000L);
        }
    };

    private volatile boolean liveBatchBusy = false;
    // Fast 5-Second Auto Live FB UID Checker (Checks ALL profiles with UIDs in parallel every 5s!)
    private final Runnable liveUidWatcher = new Runnable() {
        @Override public void run() {
            if (ConfigStore.isAutoLiveCheckerOn(MainActivity.this) && !liveBatchBusy && profiles.length() > 0) {
                final List<JSONObject> targets = new ArrayList<>();
                for (int i = 0; i < profiles.length(); i++) {
                    JSONObject o = profiles.optJSONObject(i);
                    if (o != null && o.optString("fb_uid", "").trim().matches("^\\d{5,25}$")) targets.add(o);
                }
                if (!targets.isEmpty()) {
                    liveBatchBusy = true;
                    new Thread(() -> {
                        final boolean[] changed = {false};
                        ExecutorService pool = Executors.newFixedThreadPool(Math.min(8, targets.size()));
                        for (final JSONObject o : targets) {
                            pool.submit(() -> {
                                String uid = o.optString("fb_uid").trim(), oldSt = o.optString("fb_status");
                                String st = FbLiveChecker.checkUidLive(uid);
                                if (!st.equals(oldSt) && ("LIVE".equals(st) || "SUSPENDED".equals(st))) {
                                    try { ProfileDatabase.updateProfile(getApplicationContext(), o.optString("id"), new JSONObject().put("fb_status", st)); changed[0] = true; } catch (Exception ignored) {}
                                }
                            });
                        }
                        pool.shutdown();
                        try { pool.awaitTermination(8, java.util.concurrent.TimeUnit.SECONDS); } catch (Exception ignored) {}
                        liveBatchBusy = false;
                        if (changed[0]) handler.post(() -> { reload(); refresh(); });
                    }).start();
                }
            }
            handler.postDelayed(this, ConfigStore.getAutoLiveCheckSec(MainActivity.this) * 1000L);
        }
    };

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private void copy(String lbl, String val) {
        if (val == null || val.isEmpty()) return;
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(lbl, val));
        Toast.makeText(this, "📋 " + lbl + " কপি হয়েছে ✓", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        displayHz = RefreshRateHelper.forceMaxHz(this);
        setContentView(R.layout.activity_main);

        rootMainFrame = findViewById(R.id.rootMainFrame);
        rootMain = findViewById(R.id.rootMain); topBar = findViewById(R.id.topBar);
        rimLightOverlayMain = findViewById(R.id.rimLightOverlayMain);
        viewProfiles = findViewById(R.id.viewProfiles); viewStudio = findViewById(R.id.viewStudio);
        viewCloud = findViewById(R.id.viewCloud); viewSettings = findViewById(R.id.viewSettings);
        bulkBar = findViewById(R.id.bulkBar); folderStrip = findViewById(R.id.folderStrip);
        studioContainer = findViewById(R.id.studioContainer); cloudContainer = findViewById(R.id.cloudContainer); settingsContainer = findViewById(R.id.settingsContainer);

        tvTitle = findViewById(R.id.tvTitle); tvSub = findViewById(R.id.tvSub);
        tvTotal = findViewById(R.id.tvTotal); tvRunning = findViewById(R.id.tvRunning);
        tvLive = findViewById(R.id.tvLive); tvBanned = findViewById(R.id.tvBanned); tvBulkCount = findViewById(R.id.tvBulkCount);

        navTabs = new LinearLayout[]{ findViewById(R.id.navProfiles), findViewById(R.id.navStudio), findViewById(R.id.navCloud), findViewById(R.id.navSettings) };
        navTexts = new TextView[]{ findViewById(R.id.txNav0), findViewById(R.id.txNav1), findViewById(R.id.txNav2), findViewById(R.id.txNav3) };
        navIcons = new ImageView[]{ findViewById(R.id.icNav0), findViewById(R.id.icNav1), findViewById(R.id.icNav2), findViewById(R.id.icNav3) };

        swipe = findViewById(R.id.swipe); rv = findViewById(R.id.rvProfiles);
        lm = new LinearLayoutManager(this); rv.setLayoutManager(lm);
        adapter = new ProfileAdapter(this, new ProfileAdapter.Listener() {
            @Override public void onOpen(JSONObject p) { openProfile(p); }
            @Override public void onStop(JSONObject p) { stopProfile(p); }
            @Override public void onCookies(JSONObject p) { openEditor(p, 3); }
            @Override public void onShield(JSONObject p) { openEditor(p, 2); }
            @Override public void onMenu(JSONObject p) { showProfileSheet(p); }
            @Override public void onSelect(String pid, boolean ch) { if (ch) selectedIds.add(pid); else selectedIds.remove(pid); tvBulkCount.setText(String.valueOf(selectedIds.size())); }
            @Override public void onLongPress(String pid) { selectMode = true; selectedIds.add(pid); refresh(); }
        });
        rv.setAdapter(adapter);

        swipe.setOnRefreshListener(() -> { reload(); refresh(); swipe.setRefreshing(false); });
        ((EditText) findViewById(R.id.etSearch)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { searchQuery = s.toString().trim().toLowerCase(); bindList(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.btnTopSlots).setOnClickListener(v -> showActiveSlotsSheet());
        findViewById(R.id.btnTopSelect).setOnClickListener(v -> { selectMode = !selectMode; if (!selectMode) selectedIds.clear(); refresh(); });
        findViewById(R.id.btnTopJson).setOnClickListener(v -> openMasterConfigSheet());
        tvTitle.setOnLongClickListener(v -> { HapticEngine.tap(this, v); DeepHackerConsoleSheet.show(this, () -> { applyTheme(); reload(); refresh(); if (activeTab == 3) renderSettingsTab(); }); return true; });
        findViewById(R.id.btnTopTrash).setOnClickListener(v -> showTrashSheet());

        findViewById(R.id.btnFolderMenu).setOnClickListener(v -> showFolderSheet());
        findViewById(R.id.btnBulkAll).setOnClickListener(v -> {
            List<JSONObject> f = filtered();
            if (selectedIds.size() == f.size()) selectedIds.clear();
            else { selectedIds.clear(); for (JSONObject o : f) selectedIds.add(o.optString("id")); }
            refresh();
        });
        findViewById(R.id.btnBulkEdit).setOnClickListener(v -> showBulkEditSheet());
        findViewById(R.id.btnBulkSheet).setOnClickListener(v -> showBulkSheetImportExport());
        findViewById(R.id.btnBulkCheck).setOnClickListener(v -> runBatchUidCheck(selectedOrFiltered()));

        findViewById(R.id.boxTotal).setOnClickListener(v -> { statusFilter = "ALL"; bindList(); });
        findViewById(R.id.boxRunning).setOnClickListener(v -> { statusFilter = "RUNNING"; bindList(); });
        findViewById(R.id.boxLive).setOnClickListener(v -> { statusFilter = "LIVE"; bindList(); });
        findViewById(R.id.boxBanned).setOnClickListener(v -> { statusFilter = "SUSPENDED"; bindList(); });
        findViewById(R.id.btnNewProfile).setOnClickListener(v -> showCreateDialog());

        for (int i = 0; i < 4; i++) { final int idx = i; navTabs[i].setOnClickListener(v -> { HapticEngine.tap(this, v); switchTab(idx); }); }

        reload(); applyTheme(); switchTab(0);
        handler.postDelayed(() -> PermissionHelper.requestIfMissing(MainActivity.this), 700L);
        handler.postDelayed(liveUidWatcher, 5000L);
        handler.postDelayed(motiPopupWatcher, ConfigStore.getMotiIntervalMins(this) * 60000L);
    }

    private void openEditor(JSONObject p, int tab) {
        ProfileEditorSheet.show(this, p, false, tab, new ProfileEditorSheet.Callback() {
            @Override public void onSaved(JSONObject u) { reload(); refresh(); }
            @Override public void onManualInjectCookies(String r, JSONObject u) { reload(); refresh(); }
            @Override public void onExportLiveCookies() {}
            @Override public void onClearCookies() {}
        });
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(liveUidWatcher);
    }

    @Override protected void onResume() {
        super.onResume(); SlotManager.pruneDeadSlots(this); reload();
        handler.removeCallbacks(liveUidWatcher); handler.postDelayed(liveUidWatcher, 5000L);
        String ret = ConfigStore.consumeLastReturnedPid(this);
        if (!ret.isEmpty()) {
            adapter.setHighlight(ret); refresh();
            int idx = adapter.indexOf(ret); if (idx >= 0) rv.scrollToPosition(idx);
        } else {
            refresh(); if (savedRvState != null) rv.post(() -> lm.onRestoreInstanceState(savedRvState));
        }
    }

    private void applyTheme() {
        ThemeStudio.Spec th = ThemeStudio.active(this);
        Typeface tf = ThemeStudio.font(this);
        android.graphics.drawable.Drawable hd = ThemeStudio.loadBackdrop(this, th);
        if (hd != null) rootMain.setBackground(hd); else rootMain.setBackgroundColor(th.bgMain);
        topBar.setBackgroundColor(th.bgBar);
        tvTitle.setTextColor(th.txtMain); tvSub.setTextColor(th.accent);
        ThemeStudio.applyFontRecursive(rootMain, tf);
        ThemeStudio.applyRimOverlay(this, rimLightOverlayMain);
        updateDockHighlight();
    }

    private void updateDockHighlight() {
        ThemeStudio.Spec th = ThemeStudio.active(this);
        for (int i = 0; i < 4; i++) {
            boolean act = (i == activeTab);
            navTabs[i].setBackgroundResource(act ? R.drawable.bg_dock_active : 0);
            navTexts[i].setTextColor(act ? th.accent : th.txtMuted);
            navIcons[i].setColorFilter(act ? th.accent : th.txtMuted);
        }
    }

    private void reload() {
        profiles = ProfileDatabase.loadProfiles(this);
        if (profiles.length() == 0) {
            for (int i = 1; i <= 3; i++) profiles.put(ProfileDatabase.createProfile(this, i, "FB Pages"));
            ProfileDatabase.saveProfiles(this, profiles);
        }
        trash = ProfileDatabase.loadTrash(this);
        folders = ProfileDatabase.loadFolders(this);
    }

    private void switchTab(int idx) {
        activeTab = idx;
        viewProfiles.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        viewStudio.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        viewCloud.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        viewSettings.setVisibility(idx == 3 ? View.VISIBLE : View.GONE);
        updateDockHighlight();
        if (idx == 0) refresh();
        else if (idx == 1) renderStudioTab();
        else if (idx == 2) renderCloudTab();
        else renderSettingsTab();
    }

    private void refresh() {
        int live = 0, banned = 0, run = 0;
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i); if (o == null) continue;
            if (SlotManager.isRunning(this, o.optString("id"))) run++;
            String st = o.optString("fb_status", "READY");
            if ("LIVE".equals(st)) live++; else if ("SUSPENDED".equals(st)) banned++;
        }
        String chkTag = ConfigStore.isAutoLiveCheckerOn(this) ? (" • LiveCheck " + ConfigStore.getAutoLiveCheckSec(this) + "s") : "";
        tvSub.setText("Chrome " + displayHz + "Hz • " + run + "/10 Active" + chkTag);
        tvTotal.setText(String.valueOf(profiles.length())); tvRunning.setText(String.valueOf(run));
        tvLive.setText(String.valueOf(live)); tvBanned.setText(String.valueOf(banned));
        bulkBar.setVisibility(selectMode ? View.VISIBLE : View.GONE);
        tvBulkCount.setText(String.valueOf(selectedIds.size()));
        renderFolders(); bindList();
    }

    private void renderFolders() {
        folderStrip.removeAllViews();
        ThemeStudio.Spec th = ThemeStudio.active(this); Typeface tf = ThemeStudio.font(this); float d = getResources().getDisplayMetrics().density;
        for (final String f : folders) {
            AppCompatButton b = new AppCompatButton(this); b.setText(f); b.setAllCaps(false); b.setTextSize(11.5f); b.setTypeface(tf, Typeface.BOLD);
            b.setMinHeight(0); b.setMinWidth(0); b.setIncludeFontPadding(false); b.setPadding(dp(13), dp(6), dp(13), dp(6));
            boolean act = f.equals(currentFolder);
            b.setTextColor(act ? Color.WHITE : th.txtMuted);
            b.setBackground(ThemeStudio.pill(act ? th.accent : th.cardTop, act ? 0 : th.border, d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(32));
            lp.setMargins(0, 0, dp(6), 0); b.setLayoutParams(lp);
            b.setOnClickListener(v -> { currentFolder = f; renderFolders(); bindList(); });
            folderStrip.addView(b);
        }
    }

    private List<JSONObject> filtered() {
        List<JSONObject> out = new ArrayList<>();
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i); if (o == null) continue;
            if (!"All".equals(currentFolder) && !currentFolder.equals(o.optString("folder", "FB Pages"))) continue;
            String st = o.optString("fb_status", "READY");
            if ("RUNNING".equals(statusFilter) && !SlotManager.isRunning(this, o.optString("id"))) continue;
            if ("LIVE".equals(statusFilter) && !"LIVE".equals(st)) continue;
            if ("SUSPENDED".equals(statusFilter) && !"SUSPENDED".equals(st)) continue;
            if (!searchQuery.isEmpty()) {
                String hay = (o.optString("name") + " " + o.optString("fb_uid") + " " + o.optString("note") + " " + o.optString("fb_proxy")).toLowerCase();
                if (!hay.contains(searchQuery)) continue;
            }
            out.add(o);
        }
        return out;
    }

    private List<JSONObject> selectedOrFiltered() {
        List<JSONObject> f = filtered();
        if (!selectMode || selectedIds.isEmpty()) return f;
        List<JSONObject> out = new ArrayList<>();
        for (JSONObject o : f) if (selectedIds.contains(o.optString("id"))) out.add(o);
        return out;
    }

    private void bindList() { adapter.submit(filtered(), selectMode, selectedIds); }

    private void openProfile(JSONObject p) {
        if (FbLiveChecker.isBlockedBySimGuard(this, p)) {
            Toast.makeText(this, "⛔ SIM/Wi-Fi IP Blocked! Turn ON VPN or assign Proxy first.", Toast.LENGTH_LONG).show();
            return;
        }
        if ("SUSPENDED".equals(p.optString("fb_status"))) {
            Toast.makeText(this, "⚠️ Warning: This UID was flagged SUSPENDED! Opening carefully...", Toast.LENGTH_LONG).show();
        }
        if (lm != null) savedRvState = lm.onSaveInstanceState();
        int slot = SlotManager.allocate(this, p.optString("id"));
        try { String nowT = ProfileDatabase.bdTime(); int rc = p.optInt("run_count", 0) + 1; p.put("last_opened", nowT); p.put("run_count", rc); ProfileDatabase.updateProfile(this, p.optString("id"), new JSONObject().put("last_opened", nowT).put("run_count", rc)); } catch (Exception ignored) {}
        if (slot < 1) { Toast.makeText(this, "All 10 slots running — stop one from Active Slots!", Toast.LENGTH_LONG).show(); return; }
        Intent in = new Intent(this, SlotManager.slotClass(slot));
        in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        JSONObject latestP = ProfileDatabase.getProfileById(this, p.optString("id"));
        in.putExtra("profile_json", (latestP != null ? latestP : p).toString());
        startActivity(in);
    }

    private void stopProfile(JSONObject p) {
        String pid = p.optString("id"); int slot = SlotManager.stop(this, pid);
        if (slot > 0) {
            Intent br = new Intent(BrowserActivity.ACTION_STOP_SLOT);
            br.setPackage(getPackageName()); br.putExtra("pid", pid); br.putExtra("slot", slot);
            sendBroadcast(br); killTask(slot);
        }
        refresh();
    }

    private void killTask(int slot) {
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            if (am != null) {
                String cls = SlotManager.slotClass(slot).getName();
                for (ActivityManager.AppTask t : am.getAppTasks()) {
                    ActivityManager.RecentTaskInfo info = t.getTaskInfo();
                    if (info != null && info.baseIntent != null && info.baseIntent.getComponent() != null && cls.equals(info.baseIntent.getComponent().getClassName())) t.finishAndRemoveTask();
                }
            }
        } catch (Throwable ignored) {}
    }

    private void showActiveSlotsSheet() {
        List<String> pids = SlotManager.runningPids(this);
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        for (String pid : pids) {
            for (int i = 0; i < profiles.length(); i++) {
                JSONObject o = profiles.optJSONObject(i);
                if (o != null && pid.equals(o.optString("id"))) items.add(new GlassSheetHelper.Item(o.optString("name"), "UID: " + o.optString("fb_uid", "Not Set"), "OPEN", () -> openProfile(o)));
            }
        }
        if (items.isEmpty()) { Toast.makeText(this, "No active profiles (0/10)", Toast.LENGTH_SHORT).show(); return; }
        items.add(new GlassSheetHelper.Item("Stop ALL Running Slots", "Terminate all background browser processes", "STOP ALL", () -> {
            SlotManager.stopAll(this);
            Intent br = new Intent(BrowserActivity.ACTION_STOP_SLOT); br.setPackage(getPackageName()); br.putExtra("stop_all", true); sendBroadcast(br);
            for (int s = 1; s <= 10; s++) killTask(s);
            refresh();
        }));
        GlassSheetHelper.showList(this, "Running Profiles (" + (items.size() - 1) + "/10)", "Isolated Chromium slots", items);
    }

    private void showProfileSheet(final JSONObject p) {
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        items.add(new GlassSheetHelper.Item("Edit Profile (Overview / Proxy / Shield / Cookies)", "Full 4-tab Telegram Glass editor", "EDIT", () -> openEditor(p, 0)));
        items.add(new GlassSheetHelper.Item("Switch Security Template (Real / Balanced / Strict)", "Current: " + p.optString("sec_mode", "REAL"), "SHIELD", () -> openEditor(p, 2)));
        items.add(new GlassSheetHelper.Item("Check FB UID Live Status Now", "Instant Graph check without opening browser", "CHECK", () -> { List<JSONObject> o = new ArrayList<>(); o.add(p); runBatchUidCheck(o); }));
        items.add(new GlassSheetHelper.Item("Move to Trash", "Safe move (restorable later)", "TRASH", () -> { Set<String> s = new HashSet<>(); s.add(p.optString("id")); moveToTrash(s); }));
        GlassSheetHelper.showList(this, p.optString("name"), p.optString("fp_code") + " • " + p.optString("sec_mode", "REAL"), items);
    }

    private void showFolderSheet() {
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        items.add(new GlassSheetHelper.Item("Create New Folder", "Organize pages, reels & warmup IDs", "NEW", () -> {
            final EditText et = new EditText(this); et.setHint("Folder Name...");
            new AlertDialog.Builder(this).setTitle("New Folder").setView(et).setPositiveButton("Create", (d, w) -> {
                String nm = et.getText().toString().trim();
                if (!nm.isEmpty() && !folders.contains(nm)) { folders.add(nm); ProfileDatabase.saveFolders(this, folders); renderFolders(); }
            }).setNegativeButton("Cancel", null).show();
        }));
        items.add(new GlassSheetHelper.Item("1-Click Smart Reorder (LIVE / Recent / A-Z / 1..N)", "উল্টাপাল্টা প্রোফাইল ১ ক্লিকে সুন্দর করে সাজাও", "ORDER", () -> {
            List<GlassSheetHelper.Item> ro = new ArrayList<>();
            ro.add(new GlassSheetHelper.Item("Sort LIVE Profiles First", "সব LIVE অ্যাকাউন্ট ওপরে আনো ও ১..N রিনাম্বার করো", "LIVE", () -> { Toast.makeText(this, ProfileDatabase.organizeFolder(this, currentFolder, "SORT_LIVE"), Toast.LENGTH_SHORT).show(); reload(); refresh(); }));
            ro.add(new GlassSheetHelper.Item("Sort Most Used / Recent First", "বেশি ব্যবহৃত প্রোফাইল ওপরে আনো", "RECENT", () -> { Toast.makeText(this, ProfileDatabase.organizeFolder(this, currentFolder, "SORT_RECENT"), Toast.LENGTH_SHORT).show(); reload(); refresh(); }));
            ro.add(new GlassSheetHelper.Item("Sort A -> Z Alphabetically", "নাম অনুযায়ী A থেকে Z সাজাও", "A-Z", () -> { Toast.makeText(this, ProfileDatabase.organizeFolder(this, currentFolder, "SORT_AZ"), Toast.LENGTH_SHORT).show(); reload(); refresh(); }));
            ro.add(new GlassSheetHelper.Item("Clean & Renumber Serials (1, 2, 3...)", "গ্যাপ ছাড়া সিরিয়াল ১ থেকে সাজাও", "1..N", () -> { Toast.makeText(this, ProfileDatabase.organizeFolder(this, currentFolder, "RENUMBER"), Toast.LENGTH_SHORT).show(); reload(); refresh(); }));
            ro.add(new GlassSheetHelper.Item("Manual Reorder (Move Up / Down / Top)", "নিজের হাতে যেকোনো প্রোফাইল ওপরে-নিচে সরাও", "MANUAL", this::showManualProfileReorderSheet));
            GlassSheetHelper.showList(this, "Reorder [" + currentFolder + "]", "1-Click বা Manual অর্ডারিং", ro);
        }));
        items.add(new GlassSheetHelper.Item("Move Suspended IDs to Trash", "Clean dead IDs from [" + currentFolder + "]", "CLEAN", () -> { Toast.makeText(this, ProfileDatabase.organizeFolder(this, currentFolder, "TRASH_DEAD"), Toast.LENGTH_SHORT).show(); reload(); refresh(); }));
        GlassSheetHelper.showList(this, "Folder Manager", "Current: " + currentFolder, items);
    }


    private void showManualProfileReorderSheet() {
        List<JSONObject> list = filtered();
        if (list.isEmpty()) { Toast.makeText(this, "No profiles in folder", Toast.LENGTH_SHORT).show(); return; }
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            final JSONObject p = list.get(i);
            final String pid = p.optString("id"), nm = p.optString("name");
            items.add(new GlassSheetHelper.Item((i + 1) + ". " + nm, "ট্যাপ করে Top / Up / Down সরাও", "MOVE", () -> {
                List<GlassSheetHelper.Item> mv = new ArrayList<>();
                mv.add(new GlassSheetHelper.Item("Pin to #1 (Top)", nm, "TOP", () -> { ProfileDatabase.moveProfileOrder(this, currentFolder, pid, -999); reload(); refresh(); showManualProfileReorderSheet(); }));
                mv.add(new GlassSheetHelper.Item("Move Up 1 Step (▲)", nm, "UP", () -> { ProfileDatabase.moveProfileOrder(this, currentFolder, pid, -1); reload(); refresh(); showManualProfileReorderSheet(); }));
                mv.add(new GlassSheetHelper.Item("Move Down 1 Step (▼)", nm, "DOWN", () -> { ProfileDatabase.moveProfileOrder(this, currentFolder, pid, 1); reload(); refresh(); showManualProfileReorderSheet(); }));
                GlassSheetHelper.showList(this, "Move: " + nm, "", mv);
            }));
        }
        GlassSheetHelper.showList(this, "Manual Profile Reorder [" + currentFolder + "]", "যেকোনো প্রোফাইলে ট্যাপ করে পজিশন বদলাও", items);
    }

    private void showBulkEditSheet() {
        final Set<String> ids = new HashSet<>(); for (JSONObject o : selectedOrFiltered()) ids.add(o.optString("id"));
        if (ids.isEmpty()) return;
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        items.add(new GlassSheetHelper.Item("Multi-Open Selected Profiles (" + Math.min(10, ids.size()) + " Slots)", "এক ক্লিকে সিলেক্টেড সব প্রোফাইল আলাদা আলাদা আইসোলেটেড স্লটে ওপেন করো", "LAUNCH", () -> {
            List<JSONObject> toLaunch = new ArrayList<>();
            for (JSONObject o : selectedOrFiltered()) if (ids.contains(o.optString("id")) && toLaunch.size() < 10) toLaunch.add(o);
            int delay = ConfigStore.getMultiOpenDelayMs(this);
            Toast.makeText(this, "🚀 Multi-Opening " + toLaunch.size() + " isolated profiles...", Toast.LENGTH_SHORT).show();
            for (int i = 0; i < toLaunch.size(); i++) {
                final JSONObject target = toLaunch.get(i);
                handler.postDelayed(() -> openProfile(target), (long) i * delay);
            }
        }));
        items.add(new GlassSheetHelper.Item("Bulk Set Security Template (Real / Balanced / Strict)", "Apply chosen anti-detect preset to " + ids.size() + " profiles", "SHIELD", () -> {
            List<GlassSheetHelper.Item> sm = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                final String m = SecurityTemplateEngine.MODES[i];
                sm.add(new GlassSheetHelper.Item(SecurityTemplateEngine.MODE_LABELS[i], "Apply to " + ids.size() + " profiles", m, () -> {
                    try { ProfileDatabase.bulkApply(this, ids, new JSONObject().put("sec_mode", m), null); reload(); refresh(); Toast.makeText(this, "✅ Set " + m, Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
                }));
            }
            GlassSheetHelper.showList(this, "Bulk Security Template", "1-click switch", sm);
        }));
        items.add(new GlassSheetHelper.Item("Bulk Rename Prefix", "Prefix #1, #2, #3...", "NAME", () -> {
            final EditText et = new EditText(this); et.setHint("Prefix (e.g. FB-Reels)");
            new AlertDialog.Builder(this).setTitle("Bulk Rename").setView(et).setPositiveButton("Apply", (d, w) -> { ProfileDatabase.bulkApply(this, ids, null, et.getText().toString().trim()); reload(); refresh(); }).show();
        }));
        items.add(new GlassSheetHelper.Item("Bulk Move to Folder", "Move selected profiles together", "MOVE", () -> {
            List<GlassSheetHelper.Item> fc = new ArrayList<>();
            for (final String f : folders) if (!"All".equals(f)) fc.add(new GlassSheetHelper.Item(f, "Move here", "GO", () -> { try { ProfileDatabase.bulkApply(this, ids, new JSONObject().put("folder", f), null); reload(); refresh(); } catch (Exception ignored) {} }));
            GlassSheetHelper.showList(this, "Move to Folder", "Target folder", fc);
        }));
        items.add(new GlassSheetHelper.Item("Bulk Set Proxy", "Assign HTTP/SOCKS5 proxy to all selected", "PROXY", () -> {
            final EditText et = new EditText(this); et.setHint("host:port or socks5://host:port (empty = clear)");
            new AlertDialog.Builder(this).setTitle("Bulk Proxy").setView(et).setPositiveButton("Apply", (d, w) -> {
                String pv = et.getText().toString().trim();
                try { ProfileDatabase.bulkApply(this, ids, new JSONObject().put("fb_proxy", pv).put("proxy_type", pv.isEmpty() ? "None" : (pv.startsWith("socks") ? "SOCKS5" : "HTTP")), null); reload(); refresh(); } catch (Exception ignored) {}
            }).show();
        }));
        items.add(new GlassSheetHelper.Item("Bulk Desktop / Mobile Mode", "Toggle default view mode", "VIEW", () -> {
            List<GlassSheetHelper.Item> vm = new ArrayList<>();
            vm.add(new GlassSheetHelper.Item("Desktop Mode Default", "PC view", "PC", () -> { try { ProfileDatabase.bulkApply(this, ids, new JSONObject().put("desktop_mode", true), null); reload(); refresh(); } catch (Exception ignored) {} }));
            vm.add(new GlassSheetHelper.Item("Mobile Mode Default", "Phone view", "MOB", () -> { try { ProfileDatabase.bulkApply(this, ids, new JSONObject().put("desktop_mode", false), null); reload(); refresh(); } catch (Exception ignored) {} }));
            GlassSheetHelper.showList(this, "Bulk View Mode", "", vm);
        }));
        items.add(new GlassSheetHelper.Item("Move Selected to Trash", "Send " + ids.size() + " profiles to Trash", "TRASH", () -> { moveToTrash(ids); selectedIds.clear(); selectMode = false; refresh(); }));
        GlassSheetHelper.showList(this, "Bulk Editor (" + ids.size() + " Profiles)", "1-click multi-profile control", items);
    }

    private void showBulkSheetImportExport() {
        final List<JSONObject> list = selectedOrFiltered();
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        items.add(new GlassSheetHelper.Item("Import from CSV / TXT / JSON File", "Excel / Google Sheets (.csv) বা Combo ফাইল ইমপোর্ট করো", "FILE", () -> {
            Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT); in.addCategory(Intent.CATEGORY_OPENABLE); in.setType("*/*");
            startActivityForResult(Intent.createChooser(in, "Select CSV / TXT / JSON"), REQ_CSV_IMPORT);
        }));
        items.add(new GlassSheetHelper.Item("Paste Bulk Combo / CSV / JSON", "uid|pass|2fa|cookie|proxy বা CSV লাইন পেস্ট করো", "PASTE", () -> {
            final EditText et = new EditText(this); et.setHint("Paste uid|pass|2fa|cookie|proxy or CSV lines..."); et.setMinLines(6);
            new AlertDialog.Builder(this).setTitle("Bulk Import").setView(et).setPositiveButton("Import", (d, w) -> {
                int n = ProfileDatabase.bulkImportText(this, et.getText().toString(), "All".equals(currentFolder) ? "FB Pages" : currentFolder);
                reload(); refresh(); Toast.makeText(this, "✅ Imported " + n + " profiles!", Toast.LENGTH_LONG).show();
            }).setNegativeButton("Cancel", null).show();
        }));
        items.add(new GlassSheetHelper.Item("Export Selected " + list.size() + " Profiles + Cookies ZIP", "শুধু সিলেক্টেড প্রোফাইল ও তাদের সেশন কুকি পোর্টেবল ZIP বানাও", "ZIP", () -> new Thread(() -> { try { File f = BackupZipEngine.exportSelectedProfilesZip(this, list); handler.post(() -> Toast.makeText(this, "✅ Exported: " + f.getName(), Toast.LENGTH_LONG).show()); } catch (Exception e) { handler.post(() -> Toast.makeText(this, "❌ " + e.getMessage(), Toast.LENGTH_SHORT).show()); } }).start()));
        items.add(new GlassSheetHelper.Item("Export CSV Sheet (" + list.size() + " Profiles)", "Excel/Google Sheets রেডি ফাইল Download/FB_V3_Sheets-এ সেভ", "CSV", () -> {
            try { File f = ProfileDatabase.exportCsvSheet(this, list); Toast.makeText(this, "✅ Saved: " + f.getName(), Toast.LENGTH_LONG).show(); }
            catch (Exception e) { Toast.makeText(this, "❌ " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
        }));
        items.add(new GlassSheetHelper.Item("Copy Combo (uid|pass|2fa|cookie|proxy)", "Selected " + list.size() + " profiles", "COMBO", () -> copy("FB Combos", ProfileDatabase.exportText(list, "COMBO"))));
        items.add(new GlassSheetHelper.Item("Copy Cookies Only", "Clean cookie strings", "COOKIE", () -> copy("Cookies", ProfileDatabase.exportText(list, "COOKIE"))));
        items.add(new GlassSheetHelper.Item("Copy JSON Array", "Full structured JSON", "JSON", () -> copy("FB V3 JSON", ProfileDatabase.exportText(list, "JSON"))));
        GlassSheetHelper.showList(this, "Sheet & Bulk Import / Export", "Target: " + list.size() + " profiles", items);
    }

    private void showCreateDialog() {
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        final EditText etCnt = new EditText(this); etCnt.setHint("How many profiles? (1-50)"); etCnt.setText("1");
        final EditText etPaste = new EditText(this); etPaste.setHint("Or paste uid|pass|2fa|cookie (optional)");
        final Spinner sp = new Spinner(this);
        List<String> fo = new ArrayList<>(); for (String f : folders) if (!"All".equals(f)) fo.add(f);
        if (fo.isEmpty()) fo.add("FB Pages");
        sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, fo));
        lay.addView(etCnt); lay.addView(etPaste); lay.addView(sp);

        new AlertDialog.Builder(this).setTitle("New Profile").setView(lay).setPositiveButton("Create", (d, w) -> {
            String folder = sp.getSelectedItem().toString(), raw = etPaste.getText().toString().trim();
            if (!raw.isEmpty()) { int n = ProfileDatabase.bulkImportText(this, raw, folder); reload(); refresh(); Toast.makeText(this, "✅ Imported " + n, Toast.LENGTH_SHORT).show(); }
            else {
                int cnt = 1; try { cnt = Math.max(1, Math.min(50, Integer.parseInt(etCnt.getText().toString().trim()))); } catch (Exception ignored) {}
                int ser = ProfileDatabase.nextSerial(profiles, trash); JSONObject last = null;
                for (int i = 0; i < cnt; i++) { last = ProfileDatabase.createProfile(this, ser++, folder); profiles.put(last); }
                ProfileDatabase.saveProfiles(this, profiles); reload(); refresh();
                if (cnt == 1 && last != null) openEditor(last, 0);
            }
        }).setNegativeButton("Cancel", null).show();
    }

    private void runBatchUidCheck(final List<JSONObject> list) {
        if (list.isEmpty()) return;
        Toast.makeText(this, "Checking " + list.size() + " FB UIDs...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            ExecutorService pool = Executors.newFixedThreadPool(Math.min(8, list.size()));
            for (final JSONObject o : list) {
                pool.submit(() -> {
                    String st = FbLiveChecker.checkUidLive(o.optString("fb_uid"));
                    try { ProfileDatabase.updateProfile(getApplicationContext(), o.optString("id"), new JSONObject().put("fb_status", st)); } catch (Exception ignored) {}
                });
            }
            pool.shutdown(); try { pool.awaitTermination(15, java.util.concurrent.TimeUnit.SECONDS); } catch (Exception ignored) {}
            handler.post(() -> { reload(); refresh(); Toast.makeText(MainActivity.this, "✅ Live FB UID Audit Done!", Toast.LENGTH_SHORT).show(); });
        }).start();
    }

    private void moveToTrash(final Set<String> ids) {
        if (ConfigStore.isDoubleTapExitOn(this)) {
            new AlertDialog.Builder(this).setTitle("Move to Trash? (2-Step Guard)").setMessage(ids.size() + "টি প্রোফাইল Trash-এ সরাতে চাও?").setPositiveButton("Move", (d, w) -> performMoveToTrash(ids)).setNegativeButton("Cancel", null).show();
            return;
        }
        performMoveToTrash(ids);
    }
    private void performMoveToTrash(Set<String> ids) {
        JSONArray keep = new JSONArray();
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i); if (o == null) continue;
            if (ids.contains(o.optString("id"))) trash.put(o); else keep.put(o);
        }
        ProfileDatabase.saveProfiles(this, keep); ProfileDatabase.saveTrash(this, trash); reload(); refresh();
    }

    private void showTrashSheet() {
        if (trash.length() == 0) { Toast.makeText(this, "Trash is empty", Toast.LENGTH_SHORT).show(); return; }
        List<GlassSheetHelper.Item> items = new ArrayList<>();
        items.add(new GlassSheetHelper.Item("Restore All (" + trash.length() + ")", "Return all profiles to list", "RESTORE", () -> {
            for (int i = 0; i < trash.length(); i++) profiles.put(trash.optJSONObject(i));
            ProfileDatabase.saveProfiles(this, profiles); ProfileDatabase.saveTrash(this, new JSONArray()); reload(); refresh();
        }));
        items.add(new GlassSheetHelper.Item("Empty Trash Permanently (2-Step Confirm)", "Deletes profile cookies & isolated dirs", "DELETE", () -> {
            new AlertDialog.Builder(this).setTitle("Confirm Permanent Delete").setMessage("ডাস্টবিনের সব " + trash.length() + " প্রোফাইল স্থায়ীভাবে মুছবে?").setPositiveButton("Delete All", (d, w) -> { for (int i = 0; i < trash.length(); i++) { JSONObject o = trash.optJSONObject(i); if (o != null) ProfileDatabase.deleteChromiumProfileDir(this, o.optString("id")); } ProfileDatabase.saveTrash(this, new JSONArray()); reload(); refresh(); }).setNegativeButton("Cancel", null).show();
        }));
        GlassSheetHelper.showList(this, "Trash (" + trash.length() + ")", "Safe recovery or permanent clean", items);
    }

    // ================= TAB 1: STUDIO & MOTIVATION =================
    private void renderStudioTab() {
        studioContainer.removeAllViews();
        ThemeStudio.Spec th = ThemeStudio.active(this); Typeface tf = ThemeStudio.font(this); float d = getResources().getDisplayMetrics().density;

        final TextView tvMoti = new TextView(this);
        tvMoti.setText(MotivationStudioEngine.nextMotivation(this));
        tvMoti.setTextColor(th.txtMain); tvMoti.setTextSize(13.5f); tvMoti.setTypeface(tf, Typeface.BOLD);
        tvMoti.setBackground(ThemeStudio.card(th.cardTop, th.cardBot, th.accent, 18, d));
        tvMoti.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.setMargins(0, 0, 0, dp(10)); tvMoti.setLayoutParams(mlp);
        tvMoti.setOnClickListener(v -> { HapticEngine.tap(this, v); tvMoti.setText(MotivationStudioEngine.nextMotivation(this)); });
        studioContainer.addView(tvMoti);

        addActionCard(studioContainer, "5,000 Coherent Money Motivations (Seen: " + MotivationStudioEngine.seenCount(this) + "/5000)", "রানিং কাজের ভেতরে লাইভ পপআপ টেস্ট করো (No-Repeat Mode Active!)", "Popup", v -> MotivationStudioEngine.showWorkingPopup(this, rootMainFrame, true));
        addActionCard(studioContainer, "Live Avatar & FB Cover Studio (1024px HD)", "লাইভ প্রিভিউ দেখে স্টাইল ও কালার পাল্টে তারপর গ্যালারিতে সেভ করো", "Studio", v -> AvatarStudioDialog.show(this));
        addActionCard(studioContainer, "Persistent Scripts & Extensions Vault", "কাস্টম JS, বুকমার্কলেট ও .js এক্সটেনশন (রিফ্রেশে অফ হবে না!)", "Scripts", v -> ScriptVaultSheet.show(this, null, () -> {
            Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT); in.addCategory(Intent.CATEGORY_OPENABLE); in.setType("*/*");
            startActivityForResult(Intent.createChooser(in, "Import .js Script"), REQ_JS_IMPORT);
        }));
        addActionCard(studioContainer, "Offline 256M+ Persona & Spintax Lab", "ফ্রেশ নাম, বায়ো, জন্মতারিখ, পাসওয়ার্ড ও ভাইরাল হুক জেনারেট করো", "Generate", v -> {
            JSONObject p = MotivationStudioEngine.generatePersona(this);
            String txt = "Name: " + p.optString("full_name") + "\nDOB: " + p.optString("dob") + "\nCity: " + p.optString("city") + "\nPass: " + p.optString("password") + "\nBio: " + p.optString("bio") + "\nHook: " + MotivationStudioEngine.viralHook(this);
            copy("Persona", txt);
            new AlertDialog.Builder(this).setTitle("Fresh Persona (Copied!)").setMessage(txt).setPositiveButton("OK", null).show();
        });
        addActionCard(studioContainer, "Standalone Offline 2FA TOTP Generator", "যেকোনো Base32 2FA কী থেকে ৬-ডিজিট OTP নাও", "2FA", v -> {
            final EditText et = new EditText(this); et.setHint("Paste 2FA Secret Key...");
            new AlertDialog.Builder(this).setTitle("Offline 2FA").setView(et).setPositiveButton("Copy OTP", (d2, w2) -> copy("2FA OTP", TotpEngine.generate(et.getText().toString().trim()))).show();
        });
        addActionCard(studioContainer, "Parallel Live FB UID Checker", "সব প্রোফাইলের FB UID একসাথে চেক করো (ব্যানড আইডি আগেই ধরো)", "Check", v -> runBatchUidCheck(filtered()));
    }

    // ================= TAB 2: CLOUD & BACKUP =================
    private void renderCloudTab() {
        cloudContainer.removeAllViews();
        addActionCard(cloudContainer, "Firebase Realtime Database Sync", ConfigStore.getFbDbUrl(this).isEmpty() ? "URL সেট করে ক্লাউড ব্যাকআপ ও রিস্টোর করো" : "Connected ✓", "Firebase", v -> showFirebaseDialog());
        addActionCard(cloudContainer, "Supabase REST Cloud Sync", ConfigStore.getSupabaseUrl(this).isEmpty() ? "Project URL ও Key দিয়ে ব্যাকআপ ও রিস্টোর করো" : "Connected ✓", "Supabase", v -> showSupabaseDialog());
        addActionCard(cloudContainer, "Full Session ZIP Backup & Restore", "সব প্রোফাইল + আসল Chromium Cookies/Storage সেশন ব্যাকআপ (Cache বাদে হালকা!)", "ZIP", v -> {
            List<GlassSheetHelper.Item> its = new ArrayList<>();
            its.add(new GlassSheetHelper.Item("Export Full Session ZIP", "Download/FB_V3_Backups", "EXPORT", () -> new Thread(() -> {
                try { File z = BackupZipEngine.exportFullSessionZip(this); handler.post(() -> Toast.makeText(this, "✅ " + z.getName(), Toast.LENGTH_LONG).show()); }
                catch (Exception e) { handler.post(() -> Toast.makeText(this, "❌ " + e.getMessage(), Toast.LENGTH_SHORT).show()); }
            }).start()));
            its.add(new GlassSheetHelper.Item("Restore Session ZIP", "Pick backup ZIP file", "RESTORE", () -> {
                Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT); in.addCategory(Intent.CATEGORY_OPENABLE); in.setType("application/zip");
                startActivityForResult(Intent.createChooser(in, "Select Backup ZIP"), REQ_ZIP);
            }));
            GlassSheetHelper.showList(this, "Full Session ZIP Backup", "Cache skipped • Cookies preserved", its);
        });
        addActionCard(cloudContainer, "CSV Sheet Bulk Import / Export", "Excel/Google Sheets ফরম্যাটে প্রোফাইল ইমপোর্ট ও এক্সপোর্ট", "Sheets", v -> showBulkSheetImportExport());
        addActionCard(cloudContainer, "Storage & Cache Audit (" + BackupZipEngine.computeWebViewCacheMb(this) + " MB used)", "কুকি অক্ষত রেখে সব অপ্রয়োজনীয় ক্যাশ পরিষ্কার করো", "Trim", v -> {
            BackupZipEngine.trimCachesIfNeeded(this); renderCloudTab(); Toast.makeText(this, "✅ Browser Cache Trimmed (Cookies Safe!)", Toast.LENGTH_SHORT).show();
        });
        addActionCard(cloudContainer, "Live IP Audit & SIM Airplane Rotation", "বর্তমান IP চেক করো (" + ConfigStore.getIpCount(this) + " checks) বা ফ্লাইট মোড টগল করো", "IP", v -> {
            List<GlassSheetHelper.Item> its = new ArrayList<>();
            its.add(new GlassSheetHelper.Item("Check Live IP Now", "Log IP & Country", "CHECK", () -> new Thread(() -> { String r = FbLiveChecker.fetchLiveIp(this); handler.post(() -> new AlertDialog.Builder(this).setTitle("Live IP").setMessage(r + "\n\n" + ConfigStore.getIpHistory(this)).setPositiveButton("OK", null).show()); }).start()));
            its.add(new GlassSheetHelper.Item("Open Airplane Mode Settings", "Rotate fresh mobile data IP", "AIRPLANE", () -> { try { startActivity(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)); } catch (Exception ignored) {} }));
            GlassSheetHelper.showList(this, "Network & IP Lab", "", its);
        });
    }

    // ================= TAB 3: CLEAN SETTINGS (ALL ON/OFF + EQUALIZER + MASTER JSON!) =================
    private void renderSettingsTab() {
        settingsContainer.removeAllViews();
        ThemeStudio.Spec th = ThemeStudio.active(this); Typeface tf = ThemeStudio.font(this); float d = getResources().getDisplayMetrics().density;

        addActionCard(settingsContainer, "Secret Deep Hacker Terminal (Danger Zone)", "ইলেকট্রিক-ব্লু হ্যাকার কনসোল • হিডেন ফ্ল্যাগ, অক্ষর-বাই-অক্ষর এডিট ও Crash-Zone Guard!", "ROOT", v -> DeepHackerConsoleSheet.show(this, () -> { applyTheme(); reload(); refresh(); renderSettingsTab(); }));
        addActionCard(settingsContainer, "Master Config JSON (AI Edit / Import / Undo / Reset)", "এক ফাইলে সব সেটিং AI দিয়ে এডিট করো — নষ্ট হলে ১ ক্লিকে Undo বা Reset!", "JSON", v -> openMasterConfigSheet());
        addActionCard(settingsContainer, "Live Theme, Font & Color Grading Studio (30 Themes • 15 Choco)", "Belgian Choco, Espresso, Plush Doll, Telegram Glass + লাইভ প্রিভিউ এডিটর!", "Studio", v -> ThemeStudio.showLiveThemeStudio(this, () -> { applyTheme(); refresh(); renderSettingsTab(); }));
        addActionCard(settingsContainer, "Global Bookmarks Manager (Via Start Page)", "pixelscan.net/fingerprint, limited/secure/web.facebook.com এডিট ও অ্যাড করো", "Edit", v -> BookmarkManager.showEditorSheet(this, null));
        addActionCard(settingsContainer, "Search Engine: " + new String[]{"Google","DuckDuckGo","Brave","Bing","Yandex"}[ConfigStore.getSearchEngineIdx(this)], "Via Blank Page ও URL সার্চ ইঞ্জিন বদলাও", "Engine", v -> { List<GlassSheetHelper.Item> se = new ArrayList<>(); String[] nm = {"Google","DuckDuckGo","Brave","Bing","Yandex"}; for(int i=0;i<nm.length;i++){final int k=i; se.add(new GlassSheetHelper.Item(nm[i],"Default browser search engine",i==ConfigStore.getSearchEngineIdx(this)?"ACTIVE":"SET",()->{ConfigStore.setSearchEngineIdx(this,k);renderSettingsTab();}));} GlassSheetHelper.showList(this,"Search Engine","",se); });
        addActionCard(settingsContainer, "Via Menu Grid (" + ConfigStore.getViaGridCols(this) + "×" + ConfigStore.getViaGridRows(this) + ") & 72-Tool Order Studio", "কয় সারি (4×5 / 5×6) আর কোন টুল আগে-পরে থাকবে হুবহু এখান থেকে সাজাও!", "Customize", v -> ViaMenuCustomizerSheet.show(this, this::renderSettingsTab));
        addActionCard(settingsContainer, "App Permissions (Notifications + Storage)", PermissionHelper.summary(this), "Grant", v -> { PermissionHelper.requestIfMissing(this); Toast.makeText(this, PermissionHelper.summary(this), Toast.LENGTH_LONG).show(); renderSettingsTab(); });
        addActionCard(settingsContainer, "Bug & Crash Report Center", "যেকোনো ক্র্যাশ বা বাগ লগ কপি/সেভ করে AI-কে পাঠাও", "Logs", v -> BugReportEngine.showBugCenter(this));
        addActionCard(settingsContainer, "Theme List: " + ThemeStudio.THEMES[ConfigStore.getThemeIndex(this)][0], "30 Chocolate, Plush, Telegram & GoLogin Themes", "Themes", v -> {
            List<GlassSheetHelper.Item> items = new ArrayList<>();
            for (int i = 0; i < ThemeStudio.THEMES.length; i++) {
                final int idx = i;
                items.add(new GlassSheetHelper.Item(ThemeStudio.THEMES[i][0], "Tap to apply instantly", idx == ConfigStore.getThemeIndex(this) ? "ACTIVE" : "SET", () -> {
                    ConfigStore.setThemeIndex(this, idx); applyTheme(); renderSettingsTab();
                }));
            }
            GlassSheetHelper.showList(this, "Select Theme (8)", "Telegram Glass, GoLogin, Meta Light & Luxury", items);
        });
        addActionCard(settingsContainer, "Font: " + ThemeStudio.FONT_NAMES[ConfigStore.getFontIndex(this)], "22 Crisp Bold & Black Offline Fonts (Zero Thin/Broken Text!)", "Fonts", v -> {
            List<GlassSheetHelper.Item> items = new ArrayList<>();
            for (int i = 0; i < ThemeStudio.FONT_NAMES.length; i++) {
                final int idx = i;
                items.add(new GlassSheetHelper.Item(ThemeStudio.FONT_NAMES[i], "Crisp Medium/SemiBold typography", idx == ConfigStore.getFontIndex(this) ? "ACTIVE" : "SET", () -> {
                    ConfigStore.setFontIndex(this, idx); applyTheme(); renderSettingsTab();
                }));
            }
            GlassSheetHelper.showList(this, "Select Font (22 Bold)", "High-legibility static weights", items);
        });
        addActionCard(settingsContainer, "Default Anti-Detect Template: " + ConfigStore.getDefaultSecurityMode(this), "1-Click switch: REAL (PixelScan Green) / BALANCED / STRICT", "Shield", v -> {
            List<GlassSheetHelper.Item> items = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                final String m = SecurityTemplateEngine.MODES[i];
                items.add(new GlassSheetHelper.Item(SecurityTemplateEngine.MODE_LABELS[i], "Default for new profiles", m, () -> { ConfigStore.setDefaultSecurityMode(this, m); renderSettingsTab(); }));
            }
            GlassSheetHelper.showList(this, "Default Security Template", "Switch anytime", items);
        });

        // Clean iOS Grouped Switch Panel (Every Toggle Works ON & OFF!)
        LinearLayout swBox = new LinearLayout(this); swBox.setOrientation(LinearLayout.VERTICAL);
        swBox.setBackground(ThemeStudio.card(th.cardTop, th.cardBot, th.border, 18, d));
        swBox.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, 0, 0, dp(10)); swBox.setLayoutParams(slp);

        addSwitchRow(swBox, "Auto Live FB UID Checker (" + ConfigStore.getAutoLiveCheckSec(this) + "s)", "ব্যাকগ্রাউন্ডে একে একে UID চেক করে ব্যানড আইডি আগেই ধরবে", ConfigStore.isAutoLiveCheckerOn(this), on -> { ConfigStore.setAutoLiveCheckerOn(this, on); refresh(); });
        addSwitchRow(swBox, "Real SIM/Wi-Fi IP Guard", "VPN বা Proxy ছাড়া প্রোফাইল ওপেন ব্লক করবে", ConfigStore.isBlockRealSimIp(this), on -> ConfigStore.setBlockRealSimIp(this, on));
        addSwitchRow(swBox, "Global Proxy Enabled", "সব প্রোফাইলে একই গ্লোবাল প্রক্সি চলবে", ConfigStore.isUseGlobalProxy(this), on -> ConfigStore.setUseGlobalProxy(this, on));
        addSwitchRow(swBox, "Freeze Open Tabs & Mode Per Profile", "যেই ট্যাব ও Desktop/Mobile মোডে বন্ধ করবে ঠিক সেখানেই ফ্রিজ হয়ে থাকবে", ConfigStore.isFreezeTabsOn(this), on -> ConfigStore.setFreezeTabsOn(this, on));
        addSwitchRow(swBox, "In-Browser 5s Live Suspension Alert", "প্রোফাইলের ভেতরে কাজ করার সময়ও প্রতি ৫ সেকেন্ডে লাইভ চেক ও রেড অ্যালার্ট", ConfigStore.isInBrowserLiveCheckOn(this), on -> ConfigStore.setInBrowserLiveCheckOn(this, on));
        addSwitchRow(swBox, "Auto Cache Limiter (Keep Light)", "অ্যাপ ডেটা ৫০০MB হতে দিবে না", ConfigStore.isCacheLimiterOn(this), on -> ConfigStore.setCacheLimiterOn(this, on));
        addSwitchRow(swBox, "Desktop Mode Default", "নতুন প্রোফাইলে পিসি ভিউ ডিফল্ট", ConfigStore.isDesktopDefault(this), on -> ConfigStore.setDesktopDefault(this, on));
        addSwitchRow(swBox, "Media / Image Load (OFF = Data Saver)", "প্রক্সি এমবি বাঁচাতে ছবি অফ করতে পারবে", ConfigStore.isMediaLoadOn(this), on -> ConfigStore.setMediaLoadOn(this, on));
        addSwitchRow(swBox, "Persistent Auto-Run Scripts", "প্রতি পেজ রিফ্রেশে স্ক্রিপ্ট চালু থাকবে", ConfigStore.isAutoScriptsOn(this), on -> ConfigStore.setAutoScriptsOn(this, on));
        addSwitchRow(swBox, "Expand Top Bookmark Ribbon by Default", "ব্রাউজারের টপ বুকমার্ক বার ডিফল্টে খোলা রাখবে", ConfigStore.isRibbonDefaultOpen(this), on -> ConfigStore.setRibbonDefaultOpen(this, on));
        addSwitchRow(swBox, "Optional Floating Cat Orb", "ব্রাউজারে মুভেবল ক্যাট শর্টকাট বাটন (Default OFF)", ConfigStore.isCatOrbOn(this), on -> ConfigStore.setCatOrbOn(this, on));
        addSwitchRow(swBox, "Force Telegram Spring Animations (Bypass OS OFF)", "ফোনে এনিমেশন বন্ধ থাকলেও প্রতি ক্লিকে স্মুথ এনিমেশন চলবে!", ConfigStore.isForceAnimOn(this), on -> ConfigStore.setForceAnimOn(this, on));
        addSwitchRow(swBox, "UI Click & Living Cat Meow Sound", "প্রতি ক্লিক ও বিড়ালে সফট সাউন্ড", ConfigStore.isSoundOn(this), on -> ConfigStore.setSoundOn(this, on));
        addSwitchRow(swBox, "Double-Tap Exit & 2-Step Delete Guard", "ভুল চাপে ব্যাক/হোম/ট্যাব/প্রোফাইল কাটবে না", ConfigStore.isDoubleTapExitOn(this), on -> ConfigStore.setDoubleTapExitOn(this, on));
        addSwitchRow(swBox, "Optional Canvas/Audio Hash Noise (OFF = Cleanest PixelScan)", "আসল মোবাইলের হ্যাশ লুকিয়ে প্রতি প্রোফাইলে ইউনিক হ্যাশ", ConfigStore.isHashNoiseOn(this), on -> ConfigStore.setHashNoiseOn(this, on));
        addSwitchRow(swBox, "Motivation System Notification (Outside App)", "অ্যাপের বাইরে থাকলেও নোটিফিকেশনে মোটিভেশন আসবে", ConfigStore.isMotiNotifOn(this), on -> { ConfigStore.setMotiNotifOn(this, on); if (on) PermissionHelper.requestNotificationPermission(this); });
        addSwitchRow(swBox, "Working-Time Motivation Popup (5,000 DB)", "কাজ করার সময় অটোমেটিক টাকার ও সাফল্যের পপআপ আসবে", ConfigStore.isMotiBannerOn(this), on -> ConfigStore.setMotiBannerOn(this, on));
        addSwitchRow(swBox, "Motivation No-Repeat Mode (10,000 Unique)", "একই মোটিভেশন কখনো বারবার আসবে না", ConfigStore.isMotiNoRepeatOn(this), on -> ConfigStore.setMotiNoRepeatOn(this, on));
        addSwitchRow(swBox, "Via Blank Start Page on New Tab", "নতুন ট্যাবে ব্ল্যাঙ্ক সার্চ ও বুকমার্ক গ্রিড দেখাবে", ConfigStore.isNewTabBlank(this), on -> ConfigStore.setNewTabBlank(this, on));
        addSwitchRow(swBox, "HD Theme Backdrops (Choco / Plush / Glass)", "ব্যাকগ্রাউন্ডে হাই-ডেফিনিশন থিম টেক্সচার", ConfigStore.isHdBackdropOn(this), on -> { ConfigStore.setHdBackdropOn(this, on); applyTheme(); });
        addSwitchRow(swBox, "Multi-Color Cards (আলাদা আলাদা রঙের কার্ড)", "একঘেয়েমি কালার বাদ দিয়ে প্রতিটি কার্ড আলাদা রঙ", ConfigStore.isMultiColorCardsOn(this), on -> { ConfigStore.setMultiColorCardsOn(this, on); refresh(); renderSettingsTab(); });
        addSwitchRow(swBox, "Reduce Animations (Realme Anti-Hang Safe)", "ফোনের এনিমেশন ল্যাগ ও হ্যাং কমায়", ConfigStore.isReduceAnimOn(this), on -> ConfigStore.setReduceAnimOn(this, on));
        addSwitchRow(swBox, "Haptic Touch Feedback", "স্মুথ বাটন ভাইব্রেশন", ConfigStore.isHapticOn(this), on -> ConfigStore.setHapticOn(this, on));
        settingsContainer.addView(swBox);

        // Equalizer Sliders (-50..+150) + Global Proxy Input
        LinearLayout eqBox = new LinearLayout(this); eqBox.setOrientation(LinearLayout.VERTICAL);
        eqBox.setBackground(ThemeStudio.card(th.cardTop, th.cardBot, th.border, 18, d));
        eqBox.setPadding(dp(14), dp(12), dp(14), dp(12)); eqBox.setLayoutParams(slp);

        addSlider(eqBox, "Browser Text Zoom (-50..+150)", -50, 150, ConfigStore.getZoomEq(this), v -> ConfigStore.setZoomEq(this, v));
        addSlider(eqBox, "UI Font Scale (-50..+150)", -50, 150, ConfigStore.getFontScaleEq(this), v -> ConfigStore.setFontScaleEq(this, v));
        addSlider(eqBox, "Card Corner Radius (-50..+150)", -50, 150, ConfigStore.getRadiusEq(this), v -> ConfigStore.setRadiusEq(this, v));
        addSlider(eqBox, "Motivation Popup Stay Time (sec, default 30s)", 5, 120, ConfigStore.getMotiDurationSec(this), v -> ConfigStore.setMotiDurationSec(this, v));
        addSlider(eqBox, "Motivation Popup Interval (mins)", 2, 60, ConfigStore.getMotiIntervalMins(this), v -> ConfigStore.setMotiIntervalMins(this, v));
        addSlider(eqBox, "Auto UID Check Interval (sec)", 5, 60, ConfigStore.getAutoLiveCheckSec(this), v -> ConfigStore.setAutoLiveCheckSec(this, v));
        addSlider(eqBox, "Optional Edge Glow (0=OFF..4=Purple)", 0, 4, ConfigStore.getRimLightMode(this), v -> { ConfigStore.setRimLightMode(this, v); ThemeStudio.applyRimOverlay(this, rimLightOverlayMain); });

        final EditText etGProxy = new EditText(this); etGProxy.setHint("Global Proxy (host:port or socks5://...)"); etGProxy.setText(ConfigStore.getGlobalProxy(this));
        etGProxy.setTextColor(th.txtMain); etGProxy.setHintTextColor(th.txtMuted); etGProxy.setTextSize(12.5f); etGProxy.setSingleLine(true);
        etGProxy.setBackgroundResource(R.drawable.bg_input_glass); etGProxy.setPadding(dp(10), dp(8), dp(10), dp(8));
        eqBox.addView(etGProxy);

        AppCompatButton bSaveEq = new AppCompatButton(this); bSaveEq.setText("Save Global Proxy & Refresh UI"); bSaveEq.setTextColor(Color.WHITE); bSaveEq.setAllCaps(false); bSaveEq.setTypeface(tf, Typeface.BOLD);
        bSaveEq.setBackgroundResource(R.drawable.bg_btn_accent);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)); blp.setMargins(0, dp(8), 0, 0); bSaveEq.setLayoutParams(blp);
        bSaveEq.setOnClickListener(v -> { ConfigStore.setGlobalProxy(this, etGProxy.getText().toString().trim()); applyTheme(); refresh(); Toast.makeText(this, "✅ Settings Applied!", Toast.LENGTH_SHORT).show(); });
        eqBox.addView(bSaveEq);
        settingsContainer.addView(eqBox);

        AppCompatButton bReset = new AppCompatButton(this); bReset.setText("Reset All Settings to Factory Defaults"); bReset.setTextColor(Color.WHITE); bReset.setAllCaps(false); bReset.setTypeface(tf, Typeface.BOLD);
        bReset.setBackgroundResource(R.drawable.bg_btn_danger); bReset.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));
        bReset.setOnClickListener(v -> { ConfigStore.resetFactoryDefaults(this); applyTheme(); refresh(); renderSettingsTab(); Toast.makeText(this, "↺ Factory Defaults Restored!", Toast.LENGTH_LONG).show(); });
        settingsContainer.addView(bReset);
    }

    private void showFirebaseDialog() {
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(10), dp(16), dp(10));
        final EditText eU = new EditText(this); eU.setHint("Firebase DB URL"); eU.setText(ConfigStore.getFbDbUrl(this));
        final EditText eS = new EditText(this); eS.setHint("Auth Secret (Optional)"); eS.setText(ConfigStore.getFbDbSecret(this));
        lay.addView(eU); lay.addView(eS);
        new AlertDialog.Builder(this).setTitle("Firebase Cloud Sync").setView(lay)
            .setPositiveButton("Backup", (d, w) -> { ConfigStore.setFbDbUrl(this, eU.getText().toString()); ConfigStore.setFbDbSecret(this, eS.getText().toString()); new Thread(() -> { String r = CloudSyncEngine.firebaseBackup(this); handler.post(() -> Toast.makeText(this, r, Toast.LENGTH_LONG).show()); }).start(); })
            .setNeutralButton("Restore", (d, w) -> { ConfigStore.setFbDbUrl(this, eU.getText().toString()); ConfigStore.setFbDbSecret(this, eS.getText().toString()); new Thread(() -> { String r = CloudSyncEngine.firebaseRestore(this); handler.post(() -> { reload(); refresh(); Toast.makeText(this, r, Toast.LENGTH_LONG).show(); }); }).start(); })
            .setNegativeButton("Close", null).show();
    }

    private void showSupabaseDialog() {
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(10), dp(16), dp(10));
        final EditText eU = new EditText(this); eU.setHint("Supabase Project URL"); eU.setText(ConfigStore.getSupabaseUrl(this));
        final EditText eK = new EditText(this); eK.setHint("Supabase API Key"); eK.setText(ConfigStore.getSupabaseKey(this));
        final EditText eT = new EditText(this); eT.setHint("Table Name (fbv3_vault)"); eT.setText(ConfigStore.getSupabaseTable(this));
        lay.addView(eU); lay.addView(eK); lay.addView(eT);
        new AlertDialog.Builder(this).setTitle("Supabase Cloud Sync").setView(lay)
            .setPositiveButton("Backup", (d, w) -> { ConfigStore.setSupabaseUrl(this, eU.getText().toString()); ConfigStore.setSupabaseKey(this, eK.getText().toString()); ConfigStore.setSupabaseTable(this, eT.getText().toString()); new Thread(() -> { String r = CloudSyncEngine.supabaseBackup(this); handler.post(() -> Toast.makeText(this, r, Toast.LENGTH_LONG).show()); }).start(); })
            .setNeutralButton("Restore", (d, w) -> { ConfigStore.setSupabaseUrl(this, eU.getText().toString()); ConfigStore.setSupabaseKey(this, eK.getText().toString()); ConfigStore.setSupabaseTable(this, eT.getText().toString()); new Thread(() -> { String r = CloudSyncEngine.supabaseRestore(this); handler.post(() -> { reload(); refresh(); Toast.makeText(this, r, Toast.LENGTH_LONG).show(); }); }).start(); })
            .setNegativeButton("Close", null).show();
    }

    private void openMasterConfigSheet() {
        MasterConfigPortEngine.showSheet(this, () -> {
            Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT); in.addCategory(Intent.CATEGORY_OPENABLE); in.setType("*/*");
            startActivityForResult(Intent.createChooser(in, "Select FB_V3_Master_Config.json"), REQ_MASTER_CFG);
        }, () -> { applyTheme(); reload(); refresh(); if (activeTab == 3) renderSettingsTab(); });
    }

    private void addActionCard(LinearLayout parent, String title, String sub, String btnTxt, View.OnClickListener click) {
        ThemeStudio.Spec th = ThemeStudio.active(this); Typeface tf = ThemeStudio.font(this); float d = getResources().getDisplayMetrics().density;
        boolean multi = ConfigStore.isMultiColorCardsOn(this) && !th.isLight;
        int palIdx = parent.getChildCount() % ThemeStudio.MULTI_CARDS.length;
        String[] pal = ThemeStudio.MULTI_CARDS[palIdx];
        int cTop = multi ? Color.parseColor(pal[0]) : th.cardTop;
        int cBot = multi ? Color.parseColor(pal[1]) : th.cardBot;
        int cBrd = multi ? Color.parseColor(pal[2]) : th.border;
        int bTop = multi ? Color.parseColor(pal[3]) : th.accent;
        int bBot = multi ? Color.parseColor(pal[4]) : th.accent2;

        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(ThemeStudio.card(cTop, cBot, cBrd, 16, d));
        row.setPadding(dp(13), dp(12), dp(13), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(9)); row.setLayoutParams(lp);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView t1 = new TextView(this); t1.setText(title); t1.setTextColor(multi ? Color.WHITE : th.txtMain); t1.setTextSize(13f); t1.setTypeface(tf, Typeface.BOLD);
        TextView t2 = new TextView(this); t2.setText(sub); t2.setTextColor(multi ? Color.parseColor("#CBD5E1") : th.txtMuted); t2.setTextSize(11f); t2.setTypeface(tf);
        col.addView(t1); col.addView(t2);
        AppCompatButton b = new AppCompatButton(this); b.setText(btnTxt); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setTextSize(11.5f); b.setTypeface(tf, Typeface.BOLD);
        b.setMinHeight(0); b.setMinWidth(0); b.setIncludeFontPadding(false); b.setPadding(dp(12), dp(8), dp(12), dp(8));
        b.setBackground(ThemeStudio.card(bTop, bBot, cBrd, 11, d)); b.setOnClickListener(click);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT); blp.setMargins(dp(8), 0, 0, 0); b.setLayoutParams(blp);
        row.addView(col); row.addView(b); parent.addView(row);
    }

    private interface BoolCb { void set(boolean v); }
    private interface IntCb { void set(int v); }
    private void addSwitchRow(LinearLayout p, String title, String sub, boolean checked, final BoolCb cb) {
        ThemeStudio.Spec th = ThemeStudio.active(this); Typeface tf = ThemeStudio.font(this);
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(7), 0, dp(7));
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView t1 = new TextView(this); t1.setText(title); t1.setTextColor(th.txtMain); t1.setTextSize(12.5f); t1.setTypeface(tf, Typeface.BOLD);
        TextView t2 = new TextView(this); t2.setText(sub); t2.setTextColor(th.txtMuted); t2.setTextSize(10.5f); t2.setTypeface(tf);
        col.addView(t1); col.addView(t2);
        SwitchCompat sw = new SwitchCompat(this); sw.setChecked(checked);
        sw.setOnCheckedChangeListener((b, ch) -> { HapticEngine.tap(this, b); cb.set(ch); });
        row.addView(col); row.addView(sw); p.addView(row);
    }

    private void addSlider(LinearLayout p, String lbl, final int min, int max, int cur, final IntCb cb) {
        ThemeStudio.Spec th = ThemeStudio.active(this); Typeface tf = ThemeStudio.font(this);
        final TextView tv = new TextView(this); tv.setText(lbl + ": " + cur); tv.setTextColor(th.txtMain); tv.setTextSize(11.5f); tv.setTypeface(tf, Typeface.BOLD);
        SeekBar sb = new SeekBar(this); sb.setMax(max - min); sb.setProgress(Math.max(0, Math.min(max - min, cur - min)));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int pr, boolean u) { int v = min + pr; tv.setText(lbl + ": " + v); if (u) cb.set(v); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        p.addView(tv); p.addView(sb);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        if (req == REQ_MASTER_CFG) {
            Toast.makeText(this, MasterConfigPortEngine.importUri(this, data.getData()), Toast.LENGTH_LONG).show();
            applyTheme(); reload(); refresh(); if (activeTab == 3) renderSettingsTab();
        } else if (req == REQ_CSV_IMPORT) {
            int n = ProfileDatabase.importFromFileUri(this, data.getData(), "All".equals(currentFolder) ? "FB Pages" : currentFolder);
            reload(); refresh(); Toast.makeText(this, "✅ Imported " + n + " profiles from file!", Toast.LENGTH_LONG).show();
        } else if (req == REQ_JS_IMPORT) {
            int extCnt = ScriptVaultEngine.importJsOrZipExtension(this, data.getData(), "Imported Script"); boolean ok = extCnt > 0;
            Toast.makeText(this, ok ? "✅ Imported " + extCnt + " Script(s) from .js/.zip (Auto-Persist ON)!" : "❌ Failed to read .js", Toast.LENGTH_LONG).show();
        } else if (req == REQ_ZIP) {
            try { int n = BackupZipEngine.restoreZip(this, data.getData()); reload(); refresh(); Toast.makeText(this, "✅ Restored " + n + " session files!", Toast.LENGTH_LONG).show(); }
            catch (Exception e) { Toast.makeText(this, "❌ " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
        }
    }

    private long lastExitBackMs = 0L;
    @Override public void onBackPressed() {
        if (!ConfigStore.isDoubleTapExitOn(this)) { super.onBackPressed(); return; }
        long now = System.currentTimeMillis();
        if (now - lastExitBackMs < 1500L) super.onBackPressed();
        else { lastExitBackMs = now; Toast.makeText(this, "আবার Back চাপলে অ্যাপ থেকে বের হবে", Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onDestroy() { handler.removeCallbacks(liveUidWatcher); handler.removeCallbacks(motiPopupWatcher); super.onDestroy(); }
}
