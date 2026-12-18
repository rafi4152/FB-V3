package com.nexus.fbv3;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.List;

public class ViaSwipeMenuSheet {
    public static class Action {
        public final String label;
        public final int iconRes;
        public final int tintColor;
        public final Runnable run;
        public Action(String l, int ic, int tint, Runnable r) { label = l; iconRes = ic; tintColor = tint; run = r; }
    }

    public static class Page {
        public final String name;
        public final List<Action> actions;
        public Page(String n, List<Action> a) { name = n; actions = a; }
    }

    private static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static void show(final Context ctx, String title, String sub, final List<Page> pages) {
        show(ctx, title, sub, pages, ConfigStore.getViaGridCols(ctx));
    }

    public static void show(final Context ctx, String title, String sub, final List<Page> pages, final int colsInput) {
        if (pages == null || pages.isEmpty()) return;
        final int cols = Math.max(3, Math.min(5, colsInput));
        final ThemeStudio.Spec th = ThemeStudio.active(ctx);
        final Typeface tf = ThemeStudio.font(ctx);
        final float d = ctx.getResources().getDisplayMetrics().density;

        final BottomSheetDialog sheet = new BottomSheetDialog(ctx, R.style.FbV3BottomSheetTheme);
        sheet.getBehavior().setSkipCollapsed(true);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);

