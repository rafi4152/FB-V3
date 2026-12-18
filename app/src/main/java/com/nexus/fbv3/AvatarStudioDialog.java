package com.nexus.fbv3;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.MediaScannerConnection;
import android.os.Environment;
import android.view.Gravity;
import androidx.appcompat.widget.AppCompatButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Random;

public class AvatarStudioDialog {
    private static final String[] STYLES = {"Glass Monogram", "Chrome Sphere", "FB Cover Banner", "Neon Horizon", "Minimal Swiss", "Velvet Aura"};
    private static final int[][] PALETTES = {
        {0xFF060911, 0xFF122854, 0xFF38BDF8, 0xFF00C48C},
        {0xFF0B132B, 0xFF1D4ED8, 0xFF60A5FA, 0xFFF6C95E},
        {0xFF190A1E, 0xFF6B2158, 0xFFF472B6, 0xFF38BDF8},
        {0xFF160B07, 0xFF4A2511, 0xFFE8C07D, 0xFFFF8A3D},
        {0xFF051814, 0xFF065F46, 0xFF34D399, 0xFFFDE68A}
    };

    private static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static void show(final Context ctx) {
        final ThemeStudio.Spec th = ThemeStudio.active(ctx);
        final Typeface tf = ThemeStudio.font(ctx);
        final float d = ctx.getResources().getDisplayMetrics().density;

        final int[] styleIdx = {0}, palIdx = {0};
        final long[] seed = {System.nanoTime()};
        final Bitmap[] currentBmp = {null};

        final BottomSheetDialog dlg = new BottomSheetDialog(ctx, R.style.FbV3BottomSheetTheme);
        dlg.getBehavior().setSkipCollapsed(true); dlg.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        NestedScrollView sv = new NestedScrollView(ctx);
        LinearLayout lay = new LinearLayout(ctx); lay.setOrientation(LinearLayout.VERTICAL);
        lay.setBackground(ThemeStudio.card(th.bgBar, th.bgMain, th.border, 24, d));
        lay.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 20));

        TextView head = new TextView(ctx); head.setText("Live Avatar & FB Cover Studio (1024px HD)");
        head.setTextColor(th.txtMain); head.setTextSize(15.5f); head.setTypeface(tf, Typeface.BOLD);
        head.setPadding(0, 0, 0, dp(ctx, 10)); lay.addView(head);

        final ImageView preview = new ImageView(ctx);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackground(ThemeStudio.card(th.cardTop, th.cardBot, th.border, 16, d));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 220));
        plp.setMargins(0, 0, 0, dp(ctx, 10)); preview.setLayoutParams(plp);
        lay.addView(preview);

        final EditText etText = new EditText(ctx);
        etText.setHint("Monogram / Page Title (e.g. FB or Viral Clips)"); etText.setText("FB");
        etText.setTextColor(th.txtMain); etText.setHintTextColor(th.txtMuted); etText.setTextSize(13f); etText.setSingleLine(true);
        etText.setBackgroundResource(R.drawable.bg_input_glass); etText.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 9));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 42));
        ilp.setMargins(0, 0, 0, dp(ctx, 10)); etText.setLayoutParams(ilp); lay.addView(etText);

        final Runnable rerender = () -> {
            if (currentBmp[0] != null && !currentBmp[0].isRecycled()) currentBmp[0].recycle();
            currentBmp[0] = render(seed[0], styleIdx[0], palIdx[0], etText.getText().toString().trim());
            preview.setImageBitmap(currentBmp[0]);
        };

        LinearLayout row1 = new LinearLayout(ctx); row1.setOrientation(LinearLayout.HORIZONTAL); row1.setPadding(0, 0, 0, dp(ctx, 8));
        AppCompatButton bStyle = mkBtn(ctx, "Style: " + STYLES[0], R.drawable.bg_btn_surface, th.txtMain, tf);
        LinearLayout.LayoutParams r1 = new LinearLayout.LayoutParams(0, dp(ctx, 38), 1f); r1.setMargins(0, 0, dp(ctx, 6), 0); bStyle.setLayoutParams(r1);
        bStyle.setOnClickListener(v -> { styleIdx[0] = (styleIdx[0] + 1) % STYLES.length; bStyle.setText("Style: " + STYLES[styleIdx[0]]); rerender.run(); });

        AppCompatButton bPal = mkBtn(ctx, "Color Palette", R.drawable.bg_btn_surface, th.txtMain, tf);
        bPal.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 38), 1f));
        bPal.setOnClickListener(v -> { palIdx[0] = (palIdx[0] + 1) % PALETTES.length; rerender.run(); });
        row1.addView(bStyle); row1.addView(bPal); lay.addView(row1);

        LinearLayout row2 = new LinearLayout(ctx); row2.setOrientation(LinearLayout.HORIZONTAL);
        AppCompatButton bRegen = mkBtn(ctx, "Regenerate", R.drawable.bg_btn_gold, Color.parseColor("#111827"), tf);
        LinearLayout.LayoutParams r2 = new LinearLayout.LayoutParams(0, dp(ctx, 42), 1f); r2.setMargins(0, 0, dp(ctx, 6), 0); bRegen.setLayoutParams(r2);
        bRegen.setOnClickListener(v -> { seed[0] = System.nanoTime(); rerender.run(); });

        AppCompatButton bSave = mkBtn(ctx, "Save HD to Gallery", R.drawable.bg_btn_accent, Color.WHITE, tf);
        bSave.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 42), 1.3f));
        bSave.setOnClickListener(v -> {
            try {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FB_V3/Studio");
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, "FBV3_" + System.currentTimeMillis() + ".jpg");
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                currentBmp[0].compress(Bitmap.CompressFormat.JPEG, 92, baos);
                FileOutputStream fos = new FileOutputStream(out); fos.write(baos.toByteArray()); fos.flush(); fos.close();
                MediaScannerConnection.scanFile(ctx, new String[]{out.getAbsolutePath()}, new String[]{"image/jpeg"}, null);
                Toast.makeText(ctx, "✅ Saved: Download/FB_V3_Studio/" + out.getName(), Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(ctx, "❌ " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
        });
        row2.addView(bRegen); row2.addView(bSave); lay.addView(row2);

        rerender.run();
        sv.addView(lay); dlg.setContentView(sv); dlg.show();
    }

    private static Bitmap render(long seed, int st, int pi, String label) {
        boolean cover = (st == 2);
        int W = cover ? 1280 : 1024, H = cover ? 720 : 1024;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        int[] pal = PALETTES[pi % PALETTES.length];
        Random r = new Random(seed ^ (st * 997L));

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, W, H, new int[]{pal[0], pal[1], pal[2]}, new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, W, H, p); p.setShader(null);

        for (int i = 0; i < 6; i++) {
            float cx = r.nextInt(W), cy = r.nextInt(H), rad = 160 + r.nextInt(260);
            int c = (i % 2 == 0) ? pal[2] : pal[3];
            p.setShader(new RadialGradient(cx, cy, rad, Color.argb(120, Color.red(c), Color.green(c), Color.blue(c)), Color.TRANSPARENT, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, rad, p);
        }
        p.setShader(null);

        String txt = (label == null || label.isEmpty()) ? "FB" : label;
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG); tp.setColor(Color.WHITE); tp.setTextAlign(Paint.Align.CENTER); tp.setTypeface(Typeface.DEFAULT_BOLD);
        if (cover) {
            Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG); bar.setColor(Color.argb(150, 10, 15, 28));
            cv.drawRoundRect(new RectF(80, H * 0.34f, W - 80, H * 0.66f), 42, 42, bar);
            tp.setTextSize(86f); cv.drawText(txt.length() > 22 ? txt.substring(0, 22) : txt, W * 0.5f, H * 0.53f, tp);
        } else if (st == 1) {
            p.setShader(new RadialGradient(W * 0.42f, H * 0.38f, 320, new int[]{0xFFFFFFFF, pal[2], pal[1], pal[0]}, null, Shader.TileMode.CLAMP));
            cv.drawCircle(W * 0.5f, H * 0.5f, 300, p);
        } else {
            Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG); ring.setStyle(Paint.Style.STROKE); ring.setStrokeWidth(20f); ring.setColor(pal[3]);
            cv.drawCircle(W * 0.5f, H * 0.5f, 300, ring);
            p.setColor(Color.argb(135, 10, 16, 30)); cv.drawCircle(W * 0.5f, H * 0.5f, 275, p);
            tp.setTextSize(230f); cv.drawText(txt.substring(0, Math.min(2, txt.length())).toUpperCase(), W * 0.5f, H * 0.58f, tp);
        }
        return bmp;
    }

    private static AppCompatButton mkBtn(Context c, String txt, int bg, int fg, Typeface tf) {
        AppCompatButton b = new AppCompatButton(c); b.setText(txt); b.setTextColor(fg); b.setAllCaps(false); b.setTextSize(12f); b.setTypeface(tf, Typeface.BOLD);
        b.setMinHeight(0); b.setMinWidth(0); b.setIncludeFontPadding(false); b.setBackgroundResource(bg); return b;
    }
}
