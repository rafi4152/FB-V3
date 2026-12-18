package com.nexus.fbv3;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import androidx.appcompat.widget.AppCompatButton;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import org.json.JSONObject;

public class ProfileEditorSheet {

    public interface Callback {
        void onSaved(JSONObject updated);
        void onManualInjectCookies(String rawCookies, JSONObject updated);
        void onExportLiveCookies();
        void onClearCookies();
    }

    private static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    private static void copy(Context c, String lbl, String val) {
        if (val == null || val.trim().isEmpty()) { Toast.makeText(c, lbl + " খালি!", Toast.LENGTH_SHORT).show(); return; }
        ((ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(lbl, val));
        Toast.makeText(c, "📋 " + lbl + " কপি হয়েছে ✓", Toast.LENGTH_SHORT).show();
    }

    public static void show(final Context ctx, final JSONObject profile, final boolean inBrowser, final int initialTab, final Callback cb) {
        if (profile == null) return;
        final String pid = profile.optString("id", "");
        final ThemeStudio.Spec th = ThemeStudio.active(ctx);
        final Typeface tf = ThemeStudio.font(ctx);
        final float d = ctx.getResources().getDisplayMetrics().density;

        final BottomSheetDialog sheet = new BottomSheetDialog(ctx, R.style.FbV3BottomSheetTheme);
        sheet.getBehavior().setSkipCollapsed(true); sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        LinearLayout outer = new LinearLayout(ctx); outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(ThemeStudio.card(th.bgBar, th.bgMain, th.border, 24, d));
        outer.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 18));

        View handle = new View(ctx); handle.setBackground(ThemeStudio.pill(th.txtMuted, 0, d)); handle.setAlpha(0.4f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(ctx, 40), dp(ctx, 4)); hlp.gravity = Gravity.CENTER_HORIZONTAL; hlp.setMargins(0, 0, 0, dp(ctx, 10));
        handle.setLayoutParams(hlp); outer.addView(handle);

        TextView head = new TextView(ctx); head.setText(profile.optString("name", "Profile Editor"));
        head.setTextColor(th.txtMain); head.setTextSize(15.5f); head.setTypeface(tf, Typeface.BOLD);
        head.setPadding(0, 0, 0, dp(ctx, 8)); outer.addView(head);

        LinearLayout tabRow = new LinearLayout(ctx); tabRow.setOrientation(LinearLayout.HORIZONTAL); tabRow.setPadding(0, 0, 0, dp(ctx, 8));
        final AppCompatButton[] tabBtns = new AppCompatButton[4];
        String[] tabNames = {"Overview", "Proxy", "Shield", "Cookies"};