        LinearLayout outer = new LinearLayout(ctx); outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(ThemeStudio.card(th.bgBar, th.bgMain, th.accent, 24, d));
        outer.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 16));

        View handle = new View(ctx); handle.setBackground(ThemeStudio.pill(th.txtMuted, 0, d)); handle.setAlpha(0.45f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(ctx, 40), dp(ctx, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL; hlp.setMargins(0, 0, 0, dp(ctx, 9));
        handle.setLayoutParams(hlp); outer.addView(handle);

        LinearLayout hdrRow = new LinearLayout(ctx); hdrRow.setOrientation(LinearLayout.HORIZONTAL); hdrRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvT = new TextView(ctx); tvT.setText(title); tvT.setTextColor(th.txtMain); tvT.setTextSize(14f); tvT.setTypeface(tf, Typeface.BOLD);
        tvT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final TextView tvPageLbl = new TextView(ctx);
        tvPageLbl.setText("◀ " + pages.get(0).name + " ▶");
        tvPageLbl.setTextColor(th.accent); tvPageLbl.setTextSize(11f); tvPageLbl.setTypeface(tf, Typeface.BOLD);
        hdrRow.addView(tvT); hdrRow.addView(tvPageLbl); outer.addView(hdrRow);

        if (sub != null && !sub.isEmpty()) {
            TextView tvS = new TextView(ctx); tvS.setText(GlassSheetHelper.shortenUrl(sub)); tvS.setTextColor(th.txtMuted); tvS.setTextSize(10.5f); tvS.setTypeface(tf);
            tvS.setMaxLines(1); tvS.setPadding(0, dp(ctx, 2), 0, dp(ctx, 9)); outer.addView(tvS);
        }

        final RecyclerView pager = new RecyclerView(ctx);
        final LinearLayoutManager lm = new LinearLayoutManager(ctx, LinearLayoutManager.HORIZONTAL, false);
        pager.setLayoutManager(lm);
        pager.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        pager.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        final PagerSnapHelper snapHelper = new PagerSnapHelper();
        snapHelper.attachToRecyclerView(pager);

        final int iconDp = (cols >= 5) ? 19 : 21;
        final float lblSp = (cols >= 5) ? 9.2f : 10.2f;
        final int padV = (cols >= 5) ? 8 : 9;

        pager.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int vt) {
                LinearLayout pageBox = new LinearLayout(ctx);
                pageBox.setOrientation(LinearLayout.VERTICAL);
                pageBox.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                return new RecyclerView.ViewHolder(pageBox) {};
            }

            @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pIdx) {
                LinearLayout pageBox = (LinearLayout) holder.itemView;
                pageBox.removeAllViews();
                Page pg = pages.get(pIdx);
                for (int i = 0; i < pg.actions.size(); i += cols) {
                    LinearLayout row = new LinearLayout(ctx); row.setOrientation(LinearLayout.HORIZONTAL);
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    rlp.setMargins(0, 0, 0, dp(ctx, 6)); row.setLayoutParams(rlp);
                    for (int c = 0; c < cols; c++) {
                        int idx = i + c;
                        if (idx >= pg.actions.size()) {
                            View sp = new View(ctx); sp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 1), 1f));
                            row.addView(sp); continue;
                        }
                        final Action a = pg.actions.get(idx);
                        LinearLayout cell = new LinearLayout(ctx); cell.setOrientation(LinearLayout.VERTICAL); cell.setGravity(Gravity.CENTER);
                        cell.setBackground(ThemeStudio.card(th.cardTop, th.cardBot, Color.argb(120, Color.red(a.tintColor), Color.green(a.tintColor), Color.blue(a.tintColor)), 13, d));
                        cell.setPadding(dp(ctx, 2), dp(ctx, padV), dp(ctx, 2), dp(ctx, padV - 1));
                        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                        if (c < cols - 1) clp.setMargins(0, 0, dp(ctx, 5), 0);
                        cell.setLayoutParams(clp);

                        ImageView iv = new ImageView(ctx); iv.setImageResource(a.iconRes); iv.setColorFilter(a.tintColor);
                        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, iconDp), dp(ctx, iconDp)));
                        TextView lbl = new TextView(ctx); lbl.setText(a.label); lbl.setTextColor(th.txtMain); lbl.setTextSize(lblSp);
                        lbl.setTypeface(tf, Typeface.BOLD); lbl.setGravity(Gravity.CENTER); lbl.setMaxLines(1); lbl.setPadding(0, dp(ctx, 4), 0, 0);
                        cell.addView(iv); cell.addView(lbl);
                        cell.setOnClickListener(v -> { HapticEngine.tap(ctx, v); sheet.dismiss(); if (a.run != null) a.run.run(); });
                        row.addView(cell);
                    }
                    pageBox.addView(row);
                }
            }

            @Override public int getItemCount() { return pages.size(); }
        });
        outer.addView(pager);

        LinearLayout dotsRow = new LinearLayout(ctx); dotsRow.setOrientation(LinearLayout.HORIZONTAL); dotsRow.setGravity(Gravity.CENTER);
        dotsRow.setPadding(0, dp(ctx, 6), 0, dp(ctx, 2));
        final View[] dots = new View[pages.size()];
        final int[] activePage = {0};
        final Runnable[] updateDots = new Runnable[1];
        updateDots[0] = () -> {
            int cur = Math.max(0, Math.min(pages.size() - 1, activePage[0]));
            tvPageLbl.setText("◀ " + pages.get(cur).name + " ▶");
            for (int i = 0; i < dots.length; i++) {
                dots[i].setBackground(ThemeStudio.pill(i == cur ? th.accent : th.txtMuted, 0, d));
                dots[i].setAlpha(i == cur ? 1f : 0.35f);
                LinearLayout.LayoutParams dlp = (LinearLayout.LayoutParams) dots[i].getLayoutParams();
                dlp.width = dp(ctx, i == cur ? 24 : 8); dots[i].setLayoutParams(dlp);
            }
        };

        for (int i = 0; i < pages.size(); i++) {
            final int pi = i;
            View dot = new View(ctx);
            dot.setBackground(ThemeStudio.pill(i == 0 ? th.accent : th.txtMuted, 0, d));
            dot.setAlpha(i == 0 ? 1f : 0.35f);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(ctx, i == 0 ? 24 : 8), dp(ctx, 6));
            dlp.setMargins(dp(ctx, 4), 0, dp(ctx, 4), 0); dot.setLayoutParams(dlp);
            dot.setOnClickListener(v -> { HapticEngine.tap(ctx, v); pager.smoothScrollToPosition(pi); activePage[0] = pi; updateDots[0].run(); });
            dots[i] = dot; dotsRow.addView(dot);
        }
        outer.addView(dotsRow);

        pager.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    View snap = snapHelper.findSnapView(lm);
                    if (snap != null) {
                        int pos = lm.getPosition(snap);
                        if (pos >= 0 && pos < pages.size() && pos != activePage[0]) {
                            activePage[0] = pos; HapticEngine.tap(ctx, null); updateDots[0].run();
                        }
                    }
                }
            }
        });

        sheet.setContentView(outer);
        SpringFxEngine.springEnter(ctx, outer);
        sheet.show();
    }
}
