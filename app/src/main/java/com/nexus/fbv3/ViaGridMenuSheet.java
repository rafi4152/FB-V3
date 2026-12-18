package com.nexus.fbv3;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.List;

public class ViaGridMenuSheet {
    public static class Action {
        public final String label;
        public final int iconRes;
        public final int tintColor;
        public final Runnable run;
        public Action(String l, int ic, int tint, Runnable r) { label = l; iconRes = ic; tintColor = tint; run = r; }
    }

    private static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static void show(final Context ctx, String title, String sub, List<Action> actions) {
        final ThemeStudio.Spec th = ThemeStudio.active(ctx);
        final Typeface tf = ThemeStudio.font(ctx);
        final float d = ctx.getResources().getDisplayMetrics().density;

        final BottomSheetDialog sheet = new BottomSheetDialog(ctx, R.style.FbV3BottomSheetTheme);
        LinearLayout outer = new LinearLayout(ctx); outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(ThemeStudio.card(th.bgBar, th.bgMain, th.border, 24, d));
        outer.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 18));

        View handle = new View(ctx); handle.setBackground(ThemeStudio.pill(th.txtMuted, 0, d)); handle.setAlpha(0.4f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(ctx, 40), dp(ctx, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL; hlp.setMargins(0, 0, 0, dp(ctx, 10));
        handle.setLayoutParams(hlp); outer.addView(handle);

        TextView tvT = new TextView(ctx); tvT.setText(title); tvT.setTextColor(th.txtMain); tvT.setTextSize(14.5f); tvT.setTypeface(tf, Typeface.BOLD);
        tvT.setMaxLines(1); outer.addView(tvT);
        if (sub != null && !sub.isEmpty()) {
            TextView tvS = new TextView(ctx); tvS.setText(GlassSheetHelper.shortenUrl(sub)); tvS.setTextColor(th.txtMuted); tvS.setTextSize(11f); tvS.setTypeface(tf);
            tvS.setMaxLines(1); tvS.setPadding(0, dp(ctx, 2), 0, dp(ctx, 12)); outer.addView(tvS);
        }

        // Crisp 4-Column Via Browser Outlined Icon Grid!
        int cols = 4;
        for (int i = 0; i < actions.size(); i += cols) {
            LinearLayout row = new LinearLayout(ctx); row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, 0, 0, dp(ctx, 8)); row.setLayoutParams(rlp);

            for (int c = 0; c < cols; c++) {
                int idx = i + c;
                if (idx >= actions.size()) {
                    View sp = new View(ctx); sp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 1), 1f));
                    row.addView(sp); continue;
                }
                final Action a = actions.get(idx);
                LinearLayout cell = new LinearLayout(ctx); cell.setOrientation(LinearLayout.VERTICAL); cell.setGravity(Gravity.CENTER);
                cell.setBackground(ThemeStudio.card(th.cardTop, th.cardBot, th.border, 14, d));
                cell.setPadding(dp(ctx, 4), dp(ctx, 11), dp(ctx, 4), dp(ctx, 10));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (c < cols - 1) clp.setMargins(0, 0, dp(ctx, 6), 0);
                cell.setLayoutParams(clp);

                ImageView iv = new ImageView(ctx); iv.setImageResource(a.iconRes);
                iv.setColorFilter(a.tintColor);
                iv.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 22), dp(ctx, 22)));
                cell.addView(iv);

                TextView lbl = new TextView(ctx); lbl.setText(a.label); lbl.setTextColor(th.txtMain); lbl.setTextSize(10.2f);
                lbl.setTypeface(tf, Typeface.BOLD); lbl.setGravity(Gravity.CENTER); lbl.setMaxLines(1);
                lbl.setPadding(0, dp(ctx, 6), 0, 0);
                cell.addView(lbl);

                cell.setOnClickListener(v -> { HapticEngine.tap(ctx, v); sheet.dismiss(); if (a.run != null) a.run.run(); });
                row.addView(cell);
            }
            outer.addView(row);
        }
        sheet.setContentView(outer); sheet.show();
    }
}