        NestedScrollView sv = new NestedScrollView(ctx);
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 410)));
        LinearLayout host = new LinearLayout(ctx); host.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout s0 = new LinearLayout(ctx), s1 = new LinearLayout(ctx), s2 = new LinearLayout(ctx), s3 = new LinearLayout(ctx);
        final LinearLayout[] secs = {s0, s1, s2, s3};
        for (int i = 0; i < 4; i++) {
            secs[i].setOrientation(LinearLayout.VERTICAL);
            final int idx = i;
            tabBtns[i] = mkBtn(ctx, tabNames[i], R.drawable.bg_btn_surface, th.txtMain, tf);
            tabBtns[i].setTextSize(11.2f);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, dp(ctx, 34), 1f); tlp.setMargins(dp(ctx, 2), 0, dp(ctx, 2), 0); tabBtns[i].setLayoutParams(tlp);
            tabBtns[i].setOnClickListener(v -> selTab(secs, tabBtns, idx, th));
            tabRow.addView(tabBtns[i]); host.addView(secs[i]);
        }
        outer.addView(tabRow);

        // TAB 0: OVERVIEW
        s0.addView(lbl(ctx, "Profile Name", th, tf));
        final EditText eName = mkIn(ctx, "Profile Name", profile.optString("name", "FB-V3"), false, th); s0.addView(eName);
        s0.addView(lbl(ctx, "Folder", th, tf));
        final Spinner spFolder = mkSpin(ctx, ProfileDatabase.loadFolders(ctx).toArray(new String[0]), profile.optString("folder", "FB Pages")); s0.addView(spFolder);
        s0.addView(lbl(ctx, "Start URL", th, tf));
        final EditText eUrl = mkIn(ctx, "https://m.facebook.com/", profile.optString("start_url", "https://m.facebook.com/"), false, th); s0.addView(eUrl);
        final CheckBox cbDesk = new CheckBox(ctx); cbDesk.setText("Desktop Mode Default (Zero Cookie Loss)");
        cbDesk.setChecked(profile.optBoolean("desktop_mode", false)); cbDesk.setTextColor(th.txtMain); cbDesk.setTypeface(tf); s0.addView(cbDesk);
        s0.addView(lbl(ctx, "Notes / Page List", th, tf));
        final EditText eNote = mkIn(ctx, "নোট বা পেইজ নাম...", profile.optString("note", ""), true, th); s0.addView(eNote);

        // TAB 1: PROXY
        s1.addView(lbl(ctx, "Proxy Protocol", th, tf));
        final Spinner spPType = mkSpin(ctx, new String[]{"None", "HTTP", "HTTPS", "SOCKS5"}, profile.optString("proxy_type", "None")); s1.addView(spPType);
        s1.addView(lbl(ctx, "Host:Port", th, tf));
        final EditText ePHost = mkIn(ctx, "192.168.1.1:8080", profile.optString("fb_proxy", ""), false, th); s1.addView(ePHost);
        s1.addView(lbl(ctx, "Proxy Username (Optional)", th, tf));
        final EditText ePUser = mkIn(ctx, "Username", profile.optString("proxy_user", ""), false, th); s1.addView(ePUser);
        s1.addView(lbl(ctx, "Proxy Password (Optional)", th, tf));
        final EditText ePPass = mkIn(ctx, "Password", profile.optString("proxy_pass", ""), false, th); s1.addView(ePPass);
        AppCompatButton bIp = mkBtn(ctx, "Test Entered Proxy / Live IP Now", R.drawable.bg_btn_run, Color.parseColor("#04131C"), tf);
        bIp.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 38)));
        bIp.setOnClickListener(v -> {
            Toast.makeText(ctx, "Checking IP...", Toast.LENGTH_SHORT).show();
            new Thread(() -> {
                String r = FbLiveChecker.testProxyOrDirectLive(ctx, spPType.getSelectedItem().toString(), ePHost.getText().toString().trim(), ePUser.getText().toString().trim(), ePPass.getText().toString().trim());
                new Handler(Looper.getMainLooper()).post(() -> new AlertDialog.Builder(ctx).setTitle("Live IP Audit").setMessage(r).setPositiveButton("OK", null).show());
            }).start();
        });
        s1.addView(bIp);

        // TAB 2: 1-CLICK SECURITY TEMPLATES (REAL / BALANCED / STRICT)
        s2.addView(lbl(ctx, "1-Click Anti-Detect Template (Switch anytime!)", th, tf));
        final Spinner spSec = mkSpin(ctx, SecurityTemplateEngine.MODE_LABELS,
            SecurityTemplateEngine.MODE_STRICT_PC.equals(SecurityTemplateEngine.normalizeMode(profile.optString("sec_mode"))) ? SecurityTemplateEngine.MODE_LABELS[2]
            : (SecurityTemplateEngine.MODE_REAL.equals(SecurityTemplateEngine.normalizeMode(profile.optString("sec_mode"))) ? SecurityTemplateEngine.MODE_LABELS[1] : SecurityTemplateEngine.MODE_LABELS[0]));
        s2.addView(spSec);

        s2.addView(lbl(ctx, "Strict Masking WebGL Vendor & Renderer", th, tf));
        final EditText eVen = mkIn(ctx, "Qualcomm", profile.optString("fp_webgl_vendor", "Qualcomm"), false, th);
        final EditText eRen = mkIn(ctx, "Adreno (TM) 740", profile.optString("fp_webgl_renderer", "Adreno (TM) 740"), false, th);
        s2.addView(eVen); s2.addView(eRen);

        s2.addView(lbl(ctx, "Custom User-Agent (খালি = 100% Native Chrome PixelScan Green!)", th, tf));
        final EditText eUa = mkIn(ctx, "Leave empty for Real Native Chrome", profile.optString("custom_ua", ""), false, th);
        s2.addView(eUa);

        AppCompatButton bFreshFp = mkBtn(ctx, "Generate Fresh Mask Identity", R.drawable.bg_btn_gold, Color.parseColor("#111827"), tf);
        bFreshFp.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 38)));
        bFreshFp.setOnClickListener(v -> {
            JSONObject fp = SecurityTemplateEngine.buildIdentity(pid + "_" + System.nanoTime(), SecurityTemplateEngine.MODE_STRICT_PC);
            eVen.setText(fp.optString("fp_webgl_vendor")); eRen.setText(fp.optString("fp_webgl_renderer"));
            try { profile.put("fp_seed", fp.optInt("fp_seed")); profile.put("fp_cpu", fp.optInt("fp_cpu")); profile.put("fp_ram", fp.optInt("fp_ram")); } catch (Exception ignored) {}
            Toast.makeText(ctx, "Fresh Mask Seed Generated ✓", Toast.LENGTH_SHORT).show();
        });
        s2.addView(bFreshFp);

        // TAB 3: SAFE MANUAL COOKIES & 2FA
        TextView safeNote = new TextView(ctx);
        safeNote.setText("Safe Session Mode: ব্রাউজার কখনো অটো-কুকি ওভাররাইট করবে না। লগইন সেশন স্থায়ীভাবে এই প্রোফাইলের ফোল্ডারেই সেভ থাকবে।");
        safeNote.setTextColor(Color.parseColor("#34D399")); safeNote.setTextSize(11f); safeNote.setTypeface(tf);
        safeNote.setPadding(0, 0, 0, dp(ctx, 8)); s3.addView(safeNote);

        if (inBrowser && cb != null) {
            LinearLayout lr = new LinearLayout(ctx); lr.setOrientation(LinearLayout.HORIZONTAL); lr.setPadding(0, 0, 0, dp(ctx, 8));
            AppCompatButton bPull = mkBtn(ctx, "Export Live Cookies", R.drawable.bg_btn_accent, Color.WHITE, tf);
            LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, dp(ctx, 38), 1.3f); l1.setMargins(0, 0, dp(ctx, 6), 0); bPull.setLayoutParams(l1);
            bPull.setOnClickListener(v -> { sheet.dismiss(); cb.onExportLiveCookies(); });
            AppCompatButton bClr = mkBtn(ctx, "Clear", R.drawable.bg_btn_danger, Color.WHITE, tf);
            bClr.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 38), 0.7f));
            bClr.setOnClickListener(v -> { sheet.dismiss(); cb.onClearCookies(); });
            lr.addView(bPull); lr.addView(bClr); s3.addView(lr);
        }

        final EditText eSmart = mkIn(ctx, "Quick Paste (uid|pass|2fa|email|cookie / CSV / JSON)", "", false, th);
        final EditText eUid = mkIn(ctx, "FB UID (c_user)", profile.optString("fb_uid", ""), false, th);
        final EditText eUser = mkIn(ctx, "FB Username / Handle", profile.optString("fb_username", ""), false, th);
        final EditText ePass = mkIn(ctx, "FB Password", profile.optString("fb_pass", ""), false, th);
        final EditText e2fa = mkIn(ctx, "2FA Secret (Base32)", profile.optString("fb_2fa", ""), false, th);
        final EditText eEmail = mkIn(ctx, "Linked Email (@duck.com / Gmail / Outlook)", profile.optString("fb_email", ""), false, th);
        final EditText eEmailPass = mkIn(ctx, "Email Password", profile.optString("fb_email_pass", ""), false, th);
        final EditText eEmailNote = mkIn(ctx, "Separate Email Info / Recovery / Alias Notes...", profile.optString("fb_email_note", ""), true, th);
        final EditText eCk = mkIn(ctx, "Cookies (c_user=...; xs=...;)", profile.optString("fb_cookie", ""), true, th);

        s3.addView(eSmart);
        s3.addView(copyRow(ctx, eUid, "UID", tf));
        s3.addView(copyRow(ctx, eUser, "Username", tf));
        s3.addView(copyRow(ctx, ePass, "FB Pass", tf));
        s3.addView(copyRow(ctx, e2fa, "2FA Key", tf));
        s3.addView(lbl(ctx, "Email Vault & Separate Email Notes", th, tf));
        s3.addView(copyRow(ctx, eEmail, "Email", tf));
        s3.addView(copyRow(ctx, eEmailPass, "Mail Pass", tf));
        s3.addView(eEmailNote);

        final TextView tvOtp = new TextView(ctx);
        tvOtp.setText("2FA OTP: " + TotpEngine.generate(profile.optString("fb_2fa")) + "  (" + TotpEngine.secondsLeft() + "s) — Tap to Copy");
        tvOtp.setTextColor(Color.parseColor("#34D399")); tvOtp.setTextSize(12f); tvOtp.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvOtp.setBackground(ThemeStudio.card(th.cardTop, th.cardBot, Color.parseColor("#10B981"), 12, d));
        tvOtp.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        olp.setMargins(0, 0, 0, dp(ctx, 8)); tvOtp.setLayoutParams(olp);
        tvOtp.setOnClickListener(v -> {
            String code = TotpEngine.generate(e2fa.getText().toString().trim());
            tvOtp.setText("2FA OTP: " + code + " (" + TotpEngine.secondsLeft() + "s) — Copied!");
            if (!code.contains("-") && !code.equals("ERROR")) copy(ctx, "2FA OTP", code);
        });
        s3.addView(tvOtp); s3.addView(eCk);

        LinearLayout ckRow = new LinearLayout(ctx); ckRow.setOrientation(LinearLayout.HORIZONTAL);
        AppCompatButton bCopyCk = mkBtn(ctx, "Copy Cookies", R.drawable.bg_btn_gold, Color.parseColor("#111827"), tf);
        LinearLayout.LayoutParams c1 = new LinearLayout.LayoutParams(0, dp(ctx, 38), 1f); c1.setMargins(0, 0, dp(ctx, 5), 0); bCopyCk.setLayoutParams(c1);
        bCopyCk.setOnClickListener(v -> copy(ctx, "Cookies", eCk.getText().toString().trim()));
        ckRow.addView(bCopyCk);
        if (inBrowser && cb != null) {
            AppCompatButton bInj = mkBtn(ctx, "Inject Cookies Now", R.drawable.bg_btn_mint, Color.parseColor("#04131C"), tf);
            bInj.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 38), 1.25f));
            bInj.setOnClickListener(v -> {
                String raw = eCk.getText().toString().trim();
                if (raw.isEmpty()) { Toast.makeText(ctx, "আগে কুকি পেস্ট করো!", Toast.LENGTH_SHORT).show(); return; }
                try { profile.put("fb_cookie", raw); ProfileDatabase.updateProfile(ctx, pid, profile); } catch (Exception ignored) {}
                sheet.dismiss(); cb.onManualInjectCookies(raw, profile);
            });
            ckRow.addView(bInj);
        }
        s3.addView(ckRow);

        sv.addView(host); outer.addView(sv);

        AppCompatButton bSave = mkBtn(ctx, "Save Profile Changes", R.drawable.bg_btn_accent, Color.WHITE, tf);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 44));
        slp.setMargins(0, dp(ctx, 10), 0, 0); bSave.setLayoutParams(slp);
        bSave.setOnClickListener(v -> {
            try {
                profile.put("name", eName.getText().toString().trim());
                if (spFolder.getSelectedItem() != null) profile.put("folder", spFolder.getSelectedItem().toString());
                profile.put("start_url", eUrl.getText().toString().trim());
                profile.put("desktop_mode", cbDesk.isChecked());
                profile.put("note", eNote.getText().toString().trim());

                profile.put("proxy_type", spPType.getSelectedItem().toString());
                profile.put("fb_proxy", ePHost.getText().toString().trim());
                profile.put("proxy_user", ePUser.getText().toString().trim());
                profile.put("proxy_pass", ePPass.getText().toString().trim());

                int secIdx = spSec.getSelectedItemPosition();
                profile.put("sec_mode", SecurityTemplateEngine.MODES[Math.max(0, Math.min(2, secIdx))]);
                profile.put("fp_webgl_vendor", eVen.getText().toString().trim());
                profile.put("fp_webgl_renderer", eRen.getText().toString().trim());
                profile.put("custom_ua", eUa.getText().toString().trim());

                String sm = eSmart.getText().toString().trim();
                if (!sm.isEmpty()) CredentialParser.apply(profile, CredentialParser.parseLine(sm));
                else {
                    String ck = eCk.getText().toString().trim(), uidV = eUid.getText().toString().trim();
                    if (uidV.isEmpty() && !ck.isEmpty()) uidV = CredentialParser.parseLine(ck).uid;
                    profile.put("fb_uid", uidV);
                    profile.put("fb_username", eUser.getText().toString().trim());
                    profile.put("fb_pass", ePass.getText().toString().trim());
                    profile.put("fb_2fa", e2fa.getText().toString().trim().replace(" ", "").toUpperCase());
                    profile.put("fb_email", eEmail.getText().toString().trim());
                    profile.put("fb_email_pass", eEmailPass.getText().toString().trim());
                    profile.put("fb_email_note", eEmailNote.getText().toString().trim());
                    profile.put("fb_cookie", ck);
                }
                ProfileDatabase.updateProfile(ctx, pid, profile);
                sheet.dismiss();
                if (cb != null) cb.onSaved(profile);
            } catch (Exception ignored) {}
        });
        outer.addView(bSave);

        selTab(secs, tabBtns, Math.max(0, Math.min(3, initialTab)), th);
        sheet.setContentView(outer); sheet.show();
    }

    private static void selTab(LinearLayout[] secs, AppCompatButton[] btns, int idx, ThemeStudio.Spec th) {
        for (int i = 0; i < secs.length; i++) {
            secs[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            btns[i].setBackgroundResource(i == idx ? R.drawable.bg_btn_accent : R.drawable.bg_btn_surface);
            btns[i].setTextColor(i == idx ? Color.WHITE : th.txtMain);
        }
    }

    private static TextView lbl(Context c, String s, ThemeStudio.Spec th, Typeface tf) {
        TextView t = new TextView(c); t.setText(s); t.setTextColor(th.txtMuted); t.setTextSize(11f); t.setTypeface(tf, Typeface.BOLD);
        t.setPadding(0, dp(c, 4), 0, dp(c, 3)); return t;
    }

    private static Spinner mkSpin(Context c, String[] opts, String cur) {
        Spinner sp = new Spinner(c);
        sp.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item, opts));
        for (int i = 0; i < opts.length; i++) if (opts[i].equalsIgnoreCase(cur)) { sp.setSelection(i); break; }
        sp.setBackgroundResource(R.drawable.bg_input_glass);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 40));
        lp.setMargins(0, 0, 0, dp(c, 7)); sp.setLayoutParams(lp); return sp;
    }

    private static LinearLayout copyRow(final Context c, final EditText inp, final String lbl, Typeface tf) {
        LinearLayout r = new LinearLayout(c); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(c, 6)); r.setLayoutParams(lp);
        inp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(c, 40), 1f));
        AppCompatButton b = mkBtn(c, "Copy", R.drawable.bg_btn_accent, Color.WHITE, tf);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(c, 60), dp(c, 40)); blp.setMargins(dp(c, 6), 0, 0, 0); b.setLayoutParams(blp);
        b.setOnClickListener(v -> copy(c, lbl, inp.getText().toString().trim()));
        r.addView(inp); r.addView(b); return r;
    }

    private static EditText mkIn(Context c, String hint, String val, boolean multi, ThemeStudio.Spec th) {
        EditText e = new EditText(c); e.setHint(hint); e.setText(val);
        e.setTextColor(th.txtMain); e.setHintTextColor(th.txtMuted); e.setTextSize(12.5f);
        e.setBackgroundResource(R.drawable.bg_input_glass); e.setPadding(dp(c, 11), dp(c, 8), dp(c, 11), dp(c, 8));
        if (multi) { e.setSingleLine(false); e.setMinLines(3); e.setMaxLines(5); } else e.setSingleLine(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, multi ? LinearLayout.LayoutParams.WRAP_CONTENT : dp(c, 40));
        lp.setMargins(0, 0, 0, dp(c, 6)); e.setLayoutParams(lp); return e;
    }

    private static AppCompatButton mkBtn(Context c, String txt, int bg, int fg, Typeface tf) {
        AppCompatButton b = new AppCompatButton(c); b.setText(txt); b.setTextColor(fg); b.setAllCaps(false); b.setTextSize(12f); b.setTypeface(tf, Typeface.BOLD);
        b.setMinHeight(0); b.setMinWidth(0); b.setIncludeFontPadding(false); b.setBackgroundResource(bg); return b;
    }
}
