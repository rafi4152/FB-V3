package com.nexus.fbv3;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.webkit.CookieManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.widget.AppCompatButton;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import org.json.JSONArray;
import org.json.JSONObject;

public class ViaCookieExplorerSheet {
    public interface Callback {
        void onOpenVault();
        void onReload();
    }

    private static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static void show(final Context ctx, final String url, final Callback cb) {
        final String targetUrl = (url != null && url.startsWith("http")) ? url : "https://www.facebook.com/";
        final ThemeStudio.Spec th = ThemeStudio.active(ctx);
        final Typeface tf = ThemeStudio.font(ctx);
        final float d = ctx.getResources().getDisplayMetrics().density;

        CookieManager cm = CookieManager.getInstance(); cm.flush();
        String raw = cm.getCookie(targetUrl);
        if ((raw == null || raw.trim().isEmpty()) && targetUrl.contains("facebook.com")) raw = cm.getCookie("https://www.facebook.com/");
        final String finalRaw = raw == null ? "" : raw.trim();

        int count = 0; String cUser = "";
        JSONArray jsonArr = new JSONArray();
        if (!finalRaw.isEmpty()) {
            for (String pr : finalRaw.split(";")) {
                int eq = pr.indexOf('='); if (eq <= 0) continue;
                String k = pr.substring(0, eq).trim(), v = pr.substring(eq + 1).trim();
                if ("c_user".equals(k)) cUser = v;
                count++;
                try { jsonArr.put(new JSONObject().put("name", k).put("value", v).put("domain", ".facebook.com").put("path", "/")); } catch (Exception ignored) {}
            }
        }

        final BottomSheetDialog sheet = new BottomSheetDialog(ctx, R.style.FbV3BottomSheetTheme);
        sheet.getBehavior().setSkipCollapsed(true); sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        NestedScrollView sv = new NestedScrollView(ctx);
        LinearLayout lay = new LinearLayout(ctx); lay.setOrientation(LinearLayout.VERTICAL);
        lay.setBackground(ThemeStudio.card(th.bgBar, th.bgMain, th.border, 24, d));
        lay.setPadding(dp(ctx, 15), dp(ctx, 12), dp(ctx, 15), dp(ctx, 20));

        View handle = new View(ctx); handle.setBackground(ThemeStudio.pill(th.txtMuted, 0, d)); handle.setAlpha(0.4f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(ctx, 40), dp(ctx, 4)); hlp.gravity = Gravity.CENTER_HORIZONTAL; hlp.setMargins(0, 0, 0, dp(ctx, 10));
        handle.setLayoutParams(hlp); lay.addView(handle);

        // Clean Summary Status Card (NO ugly 15-card clutter!)
        LinearLayout sumCard = new LinearLayout(ctx); sumCard.setOrientation(LinearLayout.VERTICAL);
        sumCard.setBackground(ThemeStudio.card(Color.parseColor("#132645"), Color.parseColor("#0B172B"), th.accent, 16, d));
        sumCard.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, 0, 0, dp(ctx, 10)); sumCard.setLayoutParams(slp);

        TextView tHost = new TextView(ctx); tHost.setText("Cookie Studio • " + safeHost(targetUrl));
        tHost.setTextColor(Color.WHITE); tHost.setTextSize(14.5f); tHost.setTypeface(tf, Typeface.BOLD);
        TextView tStat = new TextView(ctx);
        tStat.setText((cUser.isEmpty() ? "Session: Guest / Not Logged In" : ("Logged In UID: " + cUser)) + "  •  Total Cookies: " + count);
        tStat.setTextColor(cUser.isEmpty() ? Color.parseColor("#F6C95E") : Color.parseColor("#34D399"));
        tStat.setTextSize(11.5f); tStat.setTypeface(tf, Typeface.BOLD); tStat.setPadding(0, dp(ctx, 3), 0, 0);
        sumCard.addView(tHost); sumCard.addView(tStat); lay.addView(sumCard);

