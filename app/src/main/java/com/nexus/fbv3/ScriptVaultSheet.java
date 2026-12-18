package com.nexus.fbv3;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import androidx.appcompat.widget.AppCompatButton;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import org.json.JSONArray;
import org.json.JSONObject;

public class ScriptVaultSheet {
    public interface Runner { void runJs(String code); }
    private static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static void show(final Context ctx, final Runner runner, final Runnable onImportJsFile) {
        final ThemeStudio.Spec th = ThemeStudio.active(ctx);
        final Typeface tf = ThemeStudio.font(ctx);
        final float d = ctx.getResources().getDisplayMetrics().density;

        final BottomSheetDialog sheet = new BottomSheetDialog(ctx, R.style.FbV3BottomSheetTheme);
        sheet.getBehavior().setSkipCollapsed(true); sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        NestedScrollView sv = new NestedScrollView(ctx);
        final LinearLayout lay = new LinearLayout(ctx); lay.setOrientation(LinearLayout.VERTICAL);
        lay.setBackground(ThemeStudio.card(th.bgBar, th.bgMain, th.border, 24, d));
        lay.setPadding(dp(ctx, 15), dp(ctx, 14), dp(ctx, 15), dp(ctx, 20));

        Runnable rebuild = new Runnable() {
            @Override public void run() {
                lay.removeAllViews();
                LinearLayout hdr = new LinearLayout(ctx); hdr.setOrientation(LinearLayout.HORIZONTAL); hdr.setGravity(Gravity.CENTER_VERTICAL);
                hdr.setPadding(0, 0, 0, dp(ctx, 10));
                TextView t = new TextView(ctx); t.setText("Persistent Scripts & Extensions");
                t.setTextColor(th.txtMain); t.setTextSize(15f); t.setTypeface(tf, Typeface.BOLD);
                t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                AppCompatButton bAdd = mkBtn(ctx, "+ Add", R.drawable.bg_btn_accent, Color.WHITE, tf);
                bAdd.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 66), dp(ctx, 34)));
                bAdd.setOnClickListener(v -> openEditor(ctx, -1, this));
                hdr.addView(t); hdr.addView(bAdd);
                if (onImportJsFile != null) {
                    AppCompatButton bImp = mkBtn(ctx, ".js", R.drawable.bg_btn_mint, Color.parseColor("#04131C"), tf);
                    LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(ctx, 48), dp(ctx, 34)); ilp.setMargins(dp(ctx, 5), 0, 0, 0); bImp.setLayoutParams(ilp);
                    bImp.setOnClickListener(v -> { sheet.dismiss(); onImportJsFile.run(); });
                    hdr.addView(bImp);
                }
                lay.addView(hdr);

                TextView sub = new TextView(ctx); sub.setText("Auto-Run অন করা স্ক্রিপ্ট প্রতি রিফ্রেশ বা ট্যাব লোডে অটোমেটিক চলতে থাকবে — কখনো বন্ধ হবে না।");
                sub.setTextColor(th.txtMuted); sub.setTextSize(11f); sub.setTypeface(tf); sub.setPadding(0, 0, 0, dp(ctx, 10));
                lay.addView(sub);

                JSONArray arr = ScriptVaultEngine.load(ctx);
                for (int i = 0; i < arr.length(); i++) {
                    final int idx = i; final JSONObject sc = arr.optJSONObject(i); if (sc == null) continue;
                    LinearLayout card = new LinearLayout(ctx); card.setOrientation(LinearLayout.VERTICAL);
                    card.setBackground(ThemeStudio.card(th.cardTop, th.cardBot, th.border, 15, d));
                    card.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    clp.setMargins(0, 0, 0, dp(ctx, 8)); card.setLayoutParams(clp);

                    TextView nm = new TextView(ctx); nm.setText(sc.optString("name") + (sc.optBoolean("auto", false) ? "  [AUTO-PERSIST]" : "  [MANUAL]"));
                    nm.setTextColor(th.txtMain); nm.setTextSize(13f); nm.setTypeface(tf, Typeface.BOLD);
                    TextView dm = new TextView(ctx); dm.setText("Domain: " + sc.optString("domain", "*"));
                    dm.setTextColor(th.txtMuted); dm.setTextSize(11f); dm.setPadding(0, dp(ctx, 2), 0, dp(ctx, 8));
                    card.addView(nm); card.addView(dm);

                    LinearLayout row = new LinearLayout(ctx); row.setOrientation(LinearLayout.HORIZONTAL);
                    if (runner != null) {
                        AppCompatButton bRun = mkBtn(ctx, "Run", R.drawable.bg_btn_accent, Color.WHITE, tf);
                        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, dp(ctx, 35), 1f); rlp.setMargins(0, 0, dp(ctx, 5), 0); bRun.setLayoutParams(rlp);
                        bRun.setOnClickListener(v -> { sheet.dismiss(); runner.runJs(sc.optString("code", "")); });
                        row.addView(bRun);
                    }
                    AppCompatButton bEdit = mkBtn(ctx, "Edit", R.drawable.bg_btn_surface, th.txtMain, tf);
                    LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, dp(ctx, 35), 1f); elp.setMargins(0, 0, dp(ctx, 5), 0); bEdit.setLayoutParams(elp);
                    bEdit.setOnClickListener(v -> openEditor(ctx, idx, this));
                    AppCompatButton bDel = mkBtn(ctx, "Delete", R.drawable.bg_btn_danger, Color.WHITE, tf);
                    bDel.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 35), 0.85f));
                    bDel.setOnClickListener(v -> {
                        JSONArray a2 = ScriptVaultEngine.load(ctx); JSONArray nxt = new JSONArray();
                        for (int k = 0; k < a2.length(); k++) if (k != idx) nxt.put(a2.optJSONObject(k));
                        ScriptVaultEngine.save(ctx, nxt); run();
                    });
                    row.addView(bEdit); row.addView(bDel); card.addView(row); lay.addView(card);
                }
            }
        };
        rebuild.run(); sv.addView(lay); sheet.setContentView(sv); sheet.show();
    }

    private static void openEditor(final Context ctx, final int editIdx, final Runnable onDone) {
        JSONArray arr = ScriptVaultEngine.load(ctx);
        JSONObject old = (editIdx >= 0 && editIdx < arr.length()) ? arr.optJSONObject(editIdx) : null;
        LinearLayout lay = new LinearLayout(ctx); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(ctx, 16), dp(ctx, 10), dp(ctx, 16), dp(ctx, 10));
        final EditText eN = new EditText(ctx); eN.setHint("Script / Extension Name"); eN.setText(old != null ? old.optString("name") : "");
        final EditText eD = new EditText(ctx); eD.setHint("Domain (facebook.com or *)"); eD.setText(old != null ? old.optString("domain", "facebook.com") : "facebook.com");
        final CheckBox cbA = new CheckBox(ctx); cbA.setText("Auto-Run on EVERY page load & refresh"); cbA.setChecked(old == null || old.optBoolean("auto", true));
        final EditText eC = new EditText(ctx); eC.setHint("JavaScript / Bookmarklet code"); eC.setMinLines(4); eC.setText(old != null ? old.optString("code") : "");
        lay.addView(eN); lay.addView(eD); lay.addView(cbA); lay.addView(eC);

        new AlertDialog.Builder(ctx).setTitle(old == null ? "New Script / Extension" : "Edit Script").setView(lay)
            .setPositiveButton("Save", (d, w) -> {
                try {
                    String nm = eN.getText().toString().trim(), cd = eC.getText().toString().trim();
                    if (nm.isEmpty() || cd.isEmpty()) { Toast.makeText(ctx, "নাম ও কোড দাও!", Toast.LENGTH_SHORT).show(); return; }
                    JSONObject it = new JSONObject().put("id", "sc_" + System.currentTimeMillis()).put("name", nm)
                        .put("domain", eD.getText().toString().trim()).put("auto", cbA.isChecked()).put("code", cd);
                    JSONArray a = ScriptVaultEngine.load(ctx);
                    if (editIdx >= 0 && editIdx < a.length()) a.put(editIdx, it); else a.put(it);
                    ScriptVaultEngine.save(ctx, a); if (onDone != null) onDone.run();
                } catch (Exception ignored) {}
            }).setNegativeButton("Cancel", null).show();
    }

    private static AppCompatButton mkBtn(Context c, String txt, int bg, int fg, Typeface tf) {
        AppCompatButton b = new AppCompatButton(c); b.setText(txt); b.setTextColor(fg); b.setAllCaps(false); b.setTextSize(11.5f); b.setTypeface(tf, Typeface.BOLD);
        b.setMinHeight(0); b.setMinWidth(0); b.setIncludeFontPadding(false); b.setBackgroundResource(bg); return b;
    }
}
