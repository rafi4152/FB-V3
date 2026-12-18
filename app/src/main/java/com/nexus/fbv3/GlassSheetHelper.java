package com.nexus.fbv3;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.List;

public class GlassSheetHelper {
    public static class Item {
        public final String title, sub, badge;
        public final Runnable action;
        public Item(String t, String s, String b, Runnable a) { title = t; sub = s; badge = b; action = a; }
    }

    private static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static String shortenUrl(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.startsWith("http://") || s.startsWith("https://")) {
            try {
                Uri u = Uri.parse(s);
                String h = u.getHost(), p = u.getPath();
                String compact = (h != null ? h : "") + (p != null && p.length() > 1 ? p : "");
                if (compact.length() > 48) compact = compact.substring(0, 48) + "…";
                if (!compact.isEmpty()) return compact;
            } catch (Exception ignored) {}
        }
        return s.length() > 64 ? (s.substring(0, 64) + "…") : s;
    }

    public static void showList(final Context ctx, String title, String sub, List<Item> items) {
        final ThemeStudio.Spec th = ThemeStudio.active(ctx);
        final Typeface tf = ThemeStudio.font(ctx);
        final float d = ctx.getResources().getDisplayMetrics().density;
        final boolean multi = ConfigStore.isMultiColorCardsOn(ctx) && !th.isLight;

        final BottomSheetDialog sheet = new BottomSheetDialog(ctx, R.style.FbV3BottomSheetTheme);
        sheet.getBehavior().setSkipCollapsed(true); sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        LinearLayout outer = new LinearLayout(ctx); outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(ThemeStudio.card(th.bgBar, th.bgMain, th.border, 24, d));
        outer.setPadding(dp(ctx, 15), dp(ctx, 10), dp(ctx, 15), dp(ctx, 20));

        View handle = new View(ctx); handle.setBackground(ThemeStudio.pill(th.txtMuted, 0, d)); handle.setAlpha(0.4f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(ctx, 42), dp(ctx, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL; hlp.setMargins(0, 0, 0, dp(ctx, 11));
        handle.setLayoutParams(hlp); outer.addView(handle);

        TextView tvT = new TextView(ctx); tvT.setText(title); tvT.setTextColor(th.txtMain); tvT.setTextSize(15.5f); tvT.setTypeface(tf, Typeface.BOLD);
        outer.addView(tvT);
        if (sub != null && !sub.isEmpty()) {
            TextView tvS = new TextView(ctx); tvS.setText(shortenUrl(sub)); tvS.setTextColor(th.txtMuted); tvS.setTextSize(11.2f); tvS.setTypeface(tf);
            tvS.setMaxLines(1); tvS.setEllipsize(TextUtils.TruncateAt.END);
            tvS.setPadding(0, dp(ctx, 2), 0, dp(ctx, 10)); outer.addView(tvS);
        }

        NestedScrollView sv = new NestedScrollView(ctx);
        LinearLayout list = new LinearLayout(ctx); list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < items.size(); i++) {
            final Item it = items.get(i);
            String[] pal = ThemeStudio.MULTI_CARDS[i % ThemeStudio.MULTI_CARDS.length];
            int topC = multi ? Color.parseColor(pal[0]) : th.cardTop;
            int botC = multi ? Color.parseColor(pal[1]) : th.cardBot;
            int brdC = multi ? Color.parseColor(pal[2]) : th.border;
            int bdgC = multi ? Color.parseColor(pal[2]) : th.accent;

            LinearLayout row = new LinearLayout(ctx); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(ThemeStudio.card(topC, botC, brdC, 15, d));
            row.setPadding(dp(ctx, 13), dp(ctx, 11), dp(ctx, 13), dp(ctx, 11));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, 0, 0, dp(ctx, 8)); row.setLayoutParams(rlp);

            LinearLayout col = new LinearLayout(ctx); col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView t1 = new TextView(ctx); t1.setText(it.title); t1.setTextColor(multi ? Color.WHITE : th.txtMain); t1.setTextSize(13f); t1.setTypeface(tf, Typeface.BOLD);
            t1.setMaxLines(1); t1.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(t1);
            if (it.sub != null && !it.sub.isEmpty()) {
                TextView t2 = new TextView(ctx); t2.setText(shortenUrl(it.sub)); t2.setTextColor(multi ? Color.parseColor("#CBD5E1") : th.txtMuted); t2.setTextSize(11f); t2.setTypeface(tf);
                t2.setMaxLines(2); t2.setEllipsize(TextUtils.TruncateAt.END);
                t2.setPadding(0, dp(ctx, 2), 0, 0); col.addView(t2);
            }
            row.addView(col);

            if (it.badge != null && !it.badge.isEmpty()) {
                TextView b = new TextView(ctx); b.setText(it.badge); b.setTextColor(Color.parseColor("#04131C"));
                b.setTextSize(10f); b.setTypeface(tf, Typeface.BOLD); b.setMaxLines(1);
                b.setBackground(ThemeStudio.pill(bdgC, 0, d));
                b.setPadding(dp(ctx, 9), dp(ctx, 4), dp(ctx, 9), dp(ctx, 4));
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                blp.setMargins(dp(ctx, 8), 0, 0, 0); b.setLayoutParams(blp);
                row.addView(b);
            }

            row.setOnClickListener(v -> { HapticEngine.tap(ctx, v); sheet.dismiss(); if (it.action != null) it.action.run(); });
            list.addView(row);
        }
        sv.addView(list); outer.addView(sv);
        sheet.setContentView(outer); sheet.show();
    }
}
