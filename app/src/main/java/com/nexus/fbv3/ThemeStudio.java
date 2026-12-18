package com.nexus.fbv3;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.widget.SwitchCompat;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class ThemeStudio {
    private static final Map<String, Typeface> FONT_CACHE = new HashMap<>();
    private static final Map<String, Drawable> BG_CACHE = new HashMap<>();

    public static final String[] FONT_NAMES = {
        "01. Noto Bengali UI Bold (সুপার শার্প বাংলা - Default)",
        "02. Noto Bengali UI Black (হাই-বোল্ড বাংলা)",
        "03. Noto Bengali UI ExtraBold (ক্লিন বোল্ড বাংলা)",
        "04. Lato Black (আল্ট্রা বোল্ড ইংলিশ)",
        "05. Lato Heavy (প্রিমিয়াম হেভি বোল্ড)",
        "06. Lato Bold (টেলিগ্রাম বোল্ড)",
        "07. Noto Sans ExtraBold (প্লে-স্টোর বোল্ড)",
        "08. Noto Sans Bengali Black (মোটা বাংলা)",
        "09. Noto Sans Bengali ExtraBold (কড়া বাংলা)",
        "10. Noto Sans Bengali Bold (ব্যালেন্সড বাংলা)",
        "11. Noto Serif Bengali Black (রাজকীয় বাংলা বোল্ড)",
        "12. Noto Serif Bengali Bold (ক্লাসিক বাংলা)",
        "13. DejaVu Sans Bold (ক্রিস্প বোল্ড)",
        "14. Liberation Sans Bold (শার্প ডেভ)",
        "15. DejaVu Sans Mono Bold (হ্যাকার বোল্ড)",
        "16. Google Sans Clean",
        "17. Lato SemiBold",
        "18. Noto Sans Bengali SemiBold",
        "19. Noto Bengali UI SemiBold",
        "20. Lato Medium",
        "21. Noto Sans Bengali Medium",
        "22. Noto Bengali UI Medium"
    };
    private static final String[] FONT_FILES = {
        "fonts/noto_bn_ui_bold.ttf", "fonts/noto_bn_ui_black.ttf", "fonts/noto_bn_ui_extrabold.ttf",
        "fonts/lato_black.ttf", "fonts/lato_heavy.ttf", "fonts/lato_bold.ttf",
        "fonts/noto_sans_extrabold.ttf", "fonts/noto_bn_black.ttf", "fonts/noto_bn_extra.ttf",
        "fonts/noto_bn_bold.ttf", "fonts/noto_serif_bn_black.ttf", "fonts/noto_bn_serif.ttf",
        "fonts/dejavu_sans_bold.ttf", "fonts/liberation_bold.ttf", "fonts/dejavu_mono_bold.ttf",
        "fonts/google_sans.ttf", "fonts/lato_semi.ttf", "fonts/noto_bn_semi.ttf",
        "fonts/noto_bn_ui_semi.ttf", "fonts/lato_med.ttf", "fonts/noto_bn_med.ttf", "fonts/noto_bn_ui_med.ttf"
    };

    // {Name, bgMain, bgBar, cardTop, cardBot, accent, accent2, txtMain, txtMuted, border, backdropTag}
    public static final String[][] THEMES = {
        {"01. Belgian Melted Chocolate (VIP)", "#210E08", "#34170E", "#522516", "#31140B", "#F6C95E", "#FB923C", "#FFF7ED", "#D6B59C", "#7C4123", "choco"},
        {"02. Ferrero Hazelnut Gold",          "#1E0F06", "#331A0B", "#522A12", "#301709", "#FACC15", "#D97706", "#FFFBEB", "#E2C39F", "#92571C", "choco"},
        {"03. Nutella Velvet Dark",            "#260E0B", "#3E1813", "#5E261E", "#381510", "#FB923C", "#F6C95E", "#FFF7ED", "#D9B3AC", "#87382B", "choco"},
        {"04. Cadbury Silk Purple-Choco",      "#210D30", "#36154F", "#522278", "#31134A", "#F6C95E", "#C084FC", "#FAF5FF", "#D8B4FE", "#7E3AB5", "choco"},
        {"05. Dark Espresso & Gold",           "#100A08", "#1C120E", "#2C1C16", "#1D120D", "#E8C07D", "#F59E0B", "#FFF8F0", "#C4A892", "#5C3D2E", "choco"},
        {"06. Milk Chocolate Caramel",         "#24130C", "#361D12", "#4B291B", "#331A10", "#FDE047", "#F97316", "#FFFBEB", "#E2C3AA", "#925433", "choco"},
        {"07. KitKat Crisp Cocoa Red",         "#1D0909", "#301010", "#471818", "#2B0E0E", "#FB7185", "#F6C95E", "#FFF1F2", "#E5B5B5", "#9F2B2B", "choco"},
        {"08. Mocha Truffle Velvet",           "#1C0E0C", "#2E1714", "#44221D", "#2C1511", "#F59E0B", "#F472B6", "#FFF7ED", "#D6B2A8", "#7A3D33", "choco"},
        {"09. Chocolate Mint Fusion",          "#120B08", "#1A1E1A", "#252B23", "#161B16", "#00E5A3", "#F6C95E", "#F8FAFC", "#A7F3D0", "#2F5E4E", "choco"},
        {"10. Salted Caramel Fudge",           "#1F1108", "#321C0E", "#4A2A16", "#2F190C", "#FBBF24", "#FB923C", "#FFFBEB", "#DFC0A0", "#9A5B25", "choco"},
        {"11. Double Fudge Brownie",           "#130907", "#21100C", "#331913", "#1E0E0A", "#E2A86B", "#F59E0B", "#FFF7ED", "#C9A99B", "#693528", "choco"},
        {"12. Hot Cocoa Marshmallow",          "#211310", "#331E19", "#4A2C25", "#301B16", "#FBCFE8", "#F6C95E", "#FFF5F7", "#E2C4BE", "#8C5246", "choco"},
        {"13. Tiramisu Espresso Cream",        "#1A120D", "#2B1E16", "#402D21", "#281B13", "#FDE68A", "#D97706", "#FFFBEB", "#D6C2B0", "#7D583E", "choco"},
        {"14. Hershey Matte Cocoa",            "#140B09", "#221310", "#341D18", "#1F110E", "#CBD5E1", "#E8C07D", "#F8FAFC", "#C2AEAA", "#633A31", "choco"},
        {"15. White Choco Strawberry (Light)", "#FAF0EC", "#FFFFFF", "#FFFFFF", "#FDF4F0", "#BE185D", "#D97706", "#2B110B", "#7C4D42", "#E6C7BC", "choco"},
        {"16. Telegram iOS Liquid Glass",      "#060911", "#0D1322", "#182032", "#111725", "#38BDF8", "#60A5FA", "#F8FAFC", "#94A3B8", "#2B3B58", "glass"},
        {"17. GoLogin Mobile Pro Dark",        "#0B0F17", "#111827", "#162032", "#101724", "#00C48C", "#34D399", "#F8FAFC", "#8B9BB4", "#24354F", "glass"},
        {"18. Via Midnight Minimal",           "#080C12", "#111824", "#182233", "#111826", "#60A5FA", "#38BDF8", "#F8FAFC", "#94A3B8", "#2A3A54", "glass"},
        {"19. Meta Executive Clean Light",     "#EEF2F7", "#FFFFFF", "#FFFFFF", "#F8FAFC", "#1877F2", "#2563EB", "#0F172A", "#64748B", "#CBD5E1", "glass"},
        {"20. Plush Doll Velvet (Trending)",   "#210E24", "#321636", "#47204D", "#2F1433", "#F472B6", "#FBCFE8", "#FFF1F8", "#E5B8D8", "#7E3A87", "plush"},
        {"21. Pastel Kitty Cream (Light)",     "#F9EEF6", "#FFFFFF", "#FFFFFF", "#FDF2F8", "#EC4899", "#A855F7", "#2E1065", "#7E5B8E", "#E9C5E1", "plush"},
        {"22. Teddy Cream Plush",              "#2A1912", "#3F261B", "#543426", "#3A2218", "#FDE68A", "#F472B6", "#FFFBEB", "#DFC3B0", "#8A5B44", "plush"},
        {"23. Facebook Royal Sapphire",        "#081226", "#0F2042", "#173161", "#102246", "#1877F2", "#60A5FA", "#F8FAFC", "#BFDBFE", "#2563EB", "glass"},
        {"24. Emerald Stealth Noir",           "#051410", "#0A211B", "#10352A", "#0A221B", "#10B981", "#34D399", "#ECFDF5", "#A7F3D0", "#1E5B48", "glass"},
        {"25. Tokyo Cyber Neon",               "#080918", "#12132B", "#1C1B3D", "#121229", "#00F5D4", "#F43F5E", "#F8FAFC", "#A5B4FC", "#4338CA", "glass"},
        {"26. Obsidian 24K Luxury",            "#09090D", "#141318", "#241E14", "#17130D", "#FACC15", "#F59E0B", "#FFFDF5", "#D1C1A3", "#6B5222", "glass"},
        {"27. Arctic Aurora Cyan",             "#06141C", "#0B2430", "#123747", "#0B2531", "#22D3EE", "#34D399", "#ECFEFF", "#A5F3FC", "#1E607A", "glass"},
        {"28. Crimson Ruby VIP",               "#1A080E", "#2C0D18", "#421324", "#2B0C17", "#FB7185", "#F6C95E", "#FFF1F2", "#FECDD3", "#881337", "glass"},
        {"29. Royal Amethyst Glow",            "#120A20", "#1E1136", "#2D1952", "#1D1036", "#C084FC", "#38BDF8", "#FAF5FF", "#D8B4FE", "#581C87", "glass"},
        {"30. Carbon Pro Stealth",             "#0A0B0E", "#14161D", "#1E222C", "#14171F", "#94A3B8", "#38BDF8", "#F8FAFC", "#94A3B8", "#334155", "glass"}
    };

    // 8 Vibrant 3D Glass & Luscious Chocolate Card Palettes {top, bot, glowBorder, btnTop, btnBot}
    public static final String[][] MULTI_CARDS = {
        {"#5C2812", "#321308", "#F6C95E", "#F59E0B", "#B45309"}, // Melted Belgian Chocolate Gold
        {"#133D75", "#0A2145", "#38BDF8", "#0EA5E9", "#1D4ED8"}, // Vibrant Sapphire Glass
        {"#0C4F3E", "#062A22", "#00E5A3", "#10B981", "#047857"}, // Luminous Emerald Mint
        {"#4C1D7A", "#280E42", "#C084FC", "#9333EA", "#6D28D9"}, // Royal Cadbury Silk Purple
        {"#6B1840", "#380B22", "#F472B6", "#EC4899", "#BE185D"}, // Berry Velvet Rose
        {"#0D4C61", "#072936", "#22D3EE", "#06B6D4", "#0E7490"}, // Electric Arctic Cyan
        {"#66320E", "#381906", "#FB923C", "#F97316", "#C2410C"}, // Salted Caramel Amber
        {"#1E3A5F", "#102138", "#60A5FA", "#3B82F6", "#1D4ED8"}  // Cobalt Executive Glass
    };

    public static class Spec {
        public final String name, backdropAsset;
        public final int bgMain, bgBar, cardTop, cardBot, accent, accent2, txtMain, txtMuted, border;
        public final boolean isLight;
        private static int parseOr(String ov, String defHex) {
            if (ov != null && ov.matches("^#[0-9A-Fa-f]{6}$")) { try { return Color.parseColor(ov); } catch (Exception ignored) {} }
            return Color.parseColor(defHex);
        }
        Spec(String[] t, String cAcc, String cBg, String cCard, String cTxt) {
            name = t[0]; backdropAsset = t[10];
            bgMain = parseOr(cBg, t[1]); bgBar = Color.parseColor(t[2]);
            cardTop = parseOr(cCard, t[3]); cardBot = parseOr(cCard, t[4]);
            accent = parseOr(cAcc, t[5]); accent2 = Color.parseColor(t[6]);
            txtMain = parseOr(cTxt, t[7]); txtMuted = Color.parseColor(t[8]);
            border = Color.parseColor(t[9]);
            isLight = Color.red(bgMain) > 190;
        }
    }

    public static Spec active(Context c) {
        return new Spec(THEMES[ConfigStore.getThemeIndex(c)], ConfigStore.getCustomAccentHex(c),
            ConfigStore.getCustomBgHex(c), ConfigStore.getCustomCardHex(c), ConfigStore.getCustomTextHex(c));
    }

    public static Typeface font(Context c) {
        String p = FONT_FILES[ConfigStore.getFontIndex(c) % FONT_FILES.length];
        if (FONT_CACHE.containsKey(p)) return FONT_CACHE.get(p);
        try {
            Typeface tf = Typeface.createFromAsset(c.getAssets(), p);
            if (tf != null) { FONT_CACHE.put(p, tf); return tf; }
        } catch (Throwable ignored) {}
        return Typeface.SANS_SERIF;
    }

    // Razor-sharp resolution-independent GPU Layered Shader Drawable (ZERO blurry bitmap pixels!)
    public static Drawable loadBackdrop(Context c, final Spec th) {
        if (c == null || th == null || !ConfigStore.isHdBackdropOn(c)) return null;
        if (!ConfigStore.getCustomBgHex(c).isEmpty()) return null;
        return new Drawable() {
            private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override public void draw(android.graphics.Canvas cv) {
                android.graphics.Rect b = getBounds();
                float w = b.width(), h = b.height(); if (w <= 0 || h <= 0) return;
                p.setShader(new android.graphics.LinearGradient(0, 0, w * 0.65f, h,
                    new int[]{th.bgMain, th.bgBar, th.bgMain}, new float[]{0f, 0.48f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                cv.drawRect(b, p);
                // Top-left accent radial aura
                p.setShader(new android.graphics.RadialGradient(w * 0.18f, h * 0.12f, w * 0.72f,
                    Color.argb(th.isLight ? 42 : 68, Color.red(th.accent), Color.green(th.accent), Color.blue(th.accent)),
                    Color.TRANSPARENT, android.graphics.Shader.TileMode.CLAMP));
                cv.drawRect(b, p);
                // Bottom-right secondary radial aura
                p.setShader(new android.graphics.RadialGradient(w * 0.85f, h * 0.78f, w * 0.68f,
                    Color.argb(th.isLight ? 36 : 56, Color.red(th.accent2), Color.green(th.accent2), Color.blue(th.accent2)),
                    Color.TRANSPARENT, android.graphics.Shader.TileMode.CLAMP));
                cv.drawRect(b, p);
                p.setShader(null);
            }
            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
            @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
        };
    }

    public static Drawable card(int top, int bot, int stroke, int radDp, float d) {
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bot});
        base.setCornerRadius(radDp * d);
        base.setStroke(Math.max(1, Math.round(1.35f * d)), stroke);

        GradientDrawable gloss = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.argb(48, 255, 255, 255), Color.argb(12, 255, 255, 255), Color.TRANSPARENT});
        gloss.setCornerRadius(radDp * d);

        LayerDrawable ld = new LayerDrawable(new Drawable[]{base, gloss});
        int inset = Math.max(1, Math.round(1f * d));
        ld.setLayerInset(1, inset, inset, inset, Math.round(14f * d));
        return ld;
    }

    public static GradientDrawable pill(int fill, int stroke, float d) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill); gd.setCornerRadius(99f * d);
        if (stroke != 0) gd.setStroke(Math.max(1, Math.round(1f * d)), stroke);
        return gd;
    }

    public static void applyRimOverlay(Context c, View overlay) {
        if (overlay == null) return;
        int m = ConfigStore.getRimLightMode(c);
        if (m == 0) {
            overlay.setVisibility(View.GONE);
            if (overlay instanceof ViewGroup) ((ViewGroup) overlay).removeAllViews();
            return;
        }
        overlay.setVisibility(View.VISIBLE);
        if (overlay instanceof android.widget.FrameLayout) {
            android.widget.FrameLayout fl = (android.widget.FrameLayout) overlay;
            if (fl.getChildCount() == 0 || !(fl.getChildAt(0) instanceof AnimatedRimLightsView)) {
                fl.removeAllViews();
                AnimatedRimLightsView v = new AnimatedRimLightsView(c);
                v.setLayoutParams(new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                fl.addView(v);
            } else {
                fl.getChildAt(0).invalidate();
            }
        }
    }

    public static void applyFontRecursive(View root, Typeface tf) {
        if (root == null || tf == null) return;
        if (root instanceof TextView) {
            TextView tv = (TextView) root;
            int st = tv.getTypeface() != null ? tv.getTypeface().getStyle() : Typeface.NORMAL;
            tv.setTypeface(tf, st);
        } else if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) applyFontRecursive(vg.getChildAt(i), tf);
        }
    }

    // LIVE THEME, FONT & COLOR GRADING STUDIO (See live preview card instantly as you edit!)
    public static void showLiveThemeStudio(final Context ctx, final Runnable onApplyApp) {
        final float d = ctx.getResources().getDisplayMetrics().density;
        int dp12 = Math.round(12 * d), dp8 = Math.round(8 * d);

        final BottomSheetDialog sheet = new BottomSheetDialog(ctx, R.style.FbV3BottomSheetTheme);
        sheet.getBehavior().setSkipCollapsed(true); sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        NestedScrollView sv = new NestedScrollView(ctx);
        final LinearLayout lay = new LinearLayout(ctx); lay.setOrientation(LinearLayout.VERTICAL);
        lay.setBackgroundColor(Color.parseColor("#0D1322"));
        lay.setPadding(dp12, dp12, dp12, Math.round(22 * d));

        TextView head = new TextView(ctx); head.setText("Live Theme, Font & Color Grading Studio");
        head.setTextColor(Color.WHITE); head.setTextSize(15.5f); head.setTypeface(font(ctx), Typeface.BOLD);
        head.setPadding(0, 0, 0, dp8); lay.addView(head);

        // LIVE PREVIEW BOX
        final LinearLayout prevBox = new LinearLayout(ctx); prevBox.setOrientation(LinearLayout.VERTICAL);
        prevBox.setPadding(dp12, dp12, dp12, dp12);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.setMargins(0, 0, 0, dp12); prevBox.setLayoutParams(plp);
        final TextView pTitle = new TextView(ctx); pTitle.setText("LIVE PREVIEW • 1. FB-Reels-VIP"); pTitle.setTextSize(14f);
        final TextView pSub = new TextView(ctx); pSub.setText("বাংলা এবং English ফন্ট লাইভ প্রিভিউ — কালার গ্রেডিং রিয়েল-টাইম দেখাবে!"); pSub.setTextSize(11.5f);
        final AppCompatButton pBtn = new AppCompatButton(ctx); pBtn.setText("Sample Action Button"); pBtn.setAllCaps(false); pBtn.setTextSize(11.5f);
        pBtn.setMinHeight(0); pBtn.setMinWidth(0); pBtn.setPadding(dp12, dp8, dp12, dp8);
        LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pblp.setMargins(0, dp8, 0, 0); pBtn.setLayoutParams(pblp);
        prevBox.addView(pTitle); prevBox.addView(pSub); prevBox.addView(pBtn);
        lay.addView(prevBox);

        final TextView tvThLbl = new TextView(ctx); tvThLbl.setTextColor(Color.parseColor("#94A3B8")); tvThLbl.setTextSize(11.5f);
        final TextView tvFnLbl = new TextView(ctx); tvFnLbl.setTextColor(Color.parseColor("#94A3B8")); tvFnLbl.setTextSize(11.5f);
        lay.addView(tvThLbl); lay.addView(tvFnLbl);

        final Runnable updatePreview = () -> {
            Spec sp = active(ctx); Typeface tf = font(ctx);
            prevBox.setBackground(card(sp.cardTop, sp.cardBot, sp.accent, ConfigStore.getCardRadiusDp(ctx), d));
            pTitle.setTextColor(sp.txtMain); pTitle.setTypeface(tf, Typeface.BOLD);
            pSub.setTextColor(sp.txtMuted); pSub.setTypeface(tf);
            pBtn.setBackground(pill(sp.accent, 0, d)); pBtn.setTextColor(sp.isLight ? Color.WHITE : Color.parseColor("#04131C")); pBtn.setTypeface(tf, Typeface.BOLD);
            tvThLbl.setText("Theme (" + (ConfigStore.getThemeIndex(ctx)+1) + "/30): " + sp.name);
            tvFnLbl.setText("Font (" + (ConfigStore.getFontIndex(ctx)+1) + "/22): " + FONT_NAMES[ConfigStore.getFontIndex(ctx)]);
        };

        LinearLayout navRow = new LinearLayout(ctx); navRow.setOrientation(LinearLayout.HORIZONTAL); navRow.setPadding(0, dp8, 0, dp8);
        AppCompatButton bPrevTh = mkBtn(ctx, "< Prev Theme", R.drawable.bg_btn_surface, Color.WHITE);
        AppCompatButton bNextTh = mkBtn(ctx, "Next Theme >", R.drawable.bg_btn_cookie, Color.parseColor("#F6C95E"));
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(0, Math.round(38*d), 1f); rl.setMargins(0, 0, dp8, 0); bPrevTh.setLayoutParams(rl);
        bNextTh.setLayoutParams(new LinearLayout.LayoutParams(0, Math.round(38*d), 1f));
        bPrevTh.setOnClickListener(v -> { ConfigStore.setThemeIndex(ctx, (ConfigStore.getThemeIndex(ctx) + THEMES.length - 1) % THEMES.length); updatePreview.run(); if (onApplyApp != null) onApplyApp.run(); });
        bNextTh.setOnClickListener(v -> { ConfigStore.setThemeIndex(ctx, (ConfigStore.getThemeIndex(ctx) + 1) % THEMES.length); updatePreview.run(); if (onApplyApp != null) onApplyApp.run(); });
        navRow.addView(bPrevTh); navRow.addView(bNextTh); lay.addView(navRow);

        LinearLayout fnRow = new LinearLayout(ctx); fnRow.setOrientation(LinearLayout.HORIZONTAL); fnRow.setPadding(0, 0, 0, dp8);
        AppCompatButton bPrevFn = mkBtn(ctx, "< Prev Font", R.drawable.bg_btn_surface, Color.WHITE);
        AppCompatButton bNextFn = mkBtn(ctx, "Next Font >", R.drawable.bg_btn_shield, Color.parseColor("#93C5FD"));
        bPrevFn.setLayoutParams(rl); bNextFn.setLayoutParams(new LinearLayout.LayoutParams(0, Math.round(38*d), 1f));
        bPrevFn.setOnClickListener(v -> { ConfigStore.setFontIndex(ctx, (ConfigStore.getFontIndex(ctx) + FONT_NAMES.length - 1) % FONT_NAMES.length); updatePreview.run(); if (onApplyApp != null) onApplyApp.run(); });
        bNextFn.setOnClickListener(v -> { ConfigStore.setFontIndex(ctx, (ConfigStore.getFontIndex(ctx) + 1) % FONT_NAMES.length); updatePreview.run(); if (onApplyApp != null) onApplyApp.run(); });
        fnRow.addView(bPrevFn); fnRow.addView(bNextFn); lay.addView(fnRow);

        // Quick Accent Swatches
        String[] sw = {"", "#38BDF8", "#00C48C", "#F6C95E", "#F472B6", "#A855F7", "#1877F2", "#FB923C", "#10B981"};
        LinearLayout swRow = new LinearLayout(ctx); swRow.setOrientation(LinearLayout.HORIZONTAL); swRow.setPadding(0, 4, 0, dp8);
        for (final String hx : sw) {
            TextView dot = new TextView(ctx); dot.setGravity(Gravity.CENTER); dot.setText(hx.isEmpty() ? "Auto" : ""); dot.setTextColor(Color.WHITE); dot.setTextSize(9f);
            GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(hx.isEmpty() ? Color.parseColor("#334155") : Color.parseColor(hx)); g.setStroke(Math.round(2*d), Color.WHITE);
            dot.setBackground(g);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Math.round(30*d), Math.round(30*d)); dlp.setMargins(0, 0, Math.round(6*d), 0); dot.setLayoutParams(dlp);
            dot.setOnClickListener(v -> { ConfigStore.setCustomAccentHex(ctx, hx); updatePreview.run(); if (onApplyApp != null) onApplyApp.run(); });
            swRow.addView(dot);
        }
        lay.addView(swRow);

        // Switches: HD Backdrops & Multi-Color Cards
        SwitchCompat swHd = new SwitchCompat(ctx); swHd.setText("HD Theme Backdrops (Choco/Plush/Glass)"); swHd.setTextColor(Color.WHITE); swHd.setChecked(ConfigStore.isHdBackdropOn(ctx));
        swHd.setOnCheckedChangeListener((b, ch) -> { ConfigStore.setHdBackdropOn(ctx, ch); if (onApplyApp != null) onApplyApp.run(); });
        SwitchCompat swMc = new SwitchCompat(ctx); swMc.setText("Multi-Color Cards (আলাদা আলাদা কার্ড কালার)"); swMc.setTextColor(Color.WHITE); swMc.setChecked(ConfigStore.isMultiColorCardsOn(ctx));
        swMc.setOnCheckedChangeListener((b, ch) -> { ConfigStore.setMultiColorCardsOn(ctx, ch); if (onApplyApp != null) onApplyApp.run(); });
        lay.addView(swHd); lay.addView(swMc);

        // Manual Hex Grading Inputs
        final EditText eBg = mkIn(ctx, "Custom BG Hex (empty = theme default)", ConfigStore.getCustomBgHex(ctx), d);
        final EditText eCard = mkIn(ctx, "Custom Card Hex (empty = auto)", ConfigStore.getCustomCardHex(ctx), d);
        final EditText eTxt = mkIn(ctx, "Custom Text Hex (empty = auto)", ConfigStore.getCustomTextHex(ctx), d);
        lay.addView(eBg); lay.addView(eCard); lay.addView(eTxt);

        AppCompatButton bApplyHex = mkBtn(ctx, "Apply Color Grading & Close", R.drawable.bg_btn_run, Color.parseColor("#04131C"));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.round(42*d)); blp.setMargins(0, dp8, 0, 0); bApplyHex.setLayoutParams(blp);
        bApplyHex.setOnClickListener(v -> {
            String bg = eBg.getText().toString().trim(), cd = eCard.getText().toString().trim(), tx = eTxt.getText().toString().trim();
            if ((!bg.isEmpty() && !bg.matches("^#[0-9A-Fa-f]{6}$")) || (!cd.isEmpty() && !cd.matches("^#[0-9A-Fa-f]{6}$")) || (!tx.isEmpty() && !tx.matches("^#[0-9A-Fa-f]{6}$"))) {
                Toast.makeText(ctx, "Hex ভুল! যেমন #180B07 দাও বা খালি রাখো।", Toast.LENGTH_LONG).show(); return;
            }
            ConfigStore.setCustomBgHex(ctx, bg); ConfigStore.setCustomCardHex(ctx, cd); ConfigStore.setCustomTextHex(ctx, tx);
            updatePreview.run(); if (onApplyApp != null) onApplyApp.run(); sheet.dismiss();
        });
        lay.addView(bApplyHex);

        updatePreview.run(); sv.addView(lay); sheet.setContentView(sv); sheet.show();
    }

    private static AppCompatButton mkBtn(Context c, String t, int bg, int fg) {
        AppCompatButton b = new AppCompatButton(c); b.setText(t); b.setTextColor(fg); b.setAllCaps(false); b.setTextSize(11.5f);
        b.setTypeface(font(c), Typeface.BOLD); b.setMinHeight(0); b.setMinWidth(0); b.setIncludeFontPadding(false); b.setBackgroundResource(bg); return b;
    }
    private static EditText mkIn(Context c, String h, String v, float d) {
        EditText e = new EditText(c); e.setHint(h); e.setText(v); e.setTextColor(Color.WHITE); e.setHintTextColor(Color.parseColor("#64748B"));
        e.setTextSize(12f); e.setSingleLine(true); e.setBackgroundResource(R.drawable.bg_input_glass);
        e.setPadding(Math.round(10*d), Math.round(7*d), Math.round(10*d), Math.round(7*d));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.round(38*d)); lp.setMargins(0, Math.round(6*d), 0, 0); e.setLayoutParams(lp); return e;
    }
}
