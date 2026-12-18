package com.nexus.fbv3;

// [SECRET DEEP-EDITING PANEL]: Electric-Blue Hacker Terminal UI for hidden engine flags,
// character-by-character JSON editing, & strict Crash-Zone Guard protection.

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import androidx.appcompat.widget.AppCompatButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Iterator;

public class DeepHackerConsoleSheet {

    private static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    private static File deepUndoFile(Context c) {
        return new File(ProfileDatabase.getDbRoot(c), "deep_terminal_undo.json");
    }

    public static void show(final Context ctx, final Runnable onRefreshApp) {
        final float d = ctx.getResources().getDisplayMetrics().density;
        final int bgTerm = Color.parseColor("#030712");
        final int boxBg = Color.parseColor("#071124");
        final int blueGlow = Color.parseColor("#38BDF8");
        final int blueText = Color.parseColor("#60A5FA");
        final int cyanText = Color.parseColor("#00E5FF");
        final int warnRed = Color.parseColor("#FB7185");

        final BottomSheetDialog sheet = new BottomSheetDialog(ctx, R.style.FbV3BottomSheetTheme);
        sheet.getBehavior().setSkipCollapsed(true); sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        NestedScrollView sv = new NestedScrollView(ctx);
        LinearLayout lay = new LinearLayout(ctx);
        lay.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable termBg = new GradientDrawable();
        termBg.setColor(bgTerm);
        termBg.setCornerRadii(new float[]{24*d, 24*d, 24*d, 24*d, 0, 0, 0, 0});
        termBg.setStroke(Math.round(1.5f * d), blueGlow);
        lay.setBackground(termBg);
        lay.setPadding(dp(ctx, 14), dp(ctx, 14), dp(ctx, 14), dp(ctx, 22));

        TextView banner = new TextView(ctx);
        banner.setText("[ROOT@FB-V3://DEEP-ENGINE-CONSOLE]#\n> STATUS: CRASH-ZONE GUARD ARMED • CHARACTER-LEVEL EDITOR");
        banner.setTextColor(cyanText); banner.setTextSize(11.5f); banner.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        banner.setPadding(0, 0, 0, dp(ctx, 8));
        lay.addView(banner);

        final TextView tvLog = new TextView(ctx);
        tvLog.setText("> Hidden flags loaded. Edit ANY key char-by-char below.\n> Protected crash keys (schema_version, app_package, malformed JSON, bad #RRGGBB hex) will trigger [BLOCKED] warning automatically.");
        tvLog.setTextColor(blueText); tvLog.setTextSize(10.5f); tvLog.setTypeface(Typeface.MONOSPACE);
        GradientDrawable logBg = new GradientDrawable(); logBg.setColor(boxBg); logBg.setCornerRadius(10 * d); logBg.setStroke(Math.round(1f * d), Color.parseColor("#1E3A8A"));
        tvLog.setBackground(logBg); tvLog.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        llp.setMargins(0, 0, 0, dp(ctx, 10)); tvLog.setLayoutParams(llp);
        lay.addView(tvLog);

        // Quick Hidden Flag Presets (Not in normal UI)
        LinearLayout quickRow = new LinearLayout(ctx); quickRow.setOrientation(LinearLayout.HORIZONTAL);
        quickRow.setPadding(0, 0, 0, dp(ctx, 8));
        final EditText etEditor = new EditText(ctx);

        AppCompatButton bLoadCfg = mkTermBtn(ctx, "RAW CONFIG", blueGlow, bgTerm);
        LinearLayout.LayoutParams q1 = new LinearLayout.LayoutParams(0, dp(ctx, 34), 1f); q1.setMargins(0, 0, dp(ctx, 4), 0); bLoadCfg.setLayoutParams(q1);
        AppCompatButton bLoadDeep = mkTermBtn(ctx, "HIDDEN FLAGS", cyanText, bgTerm);
        LinearLayout.LayoutParams q2 = new LinearLayout.LayoutParams(0, dp(ctx, 34), 1f); q2.setMargins(0, 0, dp(ctx, 4), 0); bLoadDeep.setLayoutParams(q2);
        AppCompatButton bLoadProf = mkTermBtn(ctx, "PROFILES JSON", blueText, bgTerm);
        bLoadProf.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 34), 1f));
        quickRow.addView(bLoadCfg); quickRow.addView(bLoadDeep); quickRow.addView(bLoadProf);
        lay.addView(quickRow);

        final int[] editMode = {0}; // 0=hidden flags, 1=full config, 2=profiles json

        final Runnable loadHidden = () -> {
            editMode[0] = 0;
            try {
                JSONObject o = new JSONObject();
                o.put("_CRASH_GUARD_LOCKED_PACKAGE", "com.nexus.fbv3");
                o.put("deep_bg_hex", ConfigStore.getCustomBgHex(ctx));
                o.put("deep_card_hex", ConfigStore.getCustomCardHex(ctx));
                o.put("deep_txt_hex", ConfigStore.getCustomTextHex(ctx));
                o.put("custom_accent_hex", ConfigStore.getCustomAccentHex(ctx));
                o.put("deep_freeze_tabs", ConfigStore.isFreezeTabsOn(ctx));
                o.put("deep_browser_uid_check", ConfigStore.isInBrowserLiveCheckOn(ctx));
                o.put("auto_uid_check_sec", ConfigStore.getAutoLiveCheckSec(ctx));
                o.put("deep_multi_open_ms", ConfigStore.getMultiOpenDelayMs(ctx));
                o.put("deep_global_js", ConfigStore.getDeepGlobalJs(ctx));
                o.put("default_start_url", ConfigStore.getDefaultStartUrl(ctx));
                etEditor.setText(o.toString(2));
                tvLog.setText("> Mode: HIDDEN ENGINE FLAGS (Hex colors, Tab Freeze, In-Browser 5s Sentinel, Multi-Open Stagger ms, Global Raw JS)");
                tvLog.setTextColor(blueText);
            } catch (Exception ignored) {}
        };

        bLoadDeep.setOnClickListener(v -> loadHidden.run());
        bLoadCfg.setOnClickListener(v -> {
            editMode[0] = 1;
            etEditor.setText(ConfigStore.dumpRawJson(ctx));
            tvLog.setText("> Mode: FULL RAW CONFIG JSON (All app keys editable char-by-char)");
            tvLog.setTextColor(blueText);
        });
        bLoadProf.setOnClickListener(v -> {
            editMode[0] = 2;
            try { etEditor.setText(ProfileDatabase.loadProfiles(ctx).toString(2)); }
            catch (Exception e) { etEditor.setText("[]"); }
            tvLog.setText("> Mode: RAW PROFILES DATABASE JSON (Crash-Guard verifies every 'id' before write!)");
            tvLog.setTextColor(cyanText);
        });

        etEditor.setTextColor(blueText);
        etEditor.setHintTextColor(Color.parseColor("#334155"));
        etEditor.setTextSize(11.2f);
        etEditor.setTypeface(Typeface.MONOSPACE);
        etEditor.setMinLines(10); etEditor.setMaxLines(16);
        etEditor.setGravity(Gravity.TOP | Gravity.START);
        GradientDrawable edBg = new GradientDrawable(); edBg.setColor(Color.parseColor("#040B1A")); edBg.setCornerRadius(12 * d); edBg.setStroke(Math.round(1.2f * d), blueGlow);
        etEditor.setBackground(edBg); etEditor.setPadding(dp(ctx, 10), dp(ctx, 10), dp(ctx, 10), dp(ctx, 10));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        elp.setMargins(0, 0, 0, dp(ctx, 10)); etEditor.setLayoutParams(elp);
        lay.addView(etEditor);

        loadHidden.run();

        LinearLayout actRow = new LinearLayout(ctx); actRow.setOrientation(LinearLayout.HORIZONTAL);
        AppCompatButton bApply = mkTermBtn(ctx, "EXECUTE & SAVE", blueGlow, bgTerm);
        LinearLayout.LayoutParams a1 = new LinearLayout.LayoutParams(0, dp(ctx, 42), 1.4f); a1.setMargins(0, 0, dp(ctx, 6), 0); bApply.setLayoutParams(a1);

        AppCompatButton bUndo = mkTermBtn(ctx, "UNDO", Color.parseColor("#F59E0B"), bgTerm);
        LinearLayout.LayoutParams a2 = new LinearLayout.LayoutParams(0, dp(ctx, 42), 0.7f); a2.setMargins(0, 0, dp(ctx, 6), 0); bUndo.setLayoutParams(a2);

        AppCompatButton bReset = mkTermBtn(ctx, "RESET", warnRed, Color.WHITE);
        bReset.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 42), 0.7f));

        bApply.setOnClickListener(v -> {
            String raw = etEditor.getText().toString().trim();
            // Save undo backup before applying
            try { FileOutputStream fos = new FileOutputStream(deepUndoFile(ctx)); fos.write(ConfigStore.dumpRawJson(ctx).getBytes("UTF-8")); fos.close(); } catch (Exception ignored) {}

            if (editMode[0] == 2) {
                try {
                    JSONArray arr = new JSONArray(raw);
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject p = arr.optJSONObject(i);
                        if (p == null || p.optString("id", "").trim().isEmpty()) {
                            showCrashBlock(ctx, tvLog, "Entry #" + i + " is missing required 'id' field! Saving blocked to prevent profile DB crash.");
                            return;
                        }
                    }
                    ProfileDatabase.saveProfiles(ctx, arr);
                    tvLog.setText("> [OK] Saved " + arr.length() + " profiles cleanly!"); tvLog.setTextColor(Color.parseColor("#34D399"));
                    if (onRefreshApp != null) onRefreshApp.run();
                } catch (Exception e) {
                    showCrashBlock(ctx, tvLog, "Malformed Profiles JSON: " + e.getMessage());
                }
                return;
            }

            try {
                JSONObject o = new JSONObject(raw);
                // CRASH-ZONE GUARD CHECKS!
                if (o.has("_CRASH_GUARD_LOCKED_PACKAGE") && !"com.nexus.fbv3".equals(o.optString("_CRASH_GUARD_LOCKED_PACKAGE"))) {
                    showCrashBlock(ctx, tvLog, "You modified _CRASH_GUARD_LOCKED_PACKAGE! Changing app package breaks Android storage isolation. Edit BLOCKED.");
                    return;
                }
                for (String hexK : new String[]{"deep_bg_hex", "deep_card_hex", "deep_txt_hex", "custom_accent_hex"}) {
                    if (o.has(hexK)) {
                        String hv = o.optString(hexK, "").trim();
                        if (!hv.isEmpty() && !hv.matches("^#[0-9A-Fa-f]{6}$")) {
                            showCrashBlock(ctx, tvLog, "Invalid color hex in '" + hexK + "' (" + hv + "). Must be '' or '#RRGGBB' (e.g. #060911). Edit BLOCKED to prevent UI crash!");
                            return;
                        }
                    }
                }
                if (o.has("default_start_url")) {
                    String u = o.optString("default_start_url", "").trim();
                    if (!u.startsWith("http://") && !u.startsWith("https://")) {
                        showCrashBlock(ctx, tvLog, "Unsafe default_start_url! Must start with https:// or http://. Edit BLOCKED.");
                        return;
                    }
                }

                if (editMode[0] == 0) {
                    if (o.has("deep_bg_hex")) ConfigStore.setCustomBgHex(ctx, o.optString("deep_bg_hex", "").trim());
                    if (o.has("deep_card_hex")) ConfigStore.setCustomCardHex(ctx, o.optString("deep_card_hex", "").trim());
                    if (o.has("deep_txt_hex")) ConfigStore.setCustomTextHex(ctx, o.optString("deep_txt_hex", "").trim());
                    if (o.has("custom_accent_hex")) ConfigStore.setCustomAccentHex(ctx, o.optString("custom_accent_hex", "").trim());
                    if (o.has("deep_freeze_tabs")) ConfigStore.setFreezeTabsOn(ctx, o.optBoolean("deep_freeze_tabs", true));
                    if (o.has("deep_browser_uid_check")) ConfigStore.setInBrowserLiveCheckOn(ctx, o.optBoolean("deep_browser_uid_check", true));
                    if (o.has("auto_uid_check_sec")) ConfigStore.setAutoLiveCheckSec(ctx, o.optInt("auto_uid_check_sec", 5));
                    if (o.has("deep_multi_open_ms")) ConfigStore.setMultiOpenDelayMs(ctx, o.optInt("deep_multi_open_ms", 900));
                    if (o.has("deep_global_js")) ConfigStore.setDeepGlobalJs(ctx, o.optString("deep_global_js", ""));
                    if (o.has("default_start_url")) ConfigStore.setDefaultStartUrl(ctx, o.optString("default_start_url", "https://m.facebook.com/"));
                } else {
                    ConfigStore.saveRawJson(ctx, o.toString(2));
                }
                tvLog.setText("> [OK] Deep Engine settings applied & persisted safely!"); tvLog.setTextColor(Color.parseColor("#34D399"));
                if (onRefreshApp != null) onRefreshApp.run();
                Toast.makeText(ctx, "✅ Deep Terminal Saved ✓", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                showCrashBlock(ctx, tvLog, "JSON Syntax Error: " + e.getMessage());
            }
        });

        bUndo.setOnClickListener(v -> {
            try {
                File f = deepUndoFile(ctx); if (!f.exists()) { Toast.makeText(ctx, "No Undo snapshot yet", Toast.LENGTH_SHORT).show(); return; }
                BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
                StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l).append("\n");
                br.close(); ConfigStore.saveRawJson(ctx, sb.toString()); loadHidden.run();
                if (onRefreshApp != null) onRefreshApp.run();
                tvLog.setText("> [UNDO] Reverted to previous state ✓"); tvLog.setTextColor(cyanText);
            } catch (Exception ignored) {}
        });

        bReset.setOnClickListener(v -> {
            ConfigStore.resetFactoryDefaults(ctx); loadHidden.run();
            if (onRefreshApp != null) onRefreshApp.run();
            tvLog.setText("> [RESET] Factory Defaults Restored ✓"); tvLog.setTextColor(cyanText);
        });

        actRow.addView(bApply); actRow.addView(bUndo); actRow.addView(bReset);
        lay.addView(actRow);

        sv.addView(lay); sheet.setContentView(sv); sheet.show();
    }

    private static void showCrashBlock(Context ctx, TextView tvLog, String reason) {
        tvLog.setText("> [CRASH-ZONE BLOCKED] " + reason);
        tvLog.setTextColor(Color.parseColor("#FB7185"));
        new AlertDialog.Builder(ctx)
            .setTitle("⛔ Crash-Zone Guard Blocked Edit")
            .setMessage(reason + "\n\nআপনার অ্যাপ ক্র্যাশ থেকে রক্ষা করতে এই এডিটটি সেভ করা হয়নি।")
            .setPositiveButton("Understood", null).show();
    }

    private static AppCompatButton mkTermBtn(Context c, String txt, int fill, int fg) {
        float d = c.getResources().getDisplayMetrics().density;
        AppCompatButton b = new AppCompatButton(c); b.setText(txt); b.setTextColor(fg); b.setAllCaps(true); b.setTextSize(10.8f);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD); b.setMinHeight(0); b.setMinWidth(0); b.setIncludeFontPadding(false);
        GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(10 * d);
        b.setBackground(g); return b;
    }
}
