package com.nexus.fbv3;

import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.app.NotificationCompat;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MotivationStudioEngine {
    private static final String CH_ID = "fbv3_power_moti_ch";
    private static List<String> MOTI_LIST = null;
    private static JSONObject PERSONA_DB = null;
    private static final Pattern SPIN = Pattern.compile("\\{([^{}]+)\\}");

    private static synchronized List<String> loadList(Context c) {
        if (MOTI_LIST != null) return MOTI_LIST;
        List<String> list = new ArrayList<>(5100);
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(c.getAssets().open("motivations_10k.txt"), "UTF-8"));
            String l;
            while ((l = br.readLine()) != null) { if (!l.trim().isEmpty()) list.add(l.trim()); }
            br.close();
        } catch (Exception ignored) {}
        if (list.isEmpty()) list.add("💰 বিসমিল্লাহ! আজকের মেহনতই আগামীকালের ১ লাখ+ টাকা আর স্বপ্নের পিসি! 🔥🚀");
        MOTI_LIST = list;
        return MOTI_LIST;
    }

    public static int totalUniqueCount(Context c) { return loadList(c).size(); }

    public static String nextMotivation(Context c) {
        List<String> all = loadList(c);
        SharedPreferences sp = c.getSharedPreferences("FBV3_MOTI", Context.MODE_PRIVATE);
        int total = all.size();
        if (!ConfigStore.isMotiNoRepeatOn(c)) return all.get(new Random().nextInt(total));
        int cursor = sp.getInt("moti_cursor", 0);
        if (cursor < 0 || cursor >= total) cursor = 0;
        String quote = all.get(cursor);
        sp.edit().putInt("moti_cursor", (cursor + 1) % total).putInt("moti_seen_cnt", sp.getInt("moti_seen_cnt", 0) + 1).apply();
        return quote;
    }

    public static int seenCount(Context c) {
        return c.getSharedPreferences("FBV3_MOTI", Context.MODE_PRIVATE).getInt("moti_seen_cnt", 0);
    }

    // Push Android System Notification (works even when user is outside app / doing other tasks!)
    public static void postSystemNotification(Context c, String quote) {
        if (c == null || !ConfigStore.isMotiNotifOn(c)) return;
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CH_ID, "FB V3 Power Motivation", NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription("High-energy income & focus notifications");
                nm.createNotificationChannel(ch);
            }
            Intent in = new Intent(c, MainActivity.class);
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            int flags = Build.VERSION.SDK_INT >= 23 ? (PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE) : PendingIntent.FLAG_UPDATE_CURRENT;
            PendingIntent pi = PendingIntent.getActivity(c, 304, in, flags);

            NotificationCompat.Builder nb = new NotificationCompat.Builder(c, CH_ID)
                .setSmallIcon(R.drawable.ic_fbv3_logo)
                .setContentTitle("💰 Power Alert (#" + seenCount(c) + "/" + totalUniqueCount(c) + ")")
                .setContentText(quote)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(quote))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi);
            nm.notify(3041, nb.build());
        } catch (Throwable ignored) {}
    }

    // LIVE FLOATING MOTIVATION POPUP (Default 30s duration + Customizable + System Notification!)
    public static void showWorkingPopup(final Activity act, final FrameLayout rootFrame, boolean force) {
        if (act == null || rootFrame == null || act.isFinishing() || act.isDestroyed()) return;
        if (!force && !ConfigStore.isMotiBannerOn(act)) return;

        final String quote = nextMotivation(act);
        postSystemNotification(act, quote);

        final float d = act.getResources().getDisplayMetrics().density;
        final Typeface tf = ThemeStudio.font(act);
        final int durSec = ConfigStore.getMotiDurationSec(act);

        View old = rootFrame.findViewWithTag("fbv3_moti_pop");
        if (old != null) rootFrame.removeView(old);

        final LinearLayout box = new LinearLayout(act);
        box.setTag("fbv3_moti_pop");
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(ThemeStudio.card(Color.parseColor("#3B1A0D"), Color.parseColor("#1D0B05"), Color.parseColor("#F6C95E"), 18, d));
        box.setElevation(20f * d);
        box.setPadding(Math.round(14 * d), Math.round(10 * d), Math.round(14 * d), Math.round(12 * d));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.setMargins(Math.round(12 * d), Math.round(52 * d), Math.round(12 * d), 0);
        box.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(act); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView hdr = new TextView(act); hdr.setText("💰 POWER ALERT (#" + seenCount(act) + "/" + totalUniqueCount(act) + " • " + durSec + "s) • Swipe ↑");
        hdr.setTextColor(Color.parseColor("#F6C95E")); hdr.setTextSize(10.2f); hdr.setTypeface(tf, Typeface.BOLD);
        hdr.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView xBtn = new TextView(act); xBtn.setText(" ✕ "); xBtn.setTextColor(Color.parseColor("#FDA4AF")); xBtn.setTextSize(14f); xBtn.setTypeface(tf, Typeface.BOLD);
        top.addView(hdr); top.addView(xBtn);

        TextView body = new TextView(act); body.setText(quote); body.setTextColor(Color.WHITE); body.setTextSize(12.6f); body.setTypeface(tf, Typeface.BOLD);
        body.setPadding(0, Math.round(5 * d), 0, 0);
        box.addView(top); box.addView(body);
        rootFrame.addView(box);
        SpringFxEngine.springEnter(act, box);

        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable hide = () -> { if (box.getParent() != null) rootFrame.removeView(box); };
        h.postDelayed(hide, durSec * 1000L);
        xBtn.setOnClickListener(v -> { HapticEngine.tap(act, v); h.removeCallbacks(hide); hide.run(); });

        final float[] dy0 = {0f};
        box.setOnTouchListener((v, ev) -> {
            if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) { dy0[0] = ev.getRawY(); return true; }
            if (ev.getActionMasked() == MotionEvent.ACTION_UP && (ev.getRawY() - dy0[0]) < -24f * d) { h.removeCallbacks(hide); hide.run(); return true; }
            return false;
        });
        box.setOnLongClickListener(v -> {
            ((ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Motivation", quote));
            Toast.makeText(act, "📋 Motivation Copied ✓", Toast.LENGTH_SHORT).show();
            return true;
        });
    }

    private static synchronized JSONObject loadPersonas(Context c) {
        if (PERSONA_DB != null) return PERSONA_DB;
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(c.getAssets().open("personas_100m.json"), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l; while ((l = br.readLine()) != null) sb.append(l);
            br.close(); PERSONA_DB = new JSONObject(sb.toString()); return PERSONA_DB;
        } catch (Exception e) { return new JSONObject(); }
    }

    public static String spin(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        Random r = new Random(); String cur = raw;
        for (int p = 0; p < 5; p++) {
            Matcher m = SPIN.matcher(cur); if (!m.find()) break;
            StringBuffer sb = new StringBuffer(); m.reset();
            while (m.find()) { String[] pts = m.group(1).split("\\|"); m.appendReplacement(sb, Matcher.quoteReplacement(pts[r.nextInt(pts.length)])); }
            m.appendTail(sb); cur = sb.toString();
        }
        return cur;
    }

    public static String viralHook(Context c) {
        JSONArray h = loadPersonas(c).optJSONArray("hooks");
        if (h != null && h.length() > 0) return spin(h.optString(new Random().nextInt(h.length())));
        return "Watch till the end! 🔥👇";
    }

    public static JSONObject generatePersona(Context c) {
        JSONObject db = loadPersonas(c);
        Random r = new Random();
        JSONArray fn = db.optJSONArray("first_names"), ln = db.optJSONArray("last_names"),
                  ct = db.optJSONArray("cities"), bs = db.optJSONArray("bios");
        String f = (fn != null && fn.length() > 0) ? fn.optString(r.nextInt(fn.length())) : "Alex";
        String m = (fn != null && fn.length() > 0 && r.nextBoolean()) ? (fn.optString(r.nextInt(fn.length())).substring(0, 1) + ". ") : "";
        String l = (ln != null && ln.length() > 0) ? ln.optString(r.nextInt(ln.length())) : "Morgan";
        String city = (ct != null && ct.length() > 0) ? ct.optString(r.nextInt(ct.length())) : "Dhaka, BD";
        String bio = (bs != null && bs.length() > 0) ? bs.optString(r.nextInt(bs.length())) : "Digital Creator";
        String[] mos = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};
        String dob = mos[r.nextInt(12)] + " " + (1 + r.nextInt(27)) + ", " + (1992 + r.nextInt(11));
        String handle = (f + "_" + l).toLowerCase().replaceAll("[^a-z0-9_]", "") + (10 + r.nextInt(989));
        String pass = f.substring(0, Math.min(2, f.length())) + "#" + (100000 + r.nextInt(899999)) + l.substring(0, Math.min(2, l.length())).toLowerCase() + "!";
        JSONObject out = new JSONObject();
        try {
            out.put("first_name", f); out.put("last_name", l); out.put("full_name", f + " " + m + l);
            out.put("username", handle); out.put("dob", dob); out.put("city", city); out.put("bio", bio); out.put("password", pass);
        } catch (Exception ignored) {}
        return out;
    }
}
