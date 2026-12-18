package com.nexus.fbv3;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.List;
import java.util.Set;

public class ViaMenuCustomizerSheet {
    private static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static void show(final Context ctx, final Runnable onDone) {
        final ThemeStudio.Spec th = ThemeStudio.active(ctx);
        final Typeface tf = ThemeStudio.font(ctx);
        final float d = ctx.getResources().getDisplayMetrics().density;

        final BottomSheetDialog sheet = new BottomSheetDialog(ctx, R.style.FbV3BottomSheetTheme);
        sheet.getBehavior().setSkipCollapsed(true);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);

        LinearLayout outer = new LinearLayout(ctx); outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(ThemeStudio.card(th.bgBar, th.bgMain, th.accent, 24, d));
        outer.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 18));

        View handle = new View(ctx); handle.setBackground(ThemeStudio.pill(th.txtMuted, 0, d)); handle.setAlpha(0.45f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(ctx, 42), dp(ctx, 4)); hlp.gravity = Gravity.CENTER_HORIZONTAL; hlp.setMargins(0, 0, 0, dp(ctx, 10));
        handle.setLayoutParams(hlp); outer.addView(handle);

        TextView head = new TextView(ctx); head.setText("Via Menu Grid & 72-Tool Order Studio");
        head.setTextColor(th.txtMain); head.setTextSize(15.5f); head.setTypeface(tf, Typeface.BOLD);
        outer.addView(head);

        final TextView tvGridInfo = new TextView(ctx);
        tvGridInfo.setTextColor(th.accent); tvGridInfo.setTextSize(11.5f); tvGridInfo.setTypeface(tf, Typeface.BOLD);
        tvGridInfo.setPadding(0, dp(ctx, 3), 0, dp(ctx, 8));
        outer.addView(tvGridInfo);

        // Grid Dimension Selector Buttons (Cols 3/4/5 & Rows 3/4/5/6 -> e.g. 4x5 or 5x6!)
        LinearLayout gridCtrl = new LinearLayout(ctx); gridCtrl.setOrientation(LinearLayout.HORIZONTAL); gridCtrl.setPadding(0, 0, 0, dp(ctx, 10));
        final AppCompatButton bCols = mkBtn(ctx, "", R.drawable.bg_btn_shield, Color.parseColor("#93C5FD"), tf);
        final AppCompatButton bRows = mkBtn(ctx, "", R.drawable.bg_btn_cookie, Color.parseColor("#F6C95E"), tf);
        final AppCompatButton bReset = mkBtn(ctx, "Reset", R.drawable.bg_btn_stop, Color.WHITE, tf);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, dp(ctx, 36), 1.15f); lp1.setMargins(0, 0, dp(ctx, 6), 0);
        bCols.setLayoutParams(lp1); bRows.setLayoutParams(lp1);
        bReset.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 36), 0.7f));
        gridCtrl.addView(bCols); gridCtrl.addView(bRows); gridCtrl.addView(bReset);
        outer.addView(gridCtrl);

        NestedScrollView nsv = new NestedScrollView(ctx);
        nsv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 430)));
        final LinearLayout listBox = new LinearLayout(ctx); listBox.setOrientation(LinearLayout.VERTICAL);
        nsv.addView(listBox); outer.addView(nsv);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] = () -> {
            int cols = ConfigStore.getViaGridCols(ctx), rows = ConfigStore.getViaGridRows(ctx);
            int perPage = cols * rows;
            bCols.setText("Cols: " + cols + " (3-5)");
            bRows.setText("Rows: " + rows + " (3-6)");
            List<String> ids = ViaToolsRegistry.getOrderedIds(ctx, true);
            Set<String> hidden = ViaToolsRegistry.getHiddenSet(ctx);
            int visCnt = 0; for (String id : ids) if (!hidden.contains(id)) visCnt++;
            int pages = Math.max(1, (visCnt + perPage - 1) / perPage);
            tvGridInfo.setText("Active Grid: " + cols + "×" + rows + " (" + perPage + "/page • " + pages + " Snap Pages • " + visCnt + " Visible Tools)");

            listBox.removeAllViews();
            int visIndex = 0;
            for (int i = 0; i < ids.size(); i++) {
                final int idx = i;
                final String id = ids.get(i);
                ViaToolsRegistry.ToolDef td = ViaToolsRegistry.byId(id);
                if (td == null) continue;
                final boolean isHid = hidden.contains(id);

                if (!isHid && visIndex % perPage == 0) {
                    TextView pgHdr = new TextView(ctx);
                    pgHdr.setText("── PAGE " + ((visIndex / perPage) + 1) + " (" + cols + "×" + rows + ") ──");
                    pgHdr.setTextColor(th.accent); pgHdr.setTextSize(11f); pgHdr.setTypeface(tf, Typeface.BOLD);
                    pgHdr.setPadding(dp(ctx, 4), dp(ctx, 6), 0, dp(ctx, 5));
                    listBox.addView(pgHdr);
                }
                if (!isHid) visIndex++;

                LinearLayout row = new LinearLayout(ctx); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(ThemeStudio.card(isHid ? th.bgBar : th.cardTop, th.cardBot, isHid ? th.border : td.tintColor, 13, d));
                row.setAlpha(isHid ? 0.55f : 1f);
                row.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 8), dp(ctx, 8));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.setMargins(0, 0, 0, dp(ctx, 6)); row.setLayoutParams(rlp);

                TextView nm = new TextView(ctx);
                nm.setText((idx + 1) + ". " + td.label + "  [" + td.category + "]");
                nm.setTextColor(th.txtMain); nm.setTextSize(12f); nm.setTypeface(tf, Typeface.BOLD);
                nm.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(nm);

                AppCompatButton bTop = mkMini(ctx, "Top", R.drawable.bg_btn_gold, Color.parseColor("#111827"), tf);
                AppCompatButton bUp = mkMini(ctx, "▲", R.drawable.bg_btn_shield, Color.WHITE, tf);
                AppCompatButton bDn = mkMini(ctx, "▼", R.drawable.bg_btn_shield, Color.WHITE, tf);
                AppCompatButton bVis = mkMini(ctx, isHid ? "Show" : "Hide", isHid ? R.drawable.bg_btn_run : R.drawable.bg_btn_surface, isHid ? Color.parseColor("#04131C") : th.txtMuted, tf);

                bTop.setOnClickListener(v -> {
                    HapticEngine.tap(ctx, v);
                    List<String> cur = ViaToolsRegistry.getOrderedIds(ctx, true);
                    cur.remove(id); cur.add(0, id);
                    ViaToolsRegistry.saveOrderedIds(ctx, cur);
                    rebuild[0].run();
                });
                bUp.setOnClickListener(v -> {
                    if (idx <= 0) return;
                    HapticEngine.tap(ctx, v);
                    List<String> cur = ViaToolsRegistry.getOrderedIds(ctx, true);
                    String tmp = cur.get(idx - 1); cur.set(idx - 1, cur.get(idx)); cur.set(idx, tmp);
                    ViaToolsRegistry.saveOrderedIds(ctx, cur);
                    rebuild[0].run();
                });
                bDn.setOnClickListener(v -> {
                    List<String> cur = ViaToolsRegistry.getOrderedIds(ctx, true);
                    if (idx >= cur.size() - 1) return;
                    HapticEngine.tap(ctx, v);
                    String tmp = cur.get(idx + 1); cur.set(idx + 1, cur.get(idx)); cur.set(idx, tmp);
                    ViaToolsRegistry.saveOrderedIds(ctx, cur);
                    rebuild[0].run();
                });
                bVis.setOnClickListener(v -> {
                    HapticEngine.tap(ctx, v);
                    Set<String> hSet = ViaToolsRegistry.getHiddenSet(ctx);
                    if (hSet.contains(id)) hSet.remove(id); else hSet.add(id);
                    ViaToolsRegistry.saveHiddenSet(ctx, hSet);
                    rebuild[0].run();
                });

                row.addView(bTop); row.addView(bUp); row.addView(bDn); row.addView(bVis);
                listBox.addView(row);
            }
        };

        bCols.setOnClickListener(v -> {
            HapticEngine.tap(ctx, v);
            int cur = ConfigStore.getViaGridCols(ctx);
            ConfigStore.setViaGridCols(ctx, cur >= 5 ? 3 : cur + 1);
            rebuild[0].run();
            if (onDone != null) onDone.run();
        });
        bRows.setOnClickListener(v -> {
            HapticEngine.tap(ctx, v);
            int cur = ConfigStore.getViaGridRows(ctx);
            ConfigStore.setViaGridRows(ctx, cur >= 6 ? 3 : cur + 1);
            rebuild[0].run();
            if (onDone != null) onDone.run();
        });
        bReset.setOnClickListener(v -> {
            HapticEngine.tap(ctx, v);
            ConfigStore.setViaGridCols(ctx, 4); ConfigStore.setViaGridRows(ctx, 5);
            ConfigStore.setViaToolsOrder(ctx, ""); ConfigStore.setViaHiddenTools(ctx, "");
            Toast.makeText(ctx, "↺ Via Menu Reset to Default (4×5)", Toast.LENGTH_SHORT).show();
            rebuild[0].run();
            if (onDone != null) onDone.run();
        });

        rebuild[0].run();
        sheet.setContentView(outer);
        SpringFxEngine.springEnter(ctx, outer);
        sheet.show();
    }

    private static AppCompatButton mkBtn(Context c, String t, int bg, int fg, Typeface tf) {
        AppCompatButton b = new AppCompatButton(c); b.setText(t); b.setTextColor(fg); b.setAllCaps(false); b.setTextSize(11.2f);
        b.setTypeface(tf, Typeface.BOLD); b.setMinHeight(0); b.setMinWidth(0); b.setPadding(0, 0, 0, 0); b.setIncludeFontPadding(false); b.setBackgroundResource(bg); return b;
    }

    private static AppCompatButton mkMini(Context c, String t, int bg, int fg, Typeface tf) {
        AppCompatButton b = new AppCompatButton(c); b.setText(t); b.setTextColor(fg); b.setAllCaps(false); b.setTextSize(10f);
        b.setTypeface(tf, Typeface.BOLD); b.setMinHeight(0); b.setMinWidth(0); b.setIncludeFontPadding(false);
        b.setPadding(dp(c, 7), dp(c, 5), dp(c, 7), dp(c, 5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(c, 28));
        lp.setMargins(dp(c, 3), 0, 0, 0); b.setLayoutParams(lp);
        b.setBackgroundResource(bg); return b;
    }
}