        // Row 1: Copy Header | Copy JSON
        LinearLayout r1 = new LinearLayout(ctx); r1.setOrientation(LinearLayout.HORIZONTAL); r1.setPadding(0, 0, 0, dp(ctx, 8));
        AppCompatButton bCopyHdr = mkBtn(ctx, "Copy Header String", R.drawable.bg_btn_cookie, Color.parseColor("#F6C95E"), tf);
        AppCompatButton bCopyJson = mkBtn(ctx, "Copy JSON Format", R.drawable.bg_btn_shield, Color.parseColor("#93C5FD"), tf);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, dp(ctx, 40), 1f); p1.setMargins(0, 0, dp(ctx, 6), 0);
        bCopyHdr.setLayoutParams(p1); bCopyJson.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 40), 1f));
        bCopyHdr.setOnClickListener(v -> {
            HapticEngine.tap(ctx, v);
            if (finalRaw.isEmpty()) Toast.makeText(ctx, "No cookies to copy!", Toast.LENGTH_SHORT).show();
            else { ((ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Cookies", finalRaw)); Toast.makeText(ctx, "📋 Cookie Header Copied ✓", Toast.LENGTH_SHORT).show(); }
        });
        bCopyJson.setOnClickListener(v -> {
            HapticEngine.tap(ctx, v);
            if (jsonArr.length() == 0) Toast.makeText(ctx, "No cookies to copy!", Toast.LENGTH_SHORT).show();
            else { ((ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Cookies JSON", jsonArr.toString())); Toast.makeText(ctx, "📋 Cookie JSON Copied ✓", Toast.LENGTH_SHORT).show(); }
        });
        r1.addView(bCopyHdr); r1.addView(bCopyJson); lay.addView(r1);

        // Row 2: Manual Import / Vault | 2-Step Clear Site
        LinearLayout r2 = new LinearLayout(ctx); r2.setOrientation(LinearLayout.HORIZONTAL); r2.setPadding(0, 0, 0, dp(ctx, 10));
        AppCompatButton bVault = mkBtn(ctx, "Import / 2FA Vault", R.drawable.bg_btn_run, Color.parseColor("#04131C"), tf);
        AppCompatButton bClear = mkBtn(ctx, "Clear Cookies", R.drawable.bg_btn_stop, Color.WHITE, tf);
        bVault.setLayoutParams(p1); bClear.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 40), 1f));
        bVault.setOnClickListener(v -> { HapticEngine.tap(ctx, v); sheet.dismiss(); if (cb != null) cb.onOpenVault(); });
        bClear.setOnClickListener(v -> {
            HapticEngine.strongWarn(ctx, v);
            new AlertDialog.Builder(ctx).setTitle("Confirm Clear Cookies (2-Step Guard)")
                .setMessage("এই প্রোফাইলের সব লগইন কুকি মুছে ফেলতে চাও? (লগআউট হয়ে যাবে)")
                .setPositiveButton("Yes, Clear", (d2, w2) -> {
                    cm.removeAllCookies(ok -> { cm.flush(); Toast.makeText(ctx, "Cookies Cleared!", Toast.LENGTH_SHORT).show(); sheet.dismiss(); if (cb != null) cb.onReload(); });
                }).setNegativeButton("Cancel", null).show();
        });
        r2.addView(bVault); r2.addView(bClear); lay.addView(r2);

        // Optional Collapsible Inspector (Hidden by default -> clean & minimal!)
        final LinearLayout inspectList = new LinearLayout(ctx); inspectList.setOrientation(LinearLayout.VERTICAL); inspectList.setVisibility(View.GONE);
        final int totalCount = count;
        if (totalCount > 0) {
            final AppCompatButton bToggle = mkBtn(ctx, "Inspect / Edit Individual Keys (" + totalCount + ") ▼", R.drawable.bg_btn_surface, th.txtMuted, tf);
            bToggle.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 36)));
            bToggle.setOnClickListener(v -> {
                boolean show = inspectList.getVisibility() != View.VISIBLE;
                inspectList.setVisibility(show ? View.VISIBLE : View.GONE);
                bToggle.setText(show ? "Hide Individual Keys ▲" : ("Inspect / Edit Individual Keys (" + totalCount + ") ▼"));
            });
            lay.addView(bToggle);

            for (String pr : finalRaw.split(";")) {
                int eq = pr.indexOf('='); if (eq <= 0) continue;
                final String k = pr.substring(0, eq).trim(), val = pr.substring(eq + 1).trim();
                TextView row = new TextView(ctx);
                row.setText(k + " = " + (val.length() > 32 ? val.substring(0, 32) + "…" : val));
                row.setTextColor(th.txtMain); row.setTextSize(11f); row.setTypeface(Typeface.MONOSPACE);
                row.setMaxLines(1); row.setEllipsize(TextUtils.TruncateAt.END);
                row.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
                row.setBackground(ThemeStudio.card(th.cardTop, th.cardBot, th.border, 10, d));
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                ilp.setMargins(0, dp(ctx, 5), 0, 0); row.setLayoutParams(ilp);
                row.setOnClickListener(v -> {
                    final EditText et = new EditText(ctx); et.setText(val); et.setMinLines(2);
                    new AlertDialog.Builder(ctx).setTitle("Edit Cookie: " + k).setView(et)
                        .setPositiveButton("Save", (d2, w2) -> {
                            String host = safeHost(targetUrl); String dom = host.contains("facebook.com") ? ".facebook.com" : host;
                            cm.setCookie(targetUrl, k + "=" + et.getText().toString().trim() + "; Domain=" + dom + "; Path=/; Secure");
                            cm.flush(); Toast.makeText(ctx, "✅ Updated " + k, Toast.LENGTH_SHORT).show(); sheet.dismiss();
                        }).setNegativeButton("Cancel", null).show();
                });
                inspectList.addView(row);
            }
            lay.addView(inspectList);
        }

        sv.addView(lay); sheet.setContentView(sv); SpringFxEngine.springEnter(ctx, lay); sheet.show();
    }

    private static String safeHost(String u) {
        try { String h = Uri.parse(u).getHost(); return h != null ? h : "facebook.com"; } catch (Exception e) { return "facebook.com"; }
    }
    private static AppCompatButton mkBtn(Context c, String t, int bg, int fg, Typeface tf) {
        AppCompatButton b = new AppCompatButton(c); b.setText(t); b.setTextColor(fg); b.setAllCaps(false); b.setTextSize(11.5f);
        b.setTypeface(tf, Typeface.BOLD); b.setMinHeight(0); b.setMinWidth(0); b.setPadding(0, 0, 0, 0); b.setIncludeFontPadding(false); b.setBackgroundResource(bg); return b;
    }
}
